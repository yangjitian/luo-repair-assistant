package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 免责排除条件作用范围枚举（exclusion_dict.scope）。
 * 对应 SQL CHECK: ('WHOLE', 'COMPONENT')
 */
@Getter
public enum ExclusionScope {

    WHOLE("整机级（单次核验只问一次）"),
    COMPONENT("部件级（按部件逐一询问）");

    private final String description;

    ExclusionScope(String description) {
        this.description = description;
    }
}
