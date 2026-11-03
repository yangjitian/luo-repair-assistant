package com.yudi.backend.engine.ruletree;

import com.yudi.backend.enums.ComponentType;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 六级判定引擎输入不可变 Record。
 */
public record RuleTreeInput(
        String brandName,
        String categoryCode,
        String modelExact,
        String purchaseChannel,
        LocalDate purchaseDate,
        LocalDate receiveDate,
        LocalDate invoiceDate,
        ComponentType faultComponent,
        LocalDate reportDate,
        Map<String, FactAnswer> factAnswers,
        List<ComponentOverride> componentOverrides,
        List<RuleSnapshot> candidateRules,
        boolean hasExtendedWarranty
) {
    public RuleTreeInput {
        factAnswers = factAnswers == null ? Map.of() : Map.copyOf(factAnswers);
        componentOverrides = componentOverrides == null ? List.of() : List.copyOf(componentOverrides);
        candidateRules = candidateRules == null ? List.of() : List.copyOf(candidateRules);
    }
}
