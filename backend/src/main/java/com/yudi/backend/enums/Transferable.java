package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 规则转让性枚举。
 * 对应 SQL CHECK: ('YES', 'NO', 'UNVERIFIED')
 */
@Getter
public enum Transferable {

    YES("支持转让"),
    NO("不支持转让"),
    UNVERIFIED("未核实");

    private final String description;

    Transferable(String description) {
        this.description = description;
    }
}
