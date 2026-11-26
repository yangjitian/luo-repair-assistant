package com.yudi.backend.engine.resale;

import cn.hutool.core.util.StrUtil;
import com.yudi.backend.entity.PhoneModel;
import com.yudi.backend.service.DecisionConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * 优先级 2：内置主流热门机型上市价折旧兜底提供器。
 * <p>
 * 在尚未接入联网与大模型检索前，为库中缺少 launch_price / resale_value 的主流旗舰机型提供
 * 公开首发起售价基线并按品牌机龄曲线动态折旧；其余长尾/冷门机型保持空值以支持无残值降级场景。
 */
@Component
public class BuiltinHotModelResaleProvider implements ResaleBaselineProvider {

    private static final Map<String, BigDecimal> BUILTIN_LAUNCH_PRICES = buildCatalog();

    private final ResaleValuationEngine engine = new ResaleValuationEngine();
    private final DecisionConfigService decisionConfigService;

    public BuiltinHotModelResaleProvider() {
        this(null);
    }

    @Autowired
    public BuiltinHotModelResaleProvider(@Autowired(required = false) DecisionConfigService decisionConfigService) {
        this.decisionConfigService = decisionConfigService;
    }

    @Override
    public int getOrder() {
        return 20;
    }

    @Override
    public Optional<ResaleBaselineQuote> resolveBaseline(PhoneModel model, LocalDate ageBaseDate, LocalDate reportDate) {
        if (model == null) {
            return Optional.empty();
        }
        BigDecimal launchPrice = lookupLaunchPrice(model.getModelId(), model.getModelName());
        if (launchPrice == null) {
            return Optional.empty();
        }
        DecisionConfigService.EffectiveSnapshot snap =
                decisionConfigService != null ? decisionConfigService.getEffectiveSnapshot() : null;
        ResaleBaselineQuote quote = engine.estimateFromLaunchPrice(
                launchPrice,
                model.getServiceBrand() != null ? model.getServiceBrand() : model.getBrand(),
                model.getReleaseDate(),
                ageBaseDate,
                reportDate,
                "BUILTIN_MODEL_DEPRECIATED",
                "内置主流机型上市价按机龄折旧估算",
                snap
        );
        return Optional.ofNullable(quote);
    }

    private BigDecimal lookupLaunchPrice(String modelId, String modelName) {
        if (StrUtil.isNotBlank(modelId)) {
            BigDecimal direct = BUILTIN_LAUNCH_PRICES.get(modelId.trim().toLowerCase());
            if (direct != null) {
                return direct;
            }
        }
        if (StrUtil.isNotBlank(modelName)) {
            String key = modelName.trim().toLowerCase().replaceAll("\\s+", "");
            if ("iphone15pro".equals(key)) return BUILTIN_LAUNCH_PRICES.get("apple_iphone15pro");
            if ("iphone15promax".equals(key)) return BUILTIN_LAUNCH_PRICES.get("apple_iphone15promax");
            if ("iphone15".equals(key)) return BUILTIN_LAUNCH_PRICES.get("apple_iphone15");
            if ("iphone16pro".equals(key)) return BUILTIN_LAUNCH_PRICES.get("apple_iphone16pro");
            if ("iphone16".equals(key)) return BUILTIN_LAUNCH_PRICES.get("apple_iphone16");
            if ("huaweimate70pro".equals(key) || "mate70pro".equals(key)) return BUILTIN_LAUNCH_PRICES.get("huawei_mate70pro");
            if ("huaweimate70".equals(key) || "mate70".equals(key)) return BUILTIN_LAUNCH_PRICES.get("huawei_mate70");
            if ("xiaomi15".equals(key)) return BUILTIN_LAUNCH_PRICES.get("xiaomi_15");
            if ("xiaomi15pro".equals(key)) return BUILTIN_LAUNCH_PRICES.get("xiaomi_15pro");
        }
        return null;
    }

