package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 购买渠道枚举。
 * 对应 SQL CHECK: ('OFFICIAL', 'AUTH_STORE', 'THIRD_PARTY', 'OVERSEAS', 'SECOND_HAND')
 */
@Getter
public enum PurchaseChannel {

    OFFICIAL("官方渠道"),
    AUTH_STORE("授权专卖店"),
    THIRD_PARTY("电商第三方"),
    OVERSEAS("海外代购"),
    SECOND_HAND("二手转让");

    private final String description;

    PurchaseChannel(String description) {
        this.description = description;
    }
}
