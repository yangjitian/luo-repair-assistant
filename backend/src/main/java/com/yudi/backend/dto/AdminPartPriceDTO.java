package com.yudi.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 机型备件维修报价项 DTO。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminPartPriceDTO {

    private Long id;

    /** 标准化部件键：screen / battery / back_glass / motherboard / other_damage */
    @NotBlank(message = "部件标识不能为空")
    @Size(max = 32, message = "部件标识最长 32 字符")
    private String partKey;

    /** 部件大类中文：屏幕 / 电池 / 后盖 / 主板 / 其他损坏 */
    private String partCategory;

    /** 备件细项名称 */
    private String partDetail;

    /** 官方正价（元），未知填 null */
    @DecimalMin(value = "0", message = "官方报价不能为负数")
    private BigDecimal officialPrice;

    /** 官方优惠价（元），必须严格小于 officialPrice */
    @DecimalMin(value = "0", message = "优惠价不能为负数")
    private BigDecimal promoPrice;

    /** 优惠条件说明 */
    @Size(max = 255, message = "优惠条件最长 255 字符")
    private String promoCondition;

    /** 主板/存储分档标签（pricingMode=BY_VARIANT 时使用） */
    @Size(max = 64, message = "分档规格最长 64 字符")
    private String variantLabel;

    /** 报价模式：STANDARD / BY_VARIANT / OTHER_DAMAGE */
    @Builder.Default
    private String pricingMode = "STANDARD";

    /** 官方人工费（元） */
    @DecimalMin(value = "0", message = "人工费不能为负数")
    private BigDecimal laborFee;

    /** 报价说明备注 */
    @Size(max = 500, message = "备注最长 500 字符")
    private String priceNote;

    /** 核验状态：已核实 / 官方未列出 / 未核实 */
    @Builder.Default
    private String status = "已核实";
}
