package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 销售地区枚举。
 * 对应 SQL CHECK: ('CN_MAINLAND', 'CN_HK', 'CN_MO', 'CN_TW', 'OVERSEAS', 'UNKNOWN')
 */
@Getter
public enum SalesRegion {

    CN_MAINLAND("中国大陆（国行）"),
    CN_HK("中国香港"),
    CN_MO("中国澳门"),
    CN_TW("中国台湾"),
    OVERSEAS("海外地区"),
    UNKNOWN("未知地区");

    private final String description;

    SalesRegion(String description) {
        this.description = description;
    }
}
