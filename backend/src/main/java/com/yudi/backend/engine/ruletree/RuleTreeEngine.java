package com.yudi.backend.engine.ruletree;

import cn.hutool.core.util.StrUtil;
import com.yudi.backend.enums.ComponentType;
import com.yudi.backend.enums.StartDateSource;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 确定性六级保修核验引擎（纯算法层）。
 * <p>
 * 遵循 RULES.md §5.7 纯净性硬约束：
 * <ul>
 *     <li>零 Spring 依赖、零 MyBatis 依赖、零 IO / 网络调用；</li>
 *     <li>禁止调用 {@link LocalDate#now()}，申报日必须由调用方传入；</li>
 *     <li>输入输出完全使用不可变 Record，同输入必得同输出，无任何可变静态状态。</li>
 * </ul>
 */
public class RuleTreeEngine {

    /**
     * 规则选取与冲突消解（纯函数）。
     * <p>
     * 供 {@link #evaluate(RuleTreeInput)} 与事实确认单题目查询共用，
     * 避免在 Service 复制候选过滤与冲突消解逻辑。
     *
     * @param input 引擎输入 Record
     * @return 规则选取结果 Record
     */
    public RuleResolution resolveRule(RuleTreeInput input) {
        Objects.requireNonNull(input, "RuleTreeInput 不能为空");

        // 1. 确定适用日（用于政策版本选取，RULES §5.5：固定取 purchase -> receive -> invoice）
        LocalDate applicableDate = null;
        String applicableDateSource = null;
        if (input.purchaseDate() != null) {
            applicableDate = input.purchaseDate();
            applicableDateSource = "PURCHASE";
        } else if (input.receiveDate() != null) {
            applicableDate = input.receiveDate();
            applicableDateSource = "RECEIVE";
        } else if (input.invoiceDate() != null) {
            applicableDate = input.invoiceDate();
            applicableDateSource = "INVOICE";
        }

        int prefilteredCount = input.candidateRules() != null ? input.candidateRules().size() : 0;

        // 2. 候选规则过滤（品牌归一化、品类、适用区间、型号、渠道）
        List<RuleSnapshot> matchedCandidates = filterCandidates(input, applicableDate);
        int matchedCount = matchedCandidates.size();

        // 3. 冲突消解（按 authorityLevel 升序选最高权威）
        ConflictResolution resolution = resolveConflict(matchedCandidates);

        return new RuleResolution(
                resolution.matchedRule(),
                resolution.conflicts(),
                applicableDate,
                applicableDateSource,
                prefilteredCount,
                matchedCount
        );
    }

    public RuleTreeResult evaluate(RuleTreeInput input) {
        Objects.requireNonNull(input, "RuleTreeInput 不能为空");
        Objects.requireNonNull(input.reportDate(), "reportDate 不能为空");

        // 复用公共规则选取逻辑
        RuleResolution resolution = resolveRule(input);
        NextAction nextAction = buildNextAction(input);

        // 如果存在同级未消解的规则冲突 -> 第 5 级（MANUAL_VERIFY）
        if (resolution.hasConflict()) {
            Map<String, Object> evidence = buildConflictEvidence(input, resolution);
            return new RuleTreeResult(
                    5,
                    VerdictStatus.MANUAL_VERIFY,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    evidence,
                    nextAction
            );
        }

        RuleSnapshot matchedRule = resolution.matchedRule();

        // 检查用户是否有针对当前故障部件的手填覆盖意图
        ComponentOverride userOverride = findComponentOverride(input);
        boolean hasEffectiveUserOverride = userOverride != null
                && (userOverride.customExpiryDate() != null || userOverride.warrantyMonths() != null);

        // 查找规则部件行与整机行
        ComponentMonths matchedComponentLine = null;
        ComponentMonths matchedWholeLine = null;
        if (matchedRule != null) {
            matchedComponentLine = findComponentMonths(matchedRule, input.faultComponent());
            matchedWholeLine = findComponentMonths(matchedRule, ComponentType.WHOLE);
        }

        // 第 1 级检查：未检索到适用规则，或该规则既无故障部件行也无 WHOLE 行且用户未手填
        if (matchedRule == null || (matchedComponentLine == null && matchedWholeLine == null && !hasEffectiveUserOverride)) {
            Map<String, Object> evidence = buildEvidence(
                    input,
                    resolution,
                    matchedRule,
                    null,
                    null,
                    null,
                    null,
                    null,
                    false
            );
            return new RuleTreeResult(
                    1,
                    VerdictStatus.MANUAL_VERIFY,
                    matchedRule != null ? matchedRule.ruleId() : null,
                    matchedRule != null ? matchedRule.ruleCode() : null,
                    matchedRule != null ? matchedRule.versionNo() : null,
                    null,
                    null,
                    null,
                    null,
                    evidence,
                    nextAction
            );
        }

        // 第 2 级检查：任一本规则定义过的排除条件为 TRUE（必须先于第 3、4 级）
        boolean hasTrueExclusion = matchedRule.exclusions().stream()
                .anyMatch(e -> input.factAnswers().get(e.exclusionCode()) == FactAnswer.TRUE);
        if (hasTrueExclusion) {
            Map<String, Object> evidence = buildEvidence(
                    input,
                    resolution,
                    matchedRule,
                    null,
                    null,
                    null,
                    null,
                    null,
                    false
            );
            return new RuleTreeResult(
                    2,
                    VerdictStatus.PRELIM_INELIGIBLE,
                    matchedRule.ruleId(),
                    matchedRule.ruleCode(),
                    matchedRule.versionNo(),
                    null,
                    null,
                    null,
                    null,
                    evidence,
                    nextAction
            );
        }

        // 计算起算日（按命中规则的 startDatePriority 顺序取第一个非空日期，RULES §5.1）
        StartDateDetermination startDateDet = determineStartDate(matchedRule, input);

        // 第 3 级检查：起算日缺失（全空）。若用户手填了 customExpiryDate 则无需起算日推算
        boolean hasCustomExpiry = userOverride != null && userOverride.customExpiryDate() != null;
        if (startDateDet.startDate() == null && !hasCustomExpiry) {
            Map<String, Object> evidence = buildEvidence(
                    input,
                    resolution,
                    matchedRule,
                    null,
                    null,
                    null,
                    null,
                    null,
                    false
            );
            return new RuleTreeResult(
                    3,
                    VerdictStatus.INSUFFICIENT_INFO,
                    matchedRule.ruleId(),
                    matchedRule.ruleCode(),
                    matchedRule.versionNo(),
                    null,
                    null,
                    null,
                    null,
                    evidence,
                    nextAction
            );
        }

        LocalDate startDate = startDateDet.startDate();

        // 计算保修期限与到期日（RULES §5.5：用户到期日 -> 用户月数 -> 部件行 -> WHOLE 行）
        WarrantyPeriodDetermination periodDet = determineWarrantyPeriod(
                userOverride,
                matchedComponentLine,
                matchedWholeLine,
                startDate
        );

        // 第 4 级检查：该部件月数为 0（不保障该部件），或申报日晚于到期日（已过保）
        if (periodDet.appliedMonths() != null && periodDet.appliedMonths() == 0) {
            // 部件月数为 0 直接判定第 4 级，calcExpDate 不参与推算
            Map<String, Object> evidence = buildEvidence(
                    input,
                    resolution,
                    matchedRule,
                    startDate,
                    startDateDet.source(),
                    null,
                    0,
                    periodDet.warrantySource(),
                    periodDet.fallbackToWhole()
            );
            return new RuleTreeResult(
                    4,
                    VerdictStatus.PRELIM_INELIGIBLE,
                    matchedRule.ruleId(),
                    matchedRule.ruleCode(),
                    matchedRule.versionNo(),
                    startDate,
                    null,
                    0,
                    periodDet.warrantySource(),
                    evidence,
                    nextAction
            );
        }

        if (periodDet.expDate() != null && input.reportDate().isAfter(periodDet.expDate())) {
            Map<String, Object> evidence = buildEvidence(
                    input,
                    resolution,
                    matchedRule,
                    startDate,
                    startDateDet.source(),
                    periodDet.expDate(),
                    periodDet.appliedMonths(),
                    periodDet.warrantySource(),
                    periodDet.fallbackToWhole()
            );
            return new RuleTreeResult(
                    4,
                    VerdictStatus.PRELIM_INELIGIBLE,
                    matchedRule.ruleId(),
                    matchedRule.ruleCode(),
                    matchedRule.versionNo(),
                    startDate,
                    periodDet.expDate(),
                    periodDet.appliedMonths(),
                    periodDet.warrantySource(),
                    evidence,
                    nextAction
            );
        }

        // 第 5 级检查：存在 UNKNOWN 或未作答的排除条件（RULES §5.4：未答按 UNKNOWN 判定）
        boolean hasUnknownExclusion = matchedRule.exclusions().stream().anyMatch(e -> {
            FactAnswer ans = input.factAnswers().get(e.exclusionCode());
            return ans == null || ans == FactAnswer.UNKNOWN;
        });

        if (hasUnknownExclusion) {
            Map<String, Object> evidence = buildEvidence(
                    input,
                    resolution,
                    matchedRule,
                    startDate,
                    startDateDet.source(),
                    periodDet.expDate(),
                    periodDet.appliedMonths(),
                    periodDet.warrantySource(),
                    periodDet.fallbackToWhole()
            );
            return new RuleTreeResult(
                    5,
                    VerdictStatus.MANUAL_VERIFY,
                    matchedRule.ruleId(),
                    matchedRule.ruleCode(),
                    matchedRule.versionNo(),
                    startDate,
                    periodDet.expDate(),
                    periodDet.appliedMonths(),
                    periodDet.warrantySource(),
                    evidence,
                    nextAction
            );
        }

        // 第 6 级：全部正常且在保
        Map<String, Object> evidence = buildEvidence(
                input,
                resolution,
                matchedRule,
                startDate,
                startDateDet.source(),
                periodDet.expDate(),
                periodDet.appliedMonths(),
                periodDet.warrantySource(),
                periodDet.fallbackToWhole()
        );
        return new RuleTreeResult(
                6,
                VerdictStatus.PRELIM_ELIGIBLE,
                matchedRule.ruleId(),
                matchedRule.ruleCode(),
                matchedRule.versionNo(),
                startDate,
                periodDet.expDate(),
                periodDet.appliedMonths(),
                periodDet.warrantySource(),
                evidence,
                nextAction
        );
    }

    private NextAction buildNextAction(RuleTreeInput input) {
        return new NextAction("OFFICIAL_LINK", input.hasExtendedWarranty() ? "该设备录有有效延保，若官方保修失效可尝试申请延保服务" : null);
    }

    private List<RuleSnapshot> filterCandidates(RuleTreeInput input, LocalDate applicableDate) {
        if (input.candidateRules() == null || input.candidateRules().isEmpty()) {
            return Collections.emptyList();
        }

        List<RuleSnapshot> result = new ArrayList<>();
        String inputBrandNorm = normalize(input.brandName());
        String inputModelNorm = normalize(input.modelExact());

        for (RuleSnapshot rule : input.candidateRules()) {
            // 品牌归一化比较
            if (rule.brandName() != null && StrUtil.isNotBlank(inputBrandNorm)) {
                if (!normalize(rule.brandName()).equals(inputBrandNorm)) {
                    continue;
                }
            }
            // 品类精确比较
            if (rule.categoryCode() != null && StrUtil.isNotBlank(input.categoryCode())) {
                if (!rule.categoryCode().trim().equals(input.categoryCode().trim())) {
                    continue;
                }
            }
            // 适用日区间过滤（仅当有适用日时校验区间；全空时不按区间判掉规则，交给后续第3级起算日缺失）
            if (applicableDate != null) {
                if (rule.effectiveStartDate() != null && applicableDate.isBefore(rule.effectiveStartDate())) {
                    continue;
                }
                if (rule.effectiveEndDate() != null && applicableDate.isAfter(rule.effectiveEndDate())) {
                    continue;
                }
            }
            // 适用型号过滤（非空时必须包含档案型号；档案型号为空时不参与过滤）
            if (rule.applicableModels() != null && !rule.applicableModels().isEmpty() && StrUtil.isNotBlank(inputModelNorm)) {
                boolean modelMatched = rule.applicableModels().stream()
                        .anyMatch(m -> normalize(m).equals(inputModelNorm));
                if (!modelMatched) {
                    continue;
                }
            }
            // 适用渠道过滤（非空时必须包含档案渠道；档案渠道为空时不参与过滤）
            if (rule.applicableChannels() != null && !rule.applicableChannels().isEmpty() && StrUtil.isNotBlank(input.purchaseChannel())) {
                boolean channelMatched = rule.applicableChannels().stream()
                        .anyMatch(c -> c.trim().equalsIgnoreCase(input.purchaseChannel().trim()));
                if (!channelMatched) {
                    continue;
                }
            }

            result.add(rule);
        }

        return result;
    }

    private ConflictResolution resolveConflict(List<RuleSnapshot> candidates) {
        if (candidates.isEmpty()) {
            return new ConflictResolution(null, Collections.emptyList());
        }

        // 找最小 authorityLevel（1 权威最高）
        int minLevel = candidates.stream().mapToInt(RuleSnapshot::authorityLevel).min().orElse(4);
        List<RuleSnapshot> highestAuthRules = candidates.stream()
                .filter(r -> r.authorityLevel() == minLevel)
                .toList();

        if (highestAuthRules.size() > 1) {
            List<Map<String, Object>> conflictItems = highestAuthRules.stream().map(r -> {
                Map<String, Object> map = new LinkedHashMap<>();
                map.put("ruleCode", r.ruleCode());
                map.put("versionNo", r.versionNo());
                map.put("start", r.effectiveStartDate() != null ? r.effectiveStartDate().toString() : null);
                map.put("end", r.effectiveEndDate() != null ? r.effectiveEndDate().toString() : null);
                return map;
            }).toList();
            return new ConflictResolution(null, conflictItems);
        }

        return new ConflictResolution(highestAuthRules.get(0), Collections.emptyList());
    }

    private StartDateDetermination determineStartDate(RuleSnapshot rule, RuleTreeInput input) {
        if (rule.startDatePriority() == null) {
            return new StartDateDetermination(null, null);
        }
        for (StartDateSource source : rule.startDatePriority()) {
            if (source == StartDateSource.INVOICE && input.invoiceDate() != null) {
                return new StartDateDetermination(input.invoiceDate(), StartDateSource.INVOICE);
            }
            if (source == StartDateSource.RECEIVE && input.receiveDate() != null) {
                return new StartDateDetermination(input.receiveDate(), StartDateSource.RECEIVE);
            }
            if (source == StartDateSource.PURCHASE && input.purchaseDate() != null) {
                return new StartDateDetermination(input.purchaseDate(), StartDateSource.PURCHASE);
            }
        }
        return new StartDateDetermination(null, null);
    }

    private WarrantyPeriodDetermination determineWarrantyPeriod(
            ComponentOverride userOverride,
            ComponentMonths componentLine,
            ComponentMonths wholeLine,
            LocalDate startDate
    ) {
        // 1. 用户自定义到期日
        if (userOverride != null && userOverride.customExpiryDate() != null) {
            return new WarrantyPeriodDetermination(
                    userOverride.customExpiryDate(),
                    null,
                    WarrantySource.USER,
                    false
            );
        }
        // 2. 用户自定义月数
        if (userOverride != null && userOverride.warrantyMonths() != null) {
            int months = userOverride.warrantyMonths();
            LocalDate exp = months == 0 ? null : startDate.plusMonths(months);
            return new WarrantyPeriodDetermination(exp, months, WarrantySource.USER, false);
        }
        // 3. 规则部件行
        if (componentLine != null && componentLine.warrantyMonths() != null) {
            int months = componentLine.warrantyMonths();
            LocalDate exp = months == 0 ? null : startDate.plusMonths(months);
            return new WarrantyPeriodDetermination(exp, months, WarrantySource.RULE, false);
        }
        // 4. 回退规则整机行
        if (wholeLine != null && wholeLine.warrantyMonths() != null) {
            int months = wholeLine.warrantyMonths();
            LocalDate exp = months == 0 ? null : startDate.plusMonths(months);
            return new WarrantyPeriodDetermination(exp, months, WarrantySource.RULE, true);
        }

        return new WarrantyPeriodDetermination(null, null, null, false);
    }

    private ComponentOverride findComponentOverride(RuleTreeInput input) {
        if (input.componentOverrides() == null || input.faultComponent() == null) {
            return null;
        }
        for (ComponentOverride o : input.componentOverrides()) {
            if (o.componentType() == input.faultComponent()) {
                return o;
            }
        }
        return null;
    }

    private ComponentMonths findComponentMonths(RuleSnapshot rule, ComponentType type) {
        if (rule.componentMonths() == null || type == null) {
            return null;
        }
        for (ComponentMonths cm : rule.componentMonths()) {
            if (cm.componentType() == type) {
                return cm;
            }
        }
        return null;
    }

    private Map<String, Object> buildEvidence(
            RuleTreeInput input,
            RuleResolution resolution,
            RuleSnapshot matchedRule,
            LocalDate startDate,
            StartDateSource startDateSource,
            LocalDate expDate,
            Integer appliedMonths,
            WarrantySource warrantySource,
            boolean fallbackToWhole
    ) {
        Map<String, Object> root = new LinkedHashMap<>();

        // ruleSelection
        Map<String, Object> ruleSel = new LinkedHashMap<>();
        ruleSel.put("applicableDate", resolution.applicableDate() != null ? resolution.applicableDate().toString() : null);
        ruleSel.put("applicableDateSource", resolution.applicableDateSource());
        ruleSel.put("prefilteredCount", resolution.prefilteredCount());
        ruleSel.put("candidateCount", resolution.matchedCount());
        ruleSel.put("conflict", null);

        if (matchedRule != null) {
            Map<String, Object> hit = new LinkedHashMap<>();
            hit.put("ruleCode", matchedRule.ruleCode());
            hit.put("versionNo", matchedRule.versionNo());
            hit.put("authorityLevel", matchedRule.authorityLevel());
            hit.put("effectiveStartDate", matchedRule.effectiveStartDate() != null ? matchedRule.effectiveStartDate().toString() : null);
            hit.put("effectiveEndDate", matchedRule.effectiveEndDate() != null ? matchedRule.effectiveEndDate().toString() : null);
            hit.put("sourceUrl", matchedRule.sourceUrl());
            ruleSel.put("hit", hit);
        } else {
            ruleSel.put("hit", null);
        }
        root.put("ruleSelection", ruleSel);

        // startDate
        Map<String, Object> startMap = new LinkedHashMap<>();
        startMap.put("value", startDate != null ? startDate.toString() : null);
        startMap.put("source", startDateSource != null ? startDateSource.name() : null);
        root.put("startDate", startMap);

        // warranty
        Map<String, Object> warMap = new LinkedHashMap<>();
        warMap.put("source", warrantySource != null ? warrantySource.name() : null);
        warMap.put("componentType", input.faultComponent() != null ? input.faultComponent().name() : null);
        warMap.put("months", appliedMonths);
        warMap.put("expiryDate", expDate != null ? expDate.toString() : null);
        warMap.put("fallbackToWhole", fallbackToWhole);
        root.put("warranty", warMap);

        // exclusions
        List<Map<String, Object>> exclusionList = new ArrayList<>();
        List<String> definedCodes = new ArrayList<>();
        if (matchedRule != null && matchedRule.exclusions() != null) {
            for (ExclusionDef def : matchedRule.exclusions()) {
                definedCodes.add(def.exclusionCode());
                FactAnswer ans = input.factAnswers().get(def.exclusionCode());
                Map<String, Object> exItem = new LinkedHashMap<>();
                exItem.put("code", def.exclusionCode());
                exItem.put("label", def.exclusionLabel());
                exItem.put("answer", ans != null ? ans.name() : "UNKNOWN");
                exItem.put("triggered", ans == FactAnswer.TRUE);
                exclusionList.add(exItem);
            }
        }
        root.put("exclusions", exclusionList);

        // excludedCodes：用户提交但规则未定义的键
        List<String> excludedCodes = input.factAnswers().keySet().stream()
                .filter(k -> !definedCodes.contains(k))
                .toList();
        root.put("excludedCodes", excludedCodes);

        // extendedWarranty
        Map<String, Object> extMap = new LinkedHashMap<>();
        extMap.put("present", input.hasExtendedWarranty());
        extMap.put("count", input.hasExtendedWarranty() ? 1 : 0);
        root.put("extendedWarranty", extMap);

        return root;
    }

    private Map<String, Object> buildConflictEvidence(
            RuleTreeInput input,
            RuleResolution resolution
    ) {
        Map<String, Object> root = new LinkedHashMap<>();

        Map<String, Object> ruleSel = new LinkedHashMap<>();
        ruleSel.put("applicableDate", resolution.applicableDate() != null ? resolution.applicableDate().toString() : null);
        ruleSel.put("applicableDateSource", resolution.applicableDateSource());
        ruleSel.put("prefilteredCount", resolution.prefilteredCount());
        ruleSel.put("candidateCount", resolution.matchedCount());
        ruleSel.put("conflict", resolution.conflicts());
        ruleSel.put("hit", null);
        root.put("ruleSelection", ruleSel);

        Map<String, Object> startMap = new LinkedHashMap<>();
        startMap.put("value", null);
        startMap.put("source", null);
        root.put("startDate", startMap);

        Map<String, Object> warMap = new LinkedHashMap<>();
        warMap.put("source", null);
        warMap.put("componentType", input.faultComponent() != null ? input.faultComponent().name() : null);
        warMap.put("months", null);
        warMap.put("expiryDate", null);
        warMap.put("fallbackToWhole", false);
        root.put("warranty", warMap);

        root.put("exclusions", Collections.emptyList());
        root.put("excludedCodes", Collections.emptyList()); // §3.3 修正：同级冲突时不误填 excludedCodes，置为空列表

        Map<String, Object> extMap = new LinkedHashMap<>();
        extMap.put("present", input.hasExtendedWarranty());
        extMap.put("count", input.hasExtendedWarranty() ? 1 : 0);
        root.put("extendedWarranty", extMap);

        return root;
    }

    private static String normalize(String s) {
        if (s == null) {
            return "";
        }
        return s.trim().replaceAll("\\s+", "").toLowerCase();
    }

    private record ConflictResolution(RuleSnapshot matchedRule, List<Map<String, Object>> conflicts) {
        boolean hasConflict() {
            return conflicts != null && !conflicts.isEmpty();
        }
    }

    private record StartDateDetermination(LocalDate startDate, StartDateSource source) {}

    private record WarrantyPeriodDetermination(
            LocalDate expDate,
            Integer appliedMonths,
            WarrantySource warrantySource,
            boolean fallbackToWhole
    ) {}
}
