package com.yudi.backend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 红线计算记录分页查询请求 DTO。
 */
@Data
public class RedlineCalculationQueryRequest {

    /**
     * 关联的核验记录 ID
     */
    @NotNull(message = "核验记录 ID 不能为空")
    private Long recordId;

    private Integer pageNum = 1;

    private Integer pageSize = 10;
}
