package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 红线计算入口来源枚举（redline_calculation.entry_source）。
 * 对应 SQL CHECK: ('DEFAULT', 'SELF_PAID_CONFIRMED')
 */
@Getter
public enum RedlineEntrySource {

    DEFAULT("默认开放入口（L1–L5）"),
    SELF_PAID_CONFIRMED("次要确认入口（L6 显式确认自费）");

    private final String description;

    RedlineEntrySource(String description) {
        this.description = description;
    }
}
