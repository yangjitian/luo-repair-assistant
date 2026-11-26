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
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 验证品牌别名与规范名匹配时的大小写不敏感性：
 * 当别名规范名为大写或混合大小写（如 "Apple"、"ThinkPad"）时，
 * 规则引擎必须能正确匹配到对应品牌的保修规则，不得因大小写失配而被跳过。
 */
class BrandAliasEngineMatchingTest {

    @Test
    @DisplayName("当输入 brandNorm 为混合大小写（如 Apple）时，必须与规则 brandName 匹配成功")
    void evaluate_mixedCaseBrandNorm_mustMatchRule() {
        RuleSnapshot appleRule = new RuleSnapshot(
                1L,
                "IT_PHONE_APPLE",
                1,
                "Apple",
                "PHONE",
                Collections.emptyList(),
                Collections.emptyList(),
                1,
                LocalDate.of(2020, 1, 1),
                null,
                List.of(StartDateSource.PURCHASE),
                List.of(new ComponentMonths(ComponentType.WHOLE, 12)),
                Collections.emptyList(),
                "https://www.apple.com/legal/warranty",
                "OFFICIAL",
                Collections.emptyList(),
                LocalDate.of(2024, 1, 1),
                "YES",
                null
        );

        // 用户输入原品牌为 "苹果"，经过别名表解析出规范名 "Apple"（首字母大写）
        RuleTreeInput input = new RuleTreeInput(
                "苹果",
                "PHONE",
                "iPhone 15",
                "OFFICIAL",
                LocalDate.of(2024, 1, 1),
                null,
                null,
                ComponentType.WHOLE,
                LocalDate.of(2024, 6, 1),
                Map.of(),
                List.of(),
                List.of(appleRule),
                false,
                null,
                "CN_MAINLAND",
                "NEW",
                "Apple", // brandNorm: 别名规范名未转全小写
                null,
                false,
                "INVOICE",
                null,
                List.of(),
                LogicParams.defaultParams()
        );

        RuleTreeEngine engine = new RuleTreeEngine();
        RuleTreeResult result = engine.evaluate(input);

        assertNotNull(result, "核验结果不能为空");
        assertEquals(1L, result.matchedRuleId(),
                "brandNorm 为 'Apple' 且规则 brandName 为 'Apple' 时，规则引擎应当成功匹配，不应因未做全小写归一化而被跳过！");
    }
}
