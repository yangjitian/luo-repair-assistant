package com.yudi.backend.engine.ruletree;

import cn.hutool.core.util.StrUtil;
import com.yudi.backend.enums.ComponentType;
import com.yudi.backend.enums.EvidenceGrade;
import com.yudi.backend.enums.PeriodUnit;
import com.yudi.backend.enums.ReasonCode;
import com.yudi.backend.enums.StartDateSource;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 确定性六级保修核验引擎纯算法层。
 * 无外部框架与网络依赖，申报日由外部传入，输入输出均使用不可变数据结构。
 */
public class RuleTreeEngine {

    /**
     * 规则选取与分层冲突消解（纯函数）。
     *
     * @param input 引擎输入 Record
     * @return 规则选取结果 Record
     */
    public RuleResolution resolveRule(RuleTreeInput input) {
        if (input == null) {
            throw new IllegalArgumentException("RuleTreeInput 不能为空");
        }

        // 1. 确定适用日：固定优先级取 purchase -> receive -> invoice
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

        // 2. 候选规则过滤（品牌归一化、品类、适用区间、型号、渠道、地区；authority_level = 4 排除）
        List<RuleSnapshot> matchedCandidates = filterCandidates(input, applicableDate);
        int matchedCount = matchedCandidates.size();

        // 3. 分层并行与具体度消解（1 法定 / 2 厂商 / 3 附加；跨层不竞争）
        TierResolution tierRes = resolveTierConflicts(matchedCandidates);

        // 确定基础层主胜者：优先厂商层（2），无则取法定层（1），无则附加层（3）
        RuleSnapshot primaryMatchedRule = null;
        if (tierRes.tier2Winner != null) {
            primaryMatchedRule = tierRes.tier2Winner;
        } else if (tierRes.tier1Winner != null) {
            primaryMatchedRule = tierRes.tier1Winner;
        } else if (tierRes.tier3Winner != null) {
            primaryMatchedRule = tierRes.tier3Winner;
        }

        List<RuleWinner> winners = new ArrayList<>();
        if (tierRes.tier1Winner != null) {
            winners.add(new RuleWinner(1, tierRes.tier1Winner, null, null, true, "法定三包基准"));
        }
        if (tierRes.tier2Winner != null) {
            winners.add(new RuleWinner(2, tierRes.tier2Winner, null, null, false, "厂商官方政策"));
        }
        if (tierRes.tier3Winner != null) {
            winners.add(new RuleWinner(3, tierRes.tier3Winner, null, null, false, "渠道服务承诺"));
        }

        return new RuleResolution(
                primaryMatchedRule,
                tierRes.conflicts,
                applicableDate,
                applicableDateSource,
                prefilteredCount,
                matchedCount,
                winners
        );
    }

    /**
     * 预检纯函数（只读，无副作用）。
     *
     * @param input 引擎输入 Record
     * @return 缺失维度代码列表
     */
    public List<String> precheck(RuleTreeInput input) {
        if (input == null) {
            throw new IllegalArgumentException("RuleTreeInput 不能为空");
        }

        // 1. 适用日推算
        LocalDate applicableDate = null;
        if (input.purchaseDate() != null) {
            applicableDate = input.purchaseDate();
        } else if (input.receiveDate() != null) {
            applicableDate = input.receiveDate();
        } else if (input.invoiceDate() != null) {
            applicableDate = input.invoiceDate();
        }

        // 2. 候选池过滤
        List<RuleSnapshot> candidates = filterCandidates(input, applicableDate);

        // 3. 基础层（1/2）缺失维度检查
        List<RuleSnapshot> baseCandidates = candidates.stream()
                .filter(r -> r.authorityLevel() == 1 || r.authorityLevel() == 2)
                .toList();

        return detectMissingDimensions(input, baseCandidates);
    }

    /**
     * 引擎完整执行管线。
     *
     * @param input 引擎输入 Record
     * @return 核验结果 Record
     */
    public RuleTreeResult evaluate(RuleTreeInput input) {
        if (input == null) {
            throw new IllegalArgumentException("RuleTreeInput 不能为空");
        }
        if (input.reportDate() == null) {
            throw new IllegalArgumentException("申报日（reportDate）不能为空");
        }

        LogicParams params = input.logicParams() != null ? input.logicParams() : LogicParams.defaultParams();
        NextAction nextAction = buildNextAction(input);

        // A1 归一化与前置校验（品类 OTHER / 字典外部件）
        if (input.categoryCode() != null && "OTHER".equalsIgnoreCase(input.categoryCode().trim())) {
            List<String> reasons = List.of(ReasonCode.CATEGORY_NOT_COVERED.getCode());
            Map<String, Object> evidence = buildEmptyEvidence(input, null, reasons, ReasonCode.CATEGORY_NOT_COVERED.getCode(), EvidenceGrade.SELF_REPORTED.name(), params);
            return new RuleTreeResult(
                    1,
                    VerdictStatus.MANUAL_VERIFY,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    evidence,
                    nextAction,
                    reasons,
                    ReasonCode.CATEGORY_NOT_COVERED.getCode(),
                    EvidenceGrade.SELF_REPORTED.name()
            );
        }

        if (input.faultComponent() == null) {
            // 字典外部件短路返回 L1 COMPONENT_NOT_IN_DICT
            List<String> reasons = List.of(ReasonCode.COMPONENT_NOT_IN_DICT.getCode());
            Map<String, Object> evidence = buildEmptyEvidence(input, null, reasons, ReasonCode.COMPONENT_NOT_IN_DICT.getCode(), EvidenceGrade.SELF_REPORTED.name(), params);
            return new RuleTreeResult(
                    1,
                    VerdictStatus.MANUAL_VERIFY,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    evidence,
                    nextAction,
                    reasons,
                    ReasonCode.COMPONENT_NOT_IN_DICT.getCode(),
                    EvidenceGrade.SELF_REPORTED.name()
            );
        }

        // A2 候选池获取与池为空细分检查
        RuleResolution resolution = resolveRule(input);
        List<RuleSnapshot> candidates = filterCandidates(input, resolution.applicableDate());

        if (candidates.isEmpty()) {
            ReasonCode emptyReason = diagnoseEmptyPool(input, resolution.applicableDate());
            List<String> reasons = List.of(emptyReason.getCode());
            Map<String, Object> evidence = buildEmptyEvidence(input, resolution, reasons, emptyReason.getCode(), EvidenceGrade.SELF_REPORTED.name(), params);
            return new RuleTreeResult(
                    1,
                    VerdictStatus.MANUAL_VERIFY,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    evidence,
                    nextAction,
                    reasons,
                    emptyReason.getCode(),
                    EvidenceGrade.SELF_REPORTED.name()
            );
        }

        // A3 缺失维度检查（只在基础层 1/2 候选池内做，一次列全）
        List<RuleSnapshot> baseCandidates = candidates.stream()
                .filter(r -> r.authorityLevel() == 1 || r.authorityLevel() == 2)
                .toList();
        List<String> missingDims = detectMissingDimensions(input, baseCandidates);
        if (!missingDims.isEmpty()) {
            String primaryReason = missingDims.get(0);
            Map<String, Object> evidence = buildEvidencePackage(
                    input,
                    resolution,
                    resolution.matchedRule(),
                    null,
                    null,
                    null,
                    null,
                    null,
                    false,
                    missingDims,
                    missingDims,
                    primaryReason,
                    calculateEvidenceGrade(input),
                    params,
                    List.of()
            );
            return new RuleTreeResult(
                    3,
                    VerdictStatus.INSUFFICIENT_INFO,
                    resolution.matchedRule() != null ? resolution.matchedRule().ruleId() : null,
                    resolution.matchedRule() != null ? resolution.matchedRule().ruleCode() : null,
                    resolution.matchedRule() != null ? resolution.matchedRule().versionNo() : null,
                    null,
                    null,
                    null,
                    null,
                    evidence,
                    nextAction,
                    missingDims,
                    primaryReason,
                    calculateEvidenceGrade(input)
            );
        }

        // A4 分层选择与层内冲突判定
        if (resolution.hasConflict()) {
            List<String> reasons = List.of(ReasonCode.RULE_CONFLICT.getCode());
            Map<String, Object> evidence = buildConflictEvidence(input, resolution, reasons, ReasonCode.RULE_CONFLICT.getCode(), calculateEvidenceGrade(input), params);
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
                    nextAction,
                    reasons,
                    ReasonCode.RULE_CONFLICT.getCode(),
                    calculateEvidenceGrade(input)
            );
        }

