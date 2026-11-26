package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 保修起算日优先级数据源：INVOICE 开票日 / RECEIVE 签收日 / PURCHASE 购买日 / ACTIVATION 激活日。
 */
@Getter
public enum StartDateSource {

    INVOICE("开票日"),
    RECEIVE("签收日"),
    PURCHASE("购买日"),
    ACTIVATION("激活日");

    private final String description;

    StartDateSource(String description) {
        this.description = description;
    }
}
