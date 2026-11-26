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
        boolean hasExtendedWarranty,
        LocalDate activationDate,
        String salesRegion,
        String sourceType,
        String brandNorm,
        String categoryParentCode,
        Boolean categoryHasChildren,
        String proofType,
        OfficialBackfill officialBackfill,
        List<ExtendedWarrantyItem> extendedWarranties,
        LogicParams logicParams,
        String rawFaultComponent
) {
    public RuleTreeInput {
        factAnswers = factAnswers == null ? Map.of() : Map.copyOf(factAnswers);
        componentOverrides = componentOverrides == null ? List.of() : List.copyOf(componentOverrides);
        candidateRules = candidateRules == null ? List.of() : List.copyOf(candidateRules);
        extendedWarranties = extendedWarranties == null ? List.of() : List.copyOf(extendedWarranties);
        if (logicParams == null) {
            logicParams = LogicParams.defaultParams();
        }
        if (rawFaultComponent == null && faultComponent != null) {
            rawFaultComponent = faultComponent.name();
        }
    }

    /**
     * 23 参数便捷构造（不传 rawFaultComponent）。
     */
    public RuleTreeInput(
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
            boolean hasExtendedWarranty,
            LocalDate activationDate,
            String salesRegion,
            String sourceType,
            String brandNorm,
            String categoryParentCode,
            Boolean categoryHasChildren,
            String proofType,
            OfficialBackfill officialBackfill,
            List<ExtendedWarrantyItem> extendedWarranties,
            LogicParams logicParams
    ) {
        this(
                brandName,
                categoryCode,
                modelExact,
                purchaseChannel,
                purchaseDate,
                receiveDate,
                invoiceDate,
                faultComponent,
                reportDate,
                factAnswers,
                componentOverrides,
                candidateRules,
                hasExtendedWarranty,
                activationDate,
                salesRegion,
                sourceType,
                brandNorm,
                categoryParentCode,
                categoryHasChildren,
                proofType,
                officialBackfill,
                extendedWarranties,
                logicParams,
                faultComponent != null ? faultComponent.name() : null
        );
    }

    /**
     * 兼容既有 13 参数便捷构造（三处生产调用与既有单测夹具继续无缝编译）。
     */
    public RuleTreeInput(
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
        this(
                brandName,
                categoryCode,
                modelExact,
                purchaseChannel,
                purchaseDate,
                receiveDate,
                invoiceDate,
                faultComponent,
                reportDate,
                factAnswers,
                componentOverrides,
                candidateRules,
                hasExtendedWarranty,
                null,
                null,
                null,
                null,
                null,
                false,
                null,
                null,
                List.of(),
                LogicParams.defaultParams(),
                faultComponent != null ? faultComponent.name() : null
        );
    }
}
