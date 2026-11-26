package com.yudi.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.util.List;
import java.util.Map;

/**
 * 管理端新增/编辑品牌政策与官方通道请求体。
 */
@Data
public class AdminBrandSaveRequest {

    @NotBlank(message = "品牌英文标识不能为空")
    @Size(max = 32, message = "品牌标识最长 32 字符")
    private String brand;

    @NotBlank(message = "品牌中文名称不能为空")
    @Size(max = 64, message = "品牌名称最长 64 字符")
    private String brandCn;

    private List<String> subBrands;

    @Min(value = 0, message = "基础质保天数不能小于 0")
    @Max(value = 3650, message = "基础质保天数不能超过 3650")
    private Integer baseWarrantyDays = 365;

    private String warrantyStartRule = "INVOICE_FIRST";

    private Boolean allowNoInvoice = true;

    private String noInvoiceRule = "MANUFACTURE_DATE_PLUS_90_DAYS";

    private Boolean laborIncluded = false;

    private Map<String, Object> laborFeeByPart;

    private Map<String, Object> careServiceRules;

    @Size(max = 512, message = "链接最长 512 字符")
    private String warrantyQueryUrl;

    @Size(max = 512, message = "链接最长 512 字符")
    private String serviceCenterUrl;

    @Size(max = 512, message = "链接最长 512 字符")
    private String sparePartPriceUrl;

    @Size(max = 64, message = "客服热线最长 64 字符")
    private String officialSupportPhone;

    private String status = "ACTIVE";
}
