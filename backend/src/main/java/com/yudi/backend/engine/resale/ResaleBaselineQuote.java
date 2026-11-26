package com.yudi.backend.engine.resale;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 机型完好基线残值报价对象（物损折减前）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResaleBaselineQuote {

    /** 完好参考残值（元） */
    private BigDecimal intactResaleValue;

    /** 上市官方指导价（元，可空） */
    private BigDecimal launchPrice;

    /** 推算机龄（年，可空） */
    private BigDecimal ageYears;

    /** 机龄折旧系数（可空，例如 0.45） */
    private BigDecimal ageDepreciationFactor;

    /** 来源编码：DB_RESALE_DIRECT / DB_LAUNCH_DEPRECIATED / BUILTIN_MODEL_DEPRECIATED / LLM_WEB_SEARCH / UNAVAILABLE */
    private String sourceCode;

    /** 来源中文说明 */
    private String sourceDesc;

    /** 是否来自联网检索（为后续 LLM 扩展预留） */
    private boolean fromNetwork;
}
