package com.yudi.backend.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.config.AppRedlineProperties;
import com.yudi.backend.dto.VerifyEvaluateRequest;
import com.yudi.backend.dto.VerifyRecordQueryRequest;
import com.yudi.backend.engine.redline.RedlineEngine;
import com.yudi.backend.engine.redline.RedlineInput;
import com.yudi.backend.engine.redline.RedlineResult;
import com.yudi.backend.engine.ruletree.ComponentOverride;
import com.yudi.backend.engine.ruletree.FactAnswer;
import com.yudi.backend.engine.ruletree.RuleResolution;
import com.yudi.backend.engine.ruletree.RuleSnapshot;
import com.yudi.backend.engine.ruletree.RuleTreeEngine;
import com.yudi.backend.engine.ruletree.RuleTreeInput;
import com.yudi.backend.engine.ruletree.RuleTreeResult;
import com.yudi.backend.entity.AssetComponent;
import com.yudi.backend.entity.AssetExtendedWarranty;
import com.yudi.backend.entity.BrandServiceChannel;
import com.yudi.backend.entity.BrandServicePrice;
import com.yudi.backend.entity.ConsumerAsset;
import com.yudi.backend.entity.WarrantyVerifyRecord;
import com.yudi.backend.enums.ComponentType;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.exception.ThrowUtils;
import com.yudi.backend.mapper.AssetComponentMapper;
import com.yudi.backend.mapper.AssetExtendedWarrantyMapper;
import com.yudi.backend.mapper.BrandServiceChannelMapper;
import com.yudi.backend.mapper.BrandServicePriceMapper;
import com.yudi.backend.mapper.WarrantyVerifyRecordMapper;
import com.yudi.backend.service.ConsumerAssetService;
import com.yudi.backend.service.VerifyService;
import com.yudi.backend.util.NormalizeUtils;
import com.yudi.backend.vo.ExclusionOptionVO;
import com.yudi.backend.vo.PageVO;
import com.yudi.backend.vo.VerifyRecordDetailVO;
import com.yudi.backend.vo.VerifyRecordVO;
import com.yudi.backend.vo.VerifyResultVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * 消费者保修核验业务实现类。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class VerifyServiceImpl implements VerifyService {

    private static final Pattern FACT_KEY_PATTERN = Pattern.compile("^[A-Z0-9_]{1,32}$");

    private final ConsumerAssetService consumerAssetService;
    private final AssetComponentMapper assetComponentMapper;
    private final AssetExtendedWarrantyMapper assetExtendedWarrantyMapper;
    private final WarrantyVerifyRecordMapper warrantyVerifyRecordMapper;
    private final RuleCandidateLoader ruleCandidateLoader;
    private final BrandServiceChannelMapper channelMapper;
    private final BrandServicePriceMapper priceMapper;
    private final AppRedlineProperties appRedlineProperties;

    // 引擎保持无状态纯函数调用，不注入 Spring 基础设施
    private final RuleTreeEngine ruleTreeEngine = new RuleTreeEngine();
    private final RedlineEngine redlineEngine = new RedlineEngine();

    @Override
    @Transactional(rollbackFor = Exception.class)
    public VerifyResultVO evaluate(VerifyEvaluateRequest req, Long userId) {
        ThrowUtils.throwIf(req == null, ErrorCode.PARAMETER_NULL);
        ThrowUtils.throwIf(userId == null, ErrorCode.NOT_LOGIN);

        // 1. 档案归属校验（不存在、非本人、已逻辑删除均抛 404 ASSET_NOT_FOUND）
        ConsumerAsset asset = consumerAssetService.requireOwnedAsset(req.getAssetId(), userId);

        // 2. 档案服务状态检查（已售出/已报废不得发起核验）
        if ("SOLD".equalsIgnoreCase(asset.getServiceStatus()) || "SCRAPPED".equalsIgnoreCase(asset.getServiceStatus())) {
            throw new BusinessException(ErrorCode.ASSET_STATUS_INVALID);
        }

        // 3. 申报日检查（不得晚于今天，不得早于 1900-01-01）
        LocalDate today = LocalDate.now();
        if (req.getReportDate() == null) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "故障申报日不能为空");
        }
        if (req.getReportDate().isAfter(today)) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "申报日不能晚于今天");
        }
        if (req.getReportDate().isBefore(LocalDate.of(1900, 1, 1))) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "申报日不能早于1900年1月1日");
        }

        // 4. 故障部件与事实确认单校验
        ComponentType faultComponent;
        try {
            faultComponent = ComponentType.valueOf(req.getFaultComponent());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "故障部件取值不合法");
        }

        Map<String, FactAnswer> engineFactAnswers = new LinkedHashMap<>();
        if (req.getFactAnswers() != null) {
            for (Map.Entry<String, String> entry : req.getFactAnswers().entrySet()) {
                String key = entry.getKey();
                String val = entry.getValue();
                if (key == null || !FACT_KEY_PATTERN.matcher(key).matches()) {
                    throw new BusinessException(ErrorCode.PARAMETER_INVALID, "事实确认项编码格式不正确: " + key);
                }
                if (val == null || (!val.equals("TRUE") && !val.equals("FALSE") && !val.equals("UNKNOWN"))) {
                    throw new BusinessException(ErrorCode.PARAMETER_INVALID, "事实确认项答案必须为 TRUE / FALSE / UNKNOWN: " + key);
                }
                engineFactAnswers.put(key, FactAnswer.valueOf(val));
            }
        }

        // 5. 组装输入（通过集中方法 buildEngineInput，保证与 listExclusions 口径严格一致）
        RuleTreeInput input = buildEngineInput(asset, faultComponent, req.getReportDate(), engineFactAnswers);

        // 6. 执行确定性六级判定引擎
        RuleTreeResult result = ruleTreeEngine.evaluate(input);

        // 7. 组装 next_action 引导结构
        Map<String, Object> nextAction = new LinkedHashMap<>();
        nextAction.put("type", "OFFICIAL_LINK");
        nextAction.put("hint", result.nextAction() != null ? result.nextAction().hint() : null);
        if (input.hasExtendedWarranty()) {
            Long extCount = assetExtendedWarrantyMapper.selectCount(
                    new LambdaQueryWrapper<AssetExtendedWarranty>().eq(AssetExtendedWarranty::getAssetId, asset.getId())
            );
            Map<String, Object> extInfo = new LinkedHashMap<>();
            extInfo.put("present", true);
            extInfo.put("count", extCount != null ? extCount : 1L);
            nextAction.put("extendedWarranty", extInfo);
        }

        // 7.1 经济性红线计算（RULES.md §5.6）：仅在结论为第 4 级自费维修场景下生效（含已过保与部件不保两种成因）
        if (result.verdictLevel() == 4) {
            if (req.getServicePriceId() != null) {
                BrandServicePrice price = priceMapper.selectById(req.getServicePriceId());
                ThrowUtils.throwIf(price == null, ErrorCode.PARAMETER_INVALID, "所选维修项不存在");

                BrandServiceChannel channel = channelMapper.selectById(price.getChannelId());
                ThrowUtils.throwIf(channel == null, ErrorCode.PARAMETER_INVALID, "所选维修项对应的官方渠道不存在");

                boolean brandMatch = NormalizeUtils.normalize(channel.getBrandName())
                        .equals(NormalizeUtils.normalize(asset.getBrandName()));
                boolean categoryMatch = NormalizeUtils.normalize(channel.getCategoryCode())
                        .equals(NormalizeUtils.normalize(asset.getCategoryCode()));
                ThrowUtils.throwIf(!brandMatch || !categoryMatch, ErrorCode.PARAMETER_INVALID, "所选维修项与设备品牌或品类不匹配");

                RedlineInput redlineInput = new RedlineInput(
                        price.getReferencePrice(),
                        asset.getCurrentRefPrice(),
                        appRedlineProperties != null ? appRedlineProperties.repairNewRatio() : null,
                        price.getServiceItemName(),
                        price.getPriceNote()
                );
                RedlineResult redlineResult = redlineEngine.evaluate(redlineInput);

                Map<String, Object> redlineMap = new LinkedHashMap<>();
                redlineMap.put("evaluated", redlineResult.evaluated());
                redlineMap.put("reason", redlineResult.reason());
                redlineMap.put("serviceItemName", redlineResult.serviceItemName());
                redlineMap.put("repairPrice", redlineResult.repairPrice());
                redlineMap.put("newPrice", redlineResult.newPrice());
                redlineMap.put("ratio", redlineResult.ratio());
                redlineMap.put("threshold", redlineResult.threshold());
                redlineMap.put("suggestReplace", redlineResult.suggestReplace());
                nextAction.put("redline", redlineMap);
            }
        } else if (req.getServicePriceId() != null) {
            log.info("核验结论非第4级 (level={})，忽略传入的 servicePriceId={}", result.verdictLevel(), req.getServicePriceId());
        }

        // 8. 组装实体与写入前置断言
        WarrantyVerifyRecord record = new WarrantyVerifyRecord();
        record.setAssetId(asset.getId());
        record.setUserId(userId);
        record.setAssetBrandSnapshot(asset.getBrandName());
        record.setAssetModelSnapshot(asset.getModelExact());
        record.setFaultComponent(req.getFaultComponent());
        record.setFaultComponentName(req.getFaultComponentName());
        record.setFaultDesc(req.getFaultDesc());
        record.setReportDate(req.getReportDate());
        record.setFactAnswers(req.getFactAnswers() != null ? req.getFactAnswers() : Collections.emptyMap());
        record.setMatchedRuleId(result.matchedRuleId());
        record.setRuleCode(result.ruleCode());
        record.setRuleVersionNo(result.ruleVersionNo());
        record.setCalcStartDate(result.calcStartDate());
        record.setCalcExpDate(result.calcExpDate());
        record.setAppliedWarrantyMonths(result.appliedWarrantyMonths());
        record.setWarrantySource(result.warrantySource() != null ? result.warrantySource().name() : null);
        record.setVerdictLevel(result.verdictLevel());
        record.setVerdictStatus(result.verdictStatus().name());
        record.setEvidencePackage(result.evidencePackage());
        record.setNextAction(nextAction);

        validatePreInsert(record);

        // 9. 持久化至 warranty_verify_record（只增不改）
        warrantyVerifyRecordMapper.insert(record);

        log.info("完成保修核验: recordId={}, assetId={}, verdictLevel={}, ruleCode#versionNo={}#{}",
                record.getId(), asset.getId(), record.getVerdictLevel(), record.getRuleCode(), record.getRuleVersionNo());

        // 10. 组装出参 VO
        VerifyResultVO vo = new VerifyResultVO();
        vo.setRecordId(record.getId());
        vo.setVerdictLevel(record.getVerdictLevel());
        vo.setVerdictStatus(record.getVerdictStatus());
        vo.setRuleCode(record.getRuleCode());
        vo.setRuleVersionNo(record.getRuleVersionNo());
        vo.setMatchedRuleId(record.getMatchedRuleId());
        vo.setCalcStartDate(record.getCalcStartDate());
        vo.setCalcExpDate(record.getCalcExpDate());
        vo.setAppliedWarrantyMonths(record.getAppliedWarrantyMonths());
        vo.setWarrantySource(record.getWarrantySource());
        vo.setReportDate(record.getReportDate());
        vo.setAssetBrandSnapshot(record.getAssetBrandSnapshot());
        vo.setAssetModelSnapshot(record.getAssetModelSnapshot());
        vo.setEvidencePackage(record.getEvidencePackage());
        vo.setNextAction(record.getNextAction());
        vo.setCreatedAt(record.getCreatedAt());

        return vo;
    }

    @Override
    public List<ExclusionOptionVO> listExclusions(Long assetId, String faultComponent, Long userId) {
        ThrowUtils.throwIf(assetId == null, ErrorCode.PARAMETER_NULL);
        ThrowUtils.throwIf(userId == null, ErrorCode.NOT_LOGIN);
        if (StrUtil.isBlank(faultComponent)) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "故障部件不能为空");
        }

        ComponentType componentType;
        try {
            componentType = ComponentType.valueOf(faultComponent.trim());
        } catch (IllegalArgumentException e) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "故障部件取值不合法");
        }

        ConsumerAsset asset = consumerAssetService.requireOwnedAsset(assetId, userId);

        // 0.2 服务状态检查：已售出/已报废不得发起核验或拉取题目
        if ("SOLD".equalsIgnoreCase(asset.getServiceStatus()) || "SCRAPPED".equalsIgnoreCase(asset.getServiceStatus())) {
            throw new BusinessException(ErrorCode.ASSET_STATUS_INVALID);
        }

        // 0.1 统一调用集中方法装配输入，禁止散落 new RuleTreeInput
        RuleTreeInput input = buildEngineInput(asset, componentType, LocalDate.now(), Collections.emptyMap());

        // 复用引擎规则选取逻辑
        RuleResolution resolution = ruleTreeEngine.resolveRule(input);

        if (resolution.hasConflict()) {
            log.info("查询事实确认题目时发现同级规则冲突: assetId={}, faultComponent={}, conflicts={}",
                    assetId, faultComponent, resolution.conflicts());
            return Collections.emptyList();
        }

        if (resolution.matchedRule() == null) {
            log.info("查询事实确认题目时未匹配到规则: assetId={}, faultComponent={}", assetId, faultComponent);
            return Collections.emptyList();
        }

        RuleSnapshot matchedRule = resolution.matchedRule();
        if (matchedRule.exclusions() == null || matchedRule.exclusions().isEmpty()) {
            return Collections.emptyList();
        }

        return matchedRule.exclusions().stream()
                .map(e -> new ExclusionOptionVO(e.exclusionCode(), e.exclusionLabel(), null))
                .toList();
    }

    @Override
    public PageVO<VerifyRecordVO> pageRecords(VerifyRecordQueryRequest req, Long userId) {
        ThrowUtils.throwIf(userId == null, ErrorCode.NOT_LOGIN);
        VerifyRecordQueryRequest queryReq = req != null ? req : new VerifyRecordQueryRequest();

        // 若指定了 assetId，先校验该档案归属（他人档案报 404；允许已逻辑删除的自有档案回溯历史）
        if (queryReq.getAssetId() != null) {
            consumerAssetService.requireOwnedAssetIncludingDeleted(queryReq.getAssetId(), userId);
        }

        LambdaQueryWrapper<WarrantyVerifyRecord> qw = new LambdaQueryWrapper<WarrantyVerifyRecord>()
                .eq(WarrantyVerifyRecord::getUserId, userId);
        if (queryReq.getAssetId() != null) {
            qw.eq(WarrantyVerifyRecord::getAssetId, queryReq.getAssetId());
        }
        Long total = warrantyVerifyRecordMapper.selectCount(qw);
        long pageNum = queryReq.getPage() != null && queryReq.getPage() >= 1 ? queryReq.getPage() : 1L;
        long pageSize = queryReq.getSize() != null && queryReq.getSize() >= 1 && queryReq.getSize() <= 50 ? queryReq.getSize() : 10L;

        if (total == null || total == 0L) {
            return new PageVO<>(Collections.emptyList(), 0L, pageNum, pageSize);
        }

        qw.orderByDesc(WarrantyVerifyRecord::getCreatedAt)
                .orderByDesc(WarrantyVerifyRecord::getId);

        Page<WarrantyVerifyRecord> pageParam = new Page<>(pageNum, pageSize);
        Page<WarrantyVerifyRecord> pageResult = warrantyVerifyRecordMapper.selectPage(pageParam, qw);

        List<VerifyRecordVO> vos = pageResult.getRecords().stream().map(r -> {
            VerifyRecordVO vo = new VerifyRecordVO();
            vo.setId(r.getId());
            vo.setAssetId(r.getAssetId());
            vo.setAssetBrandSnapshot(r.getAssetBrandSnapshot());
            vo.setAssetModelSnapshot(r.getAssetModelSnapshot());
            vo.setFaultComponent(r.getFaultComponent());
            vo.setFaultComponentName(r.getFaultComponentName());
            vo.setReportDate(r.getReportDate());
            vo.setVerdictLevel(r.getVerdictLevel());
            vo.setVerdictStatus(r.getVerdictStatus());
            vo.setRuleCode(r.getRuleCode());
            vo.setRuleVersionNo(r.getRuleVersionNo());
            vo.setCalcStartDate(r.getCalcStartDate());
            vo.setCalcExpDate(r.getCalcExpDate());
            vo.setCreatedAt(r.getCreatedAt());
            return vo;
        }).toList();

        return new PageVO<>(vos, total, pageNum, pageSize);
    }

    @Override
    public VerifyRecordDetailVO getRecord(Long id, Long userId) {
        ThrowUtils.throwIf(id == null, ErrorCode.PARAMETER_NULL);
        ThrowUtils.throwIf(userId == null, ErrorCode.NOT_LOGIN);

        WarrantyVerifyRecord record = warrantyVerifyRecordMapper.selectById(id);
        if (record == null || !record.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.VERIFY_SNAPSHOT_NOT_FOUND);
        }

        VerifyRecordDetailVO vo = new VerifyRecordDetailVO();
        BeanUtil.copyProperties(record, vo);
        return vo;
    }

    private void validatePreInsert(WarrantyVerifyRecord record) {
        int level = record.getVerdictLevel();
        String status = record.getVerdictStatus();

        boolean levelStatusValid = (level == 1 && "MANUAL_VERIFY".equals(status))
                || (level == 2 && "PRELIM_INELIGIBLE".equals(status))
                || (level == 3 && "INSUFFICIENT_INFO".equals(status))
                || (level == 4 && "PRELIM_INELIGIBLE".equals(status))
                || (level == 5 && "MANUAL_VERIFY".equals(status))
                || (level == 6 && "PRELIM_ELIGIBLE".equals(status));
        if (!levelStatusValid) {
            log.error("写入核验记录前置断言失败: verdictLevel={} 与 verdictStatus={} 配对不合法", level, status);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "核验结论状态异常");
        }

        String source = record.getWarrantySource();
        Integer months = record.getAppliedWarrantyMonths();
        if (source == null) {
            if (months != null) {
                log.error("写入核验记录前置断言失败: warrantySource 为空但 appliedWarrantyMonths={}", months);
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "核验期限数据异常");
            }
        } else if ("RULE".equals(source)) {
            if (months == null || months < 0 || months > 600) {
                log.error("写入核验记录前置断言失败: warrantySource=RULE 但 appliedWarrantyMonths={}", months);
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "核验期限数据异常");
            }
        } else if ("USER".equals(source)) {
            if (months != null && (months < 1 || months > 600)) {
                log.error("写入核验记录前置断言失败: warrantySource=USER 但 appliedWarrantyMonths={}", months);
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "核验期限数据异常");
            }
        } else {
            log.error("写入核验记录前置断言失败: 非法的 warrantySource='{}'", source);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "核验期限数据异常");
        }

        if (record.getCalcExpDate() != null && record.getCalcStartDate() != null) {
            if (record.getCalcExpDate().isBefore(record.getCalcStartDate())) {
                log.error("写入核验记录前置断言失败: calcExpDate={} 早于 calcStartDate={}", record.getCalcExpDate(), record.getCalcStartDate());
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "核验起止日异常");
            }
        }
    }

    /**
     * 集中装配引擎输入 Record，保证 evaluate 与 listExclusions 两个入口口径严格一致。
     */
    private RuleTreeInput buildEngineInput(
            ConsumerAsset asset,
            ComponentType faultComponent,
            LocalDate reportDate,
            Map<String, FactAnswer> factAnswers) {
        List<RuleSnapshot> candidateRules = ruleCandidateLoader.loadCandidates(asset.getCategoryCode());

        List<AssetComponent> assetComponents = assetComponentMapper.selectList(
                new LambdaQueryWrapper<AssetComponent>().eq(AssetComponent::getAssetId, asset.getId())
        );
        List<ComponentOverride> componentOverrides = assetComponents.stream().map(c -> {
            try {
                return new ComponentOverride(ComponentType.valueOf(c.getComponentType()), c.getWarrantyMonths(), c.getCustomExpiryDate());
            } catch (Exception e) {
                return null;
            }
        }).filter(Objects::nonNull).toList();

        Long extCount = assetExtendedWarrantyMapper.selectCount(
                new LambdaQueryWrapper<AssetExtendedWarranty>().eq(AssetExtendedWarranty::getAssetId, asset.getId())
        );
        boolean hasExt = extCount != null && extCount > 0;

        return new RuleTreeInput(
                asset.getBrandName(),
                asset.getCategoryCode(),
                asset.getModelExact(),
                asset.getPurchaseChannel(),
                asset.getPurchaseDate(),
                asset.getReceiveDate(),
                asset.getInvoiceDate(),
                faultComponent,
                reportDate,
                factAnswers,
                componentOverrides,
                candidateRules,
                hasExt
        );
    }
}
