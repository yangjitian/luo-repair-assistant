package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 延保覆盖范围枚举。
 * 对应 SQL CHECK: ('WHOLE', 'COMPONENTS', 'UNKNOWN')
 */
@Getter
public enum CoverageScope {

    WHOLE("整机保修"),
    COMPONENTS("特定部件"),
    UNKNOWN("未知范围");

    private final String description;

    CoverageScope(String description) {
        this.description = description;
    }
}
