package com.yudi.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.config.AppResaleProperties;
import com.yudi.backend.entity.DecisionConfig;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.mapper.DecisionConfigMapper;
import com.yudi.backend.util.TimeUtils;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 决策与折旧参数配置动态读取、校验与热刷新服务。
 * <p>
 * 保证用户端实时估价与三级漏斗报告锁定使用同一份最新配置；当配置表尚未初始化时自动兜底默认参数。
 */
@Slf4j
@Service
public class DecisionConfigService {

    public static final String KEY_REPLACEMENT_THRESHOLDS = "replacement_thresholds";
    public static final String KEY_DAMAGE_WEIGHTS = "damage_deduction_weights";
    public static final String KEY_DEPRECIATION_CURVES = "brand_depreciation_curves";

    private final DecisionConfigMapper decisionConfigMapper;
    private final AppResaleProperties defaultProps;

    private volatile EffectiveSnapshot cachedSnapshot;

    @Autowired
    public DecisionConfigService(
            @Autowired(required = false) DecisionConfigMapper decisionConfigMapper,
            @Autowired(required = false) AppResaleProperties defaultProps
    ) {
        this.decisionConfigMapper = decisionConfigMapper;
        this.defaultProps = defaultProps != null ? defaultProps : new AppResaleProperties();
    }

    public DecisionConfigService() {
        this(null, new AppResaleProperties());
    }

    /**
     * 获取当前生效的决策参数快照（内存热缓存，管理端写入时同步失效）。
     */
    public EffectiveSnapshot getEffectiveSnapshot() {
        EffectiveSnapshot snap = cachedSnapshot;
        if (snap == null) {
            snap = loadEffectiveSnapshot();
            cachedSnapshot = snap;
        }
        return snap;
    }

    public void evictCache() {
        cachedSnapshot = null;
    }

    public List<DecisionConfig> listAllConfigs() {
        if (decisionConfigMapper == null) {
            return buildDefaultConfigEntities();
        }
        try {
            List<DecisionConfig> rows = decisionConfigMapper.selectList(
                    new LambdaQueryWrapper<DecisionConfig>().orderByAsc(DecisionConfig::getId)
            );
            if (rows == null || rows.isEmpty()) {
                return buildDefaultConfigEntities();
            }
            return rows;
        } catch (Exception e) {
            log.warn("读取 decision_config 表失败，降级使用内置默认配置: {}", e.getMessage());
            return buildDefaultConfigEntities();
        }
    }

    public Map<String, Object> getPublicDecisionConfig() {
        EffectiveSnapshot s = getEffectiveSnapshot();
        Map<String, Object> out = new LinkedHashMap<>();
        out.put(KEY_REPLACEMENT_THRESHOLDS, Map.of(
                "strong_recommend_ratio", s.getStrongRecommendRatio(),
                "consider_ratio", s.getConsiderRatio(),
                "exceed_damaged_resale", s.isExceedDamagedResale()
        ));
        out.put(KEY_DAMAGE_WEIGHTS, s.getRawWeightConfig());
        out.put(KEY_DEPRECIATION_CURVES, s.getRawCurveConfig());
        return out;
    }