        // 分别获取法定层 (tier 1)、厂商层 (tier 2)、附加层 (tier 3) 的胜出规则
        TierResolution tierRes = resolveTierConflicts(candidates);
        RuleSnapshot tier1Rule = tierRes.tier1Winner;
        RuleSnapshot tier2Rule = tierRes.tier2Winner;
        RuleSnapshot tier3Rule = tierRes.tier3Winner;
        RuleSnapshot matchedRule = resolution.matchedRule();

        // 用户手填覆盖意图检查
        ComponentOverride userOverride = findComponentOverride(input);
        boolean hasEffectiveUserOverride = userOverride != null
                && (userOverride.customExpiryDate() != null || userOverride.warrantyMonths() != null);

        // B1 部件覆盖检查
        boolean tier1Covers = ruleCoversComponent(tier1Rule, input.faultComponent());
        boolean tier2Covers = ruleCoversComponent(tier2Rule, input.faultComponent());

        if (!tier1Covers && !tier2Covers && !hasEffectiveUserOverride) {
            // 基础层均不覆盖该部件且无用户手填 -> L1 RULE_NO_COVERAGE
            List<String> reasons = List.of(ReasonCode.RULE_NO_COVERAGE.getCode());
            Map<String, Object> evidence = buildEvidencePackage(
                    input,
                    resolution,
                    matchedRule,
                    null,
                    null,
                    null,
                    null,
                    null,
                    false,
                    List.of(),
                    reasons,
                    ReasonCode.RULE_NO_COVERAGE.getCode(),
                    calculateEvidenceGrade(input),
                    params,
                    List.of()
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
                    nextAction,
                    reasons,
                    ReasonCode.RULE_NO_COVERAGE.getCode(),
                    calculateEvidenceGrade(input)
            );
        }

        // B2 排除条件命中与二手不可转让
        // 1. 二手且规则不可转让（短路，不问排除题）
        if (input.sourceType() != null && "SECOND_HAND".equalsIgnoreCase(input.sourceType())) {
            RuleSnapshot checkRule = tier2Rule != null ? tier2Rule : matchedRule;
            if (checkRule != null && checkRule.transferable() != null && "NO".equalsIgnoreCase(checkRule.transferable())) {
                List<String> reasons = List.of(ReasonCode.NOT_TRANSFERABLE.getCode());
                Map<String, Object> evidence = buildEvidencePackage(
                        input,
                        resolution,
                        matchedRule,
                        null,
                        null,
                        null,
                        null,
                        null,
                        false,
                        List.of(),
                        reasons,
                        ReasonCode.NOT_TRANSFERABLE.getCode(),
                        calculateEvidenceGrade(input),
                        params,
                        List.of()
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
                        nextAction,
                        reasons,
                        ReasonCode.NOT_TRANSFERABLE.getCode(),
                        calculateEvidenceGrade(input)
                );
            }
        }

        // 2. 基础层（1/2）胜者排除项并集检查
        List<ExclusionDef> baseExclusions = collectBaseExclusions(tier1Rule, tier2Rule);
        boolean hasTrueExclusion = baseExclusions.stream()
                .anyMatch(e -> input.factAnswers().get(e.exclusionCode()) == FactAnswer.TRUE);
        if (hasTrueExclusion) {
            List<String> reasons = List.of(ReasonCode.EXCLUSION_HIT.getCode());
            Map<String, Object> evidence = buildEvidencePackage(
                    input,
                    resolution,
                    matchedRule,
                    null,
                    null,
                    null,
                    null,
                    null,
                    false,
                    List.of(),
                    reasons,
                    ReasonCode.EXCLUSION_HIT.getCode(),
                    calculateEvidenceGrade(input),
                    params,
                    List.of()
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
                    nextAction,
                    reasons,
                    ReasonCode.EXCLUSION_HIT.getCode(),
                    calculateEvidenceGrade(input)
            );
        }

        // B3 起算日缺失检查
        boolean hasCustomExpiry = userOverride != null && userOverride.customExpiryDate() != null;
        StartDateDetermination tier2Start = tier2Rule != null ? determineStartDate(tier2Rule, input) : new StartDateDetermination(null, null);
        StartDateDetermination tier1Start = tier1Rule != null ? determineStartDate(tier1Rule, input) : new StartDateDetermination(null, null);

        // 判定规则：厂商层有胜者但缺起算日判定 L3，不得用法定层顶替；厂商层无胜者而法定层有时若缺起算日判定 L3
        boolean manufacturerNeedsStartDate = tier2Rule != null && tier2Covers;
        if (manufacturerNeedsStartDate && tier2Start.startDate() == null && !hasCustomExpiry) {
            List<String> reasons = List.of(ReasonCode.MISSING_START_DATE.getCode());
            Map<String, Object> evidence = buildEvidencePackage(
                    input,
                    resolution,
                    matchedRule,
                    null,
                    tier2Start.source(),
                    null,
                    null,
                    null,
                    false,
                    List.of(),
                    reasons,
                    ReasonCode.MISSING_START_DATE.getCode(),
                    calculateEvidenceGrade(input),
                    params,
                    List.of()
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
                    nextAction,
                    reasons,
                    ReasonCode.MISSING_START_DATE.getCode(),
                    calculateEvidenceGrade(input)
            );
        }

        if (tier2Rule == null && tier1Rule != null && tier1Covers && tier1Start.startDate() == null && !hasCustomExpiry) {
            List<String> reasons = List.of(ReasonCode.MISSING_START_DATE.getCode());
            Map<String, Object> evidence = buildEvidencePackage(
                    input,
                    resolution,
                    matchedRule,
                    null,
                    tier1Start.source(),
                    null,
                    null,
                    null,
                    false,
                    List.of(),
                    reasons,
                    ReasonCode.MISSING_START_DATE.getCode(),
                    calculateEvidenceGrade(input),
                    params,
                    List.of()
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
                    nextAction,
                    reasons,
                    ReasonCode.MISSING_START_DATE.getCode(),
                    calculateEvidenceGrade(input)
            );
        }

        // B4 保修期限计算、法定下限比较与过保判定
        // 用户手填覆盖计算
        WarrantyPeriodDetermination userPeriod = null;
        if (hasEffectiveUserOverride) {
            LocalDate baseStart = tier2Start.startDate() != null ? tier2Start.startDate()
                    : (tier1Start.startDate() != null ? tier1Start.startDate()
                    : (input.purchaseDate() != null ? input.purchaseDate() : (input.receiveDate() != null ? input.receiveDate() : input.invoiceDate())));
            userPeriod = calculateRulePeriod(null, input.faultComponent(), userOverride, baseStart);
        }

        // 分别计算各层胜者期限
        WarrantyPeriodDetermination tier2Period = null;
        if (tier2Rule != null && tier2Covers) {
            tier2Period = calculateRulePeriod(tier2Rule, input.faultComponent(), userOverride, tier2Start.startDate());
        } else if (userPeriod != null) {
            tier2Period = userPeriod;
            if (tier2Start.startDate() == null) {
                tier2Start = new StartDateDetermination(userPeriod.expDate() != null ? userOverride.customExpiryDate() : null, StartDateSource.PURCHASE);
            }
        }

        WarrantyPeriodDetermination tier1Period = null;
        if (tier1Rule != null && tier1Covers && tier1Start.startDate() != null) {
            tier1Period = calculateRulePeriod(tier1Rule, input.faultComponent(), null, tier1Start.startDate());
        }

        // 法定下限比较: 取更有利者 max(法定层到期日, 厂商层到期日)
        EffectiveWarranty effective = resolveEffectiveWarranty(tier2Period, tier1Period, tier2Rule, tier1Rule, tier2Start, tier1Start);
        List<RuleWinner> resolvedWinners = buildResolvedWinners(tier1Rule, tier1Period, tier2Rule, tier2Period, tier3Rule, input);

