package com.yudi.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 延保与附加保障记录更新请求。
 */
@Data
public class ExtendedWarrantyUpdateRequest {

    @NotBlank(message = "延保提供方不能为空")
    @Size(max = 64, message = "延保提供方不能超过 64 个字符")
    private String provider;

    @Size(max = 64, message = "延保单号不能超过 64 个字符")
    private String policyNo;

    /** 保障类型：EXTENDED 官方延保 / SCREEN 碎屏险 / ACCIDENTAL 意外保 / CARE 综合保 */
    private String warrantyType;

    private LocalDate startDate;

    private LocalDate endDate;

    @DecimalMin(value = "0.00", message = "延保金额不能为负数")
    private BigDecimal amount;

    /** 自付服务费/免赔额（元） */
    @DecimalMin(value = "0.00", message = "自付服务费不能为负数")
    private BigDecimal deductibleAmount;

    /** 总保障次数上限 */
    private Integer claimLimitCount;

    /** 剩余可用理赔次数 */
    private Integer claimRemainingCount;

    /** 覆盖范围：WHOLE / COMPONENTS / UNKNOWN */
    private String coverageScope;

    /** 覆盖的具体部件编码列表 */
    private List<String> coveredComponents;

    @Size(max = 255, message = "备注不能超过 255 个字符")
    private String remark;
}
