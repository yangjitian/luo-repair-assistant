package com.yudi.backend.engine.ruletree;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 规则选取与冲突消解结果不可变 Record。
 * <p>
 * 供 {@link RuleTreeEngine#evaluate(RuleTreeInput)} 与事实确认单题目查询共用，
 * 避免在 Service 复制候选过滤与冲突消解逻辑。
 */
public record RuleResolution(
        RuleSnapshot matchedRule,               // 冲突或无候选时为 null（兼容基础层主胜者）
        List<Map<String, Object>> conflicts,    // 同级冲突明细
        LocalDate applicableDate,
        String applicableDateSource,
        int prefilteredCount,                   // 传入候选数
        int matchedCount,                       // 过滤后候选数
        List<RuleWinner> winners                // 分层胜者集合
) {
    public RuleResolution {
        conflicts = conflicts == null ? List.of() : List.copyOf(conflicts);
        winners = winners == null ? List.of() : List.copyOf(winners);
    }

    /**
     * 兼容既有 6 参数构造函数。
     */
    public RuleResolution(
            RuleSnapshot matchedRule,
            List<Map<String, Object>> conflicts,
            LocalDate applicableDate,
            String applicableDateSource,
            int prefilteredCount,
            int matchedCount
    ) {
        this(matchedRule, conflicts, applicableDate, applicableDateSource, prefilteredCount, matchedCount, List.of());
    }

    public boolean hasConflict() {
        return conflicts != null && !conflicts.isEmpty();
    }
}
