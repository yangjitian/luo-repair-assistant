package com.yudi.backend.engine.resale;

import com.yudi.backend.engine.funnel.FaultItemDisposition;
import com.yudi.backend.engine.funnel.FaultItemParam;
import com.yudi.backend.engine.funnel.FunnelDecisionEngine;
import com.yudi.backend.engine.funnel.FunnelInput;
import com.yudi.backend.engine.funnel.FunnelResult;
import com.yudi.backend.entity.PhoneModel;
import com.yudi.backend.entity.PhoneRepairPrice;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 机型残值动态折损与换新推荐单元测试（覆盖核心公式、12% 保底、免费不误触、无残值降级）。
 */
class ResaleValuationEngineTest {

    private final ResaleValuationService resaleService = new ResaleValuationService();
    private final FunnelDecisionEngine funnelEngine = new FunnelDecisionEngine(resaleService);

    @Test
    @DisplayName("场景1: 热门机型按电池->后盖->屏幕->主板逐步加重物损，残值同步单调递减且受12%底价保护")
    void testDamageDeductionMonotonicAndFloor() {
        PhoneModel iphone15Pro = new PhoneModel();
        iphone15Pro.setModelId("apple_iphone15pro");
        iphone15Pro.setBrand("apple");
        iphone15Pro.setModelName("iPhone 15 Pro");
        iphone15Pro.setReleaseDate(LocalDate.of(2023, 9, 13));
        iphone15Pro.setOsSupported(true);

        LocalDate startDate = LocalDate.of(2024, 5, 1);
        LocalDate reportDate = LocalDate.of(2026, 11, 25);

        // 0. 完好基线
        ResaleAssessment intact = resaleService.assess(iphone15Pro, startDate, reportDate, Collections.emptyList());
        assertTrue(intact.isResaleAvailable());
        assertEquals(new BigDecimal("3600"), intact.getIntactResaleValue());
        assertEquals(new BigDecimal("3600"), intact.getCurrentResaleValue());
        assertEquals(BigDecimal.ZERO, intact.getDamageDeductionAmount());

        // 1. 加电池故障
        FaultItemParam battery = FaultItemParam.builder()
                .faultCode("FAULT_BATTERY_DRAIN").faultName("电池衰减").componentType("BATTERY").severity("MEDIUM").build();
        ResaleAssessment afterBattery = resaleService.assess(iphone15Pro, startDate, reportDate, List.of(battery));
        assertTrue(afterBattery.getCurrentResaleValue().compareTo(intact.getCurrentResaleValue()) < 0);

        // 2. 再加后盖破损
        FaultItemParam backCover = FaultItemParam.builder()
                .faultCode("FAULT_BACK_COVER").faultName("后盖碎裂").componentType("BACK_COVER").severity("LOW").build();
        ResaleAssessment afterBack = resaleService.assess(iphone15Pro, startDate, reportDate, List.of(battery, backCover));
        assertTrue(afterBack.getCurrentResaleValue().compareTo(afterBattery.getCurrentResaleValue()) < 0);

        // 3. 再加屏幕损坏
        FaultItemParam screen = FaultItemParam.builder()
                .faultCode("FAULT_SCREEN_BROKEN").faultName("屏幕碎裂").componentType("PANEL").severity("HIGH").build();
        ResaleAssessment afterScreen = resaleService.assess(iphone15Pro, startDate, reportDate, List.of(battery, backCover, screen));
        assertTrue(afterScreen.getCurrentResaleValue().compareTo(afterBack.getCurrentResaleValue()) < 0);

        // 4. 再加主板进水严重损坏 -> 触发 12% 底价保护且绝不为负
        FaultItemParam mainboard = FaultItemParam.builder()
                .faultCode("FAULT_MAINBOARD_WATER").faultName("主板进水 / 无法开机").componentType("MAINBOARD").severity("HIGH").build();
        ResaleAssessment afterMb = resaleService.assess(iphone15Pro, startDate, reportDate, List.of(battery, backCover, screen, mainboard));
        assertTrue(afterMb.isResaleFloorApplied());
        assertEquals(new BigDecimal("432"), afterMb.getCurrentResaleValue()); // 3600 * 0.12 = 432
        assertTrue(afterMb.getCurrentResaleValue().compareTo(BigDecimal.ZERO) > 0);
    }

