package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 档案服务状态枚举。
 * 对应 SQL CHECK: ('NORMAL', 'FAULTY', 'INQUIRING', 'SOLD', 'SCRAPPED')
 */
@Getter
public enum ServiceStatus {

    NORMAL("正常使用"),
    FAULTY("出现故障"),
    INQUIRING("维修询价中"),
    SOLD("已转让"),
    SCRAPPED("已报废");

    private final String description;

    ServiceStatus(String description) {
        this.description = description;
    }
}
