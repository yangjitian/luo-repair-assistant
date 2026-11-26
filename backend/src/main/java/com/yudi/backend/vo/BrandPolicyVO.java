package com.yudi.backend.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 品牌政策与官方服务通道视图 VO。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class BrandPolicyVO {

    private Long id;
    private String brand;
    private String brandCn;
    private List<String> subBrands;
    private Integer baseWarrantyDays;
    private String warrantyStartRule;
    private Boolean allowNoInvoice;
    private String noInvoiceRule;
    private Boolean laborIncluded;
    private Map<String, Object> laborFeeByPart;
    private Map<String, Object> careServiceRules;
    private String warrantyQueryUrl;
    private String serviceCenterUrl;
    private String sparePartPriceUrl;
    private String officialSupportPhone;
    private String status;
    private Long updatedBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
