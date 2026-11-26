package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 用户自填报价来源类型枚举（user_quote.source_type）。
 * 对应 SQL CHECK: ('OFFICIAL', 'THIRD_PARTY', 'OTHER')
 */
@Getter
public enum QuoteSourceType {

    OFFICIAL("品牌官方售后"),
    THIRD_PARTY("第三方维修店"),
    OTHER("其他来源");

    private final String description;

    QuoteSourceType(String description) {
        this.description = description;
    }
}
