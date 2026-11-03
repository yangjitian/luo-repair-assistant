package com.yudi.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

/**
 * 规则免责排除条件提交 DTO。
 */
@Data
public class RuleExclusionSaveDTO {

    @NotBlank(message = "排除条件编码不能为空")
    @Pattern(regexp = "^[A-Z0-9_]{1,32}$", message = "排除编码需为大写字母、数字或下划线，最长 32 位")
    private String exclusionCode;

    @NotBlank(message = "排除条件文案不能为空")
    @Size(max = 128, message = "排除文案最长 128 位")
    private String exclusionLabel;
}
