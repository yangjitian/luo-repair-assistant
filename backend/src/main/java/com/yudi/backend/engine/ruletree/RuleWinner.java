package com.yudi.backend.engine.ruletree;

import java.time.LocalDate;

/**
 * 分层胜者纯 record。
 *
 * @param authorityLevel 权威等级 (1 法定 / 2 厂商 / 3 附加)
 * @param rule           胜出的规则快照
 * @param expireDate     该层胜者算出的到期日
 * @param periodMonths   该层胜者算出的保修月数（若适用）
 * @param isStatutory    是否为法定层胜者
 * @param note           备注说明
 */
public record RuleWinner(
        Integer authorityLevel,
        RuleSnapshot rule,
        LocalDate expireDate,
        Integer periodMonths,
        boolean isStatutory,
        String note
) {
}
