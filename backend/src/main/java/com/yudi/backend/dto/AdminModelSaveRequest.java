package com.yudi.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 管理端新增/编辑手机机型及备件报价请求体。
 */
@Data
public class AdminModelSaveRequest {

    @Size(max = 64, message = "机型编码最长 64 字符")
    private String modelId;

    @NotBlank(message = "品牌不能为空")
    @Size(max = 32, message = "品牌标识最长 32 字符")
    private String brand;

    @Size(max = 32, message = "服务主体品牌最长 32 字符")
    private String serviceBrand;

    @Size(max = 32, message = "子品牌最长 32 字符")
    private String subBrand;

    @Size(max = 64, message = "系列名称最长 64 字符")
    private String series;

    @NotBlank(message = "标准型号名称不能为空")
    @Size(max = 128, message = "型号名称最长 128 字符")
    private String modelName;

    private LocalDate releaseDate;

    @DecimalMin(value = "0", message = "首发指导价不能为负数")
    private BigDecimal launchPrice;

    @DecimalMin(value = "0", message = "参考残值不能为负数")
    private BigDecimal resaleValue;

    private List<BigDecimal> resaleValueRange;

    /** 机身形态：bar / foldable */
    private String formFactor = "bar";

    private Boolean osSupported = true;

    /** P0 / P1 / P2 */
    private String tier = "P1";

    private Boolean verified = true;

    /** ACTIVE / INACTIVE */
    private String status = "ACTIVE";

    @Size(max = 512, message = "来源链接最长 512 字符")
    private String sourceUrl;

    /** 别名列表 */
    private List<String> aliases;

    /** 备件报价明细 */
    @Valid
    private List<AdminPartPriceDTO> prices;

    /** 一键建档来源的未命中队列 ID（可选） */
    private Long unmatchedQueueId;
}
