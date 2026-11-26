package com.yudi.backend.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 机型残值评估、物损折减与换新推荐业务配置。
 * <p>
 * 支持通过 application.yml 中 app.resale.* 调整阈值与部件折减权重，
 * 并预留 llmEnabled 开关用于后续接入 LLM + 联网残值检索。
 */
@Data
@Component
@ConfigurationProperties(prefix = "app.resale")
public class AppResaleProperties {

    /**
     * 强烈建议换新阈值：预修官方估价 / 完好基线残值 >= 0.50（默认 50%）。
     */
    private BigDecimal replaceRecommendRatio = new BigDecimal("0.50");

    /**
     * 考虑换新提示阈值：预修官方估价 / 完好基线残值 >= 0.35（默认 35%）。
     */
    private BigDecimal replaceConsiderRatio = new BigDecimal("0.35");

    /**
     * 多故障叠加时保底废机残值比例（默认完好基线的 12%，严禁出现负数）。
     */
    private BigDecimal minResaleFloorRatio = new BigDecimal("0.12");

    /**
     * 进水/进液类故障额外折减比例（默认 25%）。
     */
    private BigDecimal liquidBonusDeductionRatio = new BigDecimal("0.25");

    /**
     * 后续接入 LLM + 联网动态残值检索的启用开关（当前默认关闭，仅走本地/内置兜底）。
     */
    private boolean llmEnabled = false;

    /**
     * 按部件类型（ComponentType）配置的基准物损折减比例。
     */
    private Map<String, BigDecimal> componentDeductionRatios = defaultComponentDeductionRatios();

    public static Map<String, BigDecimal> defaultComponentDeductionRatios() {
        Map<String, BigDecimal> map = new LinkedHashMap<>();
        map.put("MAINBOARD", new BigDecimal("0.45"));
        map.put("WHOLE", new BigDecimal("0.40"));
        map.put("PANEL", new BigDecimal("0.28"));
        map.put("CAMERA", new BigDecimal("0.15"));
        map.put("CHARGING_PORT", new BigDecimal("0.10"));
        map.put("SENSOR", new BigDecimal("0.10"));
        map.put("BACK_COVER", new BigDecimal("0.08"));
        map.put("HOUSING", new BigDecimal("0.08"));
        map.put("BATTERY", new BigDecimal("0.06"));
        map.put("SPEAKER", new BigDecimal("0.05"));
        return map;
    }
}
