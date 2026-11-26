package com.yudi.backend.engine.resale;

import cn.hutool.core.util.StrUtil;
import com.yudi.backend.config.AppResaleProperties;
import com.yudi.backend.engine.funnel.FaultItemParam;
import com.yudi.backend.entity.PhoneModel;
import com.yudi.backend.service.DecisionConfigService;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 机型残值评估、物损动态折减与换新推荐纯算法引擎。
 * <p>
 * 保证实时预估接口与三级漏斗核验引擎采用 100% 同一套计算口径，并支持动态配置参数注入。
 */
public class ResaleValuationEngine {

    public static final String LEVEL_NONE = "NONE";
    public static final String LEVEL_CONSIDER = "CONSIDER";
    public static final String LEVEL_STRONG_RECOMMEND = "STRONG_RECOMMEND";
    public static final String UNAVAILABLE_DESC = "暂无残值数据（后续支持智能估价）";

    private final AppResaleProperties properties;

    public ResaleValuationEngine() {
        this(new AppResaleProperties());
    }

    public ResaleValuationEngine(AppResaleProperties properties) {
        this.properties = properties != null ? properties : new AppResaleProperties();
    }

    /**
     * 按机龄折旧系数估算完好基线残值（默认曲线）。
     */
    public ResaleBaselineQuote estimateFromLaunchPrice(
            BigDecimal launchPrice,
            LocalDate releaseDate,
            LocalDate ageBaseDate,
            LocalDate reportDate,
            String sourceCode,
            String sourceDesc
    ) {
        return estimateFromLaunchPrice(launchPrice, null, releaseDate, ageBaseDate, reportDate, sourceCode, sourceDesc, null);
    }

    /**
     * 按品牌机龄折旧率曲线估算完好基线残值。
     */
    public ResaleBaselineQuote estimateFromLaunchPrice(
            BigDecimal launchPrice,
            String brand,
            LocalDate releaseDate,
            LocalDate ageBaseDate,
            LocalDate reportDate,
            String sourceCode,
            String sourceDesc,
            DecisionConfigService.EffectiveSnapshot configSnapshot
    ) {
        if (launchPrice == null || launchPrice.compareTo(BigDecimal.ZERO) <= 0) {
            return null;
        }
        LocalDate effectiveReport = reportDate != null ? reportDate : LocalDate.now();
        LocalDate effectiveStart = ageBaseDate;
        if (effectiveStart == null) {
            effectiveStart = releaseDate != null ? releaseDate : effectiveReport.minusYears(1);
        } else if (releaseDate != null && effectiveStart.isBefore(releaseDate)) {
            effectiveStart = releaseDate;
        }
        if (effectiveStart.isAfter(effectiveReport)) {
            effectiveStart = effectiveReport;
        }

        long days = Math.max(0L, ChronoUnit.DAYS.between(effectiveStart, effectiveReport));
        double years = days / 365.0;
        double months = days / 30.4375;
        double factor = configSnapshot != null
                ? resolveAgeFactorFromCurve(months, configSnapshot.resolveCurveForBrand(brand))
                : resolveAgeFactor(years);

        BigDecimal factorDecimal = BigDecimal.valueOf(factor).setScale(2, RoundingMode.HALF_UP);
        BigDecimal intact = launchPrice.multiply(factorDecimal).setScale(0, RoundingMode.HALF_UP);

        return ResaleBaselineQuote.builder()
                .intactResaleValue(intact)
                .launchPrice(launchPrice)
                .ageYears(BigDecimal.valueOf(years).setScale(1, RoundingMode.HALF_UP))
                .ageDepreciationFactor(factorDecimal)
                .sourceCode(sourceCode)
                .sourceDesc(sourceDesc)
                .fromNetwork(false)
                .build();
    }

