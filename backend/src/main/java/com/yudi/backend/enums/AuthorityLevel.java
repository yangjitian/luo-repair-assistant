package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 权威等级（RULES.md §3.3：SMALLINT，不做成字符串枚举，但对外提供中文描述）。
 */
@Getter
public enum AuthorityLevel {

    STATUTORY(1, "法规"),
    BRAND_OFFICIAL(2, "品牌官方"),
    CHANNEL_PROMISE(3, "渠道承诺"),
    OTHER(4, "其他");

    private final int level;
    private final String description;

    AuthorityLevel(int level, String description) {
        this.level = level;
        this.description = description;
    }

    public static String getDescriptionByLevel(Integer level) {
        if (level == null) return "未知";
        for (AuthorityLevel item : values()) {
            if (item.level == level) {
                return item.description;
            }
        }
        return "未知";
    }

    public static boolean isValid(Integer level) {
        if (level == null) return false;
        return level >= 1 && level <= 4;
    }
}
