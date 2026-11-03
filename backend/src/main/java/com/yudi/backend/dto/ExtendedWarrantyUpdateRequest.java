package com.yudi.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 延保记录更新请求。
 */
@Data
public class ExtendedWarrantyUpdateRequest {

    @NotBlank(message = "延保提供方不能为空")
    @Size(max = 64, message = "延保提供方不能超过 64 个字符")
    private String provider;

    @Size(max = 64, message = "延保单号不能超过 64 个字符")
    private String policyNo;

    private LocalDate startDate;

    private LocalDate endDate;

    @DecimalMin(value = "0.00", message = "延保金额不能为负数")
    private BigDecimal amount;

    @Size(max = 255, message = "备注不能超过 255 个字符")
    private String remark;
}
