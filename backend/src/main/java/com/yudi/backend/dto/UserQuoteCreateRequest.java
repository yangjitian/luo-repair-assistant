package com.yudi.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 用户自填报价创建请求 DTO。
 */
@Data
public class UserQuoteCreateRequest {

    /**
     * 关联的核验记录 ID
     */
    private Long recordId;

    /**
     * 关联的消费品资产 ID（辅助定位）
     */
    private Long assetId;

    /**
     * 报价来源类型：OFFICIAL / THIRD_PARTY / OTHER
     */
    @NotBlank(message = "报价来源类型不能为空")
    private String sourceType;

    /**
     * 报价金额（元）
     */
    @NotNull(message = "报价金额不能为空")
    @DecimalMin(value = "0.01", message = "报价金额必须大于 0")
    private BigDecimal amount;

    /**
     * 报价获取日期
     */
    @NotNull(message = "报价获取日期不能为空")
    private LocalDate quotedOn;

    /**
     * 备注说明（最多 200 字）
     */
    @Size(max = 200, message = "备注说明不能超过 200 字")
    private String note;
}
