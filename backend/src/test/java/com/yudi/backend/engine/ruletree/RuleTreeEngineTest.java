package com.yudi.backend.engine.ruletree;

import com.yudi.backend.enums.ComponentType;
import com.yudi.backend.enums.EvidenceGrade;
import com.yudi.backend.enums.ReasonCode;
import com.yudi.backend.enums.StartDateSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 确定性六级保修核验引擎单元测试。
 * <p>
 * 纯净性约束：0 Spring、0 数据库、0 网络/IO。
 */
class RuleTreeEngineTest {

    private final RuleTreeEngine engine = new RuleTreeEngine();

    private RuleSnapshot createStandardRule(Long id, String ruleCode, int authorityLevel, List<ComponentMonths> componentMonths, List<ExclusionDef> exclusions) {
        return new RuleSnapshot(
                id,
                ruleCode,
                1,
                "测试品牌",
                "PHONE",
                Collections.emptyList(),
                Collections.emptyList(),
                authorityLevel,
                LocalDate.of(2020, 1, 1),
                null,
                List.of(StartDateSource.INVOICE, StartDateSource.RECEIVE, StartDateSource.PURCHASE),
                componentMonths != null ? componentMonths : List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                exclusions != null ? exclusions : List.of(new ExclusionDef("LIQUID_DAMAGE", "液体侵入")),
                "https://example.com/policy",
                "REPAIR",
                Collections.emptyList(),
                LocalDate.of(2024, 1, 1),
                "YES",
                null
        );
    }

