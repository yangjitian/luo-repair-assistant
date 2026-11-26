package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 购买凭证类型枚举。
 * 对应 SQL CHECK: ('INVOICE', 'RECEIVE', 'ACTIVATION', 'PURCHASE', 'ORDER', 'WARRANTY_CARD', 'NONE')
 */
@Getter
public enum ProofType {

    INVOICE("发票"),
    RECEIVE("签收单/收货凭证"),
    ACTIVATION("激活记录/电子保卡"),
    PURCHASE("购买凭证"),
    ORDER("订单截图/购买记录"),
    WARRANTY_CARD("保修卡"),
    NONE("无凭证");

    private final String description;

    ProofType(String description) {
        this.description = description;
    }
}