        LocalDate startDate = effective.startDate;
        StartDateSource startDateSource = effective.startDateSource;
        LocalDate expDate = effective.expDate;
        Integer appliedMonths = effective.appliedMonths;
        WarrantySource warrantySource = effective.warrantySource;
        boolean fallbackToWhole = effective.fallbackToWhole;

        List<String> incidentalCodes = new ArrayList<>(effective.incidentalCodes);

        // 检查第 4 级：明确不保 (0月数) 或 申报日晚于到期日
        boolean isZeroMonths = (appliedMonths != null && appliedMonths == 0);
        boolean isExpired = (expDate != null && input.reportDate().isAfter(expDate));
        int baselineLevel = (isZeroMonths || isExpired) ? 4 : 6;

        // C 后置降级与附带提示
        List<String> candidateReasonCodes = new ArrayList<>();
        int finalLevel = baselineLevel;

        OfficialBackfillComparison backfillComp = evaluateOfficialBackfill(
                input,
                expDate,
                baselineLevel,
                params,
                tier2Rule,
                tier2Period
        );

        if (baselineLevel == 4) {
            candidateReasonCodes.add(ReasonCode.OUT_OF_WARRANTY.getCode());

            // 1. 延保激活检查：基础 L4，且存在覆盖该部件的在期延保 -> 降级为 L5
            if (hasActiveExtendedWarranty(input, input.faultComponent(), input.reportDate())) {
                candidateReasonCodes.add(ReasonCode.EXTENDED_WARRANTY_ACTIVE.getCode());
                finalLevel = 5;
            }

            // 2. 渠道承诺激活检查：基础 L4，且用户填了渠道并命中在期附加层承诺 -> 降级为 L5
            if (hasActiveChannelPromise(tier3Rule, input, input.faultComponent(), input.reportDate())) {
                candidateReasonCodes.add(ReasonCode.CHANNEL_PROMISE_ACTIVE.getCode());
                finalLevel = 5;
            }

            // 3. 官方回填冲突检查：基础 L4 且官方回填不一致时降级为 L5
            if (backfillComp.participated() && "MISMATCH".equals(backfillComp.comparison())) {
                candidateReasonCodes.add(ReasonCode.OFFICIAL_MISMATCH.getCode());
                finalLevel = 5;
            }
        } else {
            // baselineLevel == 6 (在保)
            // 1. 免责项存疑：存在 UNKNOWN 或 UNANSWERED 排除项
            boolean hasUnknownExclusion = baseExclusions.stream().anyMatch(e -> {
                FactAnswer ans = input.factAnswers().get(e.exclusionCode());
                return ans == null || ans == FactAnswer.UNKNOWN || ans == FactAnswer.UNANSWERED;
            });
            if (hasUnknownExclusion) {
                candidateReasonCodes.add(ReasonCode.EXCLUSION_UNCERTAIN.getCode());
                finalLevel = 5;
            }

            // 2. 用户自填期限未证实 (USER_PERIOD_UNPROVEN)
            if (isUserPeriodUnproven(input, tier2Rule, tier2Period, params)) {
                candidateReasonCodes.add(ReasonCode.USER_PERIOD_UNPROVEN.getCode());
                finalLevel = 5;
            }

            // 3. 用户期限与规则默认不同 -> 附带 USER_PERIOD_DIFFERS
            if (userOverride != null && (userOverride.customExpiryDate() != null || userOverride.warrantyMonths() != null)) {
                incidentalCodes.add(ReasonCode.USER_PERIOD_DIFFERS.getCode());
            }

            // 4. 二手转让未核实 (TRANSFER_POLICY_UNKNOWN)
            if (input.sourceType() != null && "SECOND_HAND".equalsIgnoreCase(input.sourceType())) {
                RuleSnapshot r = tier2Rule != null ? tier2Rule : matchedRule;
                if (r != null && (r.transferable() == null || "UNVERIFIED".equalsIgnoreCase(r.transferable()))) {
                    candidateReasonCodes.add(ReasonCode.TRANSFER_POLICY_UNKNOWN.getCode());
                    finalLevel = 5;
                }
            }

            // 5. 翻新机未建模 (REFURBISHED_NOT_MODELED)
            if (input.sourceType() != null && "REFURBISHED".equalsIgnoreCase(input.sourceType())) {
                candidateReasonCodes.add(ReasonCode.REFURBISHED_NOT_MODELED.getCode());
                finalLevel = 5;
            }

            // 6. 官方回填冲突检查：基础 L6 且官方回填不一致时降级为 L5
            if (backfillComp.participated() && "MISMATCH".equals(backfillComp.comparison())) {
                candidateReasonCodes.add(ReasonCode.OFFICIAL_MISMATCH.getCode());
                finalLevel = 5;
            }

            // 7. 官方回填未查到：基础 L6 且官方回填未查到时降级为 L5
            if (backfillComp.participated() && "NOT_FOUND".equals(backfillComp.comparison())) {
                candidateReasonCodes.add(ReasonCode.OFFICIAL_NOT_FOUND.getCode());
                finalLevel = 5;
            }

            // 8. 基础 L6 的附带延保与渠道提示
            if (finalLevel == 6) {
                if (hasActiveExtendedWarranty(input, input.faultComponent(), input.reportDate())) {
                    incidentalCodes.add(ReasonCode.EXTENDED_WARRANTY_NOTE.getCode());
                }
                if (hasActiveChannelPromise(tier3Rule, input, input.faultComponent(), input.reportDate())) {
                    incidentalCodes.add(ReasonCode.CHANNEL_PROMISE_NOTE.getCode());
                }
            }
        }

        // 规则新鲜度检查：verifiedOn 超过审核周期时附带 RULE_STALE_NOTICE，不降级
        if (matchedRule != null && matchedRule.verifiedOn() != null) {
            long daysSinceVerified = ChronoUnit.DAYS.between(matchedRule.verifiedOn(), input.reportDate());
            if (daysSinceVerified > params.reviewCycleDays()) {
                incidentalCodes.add(ReasonCode.RULE_STALE_NOTICE.getCode());
            }
        }

        // 整理全部原因码列表与计算主原因码
        Set<String> allReasonSet = new LinkedHashSet<>(candidateReasonCodes);
        allReasonSet.addAll(incidentalCodes);
        List<String> allReasons = new ArrayList<>(allReasonSet);

        String primaryReasonCode = determinePrimaryReasonCode(finalLevel, candidateReasonCodes);

        // 组装最终证据包与出参
        VerdictStatus verdictStatus = resolveVerdictStatus(finalLevel);
        String evidenceGrade = calculateEvidenceGrade(input);

        Map<String, Object> evidence = buildEvidencePackage(
                input,
                resolution,
                matchedRule,
                startDate,
                startDateSource,
                expDate,
                appliedMonths,
                warrantySource,
                fallbackToWhole,
                missingDims,
                allReasons,
                primaryReasonCode,
                evidenceGrade,
                params,
                resolvedWinners,
                backfillComp
        );

