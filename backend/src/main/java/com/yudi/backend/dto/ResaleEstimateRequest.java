package com.yudi.backend.dto;

import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 轻量实时机型残值与物损折减预估请求体。
 */
@Data
public class ResaleEstimateRequest {

    /** 机型唯一编码（优先），如 apple_iphone15pro */
    private String modelId;

    /** 品牌名称（可选，配合 modelExact 使用） */
    private String brandName;

    /** 机型商业名称或简称（可选） */
    private String modelExact;

    /** 保修起算日 / 购机日期（可选，影响机龄折旧） */
    private LocalDate startDate;

    /** 评估基准日（可选，默认服务端今天） */
    private LocalDate reportDate;

    /** 当前勾选的故障与物损项列表（允许为空，空时返回完好基线残值） */
    private List<FaultItemRequest> faultItems;
}
