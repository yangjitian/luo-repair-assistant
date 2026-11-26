package com.yudi.backend.engine.ruletree;

import com.yudi.backend.enums.StartDateSource;

import java.time.LocalDate;
import java.util.List;

/**
 * 引擎专用的规则不可变快照（纯算法层使用，解耦 Entity）。
 */
public record RuleSnapshot(
        Long ruleId,
        String ruleCode,
        Integer versionNo,
        String brandName,
        String categoryCode,
        List<String> applicableModels,
        List<String> applicableChannels,
        int authorityLevel,
        LocalDate effectiveStartDate,
        LocalDate effectiveEndDate,
        List<StartDateSource> startDatePriority,
        List<ComponentMonths> componentMonths,
        List<ExclusionDef> exclusions,
        String sourceUrl,
        String fulfillmentMode,
        List<String> applicableRegions,
        LocalDate verifiedOn,
        String transferable,
        String categoryParentCode
) {
    public RuleSnapshot {
        applicableModels = applicableModels == null ? List.of() : List.copyOf(applicableModels);
        applicableChannels = applicableChannels == null ? List.of() : List.copyOf(applicableChannels);
        startDatePriority = startDatePriority == null ? List.of() : List.copyOf(startDatePriority);
        componentMonths = componentMonths == null ? List.of() : List.copyOf(componentMonths);
        exclusions = exclusions == null ? List.of() : List.copyOf(exclusions);
        applicableRegions = applicableRegions == null ? List.of() : List.copyOf(applicableRegions);
    }

    /**
     * 兼容既有 15 参数构造函数。
     */
    public RuleSnapshot(
            Long ruleId,
            String ruleCode,
            Integer versionNo,
            String brandName,
            String categoryCode,
            List<String> applicableModels,
            List<String> applicableChannels,
            int authorityLevel,
            LocalDate effectiveStartDate,
            LocalDate effectiveEndDate,
            List<StartDateSource> startDatePriority,
            List<ComponentMonths> componentMonths,
            List<ExclusionDef> exclusions,
            String sourceUrl,
            String fulfillmentMode
    ) {
        this(
                ruleId,
                ruleCode,
                versionNo,
                brandName,
                categoryCode,
                applicableModels,
                applicableChannels,
                authorityLevel,
                effectiveStartDate,
                effectiveEndDate,
                startDatePriority,
                componentMonths,
                exclusions,
                sourceUrl,
                fulfillmentMode,
                List.of(),
                null,
                null,
                null
        );
    }

    /**
     * 便捷构造函数，省略 brandName 与 categoryCode。
     */
    public RuleSnapshot(
            Long ruleId,
            String ruleCode,
            Integer versionNo,
            List<String> applicableModels,
            List<String> applicableChannels,
            int authorityLevel,
            LocalDate effectiveStartDate,
            LocalDate effectiveEndDate,
            List<StartDateSource> startDatePriority,
            List<ComponentMonths> componentMonths,
            List<ExclusionDef> exclusions,
            String sourceUrl,
            String fulfillmentMode
    ) {
        this(
                ruleId,
                ruleCode,
                versionNo,
                null,
                null,
                applicableModels,
                applicableChannels,
                authorityLevel,
                effectiveStartDate,
                effectiveEndDate,
                startDatePriority,
                componentMonths,
                exclusions,
                sourceUrl,
                fulfillmentMode
        );
    }
}
