package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 规则变更类型枚举。
 * 对应 SQL CHECK: ('POLICY_CHANGE', 'CORRECTION')
 */
@Getter
public enum ChangeType {

    POLICY_CHANGE("政策更迭"),
    CORRECTION("错误更正");

    private final String description;

    ChangeType(String description) {
        this.description = description;
    }
}