        return new RuleTreeResult(
                finalLevel,
                verdictStatus,
                matchedRule != null ? matchedRule.ruleId() : null,
                matchedRule != null ? matchedRule.ruleCode() : null,
                matchedRule != null ? matchedRule.versionNo() : null,
                startDate,
                expDate,
                appliedMonths,
                warrantySource,
                evidence,
                nextAction,
                allReasons,
                primaryReasonCode,
                evidenceGrade
        );
    }

    private NextAction buildNextAction(RuleTreeInput input) {
        return new NextAction("OFFICIAL_LINK", input.hasExtendedWarranty() ? "该设备录有有效延保，若官方保修失效可尝试申请延保服务" : null);
    }

    private VerdictStatus resolveVerdictStatus(int level) {
        return switch (level) {
            case 2, 4 -> VerdictStatus.PRELIM_INELIGIBLE;
            case 3 -> VerdictStatus.INSUFFICIENT_INFO;
            case 6 -> VerdictStatus.PRELIM_ELIGIBLE;
            default -> VerdictStatus.MANUAL_VERIFY;
        };
    }

    private List<RuleSnapshot> filterCandidates(RuleTreeInput input, LocalDate applicableDate) {
        if (input.candidateRules() == null || input.candidateRules().isEmpty()) {
            return Collections.emptyList();
        }

        List<RuleSnapshot> result = new ArrayList<>();
        String inputBrandNorm = StrUtil.isNotBlank(input.brandNorm())
                ? BrandNormalizer.normalize(input.brandNorm())
                : BrandNormalizer.normalize(input.brandName());
        String inputModelNorm = BrandNormalizer.normalize(input.modelExact());

        for (RuleSnapshot rule : input.candidateRules()) {
            // authority_level = 4 当前不参与判定
            if (rule.authorityLevel() == 4) {
                continue;
            }

            // 品牌归一化比较
            if (rule.brandName() != null && StrUtil.isNotBlank(inputBrandNorm)) {
                if (!BrandNormalizer.normalize(rule.brandName()).equals(inputBrandNorm)) {
                    continue;
                }
            }

            // 品类比较（支持子类挂大类）
            if (rule.categoryCode() != null && StrUtil.isNotBlank(input.categoryCode())) {
                String rc = rule.categoryCode().trim();
                String ic = input.categoryCode().trim();
                boolean categoryMatches = rc.equals(ic)
                        || (input.categoryParentCode() != null && rc.equals(input.categoryParentCode().trim()));
                if (!categoryMatches) {
                    continue;
                }
            }

            // 适用日区间过滤（仅当有适用日时校验区间）
            if (applicableDate != null) {
                if (rule.effectiveStartDate() != null && applicableDate.isBefore(rule.effectiveStartDate())) {
                    continue;
                }
                if (rule.effectiveEndDate() != null && applicableDate.isAfter(rule.effectiveEndDate())) {
                    continue;
                }
            }

            // 适用型号过滤（非空时必须包含档案型号；档案型号为空时：Tier 3 渠道限定规则直接跳过，基础层保留交由 A3 报 MISSING_MODEL）
            if (rule.applicableModels() != null && !rule.applicableModels().isEmpty()) {
                if (StrUtil.isBlank(inputModelNorm)) {
                    if (rule.authorityLevel() == 3) {
                        continue;
                    }
                } else {
                    boolean modelMatched = rule.applicableModels().stream()
                            .anyMatch(m -> BrandNormalizer.normalize(m).equals(inputModelNorm));
                    if (!modelMatched) {
                        continue;
                    }
                }
            }

            // 适用渠道过滤（非空时必须包含档案渠道；档案渠道为空或 UNKNOWN 时：Tier 3 渠道限定规则直接跳过，基础层保留交由 A3 报 MISSING_CHANNEL）
            if (rule.applicableChannels() != null && !rule.applicableChannels().isEmpty()) {
                String ch = input.purchaseChannel();
                if (StrUtil.isBlank(ch) || "UNKNOWN".equalsIgnoreCase(ch.trim())) {
                    if (rule.authorityLevel() == 3) {
                        continue;
                    }
                } else {
                    boolean channelMatched = rule.applicableChannels().stream()
                            .anyMatch(c -> c.trim().equalsIgnoreCase(input.purchaseChannel().trim()));
                    if (!channelMatched) {
                        continue;
                    }
                }
            }

            // 适用地区过滤（非空时必须包含档案地区；档案地区为空或 UNKNOWN 时：Tier 3 渠道限定规则直接跳过，基础层保留交由 A3 报 MISSING_REGION）
            if (rule.applicableRegions() != null && !rule.applicableRegions().isEmpty()) {
                String reg = input.salesRegion();
                if (StrUtil.isBlank(reg) || "UNKNOWN".equalsIgnoreCase(reg.trim())) {
                    if (rule.authorityLevel() == 3) {
                        continue;
                    }
                } else {
                    boolean regionMatched = rule.applicableRegions().stream()
                            .anyMatch(r -> r.trim().equalsIgnoreCase(input.salesRegion().trim()));
                    if (!regionMatched) {
                        continue;
                    }
                }
            }

            result.add(rule);
        }

        return result;
    }

    /**
     * 候选池为空原因细分诊断。
     */
    private ReasonCode diagnoseEmptyPool(RuleTreeInput input, LocalDate applicableDate) {
        if (input.candidateRules() == null || input.candidateRules().isEmpty()) {
            return ReasonCode.NO_RULE_FOR_BRAND;
        }

        String inputBrandNorm = input.brandNorm() != null ? input.brandNorm() : BrandNormalizer.normalize(input.brandName());
        List<RuleSnapshot> brandRules = input.candidateRules().stream()
                .filter(r -> r.authorityLevel() != 4)
                .filter(r -> r.brandName() != null && BrandNormalizer.normalize(r.brandName()).equals(inputBrandNorm))
                .toList();

        if (brandRules.isEmpty()) {
            return ReasonCode.NO_RULE_FOR_BRAND;
        }

        // 检查是否由于适用日落入版本空档
        if (applicableDate != null) {
            boolean anyDateMatched = brandRules.stream().anyMatch(r -> {
                boolean startOk = r.effectiveStartDate() == null || !applicableDate.isBefore(r.effectiveStartDate());
                boolean endOk = r.effectiveEndDate() == null || !applicableDate.isAfter(r.effectiveEndDate());
                return startOk && endOk;
            });
            if (!anyDateMatched) {
                return ReasonCode.NO_RULE_IN_PERIOD;
            }
        }

        return ReasonCode.NO_RULE_FOR_SPEC;
    }

    /**
     * 缺失维度检测（在基础层 1/2 候选池内执行）。
     * 排序：MISSING_MODEL > MISSING_REGION > MISSING_CHANNEL > MISSING_CATEGORY_DETAIL
     */
    private List<String> detectMissingDimensions(RuleTreeInput input, List<RuleSnapshot> baseCandidates) {
        if (baseCandidates == null || baseCandidates.isEmpty()) {
            return Collections.emptyList();
        }

        List<String> missing = new ArrayList<>();

        // 1. MISSING_MODEL
        boolean hasModelBlank = StrUtil.isBlank(input.modelExact());
        if (hasModelBlank) {
            boolean ruleRestrictsModel = baseCandidates.stream()
                    .anyMatch(r -> r.applicableModels() != null && !r.applicableModels().isEmpty());
            if (ruleRestrictsModel) {
                missing.add(ReasonCode.MISSING_MODEL.getCode());
            }
        }

        // 2. MISSING_REGION
        boolean hasRegionBlank = StrUtil.isBlank(input.salesRegion()) || "UNKNOWN".equalsIgnoreCase(input.salesRegion().trim());
        if (hasRegionBlank) {
            boolean ruleRestrictsRegion = baseCandidates.stream()
                    .anyMatch(r -> r.applicableRegions() != null && !r.applicableRegions().isEmpty());
            if (ruleRestrictsRegion) {
                missing.add(ReasonCode.MISSING_REGION.getCode());
            }
        }

        // 3. purchaseChannel 为 null 时视为不参与渠道过滤，不报 MISSING_CHANNEL
        // 仅当用户显式填了渠道但属于未填占位符且池内规则限定渠道时报 MISSING_CHANNEL
        boolean hasChannelBlank = input.purchaseChannel() != null
                && (StrUtil.isBlank(input.purchaseChannel()) || "UNKNOWN".equalsIgnoreCase(input.purchaseChannel().trim()));
        if (hasChannelBlank) {
            boolean ruleRestrictsChannel = baseCandidates.stream()
                    .anyMatch(r -> r.applicableChannels() != null && !r.applicableChannels().isEmpty());
            if (ruleRestrictsChannel) {
                missing.add(ReasonCode.MISSING_CHANNEL.getCode());
            }
        }

        // 4. MISSING_CATEGORY_DETAIL (若品类有子类但仅填了大类)
        if (Boolean.TRUE.equals(input.categoryHasChildren())) {
            missing.add(ReasonCode.MISSING_CATEGORY_DETAIL.getCode());
        }

        return missing;
    }

    /**
     * 分层消解与层内具体度消解。
     */
    private TierResolution resolveTierConflicts(List<RuleSnapshot> candidates) {
        if (candidates == null || candidates.isEmpty()) {
            return new TierResolution(null, null, null, Collections.emptyList());
        }

        List<RuleSnapshot> tier1 = candidates.stream().filter(r -> r.authorityLevel() == 1).toList();
        List<RuleSnapshot> tier2 = candidates.stream().filter(r -> r.authorityLevel() == 2).toList();
        List<RuleSnapshot> tier3 = candidates.stream().filter(r -> r.authorityLevel() == 3).toList();

        TierSelection res1 = selectTierWinner(tier1);
        TierSelection res2 = selectTierWinner(tier2);
        TierSelection res3 = selectTierWinner(tier3);

        List<Map<String, Object>> allConflicts = new ArrayList<>();
        allConflicts.addAll(res1.conflicts);
        allConflicts.addAll(res2.conflicts);
        allConflicts.addAll(res3.conflicts);

        return new TierResolution(res1.winner, res2.winner, res3.winner, allConflicts);
    }

    /**
     * 单个层级内部按具体度选取唯一胜者。
     */
    private TierSelection selectTierWinner(List<RuleSnapshot> rules) {
        if (rules.isEmpty()) {
            return new TierSelection(null, Collections.emptyList());
        }
        if (rules.size() == 1) {
            return new TierSelection(rules.get(0), Collections.emptyList());
        }

        // 寻找严格比层内所有其他规则都更具体（或包含其它所有规则）的单一胜者
        RuleSnapshot best = null;
        for (RuleSnapshot r1 : rules) {
            boolean strictlyMoreSpecificThanAllOthers = true;
            for (RuleSnapshot r2 : rules) {
                if (r1 == r2) continue;
                if (!isStrictlyMoreSpecific(r1, r2)) {
                    strictlyMoreSpecificThanAllOthers = false;
                    break;
                }
            }
            if (strictlyMoreSpecificThanAllOthers) {
                best = r1;
                break;
            }
        }

        if (best != null) {
            return new TierSelection(best, Collections.emptyList());
        }

        // 未能产生单一胜者 -> 产生层内冲突
        List<Map<String, Object>> conflictItems = rules.stream().map(r -> {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("ruleCode", r.ruleCode());
            map.put("versionNo", r.versionNo());
            map.put("authorityLevel", r.authorityLevel());
            map.put("start", r.effectiveStartDate() != null ? r.effectiveStartDate().toString() : null);
            map.put("end", r.effectiveEndDate() != null ? r.effectiveEndDate().toString() : null);
            return map;
        }).toList();

        return new TierSelection(null, conflictItems);
    }

    /**
     * 具体度比较：X 比 Y 更具体，当且仅当 X 在每个维度的取值集合都是 Y 的子集，且至少一个维度是真子集。
     */
    private boolean isStrictlyMoreSpecific(RuleSnapshot x, RuleSnapshot y) {
        boolean subModel = isSubset(x.applicableModels(), y.applicableModels());
        boolean subRegion = isSubset(x.applicableRegions(), y.applicableRegions());
        boolean subChannel = isSubset(x.applicableChannels(), y.applicableChannels());

        if (!subModel || !subRegion || !subChannel) {
            return false;
        }

        boolean properModel = isProperSubset(x.applicableModels(), y.applicableModels());
        boolean properRegion = isProperSubset(x.applicableRegions(), y.applicableRegions());
        boolean properChannel = isProperSubset(x.applicableChannels(), y.applicableChannels());

        return properModel || properRegion || properChannel;
    }

    private boolean isSubset(List<String> listX, List<String> listY) {
        boolean xAll = (listX == null || listX.isEmpty());
        boolean yAll = (listY == null || listY.isEmpty());
        if (yAll) {
            return true; // Y 是全集，任何 X 都是其子集
        }
        if (xAll) {
            return false; // Y 不是全集而 X 是全集，X 不是 Y 的子集
        }
        Set<String> setY = listY.stream().map(BrandNormalizer::normalize).collect(Collectors.toSet());
        return listX.stream().allMatch(x -> setY.contains(BrandNormalizer.normalize(x)));
    }

    private boolean isProperSubset(List<String> listX, List<String> listY) {
        boolean xAll = (listX == null || listX.isEmpty());
        boolean yAll = (listY == null || listY.isEmpty());
        if (yAll && !xAll) {
            return true; // Y 是全集而 X 不是全集，X 为真子集
        }
        if (!xAll && !yAll && isSubset(listX, listY)) {
            Set<String> setX = listX.stream().map(BrandNormalizer::normalize).collect(Collectors.toSet());
            Set<String> setY = listY.stream().map(BrandNormalizer::normalize).collect(Collectors.toSet());
            return setX.size() < setY.size();
        }
        return false;
    }

    /**
     * 部件覆盖检查（含随整机回退属性）。
     */
    private boolean ruleCoversComponent(RuleSnapshot rule, ComponentType faultComponent) {
        if (rule == null || faultComponent == null) {
            return false;
        }
        ComponentMonths cm = findComponentMonths(rule, faultComponent);
        if (cm != null) {
            return true;
        }
        if (faultComponent.isFallbackToWhole()) {
            return findComponentMonths(rule, ComponentType.WHOLE) != null;
        }
        return false;
    }

    private ComponentMonths findComponentMonths(RuleSnapshot rule, ComponentType type) {
        if (rule == null || rule.componentMonths() == null || type == null) {
            return null;
        }
        for (ComponentMonths cm : rule.componentMonths()) {
            if (cm.componentType() == type) {
                return cm;
            }
        }
        return null;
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

    /**
     * 计算单条规则对指定部件的保修期限与到期日。
     */
    private WarrantyPeriodDetermination calculateRulePeriod(
            RuleSnapshot rule,
            ComponentType faultComponent,
            ComponentOverride userOverride,
            LocalDate startDate
    ) {
        // 1. 用户自定义到期日
        if (userOverride != null && userOverride.customExpiryDate() != null) {
            return new WarrantyPeriodDetermination(
                    userOverride.customExpiryDate(),
                    null,
                    WarrantySource.USER,
                    false,
                    PeriodUnit.MONTH
            );
        }
        // 2. 用户自定义月数
        if (userOverride != null && userOverride.warrantyMonths() != null) {
            int months = userOverride.warrantyMonths();
            LocalDate exp = (months == 0 || startDate == null) ? null : startDate.plusMonths(months);
            return new WarrantyPeriodDetermination(exp, months, WarrantySource.USER, false, PeriodUnit.MONTH);
        }
        // 3. 规则部件行
        ComponentMonths compLine = findComponentMonths(rule, faultComponent);
        if (compLine != null && compLine.warrantyMonths() != null) {
            int val = compLine.warrantyMonths();
            PeriodUnit unit = compLine.periodUnit() != null ? compLine.periodUnit() : PeriodUnit.MONTH;
            LocalDate exp = null;
            if (val > 0 && startDate != null) {
                exp = (unit == PeriodUnit.DAY) ? startDate.plusDays(val) : startDate.plusMonths(val);
            }
            return new WarrantyPeriodDetermination(exp, val, WarrantySource.RULE, false, unit);
        }
        // 4. 回退整机行 (仅当 isFallbackToWhole 为真)
        if (faultComponent != null && faultComponent.isFallbackToWhole()) {
            ComponentMonths wholeLine = findComponentMonths(rule, ComponentType.WHOLE);
            if (wholeLine != null && wholeLine.warrantyMonths() != null) {
                int val = wholeLine.warrantyMonths();
                PeriodUnit unit = wholeLine.periodUnit() != null ? wholeLine.periodUnit() : PeriodUnit.MONTH;
                LocalDate exp = null;
                if (val > 0 && startDate != null) {
                    exp = (unit == PeriodUnit.DAY) ? startDate.plusDays(val) : startDate.plusMonths(val);
                }
                return new WarrantyPeriodDetermination(exp, val, WarrantySource.RULE, true, unit);
            }
        }

        return new WarrantyPeriodDetermination(null, null, null, false, PeriodUnit.MONTH);
    }

    /**
     * 法定下限比较与生效期限决策。
     */
    private EffectiveWarranty resolveEffectiveWarranty(
            WarrantyPeriodDetermination tier2Period,
            WarrantyPeriodDetermination tier1Period,
            RuleSnapshot tier2Rule,
            RuleSnapshot tier1Rule,
            StartDateDetermination tier2Start,
            StartDateDetermination tier1Start
    ) {
        List<String> incidental = new ArrayList<>();

        // 情形 1: 厂商层（含用户自填）与法定层均可算出期限
        if (tier2Period != null && tier1Period != null) {
            // 厂商层 0 月数短路在法定下限比较之后：厂商层 0 但法定层 > 0 时采法定层
            boolean t2IsZero = (tier2Period.appliedMonths() != null && tier2Period.appliedMonths() == 0);
            boolean t1HasPositive = (tier1Period.appliedMonths() != null && tier1Period.appliedMonths() > 0);

            if (t2IsZero && t1HasPositive) {
                incidental.add(ReasonCode.STATUTORY_FLOOR_APPLIED.getCode());
                return new EffectiveWarranty(
                        tier1Start.startDate(),
                        tier1Start.source(),
                        tier1Period.expDate(),
                        tier1Period.appliedMonths(),
                        tier1Period.warrantySource(),
                        tier1Period.fallbackToWhole(),
                        tier1Period.periodUnit(),
                        incidental
                );
            }

            // 比较到期日：取 max(法定层到期日, 厂商层/用户自填到期日)
            if (tier1Period.expDate() != null && tier2Period.expDate() != null) {
                if (tier1Period.expDate().isAfter(tier2Period.expDate())) {
                    incidental.add(ReasonCode.STATUTORY_FLOOR_APPLIED.getCode());
                    return new EffectiveWarranty(
                            tier1Start.startDate(),
                            tier1Start.source(),
                            tier1Period.expDate(),
                            tier1Period.appliedMonths(),
                            tier1Period.warrantySource(),
                            tier1Period.fallbackToWhole(),
                            tier1Period.periodUnit(),
                            incidental
                    );
                }
            }

            // 厂商层/用户自填更有利或相等 -> 采厂商层/用户自填
            return new EffectiveWarranty(
                    tier2Start.startDate() != null ? tier2Start.startDate() : tier1Start.startDate(),
                    tier2Start.source() != null ? tier2Start.source() : tier1Start.source(),
                    tier2Period.expDate(),
                    tier2Period.appliedMonths(),
                    tier2Period.warrantySource(),
                    tier2Period.fallbackToWhole(),
                    tier2Period.periodUnit(),
                    incidental
            );
        }

        // 情形 2: 仅厂商层（含用户自填）可算
        if (tier2Period != null) {
            return new EffectiveWarranty(
                    tier2Start.startDate(),
                    tier2Start.source(),
                    tier2Period.expDate(),
                    tier2Period.appliedMonths(),
                    tier2Period.warrantySource(),
                    tier2Period.fallbackToWhole(),
                    tier2Period.periodUnit(),
                    incidental
            );
        }

        // 情形 3: 厂商层无胜者但法定层有 -> 采法定层并附注 STATUTORY_ONLY
        if (tier1Period != null) {
            incidental.add(ReasonCode.STATUTORY_ONLY.getCode());
            return new EffectiveWarranty(
                    tier1Start.startDate(),
                    tier1Start.source(),
                    tier1Period.expDate(),
                    tier1Period.appliedMonths(),
                    tier1Period.warrantySource(),
                    tier1Period.fallbackToWhole(),
                    tier1Period.periodUnit(),
                    incidental
            );
        }

        // 兜底
        return new EffectiveWarranty(null, null, null, null, null, false, PeriodUnit.MONTH, incidental);
    }

    private List<RuleWinner> buildResolvedWinners(
            RuleSnapshot tier1Rule,
            WarrantyPeriodDetermination tier1Period,
            RuleSnapshot tier2Rule,
            WarrantyPeriodDetermination tier2Period,
            RuleSnapshot tier3Rule,
            RuleTreeInput input
    ) {
        List<RuleWinner> list = new ArrayList<>();
        if (tier1Rule != null) {
            list.add(new RuleWinner(
                    1,
                    tier1Rule,
                    tier1Period != null ? tier1Period.expDate() : null,
                    tier1Period != null ? tier1Period.appliedMonths() : null,
                    true,
                    "法定三包基准"
            ));
        }
        if (tier2Rule != null) {
            list.add(new RuleWinner(
                    2,
                    tier2Rule,
                    tier2Period != null ? tier2Period.expDate() : null,
                    tier2Period != null ? tier2Period.appliedMonths() : null,
                    false,
                    "厂商官方政策"
            ));
        }
        if (tier3Rule != null) {
            StartDateDetermination t3Start = determineStartDate(tier3Rule, input);
            WarrantyPeriodDetermination t3Period = calculateRulePeriod(tier3Rule, input.faultComponent(), null, t3Start.startDate());
            list.add(new RuleWinner(
                    3,
                    tier3Rule,
                    t3Period.expDate(),
                    t3Period.appliedMonths(),
                    false,
                    "渠道服务承诺"
            ));
        }
        return list;
    }

    /**
     * 起算日计算逻辑（支持发票日、签收日、购买日与激活日）。
     */
    private StartDateDetermination determineStartDate(RuleSnapshot rule, RuleTreeInput input) {
        if (rule == null || rule.startDatePriority() == null) {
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
            if (source == StartDateSource.ACTIVATION && input.activationDate() != null) {
                return new StartDateDetermination(input.activationDate(), StartDateSource.ACTIVATION);
            }
        }
        return new StartDateDetermination(null, null);
    }

    private List<ExclusionDef> collectBaseExclusions(RuleSnapshot tier1, RuleSnapshot tier2) {
        Map<String, ExclusionDef> map = new LinkedHashMap<>();
        if (tier1 != null && tier1.exclusions() != null) {
            for (ExclusionDef def : tier1.exclusions()) {
                map.put(def.exclusionCode(), def);
            }
        }
        if (tier2 != null && tier2.exclusions() != null) {
            for (ExclusionDef def : tier2.exclusions()) {
                map.put(def.exclusionCode(), def);
            }
        }
        return new ArrayList<>(map.values());
    }

    private boolean hasActiveExtendedWarranty(RuleTreeInput input, ComponentType faultComponent, LocalDate reportDate) {
        if (input.extendedWarranties() == null || input.extendedWarranties().isEmpty()) {
            return input.hasExtendedWarranty();
        }
        String compName = faultComponent != null ? faultComponent.name() : null;
        return input.extendedWarranties().stream()
                .anyMatch(ext -> ext.isActiveOn(reportDate) && ext.coversComponent(compName));
    }

    private boolean hasActiveChannelPromise(RuleSnapshot tier3Rule, RuleTreeInput input, ComponentType faultComponent, LocalDate reportDate) {
        if (tier3Rule == null || StrUtil.isBlank(input.purchaseChannel())) {
            return false;
        }
        if (!ruleCoversComponent(tier3Rule, faultComponent)) {
            return false;
        }
        StartDateDetermination sDet = determineStartDate(tier3Rule, input);
        if (sDet.startDate() == null) {
            return false;
        }
        WarrantyPeriodDetermination pDet = calculateRulePeriod(tier3Rule, faultComponent, null, sDet.startDate());
        return pDet.expDate() != null && !reportDate.isAfter(pDet.expDate());
    }

    private boolean isUserPeriodUnproven(
            RuleTreeInput input,
            RuleSnapshot tier2Rule,
            WarrantyPeriodDetermination tier2Period,
            LogicParams params
    ) {
        if (tier2Rule == null) {
            return false; // 法定层不参与该比较
        }
        ComponentOverride userOverride = findComponentOverride(input);
        if (userOverride == null) {
            return false;
        }
        boolean userHasCustom = userOverride.customExpiryDate() != null || userOverride.warrantyMonths() != null;
        if (!userHasCustom) {
            return false;
        }

        // 仅在 SELF_REPORTED 且无有效官方回填时触发
        String grade = calculateEvidenceGrade(input);
        if (!EvidenceGrade.SELF_REPORTED.name().equals(grade)) {
            return false;
        }

        // 检查是否存在解释来源：覆盖该部件且到期日在容差内一致的延保记录
        if (input.extendedWarranties() != null && userOverride.customExpiryDate() != null) {
            String compName = input.faultComponent() != null ? input.faultComponent().name() : null;
            boolean hasMatchingExt = input.extendedWarranties().stream().anyMatch(ext -> {
                if (!ext.coversComponent(compName) || ext.effectiveEndDate() == null) {
                    return false;
                }
                long diff = Math.abs(ChronoUnit.DAYS.between(ext.effectiveEndDate(), userOverride.customExpiryDate()));
                return diff <= params.dateToleranceDays();
            });
            if (hasMatchingExt) {
                return false;
            }
        }

        // 获取厂商规则默认期限（不带用户手填）
        StartDateDetermination tier2Start = determineStartDate(tier2Rule, input);
        WarrantyPeriodDetermination defaultTier2 = calculateRulePeriod(tier2Rule, input.faultComponent(), null, tier2Start.startDate());

        if (defaultTier2.expDate() != null && userOverride.customExpiryDate() != null) {
            return userOverride.customExpiryDate().isAfter(defaultTier2.expDate());
        }
        if (defaultTier2.appliedMonths() != null && userOverride.warrantyMonths() != null) {
            return userOverride.warrantyMonths() > defaultTier2.appliedMonths();
        }

        return false;
    }

    private String determinePrimaryReasonCode(int level, List<String> candidateCodes) {
        if (candidateCodes == null || candidateCodes.isEmpty()) {
            return null;
        }
        if (level == 5) {
            // 存疑主原因按优先级降序匹配
            List<String> order = List.of(
                    ReasonCode.RULE_CONFLICT.getCode(),
                    ReasonCode.POLICY_VERSION_AMBIGUOUS.getCode(),
                    ReasonCode.OFFICIAL_MISMATCH.getCode(),
                    ReasonCode.OFFICIAL_NOT_FOUND.getCode(),
                    ReasonCode.TRANSFER_POLICY_UNKNOWN.getCode(),
                    ReasonCode.REFURBISHED_NOT_MODELED.getCode(),
                    ReasonCode.EXCLUSION_UNCERTAIN.getCode(),
                    ReasonCode.EXTENDED_WARRANTY_ACTIVE.getCode(),
                    ReasonCode.CHANNEL_PROMISE_ACTIVE.getCode(),
                    ReasonCode.USER_PERIOD_UNPROVEN.getCode()
            );
            for (String code : order) {
                if (candidateCodes.contains(code)) {
                    return code;
                }
            }
        }

        // L1-L4 主原因规则：取候选列表第一项（L3 已按固定优先级排序）
        return candidateCodes.get(0);
    }

    private String calculateEvidenceGrade(RuleTreeInput input) {
        if (input.officialBackfill() != null && input.officialBackfill().isValid()) {
            return EvidenceGrade.OFFICIAL_BACKFILLED.name();
        }
        if (input.proofType() != null && !"NONE".equalsIgnoreCase(input.proofType().trim())) {
            return EvidenceGrade.PROOF_DECLARED.name();
        }
        return EvidenceGrade.SELF_REPORTED.name();
    }

    private Map<String, Object> buildEvidencePackage(
            RuleTreeInput input,
            RuleResolution resolution,
            RuleSnapshot matchedRule,
            LocalDate startDate,
            StartDateSource startDateSource,
            LocalDate expDate,
            Integer appliedMonths,
            WarrantySource warrantySource,
            boolean fallbackToWhole,
            List<String> missingDims,
            List<String> allReasons,
            String primaryReasonCode,
            String evidenceGrade,
            LogicParams params,
            List<RuleWinner> winners
    ) {
        return buildEvidencePackage(
                input,
                resolution,
                matchedRule,
                startDate,
                startDateSource,
                expDate,
                appliedMonths,
                warrantySource,
                fallbackToWhole,
                missingDims,
                allReasons,
                primaryReasonCode,
                evidenceGrade,
                params,
                winners,
                null
        );
    }

    private Map<String, Object> buildEvidencePackage(
            RuleTreeInput input,
            RuleResolution resolution,
            RuleSnapshot matchedRule,
            LocalDate startDate,
            StartDateSource startDateSource,
            LocalDate expDate,
            Integer appliedMonths,
            WarrantySource warrantySource,
            boolean fallbackToWhole,
            List<String> missingDims,
            List<String> allReasons,
            String primaryReasonCode,
            String evidenceGrade,
            LogicParams params,
            List<RuleWinner> winners,
            OfficialBackfillComparison backfillComp
    ) {
        Map<String, Object> root = new LinkedHashMap<>();

        // ruleSelection
        Map<String, Object> ruleSel = new LinkedHashMap<>();
        ruleSel.put("applicableDate", resolution.applicableDate() != null ? resolution.applicableDate().toString() : null);
        ruleSel.put("applicableDateSource", resolution.applicableDateSource());
        ruleSel.put("prefilteredCount", resolution.prefilteredCount());
        ruleSel.put("candidateCount", resolution.matchedCount());
        ruleSel.put("conflict", resolution.conflicts());

        if (matchedRule != null) {
            Map<String, Object> hit = new LinkedHashMap<>();
            hit.put("ruleCode", matchedRule.ruleCode());
            hit.put("versionNo", matchedRule.versionNo());
            hit.put("authorityLevel", matchedRule.authorityLevel());
            hit.put("effectiveStartDate", matchedRule.effectiveStartDate() != null ? matchedRule.effectiveStartDate().toString() : null);
            hit.put("effectiveEndDate", matchedRule.effectiveEndDate() != null ? matchedRule.effectiveEndDate().toString() : null);
            hit.put("sourceUrl", matchedRule.sourceUrl());
            hit.put("verifiedOn", matchedRule.verifiedOn() != null ? matchedRule.verifiedOn().toString() : null);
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
        warMap.put("componentType", input.faultComponent() != null ? input.faultComponent().name() : input.rawFaultComponent());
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

        // excludedCodes
        List<String> excludedCodes = input.factAnswers().keySet().stream()
                .filter(k -> !definedCodes.contains(k))
                .toList();
        root.put("excludedCodes", excludedCodes);

        // extendedWarranty
        Map<String, Object> extMap = new LinkedHashMap<>();
        extMap.put("present", input.hasExtendedWarranty());
        extMap.put("count", input.hasExtendedWarranty() ? 1 : 0);
        root.put("extendedWarranty", extMap);

        // 判决与原因信息
        root.put("reasonCodes", allReasons != null ? allReasons : List.of());
        root.put("primaryReasonCode", primaryReasonCode);
        root.put("evidenceGrade", evidenceGrade);
        root.put("missingDimensions", missingDims != null ? missingDims : List.of());

        List<Map<String, Object>> winnerList = new ArrayList<>();
        if (winners != null) {
            for (RuleWinner w : winners) {
                Map<String, Object> wm = new LinkedHashMap<>();
                wm.put("authorityLevel", w.authorityLevel());
                wm.put("ruleCode", w.rule() != null ? w.rule().ruleCode() : null);
                wm.put("versionNo", w.rule() != null ? w.rule().versionNo() : null);
                wm.put("expireDate", w.expireDate() != null ? w.expireDate().toString() : null);
                wm.put("periodMonths", w.periodMonths());
                wm.put("isStatutory", w.isStatutory());
                wm.put("note", w.note());
                winnerList.add(wm);
            }
        }
        root.put("winners", winnerList);

        Map<String, Object> paramsMap = new LinkedHashMap<>();
        if (params != null) {
            paramsMap.put("excerptMaxChars", params.excerptMaxChars());
            paramsMap.put("reviewCycleDays", params.reviewCycleDays());
            paramsMap.put("exclusionSoftLimit", params.exclusionSoftLimit());
            paramsMap.put("dayUnitMax", params.dayUnitMax());
            paramsMap.put("dateToleranceDays", params.dateToleranceDays());
            paramsMap.put("backfillValidDays", params.backfillValidDays());
            paramsMap.put("debounceSeconds", params.debounceSeconds());
            paramsMap.put("exclusionPrefillValidDays", params.exclusionPrefillValidDays());
        }
        root.put("params", paramsMap);

        // officialBackfill
        if (input.officialBackfill() != null) {
            OfficialBackfill ob = input.officialBackfill();
            Map<String, Object> bfMap = new LinkedHashMap<>();
            bfMap.put("recordId", ob.recordId());
            bfMap.put("checkSource", ob.checkSource());
            bfMap.put("resultStatus", ob.resultStatus());
            bfMap.put("coverageScope", ob.coverageScope());
            bfMap.put("officialExpiryDate", ob.expireDate() != null ? ob.expireDate().toString() : null);
            bfMap.put("checkedOn", ob.checkDate() != null ? ob.checkDate().toString() : null);
            bfMap.put("systemExpiryDate", expDate != null ? expDate.toString() : null);
            bfMap.put("diffDays", backfillComp != null ? backfillComp.diffDays() : null);
            bfMap.put("comparison", backfillComp != null ? backfillComp.comparison() : "NOT_PARTICIPATED");
            bfMap.put("isValid", ob.isValid());
            bfMap.put("invalidReason", ob.invalidReason());
            bfMap.put("participated", backfillComp != null && backfillComp.participated());
            bfMap.put("downgradeLifted", backfillComp != null && backfillComp.downgradeLifted());
            bfMap.put("recheckSuggested", backfillComp != null && backfillComp.recheckSuggested());
            root.put("officialBackfill", bfMap);
        } else {
            root.put("officialBackfill", null);
        }

        return root;
    }

    private record OfficialBackfillComparison(
            Long diffDays,
            String comparison, // MATCH, MISMATCH, NOT_FOUND, OTHER, NOT_PARTICIPATED
            boolean participated,
            boolean downgradeLifted,
            boolean recheckSuggested
    ) {}

    private OfficialBackfillComparison evaluateOfficialBackfill(
            RuleTreeInput input,
            LocalDate expDate,
            int baselineLevel,
            LogicParams params,
            RuleSnapshot tier2Rule,
            WarrantyPeriodDetermination tier2Period
    ) {
        if (input.officialBackfill() == null) {
            return new OfficialBackfillComparison(null, null, false, false, false);
        }

        OfficialBackfill ob = input.officialBackfill();
        if (!ob.isValid()) {
            String comp = "OTHER".equalsIgnoreCase(ob.resultStatus()) ? "OTHER" : "NOT_PARTICIPATED";
            return new OfficialBackfillComparison(null, comp, false, false, true);
        }

        // 回填有效
        String status = ob.resultStatus() != null ? ob.resultStatus().toUpperCase() : "";
        Long diffDays = null;
        String comparison;
        boolean recheckSuggested = false;

        if ("NOT_FOUND".equals(status)) {
            comparison = "NOT_FOUND";
            // baseline 6 降级 L5；baseline 4 不降级
        } else if ("OTHER".equals(status)) {
            comparison = "OTHER";
            return new OfficialBackfillComparison(null, comparison, false, false, false);
        } else if (ob.expireDate() != null && expDate != null) {
            diffDays = Math.abs(ChronoUnit.DAYS.between(ob.expireDate(), expDate));
            int tolerance = params != null ? params.dateToleranceDays() : 3;
            if (diffDays > tolerance) {
                comparison = "MISMATCH";
                recheckSuggested = true;
            } else {
                comparison = "MATCH";
            }
        } else if (ob.expireDate() != null) {
            // 回填有日期但系统无到期日（如零月数明确不保）
            boolean officialInWarranty = !ob.expireDate().isBefore(input.reportDate());
            if (baselineLevel == 4 && officialInWarranty) {
                comparison = "MISMATCH";
                recheckSuggested = true;
            } else if (baselineLevel == 6 && !officialInWarranty) {
                comparison = "MISMATCH";
                recheckSuggested = true;
            } else {
                comparison = "MATCH";
            }
        } else {
            // 无官方到期日，仅核对状态（COVERED / EXPIRED）
            if (baselineLevel == 4) {
                if ("COVERED".equals(status)) {
                    comparison = "MISMATCH";
                    recheckSuggested = true;
                } else if ("EXPIRED".equals(status)) {
                    comparison = "MATCH";
                } else {
                    comparison = "NOT_PARTICIPATED";
                }
            } else { // baselineLevel == 6
                if ("EXPIRED".equals(status)) {
                    comparison = "MISMATCH";
                    recheckSuggested = true;
                } else if ("COVERED".equals(status)) {
                    comparison = "MATCH";
                } else {
                    comparison = "NOT_PARTICIPATED";
                }
            }
        }

        boolean participated = !"NOT_PARTICIPATED".equals(comparison);

        // 检查「降级曾被触发，由用户回填解除」留痕
        boolean downgradeLifted = wouldUserPeriodBeUnproven(input, tier2Rule, tier2Period, params);

        return new OfficialBackfillComparison(diffDays, comparison, participated, downgradeLifted, recheckSuggested);
    }

    private boolean wouldUserPeriodBeUnproven(
            RuleTreeInput input,
            RuleSnapshot tier2Rule,
            WarrantyPeriodDetermination tier2Period,
            LogicParams params
    ) {
        if (tier2Rule == null || tier2Period == null) {
            return false;
        }
        ComponentOverride userOverride = findComponentOverride(input);
        if (userOverride == null) {
            return false;
        }
        boolean userHasCustom = userOverride.customExpiryDate() != null || userOverride.warrantyMonths() != null;
        if (!userHasCustom) {
            return false;
        }

        // 检查是否存在解释来源：覆盖该部件且到期日在容差内一致的延保记录
        if (input.extendedWarranties() != null && userOverride.customExpiryDate() != null) {
            String compName = input.faultComponent() != null ? input.faultComponent().name() : null;
            boolean hasMatchingExt = input.extendedWarranties().stream().anyMatch(ext -> {
                if (!ext.coversComponent(compName) || ext.effectiveEndDate() == null) {
                    return false;
                }
                long diff = Math.abs(ChronoUnit.DAYS.between(ext.effectiveEndDate(), userOverride.customExpiryDate()));
                return diff <= params.dateToleranceDays();
            });
            if (hasMatchingExt) {
                return false;
            }
        }

        // 获取厂商规则默认期限（不带用户手填）
        StartDateDetermination tier2Start = determineStartDate(tier2Rule, input);
        WarrantyPeriodDetermination defaultTier2 = calculateRulePeriod(tier2Rule, input.faultComponent(), null, tier2Start.startDate());

        if (defaultTier2.expDate() != null && userOverride.customExpiryDate() != null) {
            return userOverride.customExpiryDate().isAfter(defaultTier2.expDate());
        }
        if (defaultTier2.appliedMonths() != null && userOverride.warrantyMonths() != null) {
            return userOverride.warrantyMonths() > defaultTier2.appliedMonths();
        }

        return false;
    }

    private Map<String, Object> buildEmptyEvidence(
            RuleTreeInput input,
            RuleResolution resolution,
            List<String> reasons,
            String primaryReason,
            String grade,
            LogicParams params
    ) {
        return buildEvidencePackage(
                input,
                resolution != null ? resolution : new RuleResolution(null, List.of(), null, null, 0, 0, List.of()),
                null,
                null,
                null,
                null,
                null,
                null,
                false,
                List.of(),
                reasons,
                primaryReason,
                grade,
                params,
                List.of()
        );
    }

    private Map<String, Object> buildConflictEvidence(
            RuleTreeInput input,
            RuleResolution resolution,
            List<String> reasons,
            String primaryReason,
            String grade,
            LogicParams params
    ) {
        return buildEvidencePackage(
                input,
                resolution,
                null,
                null,
                null,
                null,
                null,
                null,
                false,
                List.of(),
                reasons,
                primaryReason,
                grade,
                params,
                List.of()
        );
    }

    // 内部数据载体 Records
    private record TierSelection(RuleSnapshot winner, List<Map<String, Object>> conflicts) {}

    private record TierResolution(
            RuleSnapshot tier1Winner,
            RuleSnapshot tier2Winner,
            RuleSnapshot tier3Winner,
            List<Map<String, Object>> conflicts
    ) {}

    private record StartDateDetermination(LocalDate startDate, StartDateSource source) {}

    private record WarrantyPeriodDetermination(
            LocalDate expDate,
            Integer appliedMonths,
            WarrantySource warrantySource,
            boolean fallbackToWhole,
            PeriodUnit periodUnit
    ) {}

    private record EffectiveWarranty(
            LocalDate startDate,
            StartDateSource startDateSource,
            LocalDate expDate,
            Integer appliedMonths,
            WarrantySource warrantySource,
            boolean fallbackToWhole,
            PeriodUnit periodUnit,
            List<String> incidentalCodes
    ) {}
}
