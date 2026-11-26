package com.yudi.backend.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.dto.AdminAuditLogQueryRequest;
import com.yudi.backend.entity.ModelRecallProgram;
import com.yudi.backend.entity.PhoneModel;
import com.yudi.backend.entity.PhoneRepairPrice;
import com.yudi.backend.entity.UnmatchedModelQueue;
import com.yudi.backend.entity.VerifyRecordFaultItem;
import com.yudi.backend.entity.WarrantyVerifyRecord;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.mapper.ModelRecallProgramMapper;
import com.yudi.backend.mapper.PhoneModelMapper;
import com.yudi.backend.mapper.PhoneRepairPriceMapper;
import com.yudi.backend.mapper.UnmatchedModelQueueMapper;
import com.yudi.backend.mapper.VerifyRecordFaultItemMapper;
import com.yudi.backend.mapper.WarrantyVerifyRecordMapper;
import com.yudi.backend.service.AdminOpsService;
import com.yudi.backend.util.BrandNormalizeUtils;
import com.yudi.backend.util.TimeUtils;
import com.yudi.backend.vo.AdminAuditLogVO;
import com.yudi.backend.vo.AdminDashboardOverviewVO;
import com.yudi.backend.vo.FaultItemDispositionVO;
import com.yudi.backend.vo.PageVO;
import com.yudi.backend.vo.UnmatchedQueueVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
public class AdminOpsServiceImpl implements AdminOpsService {

    private final WarrantyVerifyRecordMapper verifyRecordMapper;
    private final VerifyRecordFaultItemMapper faultItemMapper;
    private final PhoneModelMapper phoneModelMapper;
    private final PhoneRepairPriceMapper phoneRepairPriceMapper;
    private final ModelRecallProgramMapper recallProgramMapper;
    private final UnmatchedModelQueueMapper unmatchedQueueMapper;

    @Autowired
    public AdminOpsServiceImpl(
            WarrantyVerifyRecordMapper verifyRecordMapper,
            @Autowired(required = false) VerifyRecordFaultItemMapper faultItemMapper,
            PhoneModelMapper phoneModelMapper,
            PhoneRepairPriceMapper phoneRepairPriceMapper,
            @Autowired(required = false) ModelRecallProgramMapper recallProgramMapper,
            @Autowired(required = false) UnmatchedModelQueueMapper unmatchedQueueMapper
    ) {
        this.verifyRecordMapper = verifyRecordMapper;
        this.faultItemMapper = faultItemMapper;
        this.phoneModelMapper = phoneModelMapper;
        this.phoneRepairPriceMapper = phoneRepairPriceMapper;
        this.recallProgramMapper = recallProgramMapper;
        this.unmatchedQueueMapper = unmatchedQueueMapper;
    }

