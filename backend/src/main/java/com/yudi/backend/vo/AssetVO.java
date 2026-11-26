package com.yudi.backend.vo;

import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 资产档案简要出参（列表项）。
 */
@Data
public class AssetVO {

    private Long id;

    private String categoryCode;

    private String brandName;

    private String subBrand;

    private String modelId;

    private String seriesName;

    private String modelExact;

    private String serialNoMask;

    private String purchaseChannel;

    private LocalDate purchaseDate;

    private LocalDate receiveDate;

    private LocalDate invoiceDate;

    private LocalDate activationDate;

    private String salesRegion;

    private String proofType;

    private String proofRef;

    private String sourceType;

    private Boolean unauthorizedRepair;

    private BigDecimal paidAmount;

    private BigDecimal currentRefPrice;

    private String serviceStatus;

    private String remark;

    /** 挂载的部件数 */
    private Integer componentCount;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