    private double resolveAgeFactorFromCurve(double months, List<DecisionConfigService.DepreciationBracket> curve) {
        if (curve == null || curve.isEmpty()) {
            return resolveAgeFactor(months / 12.0);
        }
        for (DecisionConfigService.DepreciationBracket b : curve) {
            if (months <= b.getMaxMonths()) {
                return b.getFactor();
            }
        }
        return curve.get(curve.size() - 1).getFactor();
    }

    private double resolveAgeFactor(double years) {
        if (years < 0.25) return 0.85;
        if (years < 0.50) return 0.78;
        if (years < 1.00) return 0.68;
        if (years < 2.00) return 0.56;
        if (years < 3.00) return 0.45;
        if (years < 4.00) return 0.30;
        return 0.18;
    }

    /**
     * 基于完好基线与当前故障列表计算物损后残值（兼容旧签名）。
     */
    public ResaleAssessment assessDamage(
            PhoneModel model,
            ResaleBaselineQuote baseline,
            List<FaultItemParam> faultItems
    ) {
        return assessDamage(model, baseline, faultItems, null);
    }

    /**
     * 基于完好基线、动态权重配置与当前故障列表计算物损后残值。
     */
    public ResaleAssessment assessDamage(
            PhoneModel model,
            ResaleBaselineQuote baseline,
            List<FaultItemParam> faultItems,
            DecisionConfigService.EffectiveSnapshot configSnapshot
    ) {
        String modelId = model != null ? model.getModelId() : null;
        String modelName = model != null ? model.getModelName() : null;

        if (baseline == null || baseline.getIntactResaleValue() == null
                || baseline.getIntactResaleValue().compareTo(BigDecimal.ZERO) <= 0) {
            return ResaleAssessment.builder()
                    .modelId(modelId)
                    .modelName(modelName)
                    .resaleAvailable(false)
                    .intactResaleValue(null)
                    .currentResaleValue(null)
                    .damageDeductionAmount(BigDecimal.ZERO)
                    .damageDeductionRatio(BigDecimal.ZERO)
                    .resaleFloorApplied(false)
                    .resaleFloorValue(null)
                    .launchPrice(model != null ? model.getLaunchPrice() : null)
                    .ageYears(null)
                    .ageDepreciationFactor(null)
                    .resaleSource("UNAVAILABLE")
                    .resaleSourceDesc(UNAVAILABLE_DESC)
                    .fromNetwork(false)
                    .deductionItems(Collections.emptyList())
                    .build();
        }

        BigDecimal intact = baseline.getIntactResaleValue().setScale(0, RoundingMode.HALF_UP);
        BigDecimal floorRatio = safeRatio(
                configSnapshot != null ? configSnapshot.getMinSalvageRatio() : properties.getMinResaleFloorRatio(),
                new BigDecimal("0.12")
        );
        BigDecimal floorValue = intact.multiply(floorRatio).setScale(0, RoundingMode.HALF_UP);

        if (faultItems == null || faultItems.isEmpty()) {
            return ResaleAssessment.builder()
                    .modelId(modelId)
                    .modelName(modelName)
                    .resaleAvailable(true)
                    .intactResaleValue(intact)
                    .currentResaleValue(intact)
                    .damageDeductionAmount(BigDecimal.ZERO)
                    .damageDeductionRatio(BigDecimal.ZERO)
                    .resaleFloorApplied(false)
                    .resaleFloorValue(floorValue)
                    .launchPrice(baseline.getLaunchPrice())
                    .ageYears(baseline.getAgeYears())
                    .ageDepreciationFactor(baseline.getAgeDepreciationFactor())
                    .resaleSource(baseline.getSourceCode())
                    .resaleSourceDesc(baseline.getSourceDesc())
                    .fromNetwork(baseline.isFromNetwork())
                    .deductionItems(Collections.emptyList())
                    .build();
        }

        // 同部件去重取最大折减权重，防止同部件多故障症状重复扣钱
        Map<String, CandidateDeduction> bestByComp = new LinkedHashMap<>();
        boolean hasLiquidDamage = false;

        for (FaultItemParam fault : faultItems) {
            if (fault == null) continue;
            if (isLiquidFault(fault)) {
                hasLiquidDamage = true;
            }
            String comp = resolveEffectiveComponent(fault);
            BigDecimal baseRatio = resolveComponentRatio(comp, configSnapshot);
            BigDecimal sevMultiplier = resolveSeverityMultiplier(fault.getSeverity());
            BigDecimal itemRatio = baseRatio.multiply(sevMultiplier).setScale(4, RoundingMode.HALF_UP);

            String label = resolveComponentLabel(comp);
            String faultName = StrUtil.blankToDefault(fault.getFaultName(), label);
            CandidateDeduction existing = bestByComp.get(comp);
            if (existing == null || itemRatio.compareTo(existing.ratio) > 0) {
                bestByComp.put(comp, new CandidateDeduction(comp, label, faultName, itemRatio));
            }
        }

        BigDecimal rawTotalRatio = BigDecimal.ZERO;
        List<ResaleDeductionItem> deductionItems = new ArrayList<>();

        for (CandidateDeduction c : bestByComp.values()) {
            rawTotalRatio = rawTotalRatio.add(c.ratio);
            BigDecimal rawAmt = intact.multiply(c.ratio).setScale(0, RoundingMode.HALF_UP);
            String pct = c.ratio.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString();
            deductionItems.add(ResaleDeductionItem.builder()
                    .componentType(c.component)
                    .componentLabel(c.label)
                    .faultName(c.faultName)
                    .deductionRatio(c.ratio)
                    .deductionAmount(rawAmt)
                    .reason(c.label + "受损 (-" + pct + "%)")
                    .build());
        }

        if (hasLiquidDamage) {
            BigDecimal liquidRatio = safeRatio(
                    configSnapshot != null ? configSnapshot.getLiquidBonusRatio() : properties.getLiquidBonusDeductionRatio(),
                    new BigDecimal("0.25")
            );
            rawTotalRatio = rawTotalRatio.add(liquidRatio);
            BigDecimal liquidAmt = intact.multiply(liquidRatio).setScale(0, RoundingMode.HALF_UP);
            String pct = liquidRatio.multiply(BigDecimal.valueOf(100)).stripTrailingZeros().toPlainString();
            deductionItems.add(ResaleDeductionItem.builder()
                    .componentType("LIQUID_DAMAGE")
                    .componentLabel("进水/进液隐患")
                    .faultName("进水暗病风险")
                    .deductionRatio(liquidRatio)
                    .deductionAmount(liquidAmt)
                    .reason("进水暗病风险 (-" + pct + "%)")
                    .build());
        }

        BigDecimal maxDeductionRatio = BigDecimal.ONE.subtract(floorRatio);
        boolean floorApplied = rawTotalRatio.compareTo(maxDeductionRatio) > 0;
        BigDecimal effectiveRatio = floorApplied ? maxDeductionRatio : rawTotalRatio;
        if (effectiveRatio.compareTo(BigDecimal.ZERO) < 0) {
            effectiveRatio = BigDecimal.ZERO;
        }

        BigDecimal currentResale = floorApplied
                ? floorValue
                : intact.multiply(BigDecimal.ONE.subtract(effectiveRatio)).setScale(0, RoundingMode.HALF_UP);
        if (currentResale.compareTo(BigDecimal.ZERO) < 0) {
            currentResale = BigDecimal.ZERO;
        }

        BigDecimal deductionAmount = intact.subtract(currentResale).max(BigDecimal.ZERO);

        return ResaleAssessment.builder()
                .modelId(modelId)
                .modelName(modelName)
                .resaleAvailable(true)
                .intactResaleValue(intact)
                .currentResaleValue(currentResale)
                .damageDeductionAmount(deductionAmount)
                .damageDeductionRatio(effectiveRatio.setScale(4, RoundingMode.HALF_UP))
                .resaleFloorApplied(floorApplied)
                .resaleFloorValue(floorValue)
                .launchPrice(baseline.getLaunchPrice())
                .ageYears(baseline.getAgeYears())
                .ageDepreciationFactor(baseline.getAgeDepreciationFactor())
                .resaleSource(baseline.getSourceCode())
                .resaleSourceDesc(baseline.getSourceDesc())
                .fromNetwork(baseline.isFromNetwork())
                .deductionItems(deductionItems)
                .build();
    }

