package com.yudi.backend.engine.ruletree;

import com.yudi.backend.enums.ComponentType;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 验证 RuleTreeEngine.evaluate 对入参的前置保护校验：
 * 申报日必须由调用方传入，当调用方传入 null 输入或 reportDate 为空时，
 * 必须显式抛出 IllegalArgumentException 并附带明确参数名称说明。
 */
class RuleTreeEngineReportDateGuardTest {

    private final RuleTreeEngine engine = new RuleTreeEngine();

    @Test
    @DisplayName("evaluate 传入 null 的 RuleTreeInput 时必须抛出明确的 IllegalArgumentException")
    void evaluate_nullInput_shouldThrowIllegalArgumentException() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> engine.evaluate(null));
        assertTrue(ex.getMessage().contains("RuleTreeInput"), "异常信息必须指明 RuleTreeInput 不能为空");
    }

    @Test
    @DisplayName("evaluate 传入 reportDate 为空的 RuleTreeInput 时必须抛出明确的 IllegalArgumentException")
    void evaluate_nullReportDate_shouldThrowIllegalArgumentException() {
        RuleTreeInput input = new RuleTreeInput(
                "测试品牌",
                "PHONE",
                "Model-X",
                "OFFICIAL",
                LocalDate.of(2024, 1, 1),
                null,
                null,
                ComponentType.WHOLE,
                null, // reportDate 为空
                Map.of(),
                List.of(),
                Collections.emptyList(),
                false
        );

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () -> engine.evaluate(input));
        assertTrue(ex.getMessage().contains("reportDate") || ex.getMessage().contains("申报日"),
                "异常信息必须指明 reportDate / 申报日不能为空");
    }
}
