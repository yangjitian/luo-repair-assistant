package com.yudi.backend.engine.resale;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 机型残值与物损折减评估结果。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResaleAssessment {

    private String modelId;

    private String modelName;

    /** 是否成功获取到有效残值基线（false 表示冷门/未收录机型，触发无残值优雅降级） */
    private boolean resaleAvailable;

    /** 完好基线残值（元，无数据时为 null） */
    private BigDecimal intactResaleValue;

    /** 物损折减后当前残值（元，无数据时为 null） */
    private BigDecimal currentResaleValue;

    /** 物损累计扣减金额（元） */
    private BigDecimal damageDeductionAmount;

    /** 物损实际折减比例（例如 0.3250 表示 32.5%） */
    private BigDecimal damageDeductionRatio;

    /** 是否触发废机保底残值保护 */
    private boolean resaleFloorApplied;

    /** 废机回收保底残值（元） */
    private BigDecimal resaleFloorValue;

    /** 参考上市指导价（元，可空） */
    private BigDecimal launchPrice;

    /** 推算机龄（年，可空） */
    private BigDecimal ageYears;

    /** 机龄折旧系数（可空） */
    private BigDecimal ageDepreciationFactor;

    /** 数据来源编码 */
    private String resaleSource;

    /** 数据来源描述文案 */
    private String resaleSourceDesc;

    /** 是否来自后续预留的联网/LLM 渠道 */
    private boolean fromNetwork;

    /** 逐项物损折减原因明细 */
    private List<ResaleDeductionItem> deductionItems;
}