    /**
     * 评估「预修官方估价 vs 机型残值」换新建议（默认配置）。
     */
    public ReplaceEvaluation evaluateReplacement(
            ResaleAssessment resale,
            BigDecimal estimatedOfficialRepairFee,
            boolean hasTier3SelfPaidFault,
            Boolean osSupported
    ) {
        return evaluateReplacement(resale, estimatedOfficialRepairFee, hasTier3SelfPaidFault, osSupported, null);
    }

    /**
     * 评估「预修官方估价 vs 机型残值」换新建议（支持动态决策阈值配置）。
     * <p>
     * 约束：仅当存在三级自费故障且实际预估自费费用 > 0 时触发换新建议；
     * 一级免费三包/召回/送检、二级商业保障理赔均不得误推换新。
     */
    public ReplaceEvaluation evaluateReplacement(
            ResaleAssessment resale,
            BigDecimal estimatedOfficialRepairFee,
            boolean hasTier3SelfPaidFault,
            Boolean osSupported,
            DecisionConfigService.EffectiveSnapshot configSnapshot
    ) {
        BigDecimal recommendThreshold = safeRatio(
                configSnapshot != null ? configSnapshot.getStrongRecommendRatio() : properties.getReplaceRecommendRatio(),
                new BigDecimal("0.50")
        );
        BigDecimal considerThreshold = safeRatio(
                configSnapshot != null ? configSnapshot.getConsiderRatio() : properties.getReplaceConsiderRatio(),
                new BigDecimal("0.35")
        );
        boolean checkExceedDamaged = configSnapshot == null || configSnapshot.isExceedDamagedResale();

        // 1. 一级免费 / 二级低价商业保障场景：绝对不触发换新推荐
        if (!hasTier3SelfPaidFault || estimatedOfficialRepairFee == null
                || estimatedOfficialRepairFee.compareTo(BigDecimal.ZERO) <= 0) {
            return ReplaceEvaluation.builder()
                    .recommendationLevel(LEVEL_NONE)
                    .suggestReplace(false)
                    .repairToIntactRatio(BigDecimal.ZERO)
                    .repairToCurrentRatio(BigDecimal.ZERO)
                    .considerRatioThreshold(considerThreshold)
                    .recommendRatioThreshold(recommendThreshold)
                    .reason(null)
                    .build();
        }

        // 2. 无残值数据：优雅降级，仅按系统停更与机龄倾向提示，不编造比值
        if (resale == null || !resale.isResaleAvailable()
                || resale.getIntactResaleValue() == null
                || resale.getIntactResaleValue().compareTo(BigDecimal.ZERO) <= 0) {
            if (Boolean.FALSE.equals(osSupported)) {
                return ReplaceEvaluation.builder()
                        .recommendationLevel(LEVEL_CONSIDER)
                        .suggestReplace(true)
                        .repairToIntactRatio(null)
                        .repairToCurrentRatio(null)
                        .considerRatioThreshold(considerThreshold)
                        .recommendRatioThreshold(recommendThreshold)
                        .reason("暂无残值数据（后续支持智能估价），但该机型大版本系统已停更且处于过保状态，建议优先考虑换新机。")
                        .build();
            }
            return ReplaceEvaluation.builder()
                    .recommendationLevel(LEVEL_NONE)
                    .suggestReplace(false)
                    .repairToIntactRatio(null)
                    .repairToCurrentRatio(null)
                    .considerRatioThreshold(considerThreshold)
                    .recommendRatioThreshold(recommendThreshold)
                    .reason(null)
                    .build();
        }

        BigDecimal intact = resale.getIntactResaleValue();
        BigDecimal current = resale.getCurrentResaleValue() != null ? resale.getCurrentResaleValue() : intact;

        BigDecimal repairToIntact = estimatedOfficialRepairFee.divide(intact, 4, RoundingMode.HALF_UP);
        BigDecimal repairToCurrent = current.compareTo(BigDecimal.ZERO) > 0
                ? estimatedOfficialRepairFee.divide(current, 4, RoundingMode.HALF_UP)
                : new BigDecimal("9.9999");

        String feeStr = estimatedOfficialRepairFee.setScale(0, RoundingMode.HALF_UP).toPlainString();
        String intactStr = intact.setScale(0, RoundingMode.HALF_UP).toPlainString();
        String currentStr = current.setScale(0, RoundingMode.HALF_UP).toPlainString();
        String intactPct = repairToIntact.multiply(BigDecimal.valueOf(100)).setScale(1, RoundingMode.HALF_UP).toPlainString();

        boolean hitIntactRedline = repairToIntact.compareTo(recommendThreshold) >= 0;
        boolean exceedsCurrentResale = checkExceedDamaged && estimatedOfficialRepairFee.compareTo(current) > 0;

        if (hitIntactRedline || exceedsCurrentResale) {
            String reason;
            if (hitIntactRedline && exceedsCurrentResale) {
                reason = "当前预估官方维修费 ¥" + feeStr + "，已超过折损后当前残值（¥" + currentStr + "）且达完好残值（¥" + intactStr + "）的 " + intactPct + "%，修不如换，强烈建议直接换新机。";
            } else if (hitIntactRedline) {
                reason = "当前预估官方维修费 ¥" + feeStr + "，已达完好基线残值（¥" + intactStr + "）的 " + intactPct + "%（折损后残值 ¥" + currentStr + "），修不如换，强烈建议直接换新机。";
            } else {
                reason = "当前预估官方维修费 ¥" + feeStr + "，已高于物损折减后当前残值（¥" + currentStr + "，占完好残值 " + intactPct + "%），修不如换，强烈建议直接换新机。";
            }
            return ReplaceEvaluation.builder()
                    .recommendationLevel(LEVEL_STRONG_RECOMMEND)
                    .suggestReplace(true)
                    .repairToIntactRatio(repairToIntact)
                    .repairToCurrentRatio(repairToCurrent)
                    .considerRatioThreshold(considerThreshold)
                    .recommendRatioThreshold(recommendThreshold)
                    .reason(reason)
                    .build();
        }

        if (repairToIntact.compareTo(considerThreshold) >= 0) {
            String reason = "当前预估官方维修费 ¥" + feeStr + "，已占完好基线残值（¥" + intactStr + "）的 " + intactPct + "%（折损后残值 ¥" + currentStr + "），维修性价比偏低，可考虑换新机。";
            return ReplaceEvaluation.builder()
                    .recommendationLevel(LEVEL_CONSIDER)
                    .suggestReplace(false)
                    .repairToIntactRatio(repairToIntact)
                    .repairToCurrentRatio(repairToCurrent)
                    .considerRatioThreshold(considerThreshold)
                    .recommendRatioThreshold(recommendThreshold)
                    .reason(reason)
                    .build();
        }

        return ReplaceEvaluation.builder()
                .recommendationLevel(LEVEL_NONE)
                .suggestReplace(false)
                .repairToIntactRatio(repairToIntact)
                .repairToCurrentRatio(repairToCurrent)
                .considerRatioThreshold(considerThreshold)
                .recommendRatioThreshold(recommendThreshold)
                .reason(null)
                .build();
    }

