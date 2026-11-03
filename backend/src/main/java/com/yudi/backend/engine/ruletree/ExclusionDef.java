package com.yudi.backend.engine.ruletree;

/**
 * 规则快照中的免责排除条件定义。
 *
 * <p>字段名与 {@code warranty_rule_exclusion.exclusion_code / exclusion_label} 及
 * {@code RuleExclusionVO} 保持一致，避免同一个概念在不同层出现两套名字。
 * {@code exclusionCode} 同时也是核验时事实确认单的键。
 */
public record ExclusionDef(
        String exclusionCode,
        String exclusionLabel
) {}
