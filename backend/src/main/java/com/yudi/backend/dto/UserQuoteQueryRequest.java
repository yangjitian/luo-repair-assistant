package com.yudi.backend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 用户自填报价分页查询请求 DTO。
 */
@Data
public class UserQuoteQueryRequest {

    /**
     * 关联的核验记录 ID
     */
    @NotNull(message = "核验记录 ID 不能为空")
    private Long recordId;

    private Integer pageNum = 1;

    private Integer pageSize = 10;
}
