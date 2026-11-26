package com.yudi.backend.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 单项物损残值折减明细 VO。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResaleDeductionItemVO {

    private String componentType;

    private String componentLabel;

    private String faultName;

    private BigDecimal deductionRatio;

    private BigDecimal deductionAmount;

    private String reason;
}
