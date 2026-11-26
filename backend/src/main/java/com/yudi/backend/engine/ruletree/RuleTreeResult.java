package com.yudi.backend.engine.ruletree;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 判级引擎输出不可变 Record。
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
        NextAction nextAction,
        List<String> reasonCodes,
        String primaryReasonCode,
        String evidenceGrade
) {
    public RuleTreeResult {
        evidencePackage = evidencePackage == null ? Map.of() : Collections.unmodifiableMap(new LinkedHashMap<>(evidencePackage));
        reasonCodes = reasonCodes == null ? List.of() : List.copyOf(reasonCodes);
    }

    /**
     * 11 参数兼容便捷构造方法（委托至 14 参数主构造）。
     */
    public RuleTreeResult(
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
        this(
                verdictLevel,
                verdictStatus,
                matchedRuleId,
                ruleCode,
                ruleVersionNo,
                calcStartDate,
                calcExpDate,
                appliedWarrantyMonths,
                warrantySource,
                evidencePackage,
                nextAction,
                List.of(),
                null,
                null
        );
    }
}
