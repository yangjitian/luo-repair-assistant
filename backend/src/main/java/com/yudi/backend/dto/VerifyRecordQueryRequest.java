package com.yudi.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

/**
 * 保修核验记录分页查询请求。
 */
@Data
public class VerifyRecordQueryRequest {

    private Long assetId;

    @Min(value = 1, message = "页码必须大于等于 1")
    private Long page = 1L;

    @Min(value = 1, message = "每页大小最小为 1")
    @Max(value = 50, message = "每页大小最大为 50")
    private Long size = 10L;
}
