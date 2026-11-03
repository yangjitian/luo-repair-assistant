package com.yudi.backend.engine.redline;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 经济性红线引擎单元测试套件（8 条用例）。
 *
 * <p>核心验收硬指标（AGENTS.md §7）：恰好 65% 不触发，略高于 65% 触发。
 */
class RedlineEngineTest {

    private final RedlineEngine engine = new RedlineEngine();

    @Test
    @DisplayName("用例 1: 维修 650.00 / 新品 1000.00 / 阈值 0.65 -> 恰好 65% 不触发换新")
    void case01_exactly65Percent_shouldNotTriggerReplace() {
        RedlineInput input = new RedlineInput(
                new BigDecimal("650.00"),
                new BigDecimal("1000.00"),
                new BigDecimal("0.65"),
                "更换屏幕总成",
                "含工时"
        );

        RedlineResult result = engine.evaluate(input);

        assertTrue(result.evaluated());
        assertEquals("OK", result.reason());
        assertFalse(result.suggestReplace(), "恰好等于 65% 阈值严格不触发换新建议");
        assertNotNull(result.ratio());
        assertEquals(0, result.ratio().compareTo(new BigDecimal("0.6500")));
        assertEquals(new BigDecimal("650.00"), result.repairPrice());
        assertEquals(new BigDecimal("1000.00"), result.newPrice());
        assertEquals(new BigDecimal("0.65"), result.threshold());
        assertEquals("更换屏幕总成", result.serviceItemName());
        assertEquals("含工时", result.priceNote());
    }

    @Test
    @DisplayName("用例 2: 维修 650.01 / 新品 1000.00 / 阈值 0.65 -> 略高于 65% 触发换新")
    void case02_slightlyAbove65Percent_shouldTriggerReplace() {
        RedlineInput input = new RedlineInput(
                new BigDecimal("650.01"),
                new BigDecimal("1000.00"),
                new BigDecimal("0.65"),
                "更换屏幕总成",
                null
        );

        RedlineResult result = engine.evaluate(input);

        assertTrue(result.evaluated());
        assertEquals("OK", result.reason());
        assertTrue(result.suggestReplace(), "维修价严格大于 1000 * 0.65 = 650 时必须建议换新");
        assertNotNull(result.ratio());
        // 650.01 / 1000.00 = 0.65001，保留 4 位 HALF_UP 舍入为 0.6500
        assertEquals(0, result.ratio().compareTo(new BigDecimal("0.6500")));
    }

    @Test
    @DisplayName("用例 3: 维修 649.99 / 新品 1000.00 / 阈值 0.65 -> 低于 65% 不触发")
    void case03_slightlyBelow65Percent_shouldNotTrigger() {
        RedlineInput input = new RedlineInput(
                new BigDecimal("649.99"),
                new BigDecimal("1000.00"),
                new BigDecimal("0.65"),
                "更换主板",
                null
        );

        RedlineResult result = engine.evaluate(input);

        assertTrue(result.evaluated());
        assertEquals("OK", result.reason());
        assertFalse(result.suggestReplace());
    }

    @Test
    @DisplayName("用例 4: 维修 600.00 / 新品 1000.00 / 阈值 0.65 -> 不触发且 ratio 正确计算为 0.6000")
    void case04_normalUnderThreshold_shouldNotTriggerWithCorrectRatio() {
        RedlineInput input = new RedlineInput(
                new BigDecimal("600.00"),
                new BigDecimal("1000.00"),
                new BigDecimal("0.65"),
                "更换电池",
                null
        );

        RedlineResult result = engine.evaluate(input);

        assertTrue(result.evaluated());
        assertEquals("OK", result.reason());
        assertFalse(result.suggestReplace());
        assertNotNull(result.ratio());
        assertEquals(0, result.ratio().compareTo(new BigDecimal("0.6000")));
    }

    @Test
    @DisplayName("用例 5: 新品价为 null -> evaluated 为 false，reason 为 MISSING_NEW_PRICE")
    void case05_missingNewPrice_shouldNotEvaluate() {
        RedlineInput input = new RedlineInput(
                new BigDecimal("500.00"),
                null,
                new BigDecimal("0.65"),
                "更换电池",
                null
        );

        RedlineResult result = engine.evaluate(input);

        assertFalse(result.evaluated());
        assertEquals("MISSING_NEW_PRICE", result.reason());
        assertNull(result.ratio());
        assertFalse(result.suggestReplace());
        assertEquals(new BigDecimal("500.00"), result.repairPrice());
        assertNull(result.newPrice());
    }

    @Test
    @DisplayName("用例 6: 新品价为 0 -> evaluated 为 false，reason 为 MISSING_NEW_PRICE")
    void case06_zeroNewPrice_shouldNotEvaluate() {
        RedlineInput input = new RedlineInput(
                new BigDecimal("500.00"),
                BigDecimal.ZERO,
                new BigDecimal("0.65"),
                "更换电池",
                null
        );

        RedlineResult result = engine.evaluate(input);

        assertFalse(result.evaluated());
        assertEquals("MISSING_NEW_PRICE", result.reason());
        assertNull(result.ratio());
        assertFalse(result.suggestReplace());
    }

    @Test
    @DisplayName("用例 7: 维修价为 0.00 -> 不触发换新且 ratio 为 0.0000")
    void case07_zeroRepairPrice_shouldNotTriggerWithZeroRatio() {
        RedlineInput input = new RedlineInput(
                new BigDecimal("0.00"),
                new BigDecimal("1000.00"),
                new BigDecimal("0.65"),
                "软件重装",
                "免费保外咨询"
        );

        RedlineResult result = engine.evaluate(input);

        assertTrue(result.evaluated());
        assertEquals("OK", result.reason());
        assertFalse(result.suggestReplace());
        assertNotNull(result.ratio());
        assertEquals(0, result.ratio().compareTo(new BigDecimal("0.0000")));
    }

    @Test
    @DisplayName("用例 8: 阈值传 0.80，维修 700.00 / 新品 1000.00 -> 不触发（验证阈值为入参非写死）")
    void case08_customThresholdPassedAsParam_shouldUseInputThreshold() {
        RedlineInput input = new RedlineInput(
                new BigDecimal("700.00"),
                new BigDecimal("1000.00"),
                new BigDecimal("0.80"),
                "主板芯片级维修",
                null
        );

        RedlineResult result = engine.evaluate(input);

        assertTrue(result.evaluated());
        assertEquals("OK", result.reason());
        assertFalse(result.suggestReplace(), "700 <= 1000 * 0.80，使用入参阈值严格判定为不换新");
        assertEquals(0, result.threshold().compareTo(new BigDecimal("0.80")));
    }
}
