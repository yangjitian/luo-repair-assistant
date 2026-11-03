package com.yudi.backend.engine.ruletree;

/**
 * 下一步引导动作不可变 Record。
 * 本轮主类型固定为 "OFFICIAL_LINK"；有延保时附带延保申请引导提示。
 */
public record NextAction(
        String type,
        String hint
) {
    public NextAction(String type) {
        this(type, null);
    }
}
