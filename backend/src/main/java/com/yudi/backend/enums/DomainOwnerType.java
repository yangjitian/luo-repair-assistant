package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 官方来源域名所有者类型枚举（official_source_domain.owner_type）。
 * 对应 SQL CHECK: ('BRAND_OFFICIAL', 'GOVERNMENT', 'OFFICIAL_RETAILER')
 */
@Getter
public enum DomainOwnerType {

    BRAND_OFFICIAL("品牌官方网站"),
    GOVERNMENT("政府/法规主管机构"),
    OFFICIAL_RETAILER("官方授权零售渠道");

    private final String description;

    DomainOwnerType(String description) {
        this.description = description;
    }
}
