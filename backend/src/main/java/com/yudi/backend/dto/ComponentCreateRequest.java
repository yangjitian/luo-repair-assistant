package com.yudi.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 部件创建请求。
 */
@Data
public class ComponentCreateRequest {

    @NotBlank(message = "部件类型不能为空")
    @Pattern(
        regexp = "^(WHOLE|MAINBOARD|PANEL|BATTERY|ADAPTER|CHARGING_CASE|EARBUD_UNIT)$",
        message = "部件类型不合法"
    )
    private String componentType;

    @NotBlank(message = "部件名称不能为空")
    @Size(max = 64, message = "部件名称不能超过 64 个字符")
    private String componentName;

    @Size(max = 128, message = "规格备注不能超过 128 个字符")
    private String specNote;

    private Integer warrantyMonths;

    private LocalDate customExpiryDate;
}
