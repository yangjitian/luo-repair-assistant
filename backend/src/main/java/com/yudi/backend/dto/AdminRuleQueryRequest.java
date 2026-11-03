package com.yudi.backend.dto;

import lombok.Data;

/**
 * 管理员保修规则分页查询入参。
 */
@Data
public class AdminRuleQueryRequest {

    private Integer page = 1;

    private Integer size = 10;

    private String keyword;

    private String categoryCode;

    private Integer authorityLevel;

    private String ruleCode;

    private Boolean published;
}
