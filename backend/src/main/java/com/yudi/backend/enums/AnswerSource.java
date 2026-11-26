package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 排除事实答案来源标记枚举。
 */
@Getter
public enum AnswerSource {

    NEW("本次新填"),
    CARRIED_CONFIRMED("沿用历史并确认"),
    CARRIED_MODIFIED("沿用历史并修改");

    private final String description;

    AnswerSource(String description) {
        this.description = description;
    }
}
