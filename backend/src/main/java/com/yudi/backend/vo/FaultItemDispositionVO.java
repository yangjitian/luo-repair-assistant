package com.yudi.backend.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 单项故障处置方案出参对象。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FaultItemDispositionVO {

    private String faultCode;

    private String faultName;

    private String faultGroup;

    private String componentType;

    private String faultAttribution;

    private String severity;

    private Integer hitTier;

    private String verdictAction;

    private String actionName;

    private String actionDesc;

    private BigDecimal officialPartPrice;

    private BigDecimal officialLaborFee;

    private BigDecimal officialTotalFee;

    private BigDecimal thirdPartyEstFee;

    private BigDecimal insuranceDeductible;

    private BigDecimal finalRefFee;

    private String reasonSummary;

    private Integer sortOrder;
}
