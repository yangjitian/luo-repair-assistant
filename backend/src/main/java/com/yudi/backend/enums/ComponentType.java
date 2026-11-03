package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 部件类型枚举。
 * 对应 SQL CHECK: ('WHOLE', 'MAINBOARD', 'PANEL', 'BATTERY', 'ADAPTER', 'CHARGING_CASE', 'EARBUD_UNIT')
 */
@Getter
public enum ComponentType {

    WHOLE("整机"),
    MAINBOARD("主板"),
    PANEL("屏幕总成"),
    BATTERY("电池"),
    ADAPTER("电源适配器"),
    CHARGING_CASE("充电盒"),
    EARBUD_UNIT("耳机单元");

    private final String description;

    ComponentType(String description) {
        this.description = description;
    }
}
