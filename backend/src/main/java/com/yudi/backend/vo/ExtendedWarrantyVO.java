package com.yudi.backend.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 延保与附加保障出参对象。
 */
@Data
public class ExtendedWarrantyVO {

    private Long id;

    private Long assetId;

    private String provider;

    private String policyNo;

    private String warrantyType;

    private LocalDate startDate;

    private LocalDate endDate;

    private BigDecimal amount;

    private BigDecimal deductibleAmount;

    private Integer claimLimitCount;

    private Integer claimRemainingCount;

    private String coverageScope;

    private List<String> coveredComponents;

    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
