package com.yudi.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 资产档案分页查询请求。
 */
@Data
public class AssetQueryRequest {

    @Min(value = 1, message = "页码必须大于等于 1")
    private long page = 1;

    @Min(value = 1, message = "每页条数必须大于等于 1")
    @Max(value = 50, message = "每页条数不能超过 50")
    private long size = 10;

    /** 关键词（模糊匹配品牌/系列/型号） */
    private String keyword;

    /** 品类编码筛选 */
    private String categoryCode;

    /** 服务状态筛选 */
    private String serviceStatus;
}
