package com.yudi.backend.engine.ruletree;

import com.yudi.backend.enums.ComponentType;
import com.yudi.backend.enums.ReasonCode;
import com.yudi.backend.enums.StartDateSource;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 验证 Tier 3（渠道层承诺）在档案型号为空时的保守过滤逻辑：
 * 当档案型号为空且未指定时，渠道层限定了特定型号的增值/延保规则不能错误放行匹配，
 * 避免向未提供型号的用户误发专属于特定型号的渠道服务承诺。
 */
class Tier3EmptyModelTest {

    @Test
    @DisplayName("档案型号为空时，限定了特定型号的 Tier 3 规则不得错误放行并触发 CHANNEL_PROMISE_ACTIVE")
    void evaluate_blankModel_shouldNotMatchRestrictedTier3Rule() {
        RuleSnapshot baseRule = new RuleSnapshot(
                1L,
                "IT_PHONE_BASE",
                1,
                "测试品牌",
                "PHONE",
                Collections.emptyList(), // 不限型号
                Collections.emptyList(),
                1, // Tier 1 法定基础层
                LocalDate.of(2020, 1, 1),
                null,
                List.of(StartDateSource.PURCHASE),
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)), // 基础保修 12 个月
                Collections.emptyList(),
                "https://example.com/base",
                "OFFICIAL",
                Collections.emptyList(),
                LocalDate.of(2024, 1, 1),
                "YES",
                null
        );

        RuleSnapshot tier3SpecialRule = new RuleSnapshot(
                2L,
                "IT_PHONE_TIER3_SPECIAL",
                1,
                "测试品牌",
                "PHONE",
                List.of("Special-Phone-15"), // 限定特定型号
                List.of("OFFICIAL"),
                3, // Tier 3 渠道服务层
                LocalDate.of(2020, 1, 1),
                null,
                List.of(StartDateSource.PURCHASE),
                List.of(new ComponentMonths(ComponentType.WHOLE, 24)), // 24 个月渠道承诺
                Collections.emptyList(),
                "https://example.com/tier3",
                "OFFICIAL",
                Collections.emptyList(),
                LocalDate.of(2024, 1, 1),
                "YES",
                null
        );

        // 用户档案中型号为空 (modelExact = null)，购买日 2024-01-01，申报日 2025-06-01（基础保修已过保，但渠道承诺在保）
        RuleTreeInput input = new RuleTreeInput(
                "测试品牌",
                "PHONE",
                null, // modelExact 为空
                "OFFICIAL",
                LocalDate.of(2024, 1, 1),
                null,
                null,
                ComponentType.WHOLE,
                LocalDate.of(2025, 6, 1), // 18 个月后
                Map.of(),
                List.of(),
                List.of(baseRule, tier3SpecialRule),
                false,
                null,
                "CN_MAINLAND",
                "NEW",
                null,
                null,
                false,
                "INVOICE",
                null,
                List.of(),
                LogicParams.defaultParams()
        );

        RuleTreeEngine engine = new RuleTreeEngine();
        RuleTreeResult result = engine.evaluate(input);

        assertNotNull(result);
        // 基础规则 12 个月已于 2025-01-01 过期。
        // 若 Tier 3 限定型号的 24 个月规则被错误匹配，会触发 CHANNEL_PROMISE_ACTIVE 并变为 Level 5。
        // 保守原则下，型号为空绝不能匹配限定型号的渠道承诺，判定应维持基础层真实的已过保（Level 4 OUT_OF_WARRANTY）。
        assertEquals(4, result.verdictLevel(),
                "型号为空时不应匹配限定型号的渠道承诺，判定应为已过保 Level 4");
        assertEquals(ReasonCode.OUT_OF_WARRANTY.getCode(), result.primaryReasonCode(),
                "主原因码应为 OUT_OF_WARRANTY，而不是 CHANNEL_PROMISE_ACTIVE");
        assertFalse(result.reasonCodes().contains(ReasonCode.CHANNEL_PROMISE_ACTIVE.getCode()),
                "不应包含 CHANNEL_PROMISE_ACTIVE 原因码");
    }
}