    private boolean isLiquidFault(FaultItemParam fault) {
        String code = StrUtil.blankToDefault(fault.getFaultCode(), "").toUpperCase();
        String text = StrUtil.blankToDefault(fault.getFaultName(), "") + " " + StrUtil.blankToDefault(fault.getCustomText(), "");
        return code.contains("LIQUID") || code.contains("WATER")
                || text.contains("进水") || text.contains("进液") || text.contains("泡水");
    }

    private String resolveEffectiveComponent(FaultItemParam fault) {
        String raw = StrUtil.blankToDefault(fault.getComponentType(), "WHOLE").trim().toUpperCase();
        if (!"WHOLE".equals(raw)) {
            return raw;
        }
        String text = (StrUtil.blankToDefault(fault.getFaultName(), "") + " " + StrUtil.blankToDefault(fault.getCustomText(), "")).toLowerCase();
        if (text.contains("主板") || text.contains("不开机") || text.contains("无法开机") || text.contains("死机") || text.contains("重启") || text.contains("短路")) {
            return "MAINBOARD";
        }
        if (text.contains("屏幕") || text.contains("内屏") || text.contains("外屏") || text.contains("触控") || text.contains("黑屏") || text.contains("漏液") || text.contains("绿线")) {
            return "PANEL";
        }
        if (text.contains("电池") || text.contains("鼓包") || text.contains("续航")) {
            return "BATTERY";
        }
        if (text.contains("后盖") || text.contains("背玻") || text.contains("电池盖") || text.contains("中框")) {
            return "BACK_COVER";
        }
        if (text.contains("摄像头") || text.contains("相机") || text.contains("对焦") || text.contains("镜头")) {
            return "CAMERA";
        }
        if (text.contains("尾插") || text.contains("充电口")) {
            return "CHARGING_PORT";
        }
        if (text.contains("扬声器") || text.contains("听筒") || text.contains("麦克风")) {
            return "SPEAKER";
        }
        return "WHOLE";
    }

