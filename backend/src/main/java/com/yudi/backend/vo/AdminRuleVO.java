package com.yudi.backend.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 管理员规则列表出参。
 */
@Data
public class AdminRuleVO {

    private Long id;

    private String ruleCode;

    private Integer versionNo;

    private String brandName;

    private String categoryCode;

    private Integer authorityLevel;

    private LocalDate effectiveStartDate;

    private LocalDate effectiveEndDate;

    private String fulfillmentMode;

    private String sourceUrl;

    private Boolean isPublished;

    private LocalDateTime publishedAt;

    /**
     * 该行是否已被同一 ruleCode 的更高版本收口（即存在同编码、且比当前生效晚的后继版本）。
     */
    private Boolean legacy;

    private Integer rowVersion;

    private LocalDateTime updatedAt;
}