    @Test
    @DisplayName("场景2: 自费维修突破50%红线或超当前残值触发强烈建议换新机，35%-50%提示可考虑换新")
    void testReplaceThresholds() {
        PhoneModel mate70Pro = new PhoneModel();
        mate70Pro.setModelId("huawei_mate70pro");
        mate70Pro.setBrand("huawei");
        mate70Pro.setModelName("HUAWEI Mate 70 Pro");
        mate70Pro.setReleaseDate(LocalDate.of(2024, 11, 26));
        mate70Pro.setOsSupported(true);

        LocalDate startDate = LocalDate.of(2025, 5, 1); // 1.57年 -> 0.56 * 6499 = 3639
        LocalDate reportDate = LocalDate.of(2026, 11, 25);

        PhoneRepairPrice screenPrice = new PhoneRepairPrice();
        screenPrice.setModelId("huawei_mate70pro");
        screenPrice.setPartCategory("屏幕");
        screenPrice.setPartDetail("屏幕总成");
        screenPrice.setPriceCny(new BigDecimal("1673"));
        screenPrice.setLaborFee(BigDecimal.ZERO);
        screenPrice.setPriceType("官方保外");

        PhoneRepairPrice backPrice = new PhoneRepairPrice();
        backPrice.setModelId("huawei_mate70pro");
        backPrice.setPartCategory("后盖");
        backPrice.setPartDetail("后壳");
        backPrice.setPriceCny(new BigDecimal("299"));
        backPrice.setLaborFee(BigDecimal.ZERO);
        backPrice.setPriceType("官方保外");

        // 仅屏幕（1673 / 3639 = 46.0% -> 落在 35%~50% 区间 -> CONSIDER）
        FunnelInput onlyScreen = FunnelInput.builder()
                .brand("huawei").modelId("huawei_mate70pro").modelName("HUAWEI Mate 70 Pro")
                .releaseDate(LocalDate.of(2024, 11, 26)).isMainland(true)
                .purchaseChannel("OFFICIAL").proofType("INVOICE").invoiceDate(startDate)
                .reportDate(reportDate).osSupported(true)
                .faultItems(List.of(FaultItemParam.builder()
                        .faultCode("FAULT_SCREEN_BROKEN").faultName("屏幕碎裂").componentType("PANEL")
                        .faultAttribution("HUMAN_DAMAGE").severity("HIGH").build()))
                .build();
        FunnelResult considerRes = funnelEngine.evaluate(onlyScreen, List.of(screenPrice, backPrice), Collections.emptyList());
        assertEquals("CONSIDER", considerRes.getReplaceEvaluation().getRecommendationLevel());
        assertFalse(considerRes.getReplaceEvaluation().isSuggestReplace());
        assertNotNull(considerRes.getReplaceEvaluation().getReason());

        // 屏幕 + 后盖（1972 / 3639 = 54.2% >= 50% -> STRONG_RECOMMEND）
        FunnelInput screenAndBack = FunnelInput.builder()
                .brand("huawei").modelId("huawei_mate70pro").modelName("HUAWEI Mate 70 Pro")
                .releaseDate(LocalDate.of(2024, 11, 26)).isMainland(true)
                .purchaseChannel("OFFICIAL").proofType("INVOICE").invoiceDate(startDate)
                .reportDate(reportDate).osSupported(true)
                .faultItems(List.of(
                        FaultItemParam.builder().faultCode("FAULT_SCREEN_BROKEN").faultName("屏幕碎裂").componentType("PANEL")
                                .faultAttribution("HUMAN_DAMAGE").severity("HIGH").build(),
                        FaultItemParam.builder().faultCode("FAULT_BACK_COVER").faultName("后盖碎裂").componentType("BACK_COVER")
                                .faultAttribution("HUMAN_DAMAGE").severity("LOW").build()
                ))
                .build();
        FunnelResult strongRes = funnelEngine.evaluate(screenAndBack, List.of(screenPrice, backPrice), Collections.emptyList());
        assertEquals("STRONG_RECOMMEND", strongRes.getReplaceEvaluation().getRecommendationLevel());
        assertTrue(strongRes.getReplaceEvaluation().isSuggestReplace());
        assertEquals("RECOMMEND_REPLACE", strongRes.getOverallVerdict());
        assertTrue(strongRes.getOverallAdvice().contains("建议直接换新机"));
    }

