package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 红线计算相对关系枚举（redline_calculation.relation）。
 * 对应 SQL CHECK: ('ABOVE', 'BELOW', 'EQUAL')
 */
@Getter
public enum RedlineRelation {

    ABOVE("高于参考线（倾向换新）"),
    BELOW("低于参考线（倾向维修）"),
    EQUAL("持平参考线");

    private final String description;

    RedlineRelation(String description) {
        this.description = description;
    }
}
