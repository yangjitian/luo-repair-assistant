package com.yudi.backend.engine.ruletree;

import com.yudi.backend.enums.ComponentType;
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
 * 确定性六级保修核验引擎纯单元测试。
 * <p>
 * 满足 RULES.md §8 与 P4-01 Prompt §8 的全部 17 条用例硬性要求，以及无状态幂等性验证。
 * 纯算法层运行：0 Spring、0 数据库、0 网络/IO。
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
                "REPAIR"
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
                LocalDate.of(2025, 1, 1), // 到期日当天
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
    @DisplayName("用例 2: 申报日 = 到期日 + 1 天 -> 第 4 级 PRELIM_INELIGIBLE")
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
    @DisplayName("用例 5: 进水 = TRUE 且三个日期全空 -> 先于第3级判定第 2 级 PRELIM_INELIGIBLE")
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
        assertNull(result.calcStartDate());
        assertNull(result.calcExpDate());
        assertNull(result.appliedWarrantyMonths());
    }

    @Test
    @DisplayName("用例 6: 三个日期全空且无排除条件触发 -> 第 3 级 INSUFFICIENT_INFO")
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
        assertNull(result.calcStartDate());
        assertNull(result.calcExpDate());
    }

    @Test
    @DisplayName("用例 7: 用户手填 customExpiryDate -> warrantySource = USER, appliedWarrantyMonths = null")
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
    }

    @Test
    @DisplayName("用例 8: 用户手填 warrantyMonths -> warrantySource = USER, appliedWarrantyMonths = n")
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
    }

    @Test
    @DisplayName("用例 9: 存在 UNKNOWN 的排除条件，其余正常在保 -> 第 5 级 MANUAL_VERIFY")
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
        assertEquals(LocalDate.of(2024, 1, 1), result.calcStartDate());
        assertEquals(LocalDate.of(2025, 1, 1), result.calcExpDate());
        assertEquals(12, result.appliedWarrantyMonths());
    }

    @Test
    @DisplayName("用例 10: 候选规则为空 -> 第 1 级 MANUAL_VERIFY 且 matchedRuleId 为 null")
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
    @DisplayName("用例 12: 档案 purchaseChannel 为空，规则 applicable_channels = ['OFFICIAL'] -> 规则不被判掉正常命中")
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
                "REPAIR"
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
    @DisplayName("用例 13: 档案 modelExact 为空，规则 applicable_models = ['14 Pro'] -> 规则不被判掉正常命中")
    void case13_modelExactNullAndRuleSpecifiesModel_shouldMatch() {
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
                "REPAIR"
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

        assertEquals(6, result.verdictLevel());
        assertEquals(1L, result.matchedRuleId());
    }

    @Test
    @DisplayName("用例 14: 同权威等级两条规则区间重叠 -> 第 5 级 MANUAL_VERIFY 且 conflict 列表非空")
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
                "REPAIR"
        );

        RuleSnapshot ruleB = new RuleSnapshot(
                11L,
                "IT_PHONE_RULE_B",
                1,
                "测试品牌",
                "PHONE",
                Collections.emptyList(),
                Collections.emptyList(),
                1, // 权威等级同样为 1，且时间区间重叠
                LocalDate.of(2024, 6, 1),
                LocalDate.of(2025, 6, 1),
                List.of(StartDateSource.PURCHASE),
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList(),
                "https://example.com/b",
                "REPAIR"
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
        assertNull(result.matchedRuleId());

        @SuppressWarnings("unchecked")
        Map<String, Object> ruleSel = (Map<String, Object>) result.evidencePackage().get("ruleSelection");
        assertNotNull(ruleSel);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> conflicts = (List<Map<String, Object>>) ruleSel.get("conflict");
        assertNotNull(conflicts);
        assertEquals(2, conflicts.size());
    }

    @Test
    @DisplayName("用例 15: 权威等级 1 与 2 同时命中 -> 取权威等级 1 的规则，不判冲突")
    void case15_authorityLevel1And2BothMatch_shouldPickLevel1() {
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
        assertEquals(1L, result.matchedRuleId());
        assertEquals("IT_LAW_STD", result.ruleCode());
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
                // 起算日优先级：INVOICE 优先于 RECEIVE
                List.of(StartDateSource.INVOICE, StartDateSource.RECEIVE, StartDateSource.PURCHASE),
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList(),
                "https://example.com",
                "REPAIR"
        );

        // 政策适用日口径固定为 purchase -> receive -> invoice，所以适用日来源为 RECEIVE
        // 但起算日按照规则定义为 INVOICE 优先，所以起算日取 2024-06-01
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
    @DisplayName("用例 17: 规则既无部件行也无 WHOLE 行 -> 第 1 级 MANUAL_VERIFY")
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
                // 仅包含主板行，不包含电池行，也不包含 WHOLE 整机行
                List.of(new ComponentMonths(ComponentType.MAINBOARD, 24)),
                Collections.emptyList(),
                "https://example.com",
                "REPAIR"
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
        assertEquals(1L, result.matchedRuleId());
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
}
