package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 部件类型枚举。
 * 对应 6 大品牌手机标准部件分类与字典映射。
 */
@Getter
public enum ComponentType {

    WHOLE("整机", true),
    MAINBOARD("主板", true),
    PANEL("屏幕总成", true),
    BATTERY("电池", false),
    CAMERA("摄像头模组", false),
    SPEAKER("受话器/扬声器", false),
    CHARGING_PORT("充电接口/尾插", false),
    BACK_COVER("后盖/电池盖", false),
    HOUSING("中框/机身结构", false),
    SENSOR("传感器/识别模组", false),
    ADAPTER("电源适配器", false),
    CHARGING_CASE("充电盒", false),
    EARBUD_UNIT("耳机单元", false);

    private final String description;
    private final boolean fallbackToWhole;

    ComponentType(String description, boolean fallbackToWhole) {
        this.description = description;
        this.fallbackToWhole = fallbackToWhole;
    }
}
