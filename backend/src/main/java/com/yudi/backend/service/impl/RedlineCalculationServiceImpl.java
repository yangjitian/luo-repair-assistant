package com.yudi.backend.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.config.AppRedlineProperties;
import com.yudi.backend.dto.RedlineCalculateRequest;
import com.yudi.backend.dto.RedlineCalculationQueryRequest;
import com.yudi.backend.engine.redline.RedlineEngine;
import com.yudi.backend.engine.redline.RedlineInput;
import com.yudi.backend.engine.redline.RedlineResult;
import com.yudi.backend.entity.BrandServiceChannel;
import com.yudi.backend.entity.BrandServicePrice;
import com.yudi.backend.entity.ConsumerAsset;
import com.yudi.backend.entity.RedlineCalculation;
import com.yudi.backend.entity.WarrantyVerifyRecord;
import com.yudi.backend.enums.PriceSourceGrade;
import com.yudi.backend.enums.RedlineEntrySource;
import com.yudi.backend.enums.RedlineRelation;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.exception.ThrowUtils;
import com.yudi.backend.mapper.BrandServiceChannelMapper;
import com.yudi.backend.mapper.BrandServicePriceMapper;
import com.yudi.backend.mapper.ConsumerAssetMapper;
import com.yudi.backend.mapper.RedlineCalculationMapper;
import com.yudi.backend.mapper.WarrantyVerifyRecordMapper;
import com.yudi.backend.service.RedlineCalculationService;
import com.yudi.backend.util.NormalizeUtils;
import com.yudi.backend.util.TimeUtils;
import com.yudi.backend.vo.PageVO;
import com.yudi.backend.vo.RedlineCalculationVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

