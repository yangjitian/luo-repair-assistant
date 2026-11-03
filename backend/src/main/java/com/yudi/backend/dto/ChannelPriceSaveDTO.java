package com.yudi.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;

/**
 * 渠道保外价目保存 DTO（整表替换语义，不传主键）。
 */
@Data
public class ChannelPriceSaveDTO {

    @NotBlank(message = "维修项名称不能为空")
    @Size(max = 64, message = "维修项名称最多 64 个字符")
    private String serviceItemName;

    private String componentType;

    @NotNull(message = "官方参考价不能为空")
    @DecimalMin(value = "0.00", message = "参考价不能为负数")
    @Digits(integer = 10, fraction = 2, message = "参考价格式最多两位小数")
    private BigDecimal referencePrice;

    @Size(max = 255, message = "价格说明最多 255 个字符")
    private String priceNote;
}
