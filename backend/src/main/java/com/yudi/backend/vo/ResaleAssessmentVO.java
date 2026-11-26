package com.yudi.backend.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

/**
 * 机型残值与物损折减实时评估结果 VO。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResaleAssessmentVO {

    private String modelId;

    private String modelName;

    private boolean resaleAvailable;

    private BigDecimal intactResaleValue;

    private BigDecimal currentResaleValue;

    private BigDecimal damageDeductionAmount;

    private BigDecimal damageDeductionRatio;

    private boolean resaleFloorApplied;

    private BigDecimal resaleFloorValue;

    private BigDecimal launchPrice;

    private BigDecimal ageYears;

    private BigDecimal ageDepreciationFactor;

    private String resaleSource;

    private String resaleSourceDesc;

    private boolean fromNetwork;

    private List<ResaleDeductionItemVO> deductionItems;
}