/**
 * 经济性红线计算服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class RedlineCalculationServiceImpl implements RedlineCalculationService {

    private static final String DISCLAIMER_TEXT = "这是本系统的参考线，不是行业标准，未计入旧机剩余价值";

    private final RedlineCalculationMapper redlineCalculationMapper;
    private final WarrantyVerifyRecordMapper warrantyVerifyRecordMapper;
    private final ConsumerAssetMapper assetMapper;
    private final BrandServicePriceMapper priceMapper;
    private final BrandServiceChannelMapper channelMapper;
    private final AppRedlineProperties appRedlineProperties;
    private final RedlineEngine redlineEngine = new RedlineEngine();

    @Override
    @Transactional(rollbackFor = Exception.class)
    public RedlineCalculationVO calculate(RedlineCalculateRequest req, Long userId) {
        ThrowUtils.throwIf(req == null, ErrorCode.PARAMETER_NULL);
        ThrowUtils.throwIf(userId == null, ErrorCode.NOT_LOGIN);
        ThrowUtils.throwIf(req.getServicePriceId() == null, ErrorCode.PARAMETER_INVALID, "维修服务项 ID 不能为空");

        // 1. 定位核验记录（优先使用 recordId，未传时尝试用 assetId 找最新一条）
        Long recordId = req.getRecordId();
        if (recordId == null && req.getAssetId() != null) {
            WarrantyVerifyRecord latest = warrantyVerifyRecordMapper.selectOne(
                    new LambdaQueryWrapper<WarrantyVerifyRecord>()
                            .eq(WarrantyVerifyRecord::getAssetId, req.getAssetId())
                            .eq(WarrantyVerifyRecord::getUserId, userId)
                            .orderByDesc(WarrantyVerifyRecord::getId)
                            .last("LIMIT 1")
            );
            if (latest != null) {
                recordId = latest.getId();
            }
        }
        ThrowUtils.throwIf(recordId == null, ErrorCode.PARAMETER_INVALID, "核验记录 ID 不能为空");

        WarrantyVerifyRecord record = warrantyVerifyRecordMapper.selectById(recordId);
        if (record == null || !userId.equals(record.getUserId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "核验记录不存在");
        }

        // 2. 关联资产校验（未删除、未报废售出）
        ConsumerAsset asset = assetMapper.selectById(record.getAssetId());
        if (asset == null || (asset.getIsDeleted() != null && asset.getIsDeleted() != 0)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "关联的商品档案不存在或已删除");
        }
        if ("SOLD".equalsIgnoreCase(asset.getServiceStatus()) || "SCRAPPED".equalsIgnoreCase(asset.getServiceStatus())) {
            throw new BusinessException(ErrorCode.ASSET_STATUS_INVALID);
        }

        // 3. 维修价目校验与品牌品类匹配
        BrandServicePrice price = priceMapper.selectById(req.getServicePriceId());
        ThrowUtils.throwIf(price == null, ErrorCode.PARAMETER_INVALID, "所选维修项不存在");

        BrandServiceChannel channel = channelMapper.selectById(price.getChannelId());
        ThrowUtils.throwIf(channel == null, ErrorCode.PARAMETER_INVALID, "所选维修项对应的官方渠道不存在");

        boolean brandMatch = NormalizeUtils.normalize(channel.getBrandName())
                .equals(NormalizeUtils.normalize(asset.getBrandName()));
        boolean categoryMatch = NormalizeUtils.normalize(channel.getCategoryCode())
                .equals(NormalizeUtils.normalize(asset.getCategoryCode()));
        ThrowUtils.throwIf(!brandMatch || !categoryMatch, ErrorCode.PARAMETER_INVALID, "所选维修项与设备品牌或品类不匹配");

        // 4. 入口来源校验：在保状态必须显式确认为 SELF_PAID_CONFIRMED
        String entrySource = req.getEntrySource();
        if (record.getVerdictLevel() == 6) {
            if (!RedlineEntrySource.SELF_PAID_CONFIRMED.name().equalsIgnoreCase(entrySource)) {
                throw new BusinessException(ErrorCode.PARAMETER_INVALID, "当前部件在保，须先确认自费对比后方可计算");
            }
            entrySource = RedlineEntrySource.SELF_PAID_CONFIRMED.name();
        } else {
            if (StrUtil.isBlank(entrySource)) {
                entrySource = RedlineEntrySource.DEFAULT.name();
            } else if (!RedlineEntrySource.DEFAULT.name().equalsIgnoreCase(entrySource)
                    && !RedlineEntrySource.SELF_PAID_CONFIRMED.name().equalsIgnoreCase(entrySource)) {
                throw new BusinessException(ErrorCode.PARAMETER_INVALID, "非法的入口来源: " + entrySource);
            }
        }

        // 5. 价格来源等级推导：source_url 与 verified_on 齐备才为 OFFICIAL_VERIFIED
        PriceSourceGrade priceSourceGrade = (StrUtil.isNotBlank(price.getSourceUrl()) && price.getVerifiedOn() != null)
                ? PriceSourceGrade.OFFICIAL_VERIFIED
                : PriceSourceGrade.LIBRARY_ONLY;

        // 6. 调用纯函数红线引擎计算（从配置类读取单一来源阈值，严禁 Service 层兜底魔法数字）
        BigDecimal threshold = appRedlineProperties.repairNewRatio();

        RedlineInput redlineInput = new RedlineInput(
                price.getReferencePrice(),
                asset.getCurrentRefPrice(),
                threshold,
                price.getServiceItemName(),
                price.getPriceNote()
        );
        RedlineResult result = redlineEngine.evaluate(redlineInput);

        // 缺少分母新品参考价时不构成成功计算，跳过落库，直接返回 evaluated=false；历史计算次数保持已有值
        if (!result.evaluated() || result.relation() == null) {
            List<RedlineCalculation> history = redlineCalculationMapper.selectList(
                    new LambdaQueryWrapper<RedlineCalculation>()
                            .eq(RedlineCalculation::getRecordId, record.getId())
                            .orderByAsc(RedlineCalculation::getId)
            );
            int calcCount = history.size();
            LocalDateTime firstCalculatedAt = history.isEmpty() ? null : history.get(0).getCalculatedAt();
            LocalDateTime latestCalculatedAt = history.isEmpty() ? null : history.get(history.size() - 1).getCalculatedAt();

            RedlineCalculation uncalc = new RedlineCalculation();
            uncalc.setRecordId(record.getId());
            uncalc.setUserId(userId);
            uncalc.setReferencePrice(price.getReferencePrice());
            uncalc.setNewPrice(asset.getCurrentRefPrice());
            uncalc.setRatio(null);
            uncalc.setThreshold(threshold);
            uncalc.setRelation(null);
            uncalc.setPriceSourceGrade(priceSourceGrade.name());
            uncalc.setEntrySource(entrySource);
            uncalc.setCalculatedAt(TimeUtils.now());

            log.info("执行经济性红线计算(未评估/缺少新品价跳过落库): recordId={}, priceId={}, reason={}, calcCount={}",
                    record.getId(), price.getId(), result.reason(), calcCount);

            return buildVO(uncalc, price, asset, result, calcCount, firstCalculatedAt, latestCalculatedAt);
        }

        // 7. 写入 redline_calculation 只增表
        RedlineCalculation calc = new RedlineCalculation();
        calc.setRecordId(record.getId());
        calc.setUserId(userId);
        calc.setReferencePrice(price.getReferencePrice());
        calc.setNewPrice(asset.getCurrentRefPrice());
        calc.setRatio(result.ratio());
        calc.setThreshold(threshold);
        calc.setRelation(result.relation());
        calc.setPriceSourceGrade(priceSourceGrade.name());
        calc.setEntrySource(entrySource);
        calc.setCalculatedAt(TimeUtils.now());

        redlineCalculationMapper.insert(calc);

        // 8. 聚合历史计算次数与首次/最近时间
        List<RedlineCalculation> history = redlineCalculationMapper.selectList(
                new LambdaQueryWrapper<RedlineCalculation>()
                        .eq(RedlineCalculation::getRecordId, record.getId())
                        .orderByAsc(RedlineCalculation::getId)
        );
        int calcCount = history.isEmpty() ? 1 : history.size();
        LocalDateTime firstCalculatedAt = history.isEmpty() ? calc.getCalculatedAt() : history.get(0).getCalculatedAt();
        LocalDateTime latestCalculatedAt = history.isEmpty() ? calc.getCalculatedAt() : history.get(history.size() - 1).getCalculatedAt();

        log.info("执行经济性红线计算: recordId={}, priceId={}, ratio={}, relation={}, calcCount={}",
                record.getId(), price.getId(), result.ratio(), result.relation(), calcCount);

        return buildVO(calc, price, asset, result, calcCount, firstCalculatedAt, latestCalculatedAt);
    }

    @Override
    public PageVO<RedlineCalculationVO> pageCalculations(RedlineCalculationQueryRequest req, Long userId) {
        ThrowUtils.throwIf(req == null || req.getRecordId() == null, ErrorCode.PARAMETER_NULL);
        ThrowUtils.throwIf(userId == null, ErrorCode.NOT_LOGIN);

        WarrantyVerifyRecord record = warrantyVerifyRecordMapper.selectById(req.getRecordId());
        if (record == null || !userId.equals(record.getUserId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "核验记录不存在");
        }

        Page<RedlineCalculation> page = new Page<>(
                req.getPageNum() != null ? req.getPageNum() : 1,
                req.getPageSize() != null ? req.getPageSize() : 10
        );

        Page<RedlineCalculation> resultPage = redlineCalculationMapper.selectPage(
                page,
                new LambdaQueryWrapper<RedlineCalculation>()
                        .eq(RedlineCalculation::getRecordId, req.getRecordId())
                        .eq(RedlineCalculation::getUserId, userId)
                        .orderByDesc(RedlineCalculation::getId)
        );

        Page<RedlineCalculation> finalPage = resultPage != null ? resultPage : page;
        if (finalPage.getRecords() == null || finalPage.getRecords().isEmpty()) {
            return new PageVO<>(Collections.emptyList(), 0L, (int) finalPage.getCurrent(), (int) finalPage.getSize());
        }

        ConsumerAsset asset = assetMapper.selectById(record.getAssetId());

        List<RedlineCalculationVO> voList = finalPage.getRecords().stream()
                .map(c -> toHistoryVO(c, asset, (int) finalPage.getTotal()))
                .toList();

        return new PageVO<>(voList, finalPage.getTotal(), (int) finalPage.getCurrent(), (int) finalPage.getSize());
    }

    @Override
    public RedlineCalculationVO getLatestCalculation(Long recordId, Long userId) {
        ThrowUtils.throwIf(recordId == null, ErrorCode.PARAMETER_NULL);
        ThrowUtils.throwIf(userId == null, ErrorCode.NOT_LOGIN);

        WarrantyVerifyRecord record = warrantyVerifyRecordMapper.selectById(recordId);
        if (record == null || !userId.equals(record.getUserId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "核验记录不存在");
        }

        List<RedlineCalculation> history = redlineCalculationMapper.selectList(
                new LambdaQueryWrapper<RedlineCalculation>()
                        .eq(RedlineCalculation::getRecordId, recordId)
                        .orderByAsc(RedlineCalculation::getId)
        );
        if (history.isEmpty()) {
            return null;
        }

        RedlineCalculation latest = history.get(history.size() - 1);
        ConsumerAsset asset = assetMapper.selectById(record.getAssetId());
        int count = history.size();
        LocalDateTime firstTime = history.get(0).getCalculatedAt();
        LocalDateTime latestTime = latest.getCalculatedAt();

        return toHistoryVOWithAggregate(latest, asset, count, firstTime, latestTime);
    }

    private RedlineCalculationVO buildVO(
            RedlineCalculation calc,
            BrandServicePrice price,
            ConsumerAsset asset,
            RedlineResult result,
            int count,
            LocalDateTime firstTime,
            LocalDateTime latestTime
    ) {
        String relationDesc = getRelationDesc(calc.getRelation());
        String priceSourceDesc = getPriceSourceGradeDesc(calc.getPriceSourceGrade());
        String entrySourceDesc = getEntrySourceDesc(calc.getEntrySource());

        return RedlineCalculationVO.builder()
                .id(calc.getId())
                .recordId(calc.getRecordId())
                .serviceItemName(price.getServiceItemName())
                .referencePrice(calc.getReferencePrice())
                .newPrice(calc.getNewPrice())
                .paidAmount(asset != null ? asset.getPaidAmount() : null)
                .ratio(calc.getRatio())
                .threshold(calc.getThreshold())
                .relation(calc.getRelation())
                .relationDesc(relationDesc)
                .suggestReplace(result.suggestReplace())
                .priceSourceGrade(calc.getPriceSourceGrade())
                .priceSourceGradeDesc(priceSourceDesc)
                .priceSourceUrl(price.getSourceUrl())
                .priceVerifiedOn(price.getVerifiedOn())
                .entrySource(calc.getEntrySource())
                .entrySourceDesc(entrySourceDesc)
                .calculatedAt(calc.getCalculatedAt())
                .newPriceUnverified(Boolean.TRUE)
                .disclaimer(DISCLAIMER_TEXT)
                .firstCalculatedAt(firstTime)
                .latestCalculatedAt(latestTime)
                .calculationCount(count)
                .evaluated(result.evaluated())
                .reason(result.reason())
                .build();
    }

    private RedlineCalculationVO toHistoryVO(RedlineCalculation calc, ConsumerAsset asset, int count) {
        return toHistoryVOWithAggregate(calc, asset, count, calc.getCalculatedAt(), calc.getCalculatedAt());
    }

    private RedlineCalculationVO toHistoryVOWithAggregate(
            RedlineCalculation calc,
            ConsumerAsset asset,
            int count,
            LocalDateTime firstTime,
            LocalDateTime latestTime
    ) {
        boolean suggestReplace = RedlineRelation.ABOVE.name().equalsIgnoreCase(calc.getRelation());
        boolean evaluated = calc.getNewPrice() != null && calc.getNewPrice().compareTo(BigDecimal.ZERO) > 0;
        String reason = evaluated ? "OK" : "MISSING_NEW_PRICE";

        return RedlineCalculationVO.builder()
                .id(calc.getId())
                .recordId(calc.getRecordId())
                .serviceItemName("维修项目")
                .referencePrice(calc.getReferencePrice())
                .newPrice(calc.getNewPrice())
                .paidAmount(asset != null ? asset.getPaidAmount() : null)
                .ratio(calc.getRatio())
                .threshold(calc.getThreshold())
                .relation(calc.getRelation())
                .relationDesc(getRelationDesc(calc.getRelation()))
                .suggestReplace(suggestReplace)
                .priceSourceGrade(calc.getPriceSourceGrade())
                .priceSourceGradeDesc(getPriceSourceGradeDesc(calc.getPriceSourceGrade()))
                .entrySource(calc.getEntrySource())
                .entrySourceDesc(getEntrySourceDesc(calc.getEntrySource()))
                .calculatedAt(calc.getCalculatedAt())
                .newPriceUnverified(Boolean.TRUE)
                .disclaimer(DISCLAIMER_TEXT)
                .firstCalculatedAt(firstTime)
                .latestCalculatedAt(latestTime)
                .calculationCount(count)
                .evaluated(evaluated)
                .reason(reason)
                .build();
    }

    private String getRelationDesc(String relation) {
        if (relation == null) return null;
        try {
            return RedlineRelation.valueOf(relation).getDescription();
        } catch (Exception e) {
            return relation;
        }
    }

    private String getPriceSourceGradeDesc(String grade) {
        if (grade == null) return null;
        try {
            return PriceSourceGrade.valueOf(grade).getDescription();
        } catch (Exception e) {
            return grade;
        }
    }

    private String getEntrySourceDesc(String entry) {
        if (entry == null) return null;
        try {
            return RedlineEntrySource.valueOf(entry).getDescription();
        } catch (Exception e) {
            return entry;
        }
    }
}