    @Override
    public AdminDashboardOverviewVO getDashboardOverview() {
        List<WarrantyVerifyRecord> records = verifyRecordMapper.selectList(null);
        if (records == null) records = Collections.emptyList();
        long totalVerifyCount = records.size();

        List<PhoneModel> activeModels = phoneModelMapper.selectList(
                new LambdaQueryWrapper<PhoneModel>()
                        .and(w -> w.eq(PhoneModel::getStatus, "ACTIVE").or().isNull(PhoneModel::getStatus))
        );
        if (activeModels == null) activeModels = Collections.emptyList();
        long totalModelCount = activeModels.size();

        Set<String> pricedModelIds = new HashSet<>();
        List<PhoneRepairPrice> pricedRows = phoneRepairPriceMapper.selectList(
                new LambdaQueryWrapper<PhoneRepairPrice>()
                        .select(PhoneRepairPrice::getModelId)
                        .isNotNull(PhoneRepairPrice::getPriceCny)
        );
        if (pricedRows != null) {
            for (PhoneRepairPrice p : pricedRows) {
                if (p.getModelId() != null) pricedModelIds.add(p.getModelId());
            }
        }

        long pricedModelCount = activeModels.stream().filter(m -> pricedModelIds.contains(m.getModelId())).count();
        long p0ModelCount = activeModels.stream().filter(m -> "P0".equalsIgnoreCase(StrUtil.blankToDefault(m.getTier(), "P1"))).count();
        long p0PricedCount = activeModels.stream()
                .filter(m -> "P0".equalsIgnoreCase(StrUtil.blankToDefault(m.getTier(), "P1")) && pricedModelIds.contains(m.getModelId()))
                .count();
        BigDecimal p0CoverageRate = p0ModelCount > 0
                ? BigDecimal.valueOf(p0PricedCount).divide(BigDecimal.valueOf(p0ModelCount), 4, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        long activeRecallCount = 0;
        if (recallProgramMapper != null) {
            Long cnt = recallProgramMapper.selectCount(new LambdaQueryWrapper<ModelRecallProgram>().eq(ModelRecallProgram::getEnabled, true));
            activeRecallCount = cnt != null ? cnt : 0;
        }

        long pendingUnmatchedCount = 0;
        List<UnmatchedQueueVO> topUnmatched = Collections.emptyList();
        if (unmatchedQueueMapper != null) {
            try {
                List<UnmatchedModelQueue> pending = unmatchedQueueMapper.selectList(
                        new LambdaQueryWrapper<UnmatchedModelQueue>()
                                .eq(UnmatchedModelQueue::getStatus, "PENDING")
                                .orderByDesc(UnmatchedModelQueue::getHitCount)
                                .orderByDesc(UnmatchedModelQueue::getLastQueriedAt)
                );
                if (pending != null) {
                    pendingUnmatchedCount = pending.size();
                    topUnmatched = pending.stream().limit(5).map(this::toUnmatchedVO).toList();
                }
            } catch (Exception e) {
                log.warn("读取未命中队列看板统计失败: {}", e.getMessage());
            }
        }

        // 三级漏斗命中分布（含 Tier 0 前置拦截与历史兼容映射）
        long t0 = 0, t1 = 0, t2 = 0, t3 = 0;
        for (WarrantyVerifyRecord r : records) {
            int lvl = r.getVerdictLevel() != null ? r.getVerdictLevel() : 3;
            if (lvl == 0) t0++;
            else if (lvl == 1 || lvl == 6) t1++;
            else if (lvl == 2) t2++;
            else t3++;
        }
        List<AdminDashboardOverviewVO.TierStat> tierDist = List.of(
                buildTierStat(0, "Tier 0 · 信息冲突拦截", t0, totalVerifyCount),
                buildTierStat(1, "Tier 1 · 法定三包 / 特例召回", t1, totalVerifyCount),
                buildTierStat(2, "Tier 2 · 商业保障理赔", t2, totalVerifyCount),
                buildTierStat(3, "Tier 3 · 自费维修 / 换新", t3, totalVerifyCount)
        );

        // 高频故障部件 Top 5
        Map<String, Long> faultCounts = new HashMap<>();
        if (faultItemMapper != null) {
            List<VerifyRecordFaultItem> items = faultItemMapper.selectList(null);
            if (items != null) {
                for (VerifyRecordFaultItem item : items) {
                    String comp = StrUtil.blankToDefault(item.getComponentType(), "WHOLE").toUpperCase();
                    faultCounts.merge(comp, 1L, Long::sum);
                }
            }
        }
        if (faultCounts.isEmpty()) {
            for (WarrantyVerifyRecord r : records) {
                if (StrUtil.isNotBlank(r.getFaultComponent()) && !"MULTI".equalsIgnoreCase(r.getFaultComponent())) {
                    faultCounts.merge(r.getFaultComponent().toUpperCase(), 1L, Long::sum);
                }
            }
        }
        List<AdminDashboardOverviewVO.FaultStat> topFaults = faultCounts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByValue().reversed())
                .limit(5)
                .map(e -> AdminDashboardOverviewVO.FaultStat.builder()
                        .componentType(e.getKey())
                        .label(resolveComponentLabel(e.getKey()))
                        .count(e.getValue())
                        .build())
                .toList();

        return AdminDashboardOverviewVO.builder()
                .totalVerifyCount(totalVerifyCount)
                .totalModelCount(totalModelCount)
                .pricedModelCount(pricedModelCount)
                .p0ModelCount(p0ModelCount)
                .p0PricedCount(p0PricedCount)
                .p0CoverageRate(p0CoverageRate)
                .pendingUnmatchedCount(pendingUnmatchedCount)
                .activeRecallCount(activeRecallCount)
                .tierDistribution(tierDist)
                .topFaultComponents(topFaults)
                .topUnmatchedModels(topUnmatched)
                .build();
    }