    private static Map<String, BigDecimal> buildCatalog() {
        Map<String, BigDecimal> m = new LinkedHashMap<>();
        // Apple 主流在售及近年旗舰（官网国内首发基线价）
        m.put("apple_iphone15", new BigDecimal("5999"));
        m.put("apple_iphone15plus", new BigDecimal("6999"));
        m.put("apple_iphone15pro", new BigDecimal("7999"));
        m.put("apple_iphone15promax", new BigDecimal("9999"));
        m.put("apple_iphone16", new BigDecimal("5999"));
        m.put("apple_iphone16plus", new BigDecimal("6999"));
        m.put("apple_iphone16pro", new BigDecimal("7999"));
        m.put("apple_iphone16e", new BigDecimal("4499"));
        m.put("apple_iphoneair", new BigDecimal("7999"));
        m.put("apple_iphone18pro", new BigDecimal("7999"));
        m.put("apple_iphone18promax", new BigDecimal("9999"));
        m.put("apple_iphoneduo", new BigDecimal("14999"));

        // HUAWEI 主流旗舰（不含畅享等入门机型，保留无残值降级样本）
        m.put("huawei_mate70", new BigDecimal("5499"));
        m.put("huawei_mate70pro", new BigDecimal("6499"));
        m.put("huawei_mate70proplus", new BigDecimal("8499"));
        m.put("huawei_mate70rs", new BigDecimal("11999"));
        m.put("huawei_mate60pro", new BigDecimal("6499"));
        m.put("huawei_pura70", new BigDecimal("5499"));
        m.put("huawei_pura70pro", new BigDecimal("6499"));
        m.put("huawei_pura80", new BigDecimal("5499"));
        m.put("huawei_pura80pro", new BigDecimal("6499"));
        m.put("huawei_mate80", new BigDecimal("5499"));
        m.put("huawei_mate80pro", new BigDecimal("6499"));
        m.put("huawei_matex6", new BigDecimal("12999"));

        // Xiaomi / Redmi 主流旗舰
        m.put("xiaomi_14", new BigDecimal("3999"));
        m.put("xiaomi_14pro", new BigDecimal("4999"));
        m.put("xiaomi_15", new BigDecimal("4499"));
        m.put("xiaomi_15pro", new BigDecimal("5299"));
        m.put("xiaomi_15ultra", new BigDecimal("6499"));
        m.put("xiaomi_17", new BigDecimal("4499"));
        m.put("xiaomi_17pro", new BigDecimal("5299"));
        m.put("xiaomi_17promax", new BigDecimal("5999"));
        m.put("redmi_k80", new BigDecimal("2499"));
        m.put("redmi_k80pro", new BigDecimal("3699"));

        // vivo / iQOO 主流旗舰
        m.put("vivo_x200", new BigDecimal("4299"));
        m.put("vivo_x200pro", new BigDecimal("5299"));
        m.put("vivo_x300", new BigDecimal("4299"));
        m.put("vivo_x300pro", new BigDecimal("5299"));
        m.put("vivo_iqoo13", new BigDecimal("3999"));
        m.put("vivo_iqoo15", new BigDecimal("4199"));

        // OPPO / OnePlus 主流旗舰
        m.put("oppo_findx8", new BigDecimal("4199"));
        m.put("oppo_findx8pro", new BigDecimal("5299"));
        m.put("oppo_findx9", new BigDecimal("4199"));
        m.put("oppo_findx9pro", new BigDecimal("5299"));
        m.put("oppo_oneplus13", new BigDecimal("4499"));

        // HONOR 主流旗舰
        m.put("honor_magic7", new BigDecimal("4499"));
        m.put("honor_magic7pro", new BigDecimal("5699"));
        m.put("honor_magic8", new BigDecimal("4499"));
        m.put("honor_magic8pro", new BigDecimal("5699"));
        m.put("honor_magicv5", new BigDecimal("8999"));
        return Map.copyOf(m);
    }
}
