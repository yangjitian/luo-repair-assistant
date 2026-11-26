package com.yudi.backend.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * 资产档案更新请求（覆盖可编辑字段）。
 */
@Data
public class AssetUpdateRequest {

    @NotBlank(message = "品类编码不能为空")
    @Size(max = 32, message = "品类编码不能超过 32 个字符")
    private String categoryCode;

    @NotBlank(message = "请输入品牌")
    @Size(max = 64, message = "品牌名称不能超过 64 个字符")
    private String brandName;

    @Size(max = 32, message = "子品牌不能超过 32 个字符")
    private String subBrand;

    @Size(max = 64, message = "机型ID不能超过 64 个字符")
    private String modelId;

    @Size(max = 64, message = "系列名称不能超过 64 个字符")
    private String seriesName;

    @Size(max = 128, message = "型号不能超过 128 个字符")
    private String modelExact;

    @Size(max = 32, message = "序列号掩码不能超过 32 个字符")
    private String serialNoMask;

    @Pattern(regexp = "^(OFFICIAL|AUTH_STORE|THIRD_PARTY|OVERSEAS|SECOND_HAND)?$", message = "购买渠道不合法")
    private String purchaseChannel;

    private LocalDate purchaseDate;

    private LocalDate receiveDate;

    private LocalDate invoiceDate;

    private LocalDate activationDate;

    @Pattern(regexp = "^(CN_MAINLAND|CN_HK|CN_MO|CN_TW|OVERSEAS|UNKNOWN)?$", message = "销售地区不合法")
    private String salesRegion;

    @Pattern(regexp = "^(INVOICE|RECEIVE|ACTIVATION|PURCHASE|ORDER|WARRANTY_CARD|NONE)?$", message = "凭证类型不合法")
    private String proofType;

    @Size(max = 128, message = "凭证号不能超过 128 个字符")
    private String proofRef;

    @Pattern(regexp = "^(NEW|SECOND_HAND|REFURBISHED)?$", message = "档案来源类型不合法")
    private String sourceType;

    /** 维修史：FALSE 无私拆（默认）/ TRUE 有私拆或第三方维修 */
    private Boolean unauthorizedRepair;

    @DecimalMin(value = "0.00", message = "实付金额不能为负数")
    private BigDecimal paidAmount;

    @DecimalMin(value = "0.00", message = "新品参考价不能为负数")
    private BigDecimal currentRefPrice;

    @Pattern(regexp = "^(NORMAL|FAULTY|INQUIRING|SOLD|SCRAPPED)?$", message = "服务状态不合法")
    private String serviceStatus;

    private String remark;
}