    private BigDecimal resolveComponentRatio(String comp, DecisionConfigService.EffectiveSnapshot configSnapshot) {
        if (configSnapshot != null && configSnapshot.getComponentWeights() != null
                && configSnapshot.getComponentWeights().containsKey(comp)) {
            return configSnapshot.getComponentWeights().get(comp);
        }
        Map<String, BigDecimal> map = properties.getComponentDeductionRatios();
        if (map != null && map.containsKey(comp)) {
            return map.get(comp);
        }
        return AppResaleProperties.defaultComponentDeductionRatios().getOrDefault(comp, new BigDecimal("0.10"));
    }

    private BigDecimal resolveSeverityMultiplier(String severity) {
        if (severity == null) {
            return new BigDecimal("0.75");
        }
        return switch (severity.trim().toUpperCase()) {
            case "HIGH" -> BigDecimal.ONE;
            case "LOW" -> new BigDecimal("0.50");
            default -> new BigDecimal("0.75");
        };
    }

    private String resolveComponentLabel(String comp) {
        return switch (comp) {
            case "MAINBOARD" -> "主板";
            case "PANEL" -> "屏幕总成";
            case "BATTERY" -> "电池";
            case "BACK_COVER" -> "后盖";
            case "HOUSING" -> "中框结构";
            case "CAMERA" -> "摄像头模组";
            case "CHARGING_PORT" -> "充电口/尾插";
            case "SPEAKER" -> "扬声器/听筒";
            case "SENSOR" -> "传感器";
            default -> "整机功能";
        };
    }

    private BigDecimal safeRatio(BigDecimal val, BigDecimal fallback) {
        return val != null && val.compareTo(BigDecimal.ZERO) > 0 ? val : fallback;
    }

    private record CandidateDeduction(String component, String label, String faultName, BigDecimal ratio) {
    }
}
