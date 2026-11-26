package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 规则期限单位枚举。
 * 对应 SQL CHECK: ('MONTH', 'DAY')
 */
@Getter
public enum PeriodUnit {

    MONTH("月"),
    DAY("天");

    private final String description;

    PeriodUnit(String description) {
        this.description = description;
    }
}
