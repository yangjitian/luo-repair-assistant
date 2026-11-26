package com.yudi.backend.engine.resale;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 单项物损残值折减明细。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ResaleDeductionItem {

    private String componentType;

    private String componentLabel;

    private String faultName;

    private BigDecimal deductionRatio;

    private BigDecimal deductionAmount;

    private String reason;
}
