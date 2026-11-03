package com.yudi.backend.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 延保记录出参对象。
 */
@Data
public class ExtendedWarrantyVO {

    private Long id;

    private Long assetId;

    private String provider;

    private String policyNo;

    private LocalDate startDate;

    private LocalDate endDate;

    private BigDecimal amount;

    private String remark;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
