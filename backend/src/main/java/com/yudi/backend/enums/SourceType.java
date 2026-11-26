package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 商品档案来源类型枚举（仅指档案来源，不等同于官方回填 check_source 或报价 source_type）。
 * 对应 SQL CHECK: ('NEW', 'SECOND_HAND', 'REFURBISHED')
 */
@Getter
public enum SourceType {

    NEW("一手新品"),
    SECOND_HAND("二手转让"),
    REFURBISHED("官方翻新");

    private final String description;

    SourceType(String description) {
        this.description = description;
    }
}
