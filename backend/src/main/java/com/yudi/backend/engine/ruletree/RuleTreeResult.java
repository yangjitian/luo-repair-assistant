package com.yudi.backend.engine.ruletree;

import java.time.LocalDate;
import java.util.Map;

/**
 * 六级判定引擎输出不可变 Record。
 */
public record RuleTreeResult(
        int verdictLevel,
        VerdictStatus verdictStatus,
        Long matchedRuleId,
        String ruleCode,
        Integer ruleVersionNo,
        LocalDate calcStartDate,
        LocalDate calcExpDate,
        Integer appliedWarrantyMonths,
        WarrantySource warrantySource,
        Map<String, Object> evidencePackage,
        NextAction nextAction
) {
    public RuleTreeResult {
        evidencePackage = evidencePackage == null ? Map.of() : Map.copyOf(evidencePackage);
    }
}
