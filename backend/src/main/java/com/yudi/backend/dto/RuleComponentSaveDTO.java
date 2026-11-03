package com.yudi.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 规则部件保修月数提交 DTO。
 */
@Data
public class RuleComponentSaveDTO {

    @NotBlank(message = "部件类型不能为空")
    private String componentType;

    @NotNull(message = "保修月数不能为空")
    @Min(value = 0, message = "保修月数最小为 0")
    @Max(value = 600, message = "保修月数最大为 600")
    private Integer warrantyMonths;
}