    @Transactional(rollbackFor = Exception.class)
    public DecisionConfig updateConfig(String configKey, Map<String, Object> configValue, Long operatorId) {
        if (configKey == null || configValue == null) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "配置键与配置值不能为空");
        }
        String key = configKey.trim();
        validateConfigValue(key, configValue);

        DecisionConfig existing = decisionConfigMapper != null
                ? decisionConfigMapper.selectOne(new LambdaQueryWrapper<DecisionConfig>().eq(DecisionConfig::getConfigKey, key))
                : null;
        if (existing == null) {
            DecisionConfig entity = new DecisionConfig();
            entity.setConfigKey(key);
            entity.setConfigName(resolveDefaultName(key));
            entity.setConfigValue(new LinkedHashMap<>(configValue));
            entity.setDescription(resolveDefaultDesc(key));
            entity.setUpdatedBy(operatorId);
            entity.setCreatedAt(TimeUtils.now());
            entity.setUpdatedAt(TimeUtils.now());
            if (decisionConfigMapper != null) {
                decisionConfigMapper.insert(entity);
            }
            evictCache();
            return entity;
        }

        existing.setConfigValue(new LinkedHashMap<>(configValue));
        existing.setUpdatedBy(operatorId);
        existing.setUpdatedAt(TimeUtils.now());
        decisionConfigMapper.updateById(existing);
        evictCache();
        return existing;
    }

    @Transactional(rollbackFor = Exception.class)
    public List<DecisionConfig> resetAllDefaults(Long operatorId) {
        List<DecisionConfig> defaults = buildDefaultConfigEntities();
        for (DecisionConfig d : defaults) {
            updateConfig(d.getConfigKey(), d.getConfigValue(), operatorId);
        }
        return listAllConfigs();
    }

    private void validateConfigValue(String key, Map<String, Object> value) {
        switch (key) {
            case KEY_REPLACEMENT_THRESHOLDS -> {
                BigDecimal strong = parseRatio(value.get("strong_recommend_ratio"), "强烈换新阈值", true);
                BigDecimal consider = parseRatio(value.get("consider_ratio"), "考虑换新阈值", false);
                if (consider.compareTo(strong) > 0) {
                    throw new BusinessException(ErrorCode.PARAMETER_INVALID, "考虑换新阈值不能大于强烈推荐换新阈值");
                }
            }
            case KEY_DAMAGE_WEIGHTS -> {
                for (Map.Entry<String, Object> entry : value.entrySet()) {
                    if (entry.getValue() == null) continue;
                    parseRatio(entry.getValue(), "折减权重[" + entry.getKey() + "]", false);
                }
                BigDecimal floor = parseRatio(value.get("min_salvage_ratio"), "废机保底残值比例", false);
                if (floor.compareTo(new BigDecimal("0.60")) > 0) {
                    throw new BusinessException(ErrorCode.PARAMETER_INVALID, "废机保底残值比例不能超过 0.60");
                }
            }
            case KEY_DEPRECIATION_CURVES -> {
                Object defObj = value.get("default");
                if (!(defObj instanceof List<?> list) || list.isEmpty()) {
                    throw new BusinessException(ErrorCode.PARAMETER_INVALID, "默认机龄折旧曲线不能为空数组");
                }
                validateBracketList(list, "default");
                Object brandsObj = value.get("brands");
                if (brandsObj instanceof Map<?, ?> brandsMap) {
                    for (Map.Entry<?, ?> e : brandsMap.entrySet()) {
                        if (e.getValue() instanceof List<?> bList && !bList.isEmpty()) {
                            validateBracketList(bList, String.valueOf(e.getKey()));
                        }
                    }
                }
            }
            default -> throw new BusinessException(ErrorCode.PARAMETER_INVALID, "不支持的配置键: " + key);
        }
    }

    private void validateBracketList(List<?> list, String label) {
        for (Object item : list) {
            if (!(item instanceof Map<?, ?> m)) {
                throw new BusinessException(ErrorCode.PARAMETER_INVALID, "折旧档位[" + label + "]格式错误");
            }
            Integer months = toInt(m.get("max_months"));
            if (months == null || months <= 0) {
                throw new BusinessException(ErrorCode.PARAMETER_INVALID, "折旧档位[" + label + "]月数必须为正整数");
            }
            parseRatio(m.get("factor"), "折旧系数[" + label + "]", true);
        }
    }

    private BigDecimal parseRatio(Object raw, String fieldLabel, boolean strictlyPositive) {
        if (raw == null) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, fieldLabel + " 不能为空");
        }
        try {
            BigDecimal val = new BigDecimal(raw.toString().trim());
            boolean lowFail = strictlyPositive ? val.compareTo(BigDecimal.ZERO) <= 0 : val.compareTo(BigDecimal.ZERO) < 0;
            if (lowFail || val.compareTo(BigDecimal.ONE) > 0) {
                throw new BusinessException(ErrorCode.PARAMETER_INVALID, fieldLabel + " 必须在 0 到 1 之间");
            }
            return val;
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, fieldLabel + " 数值格式不合法");
        }
    }

    private EffectiveSnapshot loadEffectiveSnapshot() {
        EffectiveSnapshot snap = defaultSnapshot();
        if (decisionConfigMapper == null) {
            return snap;
        }
        try {
            List<DecisionConfig> rows = decisionConfigMapper.selectList(null);
            if (rows == null || rows.isEmpty()) {
                return snap;
            }
            for (DecisionConfig row : rows) {
                if (row.getConfigKey() == null || row.getConfigValue() == null) {
                    continue;
                }
                Map<String, Object> val = row.getConfigValue();
                switch (row.getConfigKey()) {
                    case KEY_REPLACEMENT_THRESHOLDS -> {
                        BigDecimal strong = toBigDecimal(val.get("strong_recommend_ratio"));
                        BigDecimal consider = toBigDecimal(val.get("consider_ratio"));
                        if (strong != null && strong.compareTo(BigDecimal.ZERO) > 0) {
                            snap.setStrongRecommendRatio(strong);
                        }
                        if (consider != null && consider.compareTo(BigDecimal.ZERO) >= 0) {
                            snap.setConsiderRatio(consider);
                        }
                        if (val.get("exceed_damaged_resale") != null) {
                            snap.setExceedDamagedResale(Boolean.parseBoolean(String.valueOf(val.get("exceed_damaged_resale"))));
                        }
                    }
                    case KEY_DAMAGE_WEIGHTS -> {
                        snap.setRawWeightConfig(new LinkedHashMap<>(val));
                        Map<String, BigDecimal> compMap = new LinkedHashMap<>(snap.getComponentWeights());
                        mapWeight(val, "motherboard", compMap, "MAINBOARD");
                        mapWeight(val, "screen", compMap, "PANEL");
                        mapWeight(val, "back_glass", compMap, "BACK_COVER");
                        mapWeight(val, "battery", compMap, "BATTERY");
                        mapWeight(val, "whole", compMap, "WHOLE");
                        mapWeight(val, "camera", compMap, "CAMERA");
                        mapWeight(val, "charging_port", compMap, "CHARGING_PORT");
                        mapWeight(val, "sensor", compMap, "SENSOR");
                        mapWeight(val, "housing", compMap, "HOUSING");
                        mapWeight(val, "speaker", compMap, "SPEAKER");
                        snap.setComponentWeights(compMap);

                        BigDecimal liquid = toBigDecimal(val.get("liquid_bonus"));
                        if (liquid != null && liquid.compareTo(BigDecimal.ZERO) >= 0) {
                            snap.setLiquidBonusRatio(liquid);
                        }
                        BigDecimal floor = toBigDecimal(val.get("min_salvage_ratio"));
                        if (floor != null && floor.compareTo(BigDecimal.ZERO) > 0) {
                            snap.setMinSalvageRatio(floor);
                        }
                    }
                    case KEY_DEPRECIATION_CURVES -> {
                        snap.setRawCurveConfig(new LinkedHashMap<>(val));
                        List<DepreciationBracket> defList = parseBrackets(val.get("default"));
                        if (!defList.isEmpty()) {
                            snap.setDefaultCurve(defList);
                        }
                        Map<String, List<DepreciationBracket>> brandMap = new LinkedHashMap<>();
                        if (val.get("brands") instanceof Map<?, ?> rawBrands) {
                            for (Map.Entry<?, ?> e : rawBrands.entrySet()) {
                                if (e.getKey() != null) {
                                    List<DepreciationBracket> parsed = parseBrackets(e.getValue());
                                    if (!parsed.isEmpty()) {
                                        brandMap.put(e.getKey().toString().trim().toLowerCase(), parsed);
                                    }
                                }
                            }
                        }
                        snap.setBrandCurves(brandMap);
                    }
                    default -> {
                    }
                }
            }
        } catch (Exception e) {
            log.warn("加载动态决策参数失败，回退默认值: {}", e.getMessage());
        }
        return snap;
    }

    private void mapWeight(Map<String, Object> src, String srcKey, Map<String, BigDecimal> target, String compKey) {
        BigDecimal bd = toBigDecimal(src.get(srcKey));
        if (bd == null) {
            bd = toBigDecimal(src.get(compKey));
        }
        if (bd != null && bd.compareTo(BigDecimal.ZERO) >= 0) {
            target.put(compKey, bd);
        }
    }

    private List<DepreciationBracket> parseBrackets(Object raw) {
        if (!(raw instanceof List<?> list)) {
            return Collections.emptyList();
        }
        List<DepreciationBracket> res = new ArrayList<>();
        for (Object item : list) {
            if (item instanceof Map<?, ?> m) {
                Integer maxMonths = toInt(m.get("max_months"));
                BigDecimal factor = toBigDecimal(m.get("factor"));
                if (maxMonths != null && factor != null) {
                    res.add(new DepreciationBracket(maxMonths, factor.doubleValue()));
                }
            }
        }
        res.sort(java.util.Comparator.comparingInt(DepreciationBracket::getMaxMonths));
        return res;
    }

    private EffectiveSnapshot defaultSnapshot() {
        Map<String, BigDecimal> weights = new LinkedHashMap<>(defaultProps.getComponentDeductionRatios());
        Map<String, Object> rawWeight = new LinkedHashMap<>();
        rawWeight.put("motherboard", weights.getOrDefault("MAINBOARD", new BigDecimal("0.45")));
        rawWeight.put("whole", weights.getOrDefault("WHOLE", new BigDecimal("0.40")));
        rawWeight.put("screen", weights.getOrDefault("PANEL", new BigDecimal("0.28")));
        rawWeight.put("camera", weights.getOrDefault("CAMERA", new BigDecimal("0.15")));
        rawWeight.put("charging_port", weights.getOrDefault("CHARGING_PORT", new BigDecimal("0.10")));
        rawWeight.put("sensor", weights.getOrDefault("SENSOR", new BigDecimal("0.10")));
        rawWeight.put("back_glass", weights.getOrDefault("BACK_COVER", new BigDecimal("0.08")));
        rawWeight.put("housing", weights.getOrDefault("HOUSING", new BigDecimal("0.08")));
        rawWeight.put("battery", weights.getOrDefault("BATTERY", new BigDecimal("0.06")));
        rawWeight.put("speaker", weights.getOrDefault("SPEAKER", new BigDecimal("0.05")));
        rawWeight.put("liquid_bonus", defaultProps.getLiquidBonusDeductionRatio());
        rawWeight.put("min_salvage_ratio", defaultProps.getMinResaleFloorRatio());

        List<DepreciationBracket> defCurve = defaultCurve();
        Map<String, Object> rawCurve = new LinkedHashMap<>();
        rawCurve.put("default", toMapList(defCurve));
        Map<String, Object> brandsRaw = new LinkedHashMap<>();
        brandsRaw.put("apple", toMapList(defCurve));
        brandsRaw.put("huawei", toMapList(defCurve));
        rawCurve.put("brands", brandsRaw);

        return EffectiveSnapshot.builder()
                .strongRecommendRatio(defaultProps.getReplaceRecommendRatio())
                .considerRatio(defaultProps.getReplaceConsiderRatio())
                .exceedDamagedResale(true)
                .liquidBonusRatio(defaultProps.getLiquidBonusDeductionRatio())
                .minSalvageRatio(defaultProps.getMinResaleFloorRatio())
                .componentWeights(weights)
                .defaultCurve(defCurve)
                .brandCurves(new LinkedHashMap<>())
                .rawWeightConfig(rawWeight)
                .rawCurveConfig(rawCurve)
                .build();
    }

    private List<DepreciationBracket> defaultCurve() {
        return List.of(
                new DepreciationBracket(3, 0.85),
                new DepreciationBracket(6, 0.78),
                new DepreciationBracket(12, 0.68),
                new DepreciationBracket(24, 0.56),
                new DepreciationBracket(36, 0.45),
                new DepreciationBracket(48, 0.30),
                new DepreciationBracket(999, 0.18)
        );
    }

    private List<Map<String, Object>> toMapList(List<DepreciationBracket> list) {
        List<Map<String, Object>> out = new ArrayList<>();
        for (DepreciationBracket b : list) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("max_months", b.getMaxMonths());
            m.put("factor", b.getFactor());
            out.add(m);
        }
        return out;
    }

    private List<DecisionConfig> buildDefaultConfigEntities() {
        EffectiveSnapshot snap = defaultSnapshot();
        List<DecisionConfig> list = new ArrayList<>();

        DecisionConfig c1 = new DecisionConfig();
        c1.setConfigKey(KEY_REPLACEMENT_THRESHOLDS);
        c1.setConfigName(resolveDefaultName(KEY_REPLACEMENT_THRESHOLDS));
        Map<String, Object> v1 = new LinkedHashMap<>();
        v1.put("strong_recommend_ratio", snap.getStrongRecommendRatio());
        v1.put("consider_ratio", snap.getConsiderRatio());
        v1.put("exceed_damaged_resale", true);
        c1.setConfigValue(v1);
        c1.setDescription(resolveDefaultDesc(KEY_REPLACEMENT_THRESHOLDS));
        list.add(c1);

        DecisionConfig c2 = new DecisionConfig();
        c2.setConfigKey(KEY_DAMAGE_WEIGHTS);
        c2.setConfigName(resolveDefaultName(KEY_DAMAGE_WEIGHTS));
        c2.setConfigValue(snap.getRawWeightConfig());
        c2.setDescription(resolveDefaultDesc(KEY_DAMAGE_WEIGHTS));
        list.add(c2);

        DecisionConfig c3 = new DecisionConfig();
        c3.setConfigKey(KEY_DEPRECIATION_CURVES);
        c3.setConfigName(resolveDefaultName(KEY_DEPRECIATION_CURVES));
        c3.setConfigValue(snap.getRawCurveConfig());
        c3.setDescription(resolveDefaultDesc(KEY_DEPRECIATION_CURVES));
        list.add(c3);

        return list;
    }

    private String resolveDefaultName(String key) {
        return switch (key) {
            case KEY_REPLACEMENT_THRESHOLDS -> "换新推荐触发阈值";
            case KEY_DAMAGE_WEIGHTS -> "物损残值折减权重";
            case KEY_DEPRECIATION_CURVES -> "品牌机龄折旧率曲线";
            default -> key;
        };
    }

    private String resolveDefaultDesc(String key) {
        return switch (key) {
            case KEY_REPLACEMENT_THRESHOLDS -> "控制预修官方估价占完好基线残值比例的换新警戒线与超残值触发策略";
            case KEY_DAMAGE_WEIGHTS -> "按物理故障部件设定折减基准比例（与严重度乘子相乘）及废机回收保底比例";
            case KEY_DEPRECIATION_CURVES -> "无二手市场实采报价时按上市首发价与机龄月数推算完好基线残值的折旧系数曲线";
            default -> "";
        };
    }

    private BigDecimal toBigDecimal(Object o) {
        if (o == null) return null;
        try {
            return new BigDecimal(o.toString().trim());
        } catch (Exception e) {
            return null;
        }
    }

    private Integer toInt(Object o) {
        if (o == null) return null;
        try {
            return Integer.parseInt(o.toString().trim());
        } catch (Exception e) {
            return null;
        }
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class EffectiveSnapshot {
        private BigDecimal strongRecommendRatio;
        private BigDecimal considerRatio;
        private boolean exceedDamagedResale;
        private BigDecimal liquidBonusRatio;
        private BigDecimal minSalvageRatio;
        private Map<String, BigDecimal> componentWeights;
        private List<DepreciationBracket> defaultCurve;
        private Map<String, List<DepreciationBracket>> brandCurves;
        private Map<String, Object> rawWeightConfig;
        private Map<String, Object> rawCurveConfig;

        public List<DepreciationBracket> resolveCurveForBrand(String brand) {
            if (brand != null && brandCurves != null) {
                List<DepreciationBracket> found = brandCurves.get(brand.trim().toLowerCase());
                if (found != null && !found.isEmpty()) {
                    return found;
                }
            }
            return defaultCurve;
        }
    }

    @Data
    @AllArgsConstructor
    @NoArgsConstructor
    public static class DepreciationBracket {
        private int maxMonths;
        private double factor;
    }
}