    @Test
    @DisplayName("场景3: 1年内国行非人为高价部件故障命中一级免费三包，严禁误触发建议换新机")
    void testFreeWarrantyNeverTriggersReplace() {
        PhoneRepairPrice highScreen = new PhoneRepairPrice();
        highScreen.setModelId("apple_iphone15pro");
        highScreen.setPartCategory("屏幕");
        highScreen.setPartDetail("屏幕总成");
        highScreen.setPriceCny(new BigDecimal("2698"));
        highScreen.setLaborFee(BigDecimal.ZERO);
        highScreen.setPriceType("官方保外");

        LocalDate reportDate = LocalDate.of(2026, 11, 25);
        FunnelInput inWarranty = FunnelInput.builder()
                .brand("apple").modelId("apple_iphone15pro").modelName("iPhone 15 Pro")
                .releaseDate(LocalDate.of(2023, 9, 13)).isMainland(true)
                .purchaseChannel("OFFICIAL").proofType("INVOICE").invoiceDate(reportDate.minusMonths(3))
                .reportDate(reportDate).osSupported(true)
                .faultItems(List.of(FaultItemParam.builder()
                        .faultCode("FAULT_SCREEN_LINE").faultName("屏幕绿线 / 触控失灵").componentType("PANEL")
                        .faultAttribution("NON_HUMAN").severity("HIGH").build()))
                .build();

        FunnelResult res = funnelEngine.evaluate(inWarranty, List.of(highScreen), Collections.emptyList());
        assertEquals(1, res.getVerdictLevel());
        assertEquals("STATUTORY_FREE", res.getOverallVerdict());
        assertEquals(0, BigDecimal.ZERO.compareTo(res.getEstimatedOfficialRepairFee()));
        assertEquals("NONE", res.getReplaceEvaluation().getRecommendationLevel());
        assertFalse(res.getReplaceEvaluation().isSuggestReplace());
        assertNull(res.getReplaceEvaluation().getReason());
        // 残值仍正常算出（不受误推换新干扰）
        assertTrue(res.getResaleAssessment().isResaleAvailable());
    }

    @Test
    @DisplayName("场景4: 冷门/无残值数据机型优雅降级，不报错不编造数字")
    void testNoResaleDataGracefulFallback() {
        PhoneModel obscure = new PhoneModel();
        obscure.setModelId("huawei_changxiang100");
        obscure.setBrand("huawei");
        obscure.setModelName("华为畅享 100");
        obscure.setReleaseDate(LocalDate.of(2026, 10, 28));
        obscure.setOsSupported(true);

        ResaleAssessment assessment = resaleService.assess(
                obscure,
                LocalDate.of(2026, 11, 1),
                LocalDate.of(2026, 11, 25),
                List.of(FaultItemParam.builder().faultCode("FAULT_SCREEN_BROKEN").componentType("PANEL").severity("HIGH").build())
        );

        assertFalse(assessment.isResaleAvailable());
        assertNull(assessment.getIntactResaleValue());
        assertNull(assessment.getCurrentResaleValue());
        assertEquals("UNAVAILABLE", assessment.getResaleSource());
        assertEquals(ResaleValuationEngine.UNAVAILABLE_DESC, assessment.getResaleSourceDesc());

        ReplaceEvaluation replaceEval = resaleService.evaluateReplacement(assessment, new BigDecimal("800"), true, true);
        assertEquals("NONE", replaceEval.getRecommendationLevel());
        assertNull(replaceEval.getRepairToIntactRatio());
    }
}