    @Override
    public PageVO<UnmatchedQueueVO> pageUnmatchedQueue(String status, long page, long size) {
        if (unmatchedQueueMapper == null) {
            return new PageVO<>(Collections.emptyList(), 0, page, size);
        }
        LambdaQueryWrapper<UnmatchedModelQueue> qw = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(status) && !"ALL".equalsIgnoreCase(status)) {
            qw.eq(UnmatchedModelQueue::getStatus, status.trim().toUpperCase());
        }
        qw.orderByDesc(UnmatchedModelQueue::getHitCount).orderByDesc(UnmatchedModelQueue::getLastQueriedAt);
        List<UnmatchedModelQueue> all = unmatchedQueueMapper.selectList(qw);
        if (all == null) {
            return new PageVO<>(Collections.emptyList(), 0, page, size);
        }
        long total = all.size();
        long p = Math.max(1, page);
        long s = Math.max(1, size);
        int fromIdx = (int) Math.min((p - 1) * s, total);
        int toIdx = (int) Math.min(fromIdx + s, total);
        List<UnmatchedQueueVO> records = all.subList(fromIdx, toIdx).stream().map(this::toUnmatchedVO).toList();
        return new PageVO<>(records, total, p, s);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void ignoreUnmatchedModel(Long id, Long operatorId) {
        if (unmatchedQueueMapper == null || id == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "队列记录不存在");
        }
        UnmatchedModelQueue row = unmatchedQueueMapper.selectById(id);
        if (row == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "队列记录不存在");
        }
        row.setStatus("IGNORED");
        row.setUpdatedBy(operatorId);
        row.setUpdatedAt(TimeUtils.now());
        unmatchedQueueMapper.updateById(row);
    }

    @Override
    public PageVO<AdminAuditLogVO> pageAuditLogs(AdminAuditLogQueryRequest req) {
        AdminAuditLogQueryRequest query = req != null ? req : new AdminAuditLogQueryRequest();
        LambdaQueryWrapper<WarrantyVerifyRecord> qw = new LambdaQueryWrapper<>();
        if (query.getVerdictLevel() != null) {
            qw.eq(WarrantyVerifyRecord::getVerdictLevel, query.getVerdictLevel());
        }
        if (query.getStartDate() != null) {
            qw.ge(WarrantyVerifyRecord::getReportDate, query.getStartDate());
        }
        if (query.getEndDate() != null) {
            qw.le(WarrantyVerifyRecord::getReportDate, query.getEndDate());
        }
        qw.orderByDesc(WarrantyVerifyRecord::getCreatedAt).orderByDesc(WarrantyVerifyRecord::getId);

        List<WarrantyVerifyRecord> all = verifyRecordMapper.selectList(qw);
        if (all == null) all = Collections.emptyList();

        String brandFilter = StrUtil.isNotBlank(query.getBrand()) ? BrandNormalizeUtils.toCanonicalBrand(query.getBrand()) : null;
        String modelFilter = StrUtil.isNotBlank(query.getModel()) ? query.getModel().trim().toLowerCase() : null;
        boolean degradedOnly = Boolean.TRUE.equals(query.getDegradedOnly());

        List<AdminAuditLogVO> filtered = new ArrayList<>();
        for (WarrantyVerifyRecord r : all) {
            if (brandFilter != null) {
                String recBrand = BrandNormalizeUtils.toCanonicalBrand(r.getAssetBrandSnapshot());
                if (!brandFilter.equalsIgnoreCase(recBrand) && (r.getAssetBrandSnapshot() == null || !r.getAssetBrandSnapshot().toLowerCase().contains(brandFilter))) {
                    continue;
                }
            }
            if (modelFilter != null && (r.getAssetModelSnapshot() == null || !r.getAssetModelSnapshot().toLowerCase().contains(modelFilter))) {
                continue;
            }
            AdminAuditLogVO vo = toAuditVO(r, null);
            if (degradedOnly && !vo.isDegraded()) {
                continue;
            }
            filtered.add(vo);
        }

        long total = filtered.size();
        long p = Math.max(1, query.getPage());
        long s = Math.max(1, query.getSize());
        int fromIdx = (int) Math.min((p - 1) * s, total);
        int toIdx = (int) Math.min(fromIdx + s, total);
        return new PageVO<>(filtered.subList(fromIdx, toIdx), total, p, s);
    }

    @Override
    public AdminAuditLogVO getAuditLogDetail(Long id) {
        if (id == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "核验审计记录不存在");
        }
        WarrantyVerifyRecord r = verifyRecordMapper.selectById(id);
        if (r == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "核验审计记录不存在");
        }
        List<VerifyRecordFaultItem> items = faultItemMapper != null
                ? faultItemMapper.selectList(new LambdaQueryWrapper<VerifyRecordFaultItem>()
                        .eq(VerifyRecordFaultItem::getRecordId, id)
                        .orderByAsc(VerifyRecordFaultItem::getSortOrder))
                : Collections.emptyList();
        return toAuditVO(r, items);
    }

    @Override
    public void recordUnmatchedHit(String rawBrand, String rawModel) {
        if (unmatchedQueueMapper == null || StrUtil.isBlank(rawModel)) {
            return;
        }
        String cleanModel = rawModel.trim();
        if (cleanModel.length() < 2) {
            return;
        }
        String canonBrand = StrUtil.isNotBlank(rawBrand) ? BrandNormalizeUtils.toCanonicalBrand(rawBrand) : "";
        String normKey = canonBrand + "::" + cleanModel.toLowerCase().replaceAll("\\s+", "");
        if (normKey.length() > 160) {
            normKey = normKey.substring(0, 160);
        }
        try {
            unmatchedQueueMapper.upsertHit(
                    StrUtil.isBlank(rawBrand) ? null : rawBrand.trim(),
                    cleanModel,
                    normKey
            );
        } catch (Exception e) {
            log.debug("未命中机型队列记录跳过（不影响主流程）: key={}, err={}", normKey, e.getMessage());
        }
    }

    private AdminDashboardOverviewVO.TierStat buildTierStat(int tier, String label, long count, long total) {
        BigDecimal ratio = total > 0
                ? BigDecimal.valueOf(count).divide(BigDecimal.valueOf(total), 4, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;
        return AdminDashboardOverviewVO.TierStat.builder()
                .tier(tier)
                .label(label)
                .count(count)
                .ratio(ratio)
                .build();
    }

    private UnmatchedQueueVO toUnmatchedVO(UnmatchedModelQueue q) {
        return UnmatchedQueueVO.builder()
                .id(q.getId())
                .rawBrand(q.getRawBrand())
                .rawModel(q.getRawModel())
                .normalizedKey(q.getNormalizedKey())
                .hitCount(q.getHitCount())
                .lastQueriedAt(q.getLastQueriedAt())
                .status(q.getStatus())
                .linkedModelId(q.getLinkedModelId())
                .build();
    }

    private AdminAuditLogVO toAuditVO(WarrantyVerifyRecord r, List<VerifyRecordFaultItem> itemEntities) {
        Map<String, Object> ep = r.getEvidencePackage();
        BigDecimal fee = null;
        BigDecimal curResale = null;
        BigDecimal intactResale = null;
        boolean resaleUnavailable = false;
        String replaceRec = null;
        String replaceReason = null;

        if (ep != null) {
            fee = toBigDecimal(ep.get("estimatedOfficialRepairFee"));
            if (ep.get("resaleAssessment") instanceof Map<?, ?> rm) {
                curResale = toBigDecimal(rm.get("currentResaleValue"));
                intactResale = toBigDecimal(rm.get("intactResaleValue"));
                Object avail = rm.get("resaleAvailable");
                if (avail != null && !Boolean.parseBoolean(avail.toString())) {
                    resaleUnavailable = true;
                }
            }
            if (ep.get("replaceEvaluation") instanceof Map<?, ?> rep) {
                if (rep.get("recommendationLevel") != null) {
                    replaceRec = rep.get("recommendationLevel").toString();
                }
                if (rep.get("reason") != null) {
                    replaceReason = rep.get("reason").toString();
                }
            }
        }

        boolean degraded = "FALLBACK_RULE".equalsIgnoreCase(r.getDataSourceGrade())
                || "NEED_OFFLINE_QUOTE".equalsIgnoreCase(r.getOverallVerdict())
                || resaleUnavailable;

        List<FaultItemDispositionVO> faultVOs = null;
        if (itemEntities != null && !itemEntities.isEmpty()) {
            faultVOs = itemEntities.stream().map(it -> FaultItemDispositionVO.builder()
                    .faultCode(it.getFaultCode())
                    .faultName(it.getFaultName())
                    .faultGroup(it.getFaultGroup())
                    .componentType(it.getComponentType())
                    .faultAttribution(it.getFaultAttribution())
                    .severity(it.getSeverity())
                    .hitTier(it.getHitTier())
                    .verdictAction(it.getVerdictAction())
                    .officialTotalFee(it.getOfficialTotalFee())
                    .finalRefFee(it.getFinalRefFee())
                    .reasonSummary(it.getReasonSummary())
                    .build()).toList();
        }

        return AdminAuditLogVO.builder()
                .id(r.getId())
                .userMask(r.getUserId() != null ? "消费者#" + r.getUserId() : "匿名访客")
                .assetBrandSnapshot(r.getAssetBrandSnapshot())
                .assetModelSnapshot(r.getAssetModelSnapshot())
                .decisionFunnelVersion(StrUtil.blankToDefault(r.getDecisionFunnelVersion(), "V1_LEGACY"))
                .verdictLevel(r.getVerdictLevel())
                .verdictStatus(r.getVerdictStatus())
                .overallVerdict(r.getOverallVerdict())
                .overallAdvice(r.getOverallAdvice())
                .coreReason(r.getCoreReason())
                .dataSourceGrade(r.getDataSourceGrade())
                .degraded(degraded)
                .faultComponent(r.getFaultComponent())
                .faultComponentName(r.getFaultComponentName())
                .estimatedOfficialRepairFee(fee)
                .currentResaleValue(curResale)
                .intactResaleValue(intactResale)
                .replaceRecommendation(replaceRec)
                .replaceReason(replaceReason)
                .calcStartDate(r.getCalcStartDate())
                .calcExpDate(r.getCalcExpDate())
                .reportDate(r.getReportDate())
                .faultDispositions(faultVOs)
                .factAnswers(r.getFactAnswers())
                .createdAt(r.getCreatedAt())
                .build();
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val == null) return null;
        if (val instanceof BigDecimal bd) return bd;
        if (val instanceof Number n) return BigDecimal.valueOf(n.doubleValue());
        try {
            return new BigDecimal(val.toString().trim());
        } catch (Exception e) {
            return null;
        }
    }

    private String resolveComponentLabel(String comp) {
        return switch (comp) {
            case "PANEL" -> "屏幕总成";
            case "BATTERY" -> "电池";
            case "MAINBOARD" -> "主板";
            case "BACK_COVER" -> "后盖";
            case "CAMERA" -> "摄像头";
            case "CHARGING_PORT" -> "充电口/尾插";
            case "SPEAKER" -> "扬声器/听筒";
            case "HOUSING" -> "中框/按键";
            case "SENSOR" -> "传感器";
            default -> "整机综合";
        };
    }
}
