package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 规则撤回原因类型枚举。
 * 对应 SQL CHECK: ('ENTRY_ERROR', 'POLICY_VOID', 'OTHER')
 */
@Getter
public enum WithdrawReason {

    ENTRY_ERROR("录入错误"),
    POLICY_VOID("政策作废"),
    OTHER("其他原因");

    private final String description;

    WithdrawReason(String description) {
        this.description = description;
    }
}
