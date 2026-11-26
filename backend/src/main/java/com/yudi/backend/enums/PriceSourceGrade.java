package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 红线计算价格来源等级枚举（redline_calculation.price_source_grade）。
 * 对应 SQL CHECK: ('OFFICIAL_VERIFIED', 'LIBRARY_ONLY')
 */
@Getter
public enum PriceSourceGrade {

    OFFICIAL_VERIFIED("官方渠道核实价目"),
    LIBRARY_ONLY("价目库公开参考价");

    private final String description;

    PriceSourceGrade(String description) {
        this.description = description;
    }
}