    @Test
    @DisplayName("用例 1: 申报日 = 到期日当天 -> 第 6 级 PRELIM_ELIGIBLE")
    void case01_reportDateEqualsExpDate_shouldReturnLevel6PrelimEligible() {
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 1,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                List.of(new ExclusionDef("LIQUID_DAMAGE", "液体侵入")));

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌",
                "PHONE",
                "Model-X",
                "OFFICIAL",
                LocalDate.of(2024, 1, 1),
                null,
                LocalDate.of(2024, 1, 1),
                ComponentType.WHOLE,
                LocalDate.of(2025, 1, 1), // 到期日当天仍在保
                Map.of("LIQUID_DAMAGE", FactAnswer.FALSE),
                Collections.emptyList(),
                List.of(rule),
                false
        );

        RuleTreeResult result = engine.evaluate(input);

        assertEquals(6, result.verdictLevel());
        assertEquals(VerdictStatus.PRELIM_ELIGIBLE, result.verdictStatus());
        assertEquals(LocalDate.of(2024, 1, 1), result.calcStartDate());
        assertEquals(LocalDate.of(2025, 1, 1), result.calcExpDate());
        assertEquals(12, result.appliedWarrantyMonths());
        assertEquals(WarrantySource.RULE, result.warrantySource());
    }

    @Test
    @DisplayName("用例 2: 申报日 = 到期日 + 1 天 -> 第 4 级 PRELIM_INELIGIBLE (OUT_OF_WARRANTY)")
    void case02_reportDateEqualsExpDatePlusOneDay_shouldReturnLevel4PrelimIneligible() {
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 1,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                List.of(new ExclusionDef("LIQUID_DAMAGE", "液体侵入")));

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌",
                "PHONE",
                "Model-X",
                "OFFICIAL",
                LocalDate.of(2024, 1, 1),
                null,
                LocalDate.of(2024, 1, 1),
                ComponentType.WHOLE,
                LocalDate.of(2025, 1, 2), // 到期日 + 1 天（已过保）
                Map.of("LIQUID_DAMAGE", FactAnswer.FALSE),
                Collections.emptyList(),
                List.of(rule),
                false
        );

        RuleTreeResult result = engine.evaluate(input);

        assertEquals(4, result.verdictLevel());
        assertEquals(VerdictStatus.PRELIM_INELIGIBLE, result.verdictStatus());
        assertEquals(LocalDate.of(2024, 1, 1), result.calcStartDate());
        assertEquals(LocalDate.of(2025, 1, 1), result.calcExpDate());
        assertEquals(12, result.appliedWarrantyMonths());
        assertEquals(ReasonCode.OUT_OF_WARRANTY.getCode(), result.primaryReasonCode());
    }

    @Test
    @DisplayName("用例 3: 部件月数为 0 -> 第 4 级 PRELIM_INELIGIBLE 且 calcExpDate 为 null")
    void case03_componentMonthsIsZero_shouldReturnLevel4AndCalcExpDateNull() {
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 1,
                List.of(new ComponentMonths(ComponentType.BATTERY, 0), new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList());

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌",
                "PHONE",
                "Model-X",
                "OFFICIAL",
                LocalDate.of(2024, 1, 1),
                null,
                LocalDate.of(2024, 1, 1),
                ComponentType.BATTERY,
                LocalDate.of(2024, 1, 1), // 即使申报日等于起算日，因0月直接不保障
                Collections.emptyMap(),
                Collections.emptyList(),
                List.of(rule),
                false
        );

        RuleTreeResult result = engine.evaluate(input);

        assertEquals(4, result.verdictLevel());
        assertEquals(VerdictStatus.PRELIM_INELIGIBLE, result.verdictStatus());
        assertNull(result.calcExpDate());
        assertEquals(0, result.appliedWarrantyMonths());
        assertEquals(WarrantySource.RULE, result.warrantySource());
        assertEquals(ReasonCode.OUT_OF_WARRANTY.getCode(), result.primaryReasonCode());
    }

    @Test
    @DisplayName("R-10/B-05: 厂商层部件月数 0 但法定层 12 个月 -> 法定下限比较先于 0 短路，采用法定层")
    void case03_manufacturerZeroButStatutoryTwelve_shouldApplyStatutoryFloor() {
        RuleSnapshot ruleLaw = createStandardRule(1L, "IT_LAW_STD", 1,
                List.of(new ComponentMonths(ComponentType.BATTERY, 12)),
                Collections.emptyList());
        RuleSnapshot ruleBrand = createStandardRule(2L, "IT_BRAND_STD", 2,
                List.of(new ComponentMonths(ComponentType.BATTERY, 0)),
                Collections.emptyList());

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌",
                "PHONE",
                "Model-X",
                "OFFICIAL",
                LocalDate.of(2024, 1, 1),
                null,
                LocalDate.of(2024, 1, 1),
                ComponentType.BATTERY,
                LocalDate.of(2024, 6, 1), // 在法定 12 个月内
                Collections.emptyMap(),
                Collections.emptyList(),
                List.of(ruleBrand, ruleLaw),
                false
        );

        RuleTreeResult result = engine.evaluate(input);

        assertEquals(6, result.verdictLevel());
        assertEquals(VerdictStatus.PRELIM_ELIGIBLE, result.verdictStatus());
        assertEquals(12, result.appliedWarrantyMonths());
        assertEquals(LocalDate.of(2025, 1, 1), result.calcExpDate());
        assertTrue(result.reasonCodes().contains(ReasonCode.STATUTORY_FLOOR_APPLIED.getCode()));
    }

    @Test
    @DisplayName("用例 4: 整机过保、但故障部件（BATTERY）仍在保 -> 第 6 级 PRELIM_ELIGIBLE")
    void case04_wholeExpiredButComponentInWarranty_shouldReturnLevel6() {
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 1,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12), new ComponentMonths(ComponentType.BATTERY, 24)),
                Collections.emptyList());

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌",
                "PHONE",
                "Model-X",
                "OFFICIAL",
                LocalDate.of(2023, 1, 1),
                null,
                LocalDate.of(2023, 1, 1),
                ComponentType.BATTERY,
                LocalDate.of(2024, 6, 1), // 17个月后，整机已过保(12月)，但电池在保(24月)
                Collections.emptyMap(),
                Collections.emptyList(),
                List.of(rule),
                false
        );

        RuleTreeResult result = engine.evaluate(input);

        assertEquals(6, result.verdictLevel());
        assertEquals(VerdictStatus.PRELIM_ELIGIBLE, result.verdictStatus());
        assertEquals(LocalDate.of(2025, 1, 1), result.calcExpDate());
        assertEquals(24, result.appliedWarrantyMonths());
        assertEquals(WarrantySource.RULE, result.warrantySource());
    }

    @Test
    @DisplayName("用例 5: 进水 = TRUE 且三个日期全空 -> 先于第3级判定第 2 级 PRELIM_INELIGIBLE (R-22 回归确认)")
    void case05_liquidDamageTrueAndAllDatesNull_shouldReturnLevel2PrelimIneligible() {
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 1,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                List.of(new ExclusionDef("LIQUID_DAMAGE", "液体侵入")));

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌",
                "PHONE",
                "Model-X",
                "OFFICIAL",
                null, // 无购买日
                null, // 无签收日
                null, // 无开票日
                ComponentType.WHOLE,
                LocalDate.of(2024, 6, 1),
                Map.of("LIQUID_DAMAGE", FactAnswer.TRUE),
                Collections.emptyList(),
                List.of(rule),
                false
        );

        RuleTreeResult result = engine.evaluate(input);

        assertEquals(2, result.verdictLevel());
        assertEquals(VerdictStatus.PRELIM_INELIGIBLE, result.verdictStatus());
        assertEquals(ReasonCode.EXCLUSION_HIT.getCode(), result.primaryReasonCode());
        assertNull(result.calcStartDate());
        assertNull(result.calcExpDate());
        assertNull(result.appliedWarrantyMonths());
    }

    @Test
    @DisplayName("用例 6: 三个日期全空且无排除条件触发 -> 第 3 级 INSUFFICIENT_INFO (MISSING_START_DATE)")
    void case06_allDatesNullAndNoExclusionsTriggered_shouldReturnLevel3InsufficientInfo() {
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 1,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                List.of(new ExclusionDef("LIQUID_DAMAGE", "液体侵入")));

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌",
                "PHONE",
                "Model-X",
                "OFFICIAL",
                null,
                null,
                null,
                ComponentType.WHOLE,
                LocalDate.of(2024, 6, 1),
                Map.of("LIQUID_DAMAGE", FactAnswer.FALSE),
                Collections.emptyList(),
                List.of(rule),
                false
        );

        RuleTreeResult result = engine.evaluate(input);

        assertEquals(3, result.verdictLevel());
        assertEquals(VerdictStatus.INSUFFICIENT_INFO, result.verdictStatus());
        assertEquals(ReasonCode.MISSING_START_DATE.getCode(), result.primaryReasonCode());
        assertNull(result.calcStartDate());
        assertNull(result.calcExpDate());
    }

    @Test
    @DisplayName("用例 7: 用户手填 customExpiryDate -> warrantySource = USER, fallbackToWhole 补断言 (R-15)")
    @SuppressWarnings("unchecked")
    void case07_userCustomExpiryDateOverride_shouldReturnWarrantySourceUserAndAppliedMonthsNull() {
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 1,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList());

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌",
                "PHONE",
                "Model-X",
                "OFFICIAL",
                LocalDate.of(2024, 1, 1),
                null,
                LocalDate.of(2024, 1, 1),
                ComponentType.PANEL,
                LocalDate.of(2026, 1, 1),
                Collections.emptyMap(),
                List.of(new ComponentOverride(ComponentType.PANEL, null, LocalDate.of(2026, 6, 30))),
                List.of(rule),
                false
        );

        RuleTreeResult result = engine.evaluate(input);

        assertEquals(6, result.verdictLevel());
        assertEquals(VerdictStatus.PRELIM_ELIGIBLE, result.verdictStatus());
        assertEquals(WarrantySource.USER, result.warrantySource());
        assertNull(result.appliedWarrantyMonths());
        assertEquals(LocalDate.of(2026, 6, 30), result.calcExpDate());

        // 补断言 fallbackToWhole
        Map<String, Object> warranty = (Map<String, Object>) result.evidencePackage().get("warranty");
        assertNotNull(warranty);
        assertFalse((Boolean) warranty.get("fallbackToWhole"));
    }

    @Test
    @DisplayName("用例 8: 用户手填 warrantyMonths -> warrantySource = USER, 补 fallbackToWhole 断言 (R-15)")
    @SuppressWarnings("unchecked")
    void case08_userWarrantyMonthsOverride_shouldReturnWarrantySourceUserAndAppliedMonthsN() {
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 1,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList());

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌",
                "PHONE",
                "Model-X",
                "OFFICIAL",
                LocalDate.of(2024, 1, 1),
                null,
                LocalDate.of(2024, 1, 1),
                ComponentType.PANEL,
                LocalDate.of(2026, 1, 1),
                Collections.emptyMap(),
                List.of(new ComponentOverride(ComponentType.PANEL, 36, null)),
                List.of(rule),
                false
        );

        RuleTreeResult result = engine.evaluate(input);

        assertEquals(6, result.verdictLevel());
        assertEquals(VerdictStatus.PRELIM_ELIGIBLE, result.verdictStatus());
        assertEquals(WarrantySource.USER, result.warrantySource());
        assertEquals(36, result.appliedWarrantyMonths());
        assertEquals(LocalDate.of(2027, 1, 1), result.calcExpDate());

        Map<String, Object> warranty = (Map<String, Object>) result.evidencePackage().get("warranty");
        assertNotNull(warranty);
        assertFalse((Boolean) warranty.get("fallbackToWhole"));
    }

    @Test
    @DisplayName("用例 9: 存在 UNKNOWN 的排除条件，其余正常在保 -> 第 5 级 MANUAL_VERIFY (R-22 回归确认)")
    void case09_unknownExclusionAndInWarranty_shouldReturnLevel5ManualVerify() {
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 1,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                List.of(new ExclusionDef("IMPACT_DAMAGE", "外力碰撞")));

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌",
                "PHONE",
                "Model-X",
                "OFFICIAL",
                LocalDate.of(2024, 1, 1),
                null,
                LocalDate.of(2024, 1, 1),
                ComponentType.WHOLE,
                LocalDate.of(2024, 6, 1),
                Map.of("IMPACT_DAMAGE", FactAnswer.UNKNOWN),
                Collections.emptyList(),
                List.of(rule),
                false
        );

        RuleTreeResult result = engine.evaluate(input);

        assertEquals(5, result.verdictLevel());
        assertEquals(VerdictStatus.MANUAL_VERIFY, result.verdictStatus());
        assertEquals(ReasonCode.EXCLUSION_UNCERTAIN.getCode(), result.primaryReasonCode());
        assertEquals(LocalDate.of(2024, 1, 1), result.calcStartDate());
        assertEquals(LocalDate.of(2025, 1, 1), result.calcExpDate());
        assertEquals(12, result.appliedWarrantyMonths());
    }

    @Test
    @DisplayName("用例 10: 候选规则为空 -> 第 1 级 MANUAL_VERIFY 且原因细分诊断为 NO_RULE_FOR_BRAND")
    void case10_candidateRulesEmpty_shouldReturnLevel1ManualVerify() {
        RuleTreeInput input = new RuleTreeInput(
                "未知品牌",
                "PHONE",
                "Model-X",
                "OFFICIAL",
                LocalDate.of(2024, 1, 1),
                null,
                LocalDate.of(2024, 1, 1),
                ComponentType.WHOLE,
                LocalDate.of(2024, 6, 1),
                Collections.emptyMap(),
                Collections.emptyList(),
                Collections.emptyList(),
                false
        );

        RuleTreeResult result = engine.evaluate(input);

        assertEquals(1, result.verdictLevel());
        assertEquals(VerdictStatus.MANUAL_VERIFY, result.verdictStatus());
        assertEquals(ReasonCode.NO_RULE_FOR_BRAND.getCode(), result.primaryReasonCode());
        assertNull(result.matchedRuleId());
        assertNull(result.ruleCode());
        assertNull(result.ruleVersionNo());
    }

    @Test
    @DisplayName("用例 11: 月末加月：2024-01-31 加 1 个月 -> 2024-02-29（闰年 plusMonths 语义）")
    void case11_monthEndJan31PlusOneMonth_shouldReturnFeb29InLeapYear() {
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 1,
                List.of(new ComponentMonths(ComponentType.WHOLE, 1)),
                Collections.emptyList());

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌",
                "PHONE",
                "Model-X",
                "OFFICIAL",
                LocalDate.of(2024, 1, 31),
                null,
                LocalDate.of(2024, 1, 31),
                ComponentType.WHOLE,
                LocalDate.of(2024, 2, 28),
                Collections.emptyMap(),
                Collections.emptyList(),
                List.of(rule),
                false
        );

        RuleTreeResult result = engine.evaluate(input);

        assertEquals(6, result.verdictLevel());
        assertEquals(LocalDate.of(2024, 2, 29), result.calcExpDate());
    }

    @Test
    @DisplayName("用例 12: 档案 purchaseChannel 为空，规则 applicable_channels = ['OFFICIAL'] -> 规则不被判掉正常命中 (R-28 保留)")
    void case12_purchaseChannelNullAndRuleSpecifiesOfficial_shouldMatch() {
        RuleSnapshot rule = new RuleSnapshot(
                1L,
                "IT_PHONE_STD",
                1,
                "测试品牌",
                "PHONE",
                Collections.emptyList(),
                List.of("OFFICIAL"), // 规则指定渠道
                1,
                LocalDate.of(2020, 1, 1),
                null,
                List.of(StartDateSource.PURCHASE),
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList(),
                "https://example.com",
                "REPAIR",
                Collections.emptyList(),
                LocalDate.of(2024, 1, 1),
                "YES",
                null
        );

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌",
                "PHONE",
                "Model-X",
                null, // 档案购买渠道为空
                LocalDate.of(2024, 1, 1),
                null,
                null,
                ComponentType.WHOLE,
                LocalDate.of(2024, 6, 1),
                Collections.emptyMap(),
                Collections.emptyList(),
                List.of(rule),
                false
        );

        RuleTreeResult result = engine.evaluate(input);

        assertEquals(6, result.verdictLevel());
        assertEquals(1L, result.matchedRuleId());
    }

    @Test
    @DisplayName("用例 13: 档案 modelExact 为空，规则限定型号 -> 判 L3 MISSING_MODEL (R-27 改动定案)")
    void case13_modelExactNullAndRuleSpecifiesModel_shouldReturnLevel3MissingModel() {
        RuleSnapshot rule = new RuleSnapshot(
                1L,
                "IT_PHONE_STD",
                1,
                "测试品牌",
                "PHONE",
                List.of("14 Pro"), // 规则指定型号
                Collections.emptyList(),
                1,
                LocalDate.of(2020, 1, 1),
                null,
                List.of(StartDateSource.PURCHASE),
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList(),
                "https://example.com",
                "REPAIR",
                Collections.emptyList(),
                LocalDate.of(2024, 1, 1),
                "YES",
                null
        );

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌",
                "PHONE",
                null, // 档案型号为空
                "OFFICIAL",
                LocalDate.of(2024, 1, 1),
                null,
                null,
                ComponentType.WHOLE,
                LocalDate.of(2024, 6, 1),
                Collections.emptyMap(),
                Collections.emptyList(),
                List.of(rule),
                false
        );

        RuleTreeResult result = engine.evaluate(input);

        assertEquals(3, result.verdictLevel());
        assertEquals(VerdictStatus.INSUFFICIENT_INFO, result.verdictStatus());
        assertEquals(ReasonCode.MISSING_MODEL.getCode(), result.primaryReasonCode());
    }

    @Test
    @DisplayName("用例 14: 同权威等级两条规则取值范围相同或互不包含 -> 第 5 级 MANUAL_VERIFY 且 conflict 列表非空 (R-02)")
    void case14_sameAuthorityLevelOverlap_shouldReturnLevel5WithConflicts() {
        RuleSnapshot ruleA = new RuleSnapshot(
                10L,
                "IT_PHONE_RULE_A",
                1,
                "测试品牌",
                "PHONE",
                Collections.emptyList(),
                Collections.emptyList(),
                1, // 权威等级 1
                LocalDate.of(2024, 1, 1),
                LocalDate.of(2024, 12, 31),
                List.of(StartDateSource.PURCHASE),
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList(),
                "https://example.com/a",
                "REPAIR",
                Collections.emptyList(),
                LocalDate.of(2024, 1, 1),
                "YES",
                null
        );

        RuleSnapshot ruleB = new RuleSnapshot(
                11L,
                "IT_PHONE_RULE_B",
                1,
                "测试品牌",
                "PHONE",
                Collections.emptyList(),
                Collections.emptyList(),
                1, // 权威等级同样为 1
                LocalDate.of(2024, 6, 1),
                LocalDate.of(2025, 6, 1),
                List.of(StartDateSource.PURCHASE),
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList(),
                "https://example.com/b",
                "REPAIR",
                Collections.emptyList(),
                LocalDate.of(2024, 1, 1),
                "YES",
                null
        );

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌",
                "PHONE",
                "Model-X",
                "OFFICIAL",
                LocalDate.of(2024, 8, 1),
                null,
                null,
                ComponentType.WHOLE,
                LocalDate.of(2024, 9, 1),
                Collections.emptyMap(),
                Collections.emptyList(),
                List.of(ruleA, ruleB),
                false
        );

        RuleTreeResult result = engine.evaluate(input);

        assertEquals(5, result.verdictLevel());
        assertEquals(VerdictStatus.MANUAL_VERIFY, result.verdictStatus());
        assertEquals(ReasonCode.RULE_CONFLICT.getCode(), result.primaryReasonCode());

        @SuppressWarnings("unchecked")
        Map<String, Object> ruleSel = (Map<String, Object>) result.evidencePackage().get("ruleSelection");
        assertNotNull(ruleSel);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> conflicts = (List<Map<String, Object>>) ruleSel.get("conflict");
        assertNotNull(conflicts);
        assertEquals(2, conflicts.size());
    }

    @Test
    @DisplayName("用例 15: 权威等级 1 与 2 同时命中 -> 分层并行胜者并列、取更有利者，不判冲突 (R-01 重写)")
    void case15_authorityLevel1And2BothMatch_shouldPickLaterExpDateAndNotConflict() {
        RuleSnapshot ruleLaw = createStandardRule(1L, "IT_LAW_STD", 1,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList());

        RuleSnapshot ruleBrand = createStandardRule(2L, "IT_BRAND_STD", 2,
                List.of(new ComponentMonths(ComponentType.WHOLE, 24)),
                Collections.emptyList());

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌",
                "PHONE",
                "Model-X",
                "OFFICIAL",
                LocalDate.of(2024, 1, 1),
                null,
                LocalDate.of(2024, 1, 1),
                ComponentType.WHOLE,
                LocalDate.of(2024, 6, 1),
                Collections.emptyMap(),
                Collections.emptyList(),
                List.of(ruleBrand, ruleLaw),
                false
        );

        RuleTreeResult result = engine.evaluate(input);

        assertEquals(6, result.verdictLevel());
        assertEquals(VerdictStatus.PRELIM_ELIGIBLE, result.verdictStatus());
        // 厂商层 24 个月比法定层 12 个月更长 -> 采厂商层 2026-01-01
        assertEquals(LocalDate.of(2026, 1, 1), result.calcExpDate());
        assertEquals(24, result.appliedWarrantyMonths());
        assertEquals(2L, result.matchedRuleId());
        assertEquals("IT_BRAND_STD", result.ruleCode());

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> winners = (List<Map<String, Object>>) result.evidencePackage().get("winners");
        assertNotNull(winners);
        assertEquals(2, winners.size()); // 法定层与厂商层两层各选胜者并列
    }

    @Test
    @DisplayName("用例 16: 适用日只有 receiveDate -> applicableDateSource 为 RECEIVE，起算日按规则独立计算")
    void case16_receiveDateOnly_applicableDateSourceReceiveAndStartDateFollowsPriority() {
        RuleSnapshot rule = new RuleSnapshot(
                1L,
                "IT_PHONE_STD",
                1,
                "测试品牌",
                "PHONE",
                Collections.emptyList(),
                Collections.emptyList(),
                1,
                LocalDate.of(2020, 1, 1),
                null,
                List.of(StartDateSource.INVOICE, StartDateSource.RECEIVE, StartDateSource.PURCHASE),
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList(),
                "https://example.com",
                "REPAIR",
                Collections.emptyList(),
                LocalDate.of(2024, 1, 1),
                "YES",
                null
        );

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌",
                "PHONE",
                "Model-X",
                "OFFICIAL",
                null, // purchaseDate 为 null
                LocalDate.of(2024, 5, 1), // receiveDate
                LocalDate.of(2024, 6, 1), // invoiceDate
                ComponentType.WHOLE,
                LocalDate.of(2024, 7, 1),
                Collections.emptyMap(),
                Collections.emptyList(),
                List.of(rule),
                false
        );

        RuleTreeResult result = engine.evaluate(input);

        assertEquals(6, result.verdictLevel());
        assertEquals(LocalDate.of(2024, 6, 1), result.calcStartDate());

        @SuppressWarnings("unchecked")
        Map<String, Object> ruleSel = (Map<String, Object>) result.evidencePackage().get("ruleSelection");
        assertEquals("RECEIVE", ruleSel.get("applicableDateSource"));

        @SuppressWarnings("unchecked")
        Map<String, Object> startMap = (Map<String, Object>) result.evidencePackage().get("startDate");
        assertEquals("INVOICE", startMap.get("source"));
    }

    @Test
    @DisplayName("用例 17: 规则仅有主板行，申请电池行且无 WHOLE 行 -> 第 1 级 RULE_NO_COVERAGE (R-14/D2 改动)")
    void case17_ruleHasNeitherComponentNorWholeLine_shouldReturnLevel1() {
        RuleSnapshot rule = new RuleSnapshot(
                1L,
                "IT_PHONE_STD",
                1,
                "测试品牌",
                "PHONE",
                Collections.emptyList(),
                Collections.emptyList(),
                1,
                LocalDate.of(2020, 1, 1),
                null,
                List.of(StartDateSource.PURCHASE),
                List.of(new ComponentMonths(ComponentType.MAINBOARD, 24)),
                Collections.emptyList(),
                "https://example.com",
                "REPAIR",
                Collections.emptyList(),
                LocalDate.of(2024, 1, 1),
                "YES",
                null
        );

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌",
                "PHONE",
                "Model-X",
                "OFFICIAL",
                LocalDate.of(2024, 1, 1),
                null,
                null,
                ComponentType.BATTERY, // 请求部件为电池
                LocalDate.of(2024, 6, 1),
                Collections.emptyMap(),
                Collections.emptyList(),
                List.of(rule),
                false
        );

        RuleTreeResult result = engine.evaluate(input);

        assertEquals(1, result.verdictLevel());
        assertEquals(VerdictStatus.MANUAL_VERIFY, result.verdictStatus());
        assertEquals(ReasonCode.RULE_NO_COVERAGE.getCode(), result.primaryReasonCode());
    }

    @Test
    @DisplayName("R-11/R-12: D2 部件回退成对断言：PANEL 随整机回退 WHOLE=true，BATTERY 缺部件行不回退判 L1")
    @SuppressWarnings("unchecked")
    void d2_componentFallback_panelSucceeds_batteryFails() {
        // 规则仅有 WHOLE 行
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 1,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList());

        // 1. PANEL 请求（随整机回退）
        RuleTreeInput inputPanel = new RuleTreeInput(
                "测试品牌",
                "PHONE",
                "Model-X",
                "OFFICIAL",
                LocalDate.of(2024, 1, 1),
                null,
                LocalDate.of(2024, 1, 1),
                ComponentType.PANEL,
                LocalDate.of(2024, 6, 1),
                Collections.emptyMap(),
                Collections.emptyList(),
                List.of(rule),
                false
        );
        RuleTreeResult resPanel = engine.evaluate(inputPanel);
        assertEquals(6, resPanel.verdictLevel());
        Map<String, Object> warPanel = (Map<String, Object>) resPanel.evidencePackage().get("warranty");
        assertTrue((Boolean) warPanel.get("fallbackToWhole"));

        // 2. BATTERY 请求（不随整机回退 -> L1 RULE_NO_COVERAGE）
        RuleTreeInput inputBattery = new RuleTreeInput(
                "测试品牌",
                "PHONE",
                "Model-X",
                "OFFICIAL",
                LocalDate.of(2024, 1, 1),
                null,
                LocalDate.of(2024, 1, 1),
                ComponentType.BATTERY,
                LocalDate.of(2024, 6, 1),
                Collections.emptyMap(),
                Collections.emptyList(),
                List.of(rule),
                false
        );
        RuleTreeResult resBattery = engine.evaluate(inputBattery);
        assertEquals(1, resBattery.verdictLevel());
        assertEquals(ReasonCode.RULE_NO_COVERAGE.getCode(), resBattery.primaryReasonCode());
    }

    @Test
    @DisplayName("R-29: ACTIVATION 起算日正向、缺失与全枚举值分支覆盖")
    void case_activation_startDateCoverage() {
        // 1. 正向：优先级含 ACTIVATION 且填了 activationDate
        RuleSnapshot ruleAct = new RuleSnapshot(
                1L, "IT_ACT_RULE", 1, "测试品牌", "PHONE",
                Collections.emptyList(), Collections.emptyList(), 1,
                LocalDate.of(2020, 1, 1), null,
                List.of(StartDateSource.ACTIVATION, StartDateSource.PURCHASE),
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList(), "https://example.com", "REPAIR",
                Collections.emptyList(), LocalDate.of(2024, 1, 1), "YES", null
        );

        RuleTreeInput inputAct = new RuleTreeInput(
                "测试品牌", "PHONE", "Model-X", "OFFICIAL",
                LocalDate.of(2024, 1, 1), null, null,
                ComponentType.WHOLE, LocalDate.of(2024, 6, 1),
                Collections.emptyMap(), Collections.emptyList(),
                List.of(ruleAct), false,
                LocalDate.of(2024, 2, 1), // activationDate
                "CN_MAINLAND", "NEW", "测试品牌", null, false,
                "NONE", null, List.of(), LogicParams.defaultParams(), "WHOLE"
        );
        RuleTreeResult resAct = engine.evaluate(inputAct);
        assertEquals(6, resAct.verdictLevel());
        assertEquals(LocalDate.of(2024, 2, 1), resAct.calcStartDate());
        assertEquals(LocalDate.of(2025, 2, 1), resAct.calcExpDate());

        // 2. 缺失：优先级含 ACTIVATION 但未填 activationDate -> L3 MISSING_START_DATE
        RuleTreeInput inputActMissing = new RuleTreeInput(
                "测试品牌", "PHONE", "Model-X", "OFFICIAL",
                null, null, null,
                ComponentType.WHOLE, LocalDate.of(2024, 6, 1),
                Collections.emptyMap(), Collections.emptyList(),
                List.of(ruleAct), false,
                null, // 未填 activationDate
                "CN_MAINLAND", "NEW", "测试品牌", null, false,
                "NONE", null, List.of(), LogicParams.defaultParams(), "WHOLE"
        );
        RuleTreeResult resMissing = engine.evaluate(inputActMissing);
        assertEquals(3, resMissing.verdictLevel());
        assertEquals(ReasonCode.MISSING_START_DATE.getCode(), resMissing.primaryReasonCode());

        // 3. 全枚举值覆盖：遍历 StartDateSource.values()
        for (StartDateSource source : StartDateSource.values()) {
            RuleSnapshot r = new RuleSnapshot(
                    1L, "IT_RULE_" + source.name(), 1, "测试品牌", "PHONE",
                    Collections.emptyList(), Collections.emptyList(), 1,
                    LocalDate.of(2020, 1, 1), null,
                    List.of(source),
                    List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                    Collections.emptyList(), "https://example.com", "REPAIR",
                    Collections.emptyList(), LocalDate.of(2024, 1, 1), "YES", null
            );
            RuleTreeInput inp = new RuleTreeInput(
                    "测试品牌", "PHONE", "Model-X", "OFFICIAL",
                    LocalDate.of(2024, 1, 1), LocalDate.of(2024, 1, 2), LocalDate.of(2024, 1, 3),
                    ComponentType.WHOLE, LocalDate.of(2024, 6, 1),
                    Collections.emptyMap(), Collections.emptyList(),
                    List.of(r), false,
                    LocalDate.of(2024, 1, 4), // activationDate
                    "CN_MAINLAND", "NEW", "测试品牌", null, false,
                    "NONE", null, List.of(), LogicParams.defaultParams(), "WHOLE"
            );
            RuleTreeResult res = engine.evaluate(inp);
            assertNotNull(res.calcStartDate(), "StartDateSource." + source.name() + " 必须能解析出起算日");
        }
    }

    @Test
    @DisplayName("C52: 预检 precheck 缺失清单与随后核验 L3 缺失清单严格一致")
    void c52_precheckMissingConsistentWithEvaluateL3() {
        RuleSnapshot rule = new RuleSnapshot(
                1L, "IT_PHONE_STD", 1, "测试品牌", "PHONE",
                List.of("14 Pro"), // 限定型号
                Collections.emptyList(), 1,
                LocalDate.of(2020, 1, 1), null,
                List.of(StartDateSource.PURCHASE),
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList(), "https://example.com", "REPAIR",
                List.of("CN_MAINLAND"), // 限定地区
                LocalDate.of(2024, 1, 1), "YES", null
        );

        RuleTreeInput inputMissing = new RuleTreeInput(
                "测试品牌", "PHONE",
                null, // 缺少型号
                "OFFICIAL",
                LocalDate.of(2024, 1, 1), null, null,
                ComponentType.WHOLE, LocalDate.of(2024, 6, 1),
                Collections.emptyMap(), Collections.emptyList(),
                List.of(rule), false,
                null,
                null, // 缺少地区
                "NEW", "测试品牌", null, false,
                "NONE", null, List.of(), LogicParams.defaultParams(), "WHOLE"
        );

        // 预检
        List<String> precheckMissing = engine.precheck(inputMissing);

        // 核验
        RuleTreeResult evalResult = engine.evaluate(inputMissing);

        assertEquals(3, evalResult.verdictLevel());
        @SuppressWarnings("unchecked")
        List<String> evalMissing = (List<String>) evalResult.evidencePackage().get("missingDimensions");

        assertEquals(precheckMissing, evalMissing, "预检缺失清单必须与随后核验 L3 清单严格一致");
        assertEquals(List.of(ReasonCode.MISSING_MODEL.getCode(), ReasonCode.MISSING_REGION.getCode()), precheckMissing);
        assertEquals(ReasonCode.MISSING_MODEL.getCode(), evalResult.primaryReasonCode());
    }

    @Test
    @DisplayName("C05: 型号、地区、渠道同时缺失 -> 一次列全 MISSING_MODEL / MISSING_REGION / MISSING_CHANNEL，固定顺序，主原因 MISSING_MODEL")
    void c05_missingModelRegionChannelAllPresent_fixedOrderAndPrimaryReasonModel() {
        RuleSnapshot rule = new RuleSnapshot(
                1L, "IT_PHONE_SPEC", 1, "测试品牌", "PHONE",
                List.of("14 Pro"), // 限定型号
                List.of("OFFICIAL"), // 限定渠道
                1,
                LocalDate.of(2020, 1, 1), null,
                List.of(StartDateSource.PURCHASE),
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList(),
                "https://example.com/spec", "REPAIR",
                List.of("CN_MAINLAND"), // 限定地区
                LocalDate.of(2024, 1, 1), "YES", null
        );

        RuleTreeInput inputMissing = new RuleTreeInput(
                "测试品牌", "PHONE",
                null, // 缺失型号
                "UNKNOWN", // 渠道未填/占位符（非 null）
                LocalDate.of(2024, 1, 1), null, null,
                ComponentType.WHOLE,
                LocalDate.of(2024, 6, 1),
                Collections.emptyMap(), Collections.emptyList(),
                List.of(rule), false,
                null,
                "UNKNOWN", // 缺失地区
                "NEW", "测试品牌", null, false,
                "NONE", null, List.of(), LogicParams.defaultParams(), null
        );

        // 预检验证
        List<String> precheckMissing = engine.precheck(inputMissing);
        assertEquals(List.of(
                ReasonCode.MISSING_MODEL.getCode(),
                ReasonCode.MISSING_REGION.getCode(),
                ReasonCode.MISSING_CHANNEL.getCode()
        ), precheckMissing, "预检必须按 MISSING_MODEL > MISSING_REGION > MISSING_CHANNEL 固定顺序返回三码");

        // 核验验证
        RuleTreeResult evalResult = engine.evaluate(inputMissing);
        assertEquals(3, evalResult.verdictLevel());
        assertEquals(VerdictStatus.INSUFFICIENT_INFO, evalResult.verdictStatus());
        @SuppressWarnings("unchecked")
        List<String> evalMissing = (List<String>) evalResult.evidencePackage().get("missingDimensions");
        assertEquals(precheckMissing, evalMissing, "预检与 evaluate L3 缺失清单严格一致");
        assertEquals(ReasonCode.MISSING_MODEL.getCode(), evalResult.primaryReasonCode(), "主原因定序必须为 MISSING_MODEL");
    }

    @Test
    @DisplayName("C58: 字典外部件 (faultComponent == null) -> L1 COMPONENT_NOT_IN_DICT")
    void c58_faultComponentNotInDict_shouldReturnLevel1() {
        RuleTreeInput input = new RuleTreeInput(
                "测试品牌", "PHONE", "Model-X", "OFFICIAL",
                LocalDate.of(2024, 1, 1), null, LocalDate.of(2024, 1, 1),
                null, // 字典外部件
                LocalDate.of(2024, 6, 1),
                Collections.emptyMap(), Collections.emptyList(),
                Collections.emptyList(), false,
                null, "CN_MAINLAND", "NEW", "测试品牌", null, false,
                "NONE", null, List.of(), LogicParams.defaultParams(), "KEYBOARD"
        );

        RuleTreeResult result = engine.evaluate(input);

        assertEquals(1, result.verdictLevel());
        assertEquals(VerdictStatus.MANUAL_VERIFY, result.verdictStatus());
        assertEquals(ReasonCode.COMPONENT_NOT_IN_DICT.getCode(), result.primaryReasonCode());
    }

    @Test
    @DisplayName("C57: 品类 OTHER -> L1 CATEGORY_NOT_COVERED")
    void c57_categoryOther_shouldReturnLevel1() {
        RuleTreeInput input = new RuleTreeInput(
                "测试品牌", "OTHER", "Model-X", "OFFICIAL",
                LocalDate.of(2024, 1, 1), null, LocalDate.of(2024, 1, 1),
                ComponentType.WHOLE,
                LocalDate.of(2024, 6, 1),
                Collections.emptyMap(), Collections.emptyList(),
                Collections.emptyList(), false
        );

        RuleTreeResult result = engine.evaluate(input);

        assertEquals(1, result.verdictLevel());
        assertEquals(VerdictStatus.MANUAL_VERIFY, result.verdictStatus());
        assertEquals(ReasonCode.CATEGORY_NOT_COVERED.getCode(), result.primaryReasonCode());
    }

    @Test
    @DisplayName("C63: 规则核对日期超过 reviewCycleDays (180天) -> 附带 RULE_STALE_NOTICE，不降级")
    void c63_ruleStaleNotice_incidentalNotDegraded() {
        RuleSnapshot rule = new RuleSnapshot(
                1L, "IT_PHONE_STD", 1, "测试品牌", "PHONE",
                Collections.emptyList(), Collections.emptyList(), 1,
                LocalDate.of(2020, 1, 1), null,
                List.of(StartDateSource.PURCHASE),
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList(), "https://example.com", "REPAIR",
                Collections.emptyList(),
                LocalDate.of(2023, 1, 1), // 200多天前核对
                "YES", null
        );

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌", "PHONE", "Model-X", "OFFICIAL",
                LocalDate.of(2024, 1, 1), null, null,
                ComponentType.WHOLE,
                LocalDate.of(2024, 6, 1), // 距 2023-01-01 > 180 天
                Collections.emptyMap(), Collections.emptyList(),
                List.of(rule), false
        );

        RuleTreeResult result = engine.evaluate(input);

        assertEquals(6, result.verdictLevel()); // 不降级
        assertTrue(result.reasonCodes().contains(ReasonCode.RULE_STALE_NOTICE.getCode()));
    }

    @Test
    @DisplayName("C38: 基础 L4 + 在期延保覆盖该部件 -> 降级为 L5 EXTENDED_WARRANTY_ACTIVE")
    void c38_expiredWithActiveExtendedWarranty_shouldDegradeToLevel5() {
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 1,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList());

        ExtendedWarrantyItem ext = new ExtendedWarrantyItem(
                100L, "WHOLE", List.of("WHOLE"),
                LocalDate.of(2025, 12, 31), 24, "ACTIVE"
        );

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌", "PHONE", "Model-X", "OFFICIAL",
                LocalDate.of(2023, 1, 1), null, null,
                ComponentType.WHOLE,
                LocalDate.of(2024, 6, 1), // 原厂保修 12 个月已于 2024-01-01 到期 (基础 L4)
                Collections.emptyMap(), Collections.emptyList(),
                List.of(rule), true,
                null, "CN_MAINLAND", "NEW", "测试品牌", null, false,
                "NONE", null, List.of(ext), LogicParams.defaultParams(), "WHOLE"
        );

        RuleTreeResult result = engine.evaluate(input);

        assertEquals(5, result.verdictLevel());
        assertEquals(ReasonCode.EXTENDED_WARRANTY_ACTIVE.getCode(), result.primaryReasonCode());
        assertTrue(result.reasonCodes().contains(ReasonCode.OUT_OF_WARRANTY.getCode()));
        assertTrue(result.reasonCodes().contains(ReasonCode.EXTENDED_WARRANTY_ACTIVE.getCode()));
    }

    @Test
    @DisplayName("C40/C41: 二手来源不可转让判 L2 NOT_TRANSFERABLE；转让未明确判 L5 TRANSFER_POLICY_UNKNOWN")
    void c40_c41_secondHandTransferability() {
        // 1. 不可转让 -> L2
        RuleSnapshot ruleNo = new RuleSnapshot(
                1L, "IT_NO_TRANS", 1, "测试品牌", "PHONE",
                Collections.emptyList(), Collections.emptyList(), 2,
                LocalDate.of(2020, 1, 1), null,
                List.of(StartDateSource.PURCHASE),
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList(), "https://example.com", "REPAIR",
                Collections.emptyList(), LocalDate.of(2024, 1, 1), "NO", null
        );
        RuleTreeInput inputNo = new RuleTreeInput(
                "测试品牌", "PHONE", "Model-X", "OFFICIAL",
                LocalDate.of(2024, 1, 1), null, null,
                ComponentType.WHOLE, LocalDate.of(2024, 6, 1),
                Collections.emptyMap(), Collections.emptyList(),
                List.of(ruleNo), false,
                null, "CN_MAINLAND", "SECOND_HAND", "测试品牌", null, false,
                "NONE", null, List.of(), LogicParams.defaultParams(), "WHOLE"
        );
        RuleTreeResult resNo = engine.evaluate(inputNo);
        assertEquals(2, resNo.verdictLevel());
        assertEquals(ReasonCode.NOT_TRANSFERABLE.getCode(), resNo.primaryReasonCode());

        // 2. 转让未明确 -> L5
        RuleSnapshot ruleUnverified = new RuleSnapshot(
                2L, "IT_UNVERIFIED", 1, "测试品牌", "PHONE",
                Collections.emptyList(), Collections.emptyList(), 2,
                LocalDate.of(2020, 1, 1), null,
                List.of(StartDateSource.PURCHASE),
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList(), "https://example.com", "REPAIR",
                Collections.emptyList(), LocalDate.of(2024, 1, 1), "UNVERIFIED", null
        );
        RuleTreeInput inputUnv = new RuleTreeInput(
                "测试品牌", "PHONE", "Model-X", "OFFICIAL",
                LocalDate.of(2024, 1, 1), null, null,
                ComponentType.WHOLE, LocalDate.of(2024, 6, 1),
                Collections.emptyMap(), Collections.emptyList(),
                List.of(ruleUnverified), false,
                null, "CN_MAINLAND", "SECOND_HAND", "测试品牌", null, false,
                "NONE", null, List.of(), LogicParams.defaultParams(), "WHOLE"
        );
        RuleTreeResult resUnv = engine.evaluate(inputUnv);
        assertEquals(5, resUnv.verdictLevel());
        assertEquals(ReasonCode.TRANSFER_POLICY_UNKNOWN.getCode(), resUnv.primaryReasonCode());
    }

    @Test
    @DisplayName("补充用例: 引擎无状态纯函数性断言（同一输入调用两次结果完全一致）")
    void supplementary_statelessness_sameInputCalledTwice_shouldBeIdentical() {
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 1,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                List.of(new ExclusionDef("LIQUID_DAMAGE", "液体侵入")));

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌",
                "PHONE",
                "Model-X",
                "OFFICIAL",
                LocalDate.of(2024, 1, 1),
                null,
                LocalDate.of(2024, 1, 1),
                ComponentType.WHOLE,
                LocalDate.of(2024, 6, 1),
                Map.of("LIQUID_DAMAGE", FactAnswer.FALSE),
                Collections.emptyList(),
                List.of(rule),
                true // hasExtendedWarranty
        );

        RuleTreeResult result1 = engine.evaluate(input);
        RuleTreeResult result2 = engine.evaluate(input);

        assertEquals(result1, result2);
        assertTrue(result1.nextAction().hint().contains("延保"));
    }

    // 官方对比与回填测试（C25, C26, C29-C33, C60, C66）

    @Test
    @DisplayName("C25: 用户手填36个月、规则默认12个月、无官方回填 -> L5 USER_PERIOD_UNPROVEN + 附带 USER_PERIOD_DIFFERS")
    void test_C25_userPeriodUnproven_withoutBackfill() {
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 2,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList());

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌", "PHONE", "Model-X", "OFFICIAL",
                LocalDate.of(2023, 1, 1), null, null,
                ComponentType.WHOLE, LocalDate.of(2024, 6, 1),
                Collections.emptyMap(),
                List.of(new ComponentOverride(ComponentType.WHOLE, 36, null)),
                List.of(rule), false, null, "CN_MAINLAND", "NEW", "测试品牌", null, false,
                "NONE", null, List.of(), LogicParams.defaultParams(), "WHOLE"
        );

        RuleTreeResult result = engine.evaluate(input);
        assertEquals(5, result.verdictLevel());
        assertEquals(ReasonCode.USER_PERIOD_UNPROVEN.getCode(), result.primaryReasonCode());
        assertTrue(result.reasonCodes().contains(ReasonCode.USER_PERIOD_UNPROVEN.getCode()));
        assertTrue(result.reasonCodes().contains(ReasonCode.USER_PERIOD_DIFFERS.getCode()));
        assertEquals(EvidenceGrade.SELF_REPORTED.name(), result.evidenceGrade());
    }

    @Test
    @DisplayName("C26: 用户手填36个月、规则默认12个月、有效官方回填一致 -> 解除 USER_PERIOD_UNPROVEN -> L6，留痕 downgradeLifted=true")
    void test_C26_userPeriodUnproven_liftedByValidBackfill() {
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 2,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList());

        // 用户手填 36 月，官方回填到期日 2026-01-01，有效性 true
        OfficialBackfill backfill = new OfficialBackfill(
                101L, "OFFICIAL_QUERY_PAGE", "COVERED",
                LocalDate.of(2026, 1, 1), Boolean.TRUE, "WHOLE",
                LocalDate.of(2024, 5, 20), true, null
        );

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌", "PHONE", "Model-X", "OFFICIAL",
                LocalDate.of(2023, 1, 1), null, null,
                ComponentType.WHOLE, LocalDate.of(2024, 6, 1),
                Collections.emptyMap(),
                List.of(new ComponentOverride(ComponentType.WHOLE, 36, null)),
                List.of(rule), false, null, "CN_MAINLAND", "NEW", "测试品牌", null, false,
                "NONE", backfill, List.of(), LogicParams.defaultParams(), "WHOLE"
        );

        RuleTreeResult result = engine.evaluate(input);
        assertEquals(6, result.verdictLevel());
        assertFalse(result.reasonCodes().contains(ReasonCode.USER_PERIOD_UNPROVEN.getCode()));
        assertEquals(EvidenceGrade.OFFICIAL_BACKFILLED.name(), result.evidenceGrade());

        @SuppressWarnings("unchecked")
        Map<String, Object> bfEvidence = (Map<String, Object>) result.evidencePackage().get("officialBackfill");
        assertNotNull(bfEvidence);
        assertEquals(Boolean.TRUE, bfEvidence.get("isValid"));
        assertEquals(Boolean.TRUE, bfEvidence.get("participated"));
        assertEquals(Boolean.TRUE, bfEvidence.get("downgradeLifted"));
    }

    @Test
    @DisplayName("C29: 在保范围相同、官方到期日与系统相差40天 -> L5 OFFICIAL_MISMATCH")
    void test_C29_officialMismatch_dateDifference40Days() {
        // 系统规则到期日: 2024-01-01 + 12月 = 2025-01-01
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 2,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList());

        // 官方回填到期日: 2025-02-10 (相差 40 天 > dateToleranceDays 3)
        OfficialBackfill backfill = new OfficialBackfill(
                102L, "OFFICIAL_QUERY_PAGE", "COVERED",
                LocalDate.of(2025, 2, 10), Boolean.TRUE, "WHOLE",
                LocalDate.of(2024, 6, 1), true, null
        );

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌", "PHONE", "Model-X", "OFFICIAL",
                LocalDate.of(2024, 1, 1), null, null,
                ComponentType.WHOLE, LocalDate.of(2024, 6, 1),
                Collections.emptyMap(), Collections.emptyList(),
                List.of(rule), false, null, "CN_MAINLAND", "NEW", "测试品牌", null, false,
                "NONE", backfill, List.of(), LogicParams.defaultParams(), "WHOLE"
        );

        RuleTreeResult result = engine.evaluate(input);
        assertEquals(5, result.verdictLevel());
        assertEquals(ReasonCode.OFFICIAL_MISMATCH.getCode(), result.primaryReasonCode());
        assertTrue(result.reasonCodes().contains(ReasonCode.OFFICIAL_MISMATCH.getCode()));

        @SuppressWarnings("unchecked")
        Map<String, Object> bf = (Map<String, Object>) result.evidencePackage().get("officialBackfill");
        assertNotNull(bf);
        assertEquals("MISMATCH", bf.get("comparison"));
        assertEquals(40L, bf.get("diffDays"));
        assertEquals(Boolean.TRUE, bf.get("recheckSuggested"));
    }

    @Test
    @DisplayName("C30: 系统判过保（基础L4），但回填显示在保（COVERED）-> 降级为 L5 OFFICIAL_MISMATCH")
    void test_C30_officialMismatch_baseline4_systemExpired_backfillCovered() {
        // 系统规则: 2022-01-01 + 12月 = 2023-01-01，申报日 2024-06-01 -> 系统基础 L4 (已过保)
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 2,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList());

        // 官方回填无到期日，但状态为 COVERED (在保) -> 状态冲突
        OfficialBackfill backfill = new OfficialBackfill(
                103L, "OFFICIAL_SERVICE_CALL", "COVERED",
                null, Boolean.TRUE, "WHOLE",
                LocalDate.of(2024, 6, 1), true, null
        );

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌", "PHONE", "Model-X", "OFFICIAL",
                LocalDate.of(2022, 1, 1), null, null,
                ComponentType.WHOLE, LocalDate.of(2024, 6, 1),
                Collections.emptyMap(), Collections.emptyList(),
                List.of(rule), false, null, "CN_MAINLAND", "NEW", "测试品牌", null, false,
                "NONE", backfill, List.of(), LogicParams.defaultParams(), "WHOLE"
        );

        RuleTreeResult result = engine.evaluate(input);
        assertEquals(5, result.verdictLevel());
        assertEquals(ReasonCode.OFFICIAL_MISMATCH.getCode(), result.primaryReasonCode());
        assertTrue(result.reasonCodes().contains(ReasonCode.OUT_OF_WARRANTY.getCode()));
        assertTrue(result.reasonCodes().contains(ReasonCode.OFFICIAL_MISMATCH.getCode()));
    }

    @Test
    @DisplayName("C31: 回填范围不匹配（回填整机WHOLE、核验电池BATTERY）-> 仅展示不参与比对，不降级")
    void test_C31_scopeMismatch_onlyDisplay_notParticipated() {
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 2,
                List.of(new ComponentMonths(ComponentType.BATTERY, 12)),
                Collections.emptyList());

        // 回填范围为 WHOLE，而核验部件为 BATTERY，Service 层标记 isValid = false, invalidReason = SCOPE_MISMATCH
        OfficialBackfill backfill = new OfficialBackfill(
                104L, "OFFICIAL_QUERY_PAGE", "EXPIRED",
                LocalDate.of(2023, 1, 1), Boolean.FALSE, "WHOLE",
                LocalDate.of(2024, 5, 1), false, "SCOPE_MISMATCH"
        );

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌", "PHONE", "Model-X", "OFFICIAL",
                LocalDate.of(2024, 1, 1), null, null,
                ComponentType.BATTERY, LocalDate.of(2024, 6, 1),
                Collections.emptyMap(), Collections.emptyList(),
                List.of(rule), false, null, "CN_MAINLAND", "NEW", "测试品牌", null, false,
                "NONE", backfill, List.of(), LogicParams.defaultParams(), "BATTERY"
        );

        RuleTreeResult result = engine.evaluate(input);
        assertEquals(6, result.verdictLevel()); // 基础 L6 不受影响
        assertFalse(result.reasonCodes().contains(ReasonCode.OFFICIAL_MISMATCH.getCode()));

        @SuppressWarnings("unchecked")
        Map<String, Object> bf = (Map<String, Object>) result.evidencePackage().get("officialBackfill");
        assertNotNull(bf);
        assertEquals(Boolean.FALSE, bf.get("isValid"));
        assertEquals("SCOPE_MISMATCH", bf.get("invalidReason"));
        assertEquals(Boolean.FALSE, bf.get("participated"));
    }

    @Test
    @DisplayName("C32: 回填已失效（超90天或快照不一致）-> 不参与比对，不降级")
    void test_C32_expiredOrBasisMismatch_notParticipated() {
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 2,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList());

        OfficialBackfill backfill = new OfficialBackfill(
                105L, "OFFICIAL_QUERY_PAGE", "EXPIRED",
                LocalDate.of(2023, 1, 1), Boolean.FALSE, "WHOLE",
                LocalDate.of(2024, 1, 1), false, "EXPIRED"
        );

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌", "PHONE", "Model-X", "OFFICIAL",
                LocalDate.of(2024, 1, 1), null, null,
                ComponentType.WHOLE, LocalDate.of(2024, 6, 1),
                Collections.emptyMap(), Collections.emptyList(),
                List.of(rule), false, null, "CN_MAINLAND", "NEW", "测试品牌", null, false,
                "NONE", backfill, List.of(), LogicParams.defaultParams(), "WHOLE"
        );

        RuleTreeResult result = engine.evaluate(input);
        assertEquals(6, result.verdictLevel());
        assertFalse(result.reasonCodes().contains(ReasonCode.OFFICIAL_MISMATCH.getCode()));

        @SuppressWarnings("unchecked")
        Map<String, Object> bf = (Map<String, Object>) result.evidencePackage().get("officialBackfill");
        assertNotNull(bf);
        assertEquals(Boolean.FALSE, bf.get("isValid"));
        assertEquals("EXPIRED", bf.get("invalidReason"));
        assertEquals(Boolean.FALSE, bf.get("participated"));
    }

    @Test
    @DisplayName("C33: 官方到期日与系统相差2天（<=容差3天）-> 一致不降级，记录显示相差2天")
    void test_C33_matchWithinTolerance() {
        // 系统到期日: 2024-01-01 + 12月 = 2025-01-01
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 2,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList());

        // 官方到期日: 2025-01-03 (相差 2 天 <= 3 天)
        OfficialBackfill backfill = new OfficialBackfill(
                106L, "OFFICIAL_QUERY_PAGE", "COVERED",
                LocalDate.of(2025, 1, 3), Boolean.TRUE, "WHOLE",
                LocalDate.of(2024, 6, 1), true, null
        );

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌", "PHONE", "Model-X", "OFFICIAL",
                LocalDate.of(2024, 1, 1), null, null,
                ComponentType.WHOLE, LocalDate.of(2024, 6, 1),
                Collections.emptyMap(), Collections.emptyList(),
                List.of(rule), false, null, "CN_MAINLAND", "NEW", "测试品牌", null, false,
                "NONE", backfill, List.of(), LogicParams.defaultParams(), "WHOLE"
        );

        RuleTreeResult result = engine.evaluate(input);
        assertEquals(6, result.verdictLevel()); // 一致不降级
        assertFalse(result.reasonCodes().contains(ReasonCode.OFFICIAL_MISMATCH.getCode()));

        @SuppressWarnings("unchecked")
        Map<String, Object> bf = (Map<String, Object>) result.evidencePackage().get("officialBackfill");
        assertNotNull(bf);
        assertEquals("MATCH", bf.get("comparison"));
        assertEquals(2L, bf.get("diffDays"));
        assertEquals(Boolean.TRUE, bf.get("participated"));
        assertEquals(Boolean.FALSE, bf.get("recheckSuggested"));
    }

    @Test
    @DisplayName("C60: 官方未查到（NOT_FOUND）-> 基础 L6 降为 L5 OFFICIAL_NOT_FOUND；基础 L4 不降级")
    void test_C60_officialNotFound_baseline6Downgrades_baseline4DoesNot() {
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 2,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList());

        OfficialBackfill backfill = new OfficialBackfill(
                107L, "OFFICIAL_QUERY_PAGE", "NOT_FOUND",
                null, null, "WHOLE",
                LocalDate.of(2024, 6, 1), true, null
        );

        // 1. 基础 L6: 申报日在保 -> 降级为 L5 OFFICIAL_NOT_FOUND
        RuleTreeInput inputL6 = new RuleTreeInput(
                "测试品牌", "PHONE", "Model-X", "OFFICIAL",
                LocalDate.of(2024, 1, 1), null, null,
                ComponentType.WHOLE, LocalDate.of(2024, 6, 1),
                Collections.emptyMap(), Collections.emptyList(),
                List.of(rule), false, null, "CN_MAINLAND", "NEW", "测试品牌", null, false,
                "NONE", backfill, List.of(), LogicParams.defaultParams(), "WHOLE"
        );
        RuleTreeResult resultL6 = engine.evaluate(inputL6);
        assertEquals(5, resultL6.verdictLevel());
        assertEquals(ReasonCode.OFFICIAL_NOT_FOUND.getCode(), resultL6.primaryReasonCode());

        // 2. 基础 L4: 申报日已过保 (2022-01-01 + 12月 = 2023-01-01 < 2024-06-01) -> 保持 L4 不降级
        RuleTreeInput inputL4 = new RuleTreeInput(
                "测试品牌", "PHONE", "Model-X", "OFFICIAL",
                LocalDate.of(2022, 1, 1), null, null,
                ComponentType.WHOLE, LocalDate.of(2024, 6, 1),
                Collections.emptyMap(), Collections.emptyList(),
                List.of(rule), false, null, "CN_MAINLAND", "NEW", "测试品牌", null, false,
                "NONE", backfill, List.of(), LogicParams.defaultParams(), "WHOLE"
        );
        RuleTreeResult resultL4 = engine.evaluate(inputL4);
        assertEquals(4, resultL4.verdictLevel());
        assertEquals(ReasonCode.OUT_OF_WARRANTY.getCode(), resultL4.primaryReasonCode());
        assertFalse(resultL4.reasonCodes().contains(ReasonCode.OFFICIAL_NOT_FOUND.getCode()));
    }

    @Test
    @DisplayName("C66: 基础 L6 同时触发 EXCLUSION_UNCERTAIN 与 OFFICIAL_MISMATCH -> L5，主原因为 OFFICIAL_MISMATCH")
    void test_C66_exclusionUncertain_and_officialMismatch_priorityOrder() {
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 2,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                List.of(new ExclusionDef("LIQUID_DAMAGE", "进液损坏")));

        // 官方到期日相差 40 天 -> 触发 OFFICIAL_MISMATCH
        OfficialBackfill backfill = new OfficialBackfill(
                108L, "OFFICIAL_QUERY_PAGE", "COVERED",
                LocalDate.of(2025, 2, 10), Boolean.TRUE, "WHOLE",
                LocalDate.of(2024, 6, 1), true, null
        );

        // 排除项留空 -> 触发 EXCLUSION_UNCERTAIN
        RuleTreeInput input = new RuleTreeInput(
                "测试品牌", "PHONE", "Model-X", "OFFICIAL",
                LocalDate.of(2024, 1, 1), null, null,
                ComponentType.WHOLE, LocalDate.of(2024, 6, 1),
                Map.of("LIQUID_DAMAGE", FactAnswer.UNKNOWN),
                Collections.emptyList(),
                List.of(rule), false, null, "CN_MAINLAND", "NEW", "测试品牌", null, false,
                "NONE", backfill, List.of(), LogicParams.defaultParams(), "WHOLE"
        );

        RuleTreeResult result = engine.evaluate(input);
        assertEquals(5, result.verdictLevel());
        // 主原因依据优先级：OFFICIAL_MISMATCH > EXCLUSION_UNCERTAIN
        assertEquals(ReasonCode.OFFICIAL_MISMATCH.getCode(), result.primaryReasonCode());
        assertTrue(result.reasonCodes().contains(ReasonCode.EXCLUSION_UNCERTAIN.getCode()));
        assertTrue(result.reasonCodes().contains(ReasonCode.OFFICIAL_MISMATCH.getCode()));
    }

    @Test
    @DisplayName("回填 OTHER 状态只展示不参与比对，不触发原因码")
    void test_officialBackfill_resultStatusOther_onlyDisplay_notParticipated() {
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 2,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList());

        OfficialBackfill backfill = new OfficialBackfill(
                109L, "RECEIPT", "OTHER",
                null, null, "WHOLE",
                LocalDate.of(2024, 6, 1), false, "RESULT_STATUS_OTHER"
        );

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌", "PHONE", "Model-X", "OFFICIAL",
                LocalDate.of(2024, 1, 1), null, null,
                ComponentType.WHOLE, LocalDate.of(2024, 6, 1),
                Collections.emptyMap(), Collections.emptyList(),
                List.of(rule), false, null, "CN_MAINLAND", "NEW", "测试品牌", null, false,
                "NONE", backfill, List.of(), LogicParams.defaultParams(), "WHOLE"
        );

        RuleTreeResult result = engine.evaluate(input);
        assertEquals(6, result.verdictLevel());
        assertFalse(result.reasonCodes().contains(ReasonCode.OFFICIAL_MISMATCH.getCode()));
        assertFalse(result.reasonCodes().contains(ReasonCode.OFFICIAL_NOT_FOUND.getCode()));

        @SuppressWarnings("unchecked")
        Map<String, Object> bf = (Map<String, Object>) result.evidencePackage().get("officialBackfill");
        assertNotNull(bf);
        assertEquals("OTHER", bf.get("comparison"));
        assertEquals(Boolean.FALSE, bf.get("participated"));
    }

    @Test
    @DisplayName("证据包完整性：12个旧根键一个不删 + officialBackfill新根键包含14个字段")
    void test_evidencePackage_containsAll12OldKeysAndOfficialBackfill() {
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 2,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList());

        OfficialBackfill backfill = new OfficialBackfill(
                110L, "OFFICIAL_QUERY_PAGE", "COVERED",
                LocalDate.of(2025, 1, 1), Boolean.TRUE, "WHOLE",
                LocalDate.of(2024, 6, 1), true, null
        );

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌", "PHONE", "Model-X", "OFFICIAL",
                LocalDate.of(2024, 1, 1), null, null,
                ComponentType.WHOLE, LocalDate.of(2024, 6, 1),
                Collections.emptyMap(), Collections.emptyList(),
                List.of(rule), false, null, "CN_MAINLAND", "NEW", "测试品牌", null, false,
                "NONE", backfill, List.of(), LogicParams.defaultParams(), "WHOLE"
        );

        RuleTreeResult result = engine.evaluate(input);
        Map<String, Object> ep = result.evidencePackage();
        assertNotNull(ep);

        // 验证 12 个既有旧根键全部存在
        assertTrue(ep.containsKey("ruleSelection"));
        assertTrue(ep.containsKey("startDate"));
        assertTrue(ep.containsKey("warranty"));
        assertTrue(ep.containsKey("exclusions"));
        assertTrue(ep.containsKey("excludedCodes"));
        assertTrue(ep.containsKey("extendedWarranty"));
        assertTrue(ep.containsKey("reasonCodes"));
        assertTrue(ep.containsKey("primaryReasonCode"));
        assertTrue(ep.containsKey("evidenceGrade"));
        assertTrue(ep.containsKey("missingDimensions"));
        assertTrue(ep.containsKey("winners"));
        assertTrue(ep.containsKey("params"));

        // 验证 S4 新增根键 officialBackfill 及其 14 个字段
        assertTrue(ep.containsKey("officialBackfill"));
        @SuppressWarnings("unchecked")
        Map<String, Object> bf = (Map<String, Object>) ep.get("officialBackfill");
        assertNotNull(bf);
        assertTrue(bf.containsKey("recordId"));
        assertTrue(bf.containsKey("checkSource"));
        assertTrue(bf.containsKey("resultStatus"));
        assertTrue(bf.containsKey("coverageScope"));
        assertTrue(bf.containsKey("officialExpiryDate"));
        assertTrue(bf.containsKey("checkedOn"));
        assertTrue(bf.containsKey("systemExpiryDate"));
        assertTrue(bf.containsKey("diffDays"));
        assertTrue(bf.containsKey("comparison"));
        assertTrue(bf.containsKey("isValid"));
        assertTrue(bf.containsKey("invalidReason"));
        assertTrue(bf.containsKey("participated"));
        assertTrue(bf.containsKey("downgradeLifted"));
        assertTrue(bf.containsKey("recheckSuggested"));
    }

    @Test
    @DisplayName("回填纯函数测试：相同输入调用两次，结果完全一致（包括 evidencePackage）")
    void test_officialBackfill_pureFunction_sameInputProducesSameOutput() {
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 2,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList());

        OfficialBackfill backfill = new OfficialBackfill(
                111L, "OFFICIAL_QUERY_PAGE", "COVERED",
                LocalDate.of(2025, 1, 1), Boolean.TRUE, "WHOLE",
                LocalDate.of(2024, 6, 1), true, null
        );

        RuleTreeInput input = new RuleTreeInput(
                "测试品牌", "PHONE", "Model-X", "OFFICIAL",
                LocalDate.of(2024, 1, 1), null, null,
                ComponentType.WHOLE, LocalDate.of(2024, 6, 1),
                Collections.emptyMap(), Collections.emptyList(),
                List.of(rule), false, null, "CN_MAINLAND", "NEW", "测试品牌", null, false,
                "NONE", backfill, List.of(), LogicParams.defaultParams(), "WHOLE"
        );

        RuleTreeResult res1 = engine.evaluate(input);
        RuleTreeResult res2 = engine.evaluate(input);

        assertEquals(res1.verdictLevel(), res2.verdictLevel());
        assertEquals(res1.primaryReasonCode(), res2.primaryReasonCode());
        assertEquals(res1.evidenceGrade(), res2.evidenceGrade());
        assertEquals(res1.evidencePackage(), res2.evidencePackage());
    }

    @Test
    @DisplayName("早期退出（L1/L2/L3）不受回填影响：即使提供回填，级别与判定逻辑不变")
    void test_earlyExits_L1_L2_L3_unaffectedByBackfill() {
        // 无有效发票且缺少购买日期 -> L3 缺失维度
        RuleSnapshot rule = createStandardRule(1L, "IT_PHONE_STD", 2,
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList());

        OfficialBackfill backfill = new OfficialBackfill(
                112L, "OFFICIAL_QUERY_PAGE", "COVERED",
                LocalDate.of(2025, 1, 1), Boolean.TRUE, "WHOLE",
                LocalDate.of(2024, 6, 1), true, null
        );

        RuleTreeInput inputMissingStart = new RuleTreeInput(
                "测试品牌", "PHONE", "Model-X", "OFFICIAL",
                null, null, null, // 无起始日
                ComponentType.WHOLE, LocalDate.of(2024, 6, 1),
                Collections.emptyMap(), Collections.emptyList(),
                List.of(rule), false, null, "CN_MAINLAND", "NEW", "测试品牌", null, false,
                "NONE", backfill, List.of(), LogicParams.defaultParams(), "WHOLE"
        );

        RuleTreeResult res = engine.evaluate(inputMissingStart);
        assertEquals(3, res.verdictLevel()); // 依然是 L3
        assertEquals(ReasonCode.MISSING_START_DATE.getCode(), res.primaryReasonCode());

        @SuppressWarnings("unchecked")
        Map<String, Object> bf = (Map<String, Object>) res.evidencePackage().get("officialBackfill");
        assertNotNull(bf);
        assertEquals(Boolean.FALSE, bf.get("participated"));
    }
}
