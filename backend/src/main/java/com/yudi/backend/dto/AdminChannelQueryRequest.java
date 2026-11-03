package com.yudi.backend.dto;

import lombok.Data;

/**
 * 管理员官方渠道分页查询入参。
 */
@Data
public class AdminChannelQueryRequest {

    private Integer page = 1;

    private Integer size = 10;

    private String keyword;

    private String categoryCode;
}
