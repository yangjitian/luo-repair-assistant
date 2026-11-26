package com.yudi.backend.engine.funnel;

import com.yudi.backend.entity.ModelRecallProgram;
import com.yudi.backend.entity.PhoneRepairPrice;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 手机维修三级漏斗核验决策引擎纯单元测试。
 */
class FunnelDecisionEngineTest {

    private FunnelDecisionEngine engine;
    private List<ModelRecallProgram> recallPrograms;
    private List<PhoneRepairPrice> repairPrices;

    @BeforeEach
    void setUp() {
        engine = new FunnelDecisionEngine();

        ModelRecallProgram cameraRecall = new ModelRecallProgram();
        cameraRecall.setId(1L);
        cameraRecall.setBrand("apple");
        cameraRecall.setModelPattern("iPhone 14 Plus");
        cameraRecall.setProgramName("iPhone 14 Plus 后置相机服务计划");
        cameraRecall.setFaultComponent("CAMERA");
        cameraRecall.setFaultPattern("相机|对焦|模糊");
        cameraRecall.setEnabled(true);
        cameraRecall.setEffectiveStartDate(LocalDate.of(2023, 1, 1));

        ModelRecallProgram mbRecall = new ModelRecallProgram();
        mbRecall.setId(2L);
        mbRecall.setBrand("xiaomi");
        mbRecall.setModelPattern("Xiaomi 11");
        mbRecall.setProgramName("小米11系列WiFi与主板特殊服务计划");
        mbRecall.setFaultComponent("MAINBOARD");
        mbRecall.setFaultPattern("WiFi|主板");
        mbRecall.setEnabled(true);
        mbRecall.setEffectiveStartDate(LocalDate.of(2022, 1, 1));

        recallPrograms = List.of(cameraRecall, mbRecall);

        PhoneRepairPrice screenPrice = new PhoneRepairPrice();
        screenPrice.setModelId("apple_iphone14plus");
        screenPrice.setPartCategory("屏幕");
        screenPrice.setPartDetail("屏幕总成");
        screenPrice.setPriceType("官方保外");
        screenPrice.setPriceCny(BigDecimal.valueOf(2298.00));
        screenPrice.setLaborFee(BigDecimal.ZERO);
        screenPrice.setStatus("已核实");

        PhoneRepairPrice batteryPrice = new PhoneRepairPrice();
        batteryPrice.setModelId("apple_iphone14plus");
        batteryPrice.setPartCategory("电池");
        batteryPrice.setPartDetail("电池");
        batteryPrice.setPriceType("官方保外");
        batteryPrice.setPriceCny(BigDecimal.valueOf(729.00));
        batteryPrice.setLaborFee(BigDecimal.ZERO);
        batteryPrice.setStatus("已核实");

        repairPrices = List.of(screenPrice, batteryPrice);
    }

    @Test
    @DisplayName("层级0: 前置逻辑冲突拦截 - 起算日晚于核验日")
    void testLevel0_Conflict_DateInFuture() {
        LocalDate report = LocalDate.of(2025, 5, 1);
        FunnelInput input = FunnelInput.builder()
                .brand("apple")
                .modelId("apple_iphone14plus")
                .modelName("iPhone 14 Plus")
                .salesRegion("CN_MAINLAND")
                .purchaseChannel("OFFICIAL")
                .invoiceDate(LocalDate.of(2025, 6, 1)) // 晚于当前核验日
                .reportDate(report)
                .faultItems(List.of(FaultItemParam.builder()
                        .faultCode("FAULT_SCREEN_BROKEN")
                        .faultName("屏幕碎裂")
                        .componentType("PANEL")
                        .build()))
                .build();

        FunnelResult result = engine.evaluate(input, repairPrices, recallPrograms);

        assertNotNull(result);
        assertEquals(0, result.getVerdictLevel());
        assertEquals("INFO_CONFLICT", result.getOverallVerdict());
        assertEquals("INFO_CONFLICT", result.getVerdictStatus());
        assertTrue(result.getCoreReason().contains("保修起算日期"));
        assertEquals("INFO_CONFLICT", result.getItemDispositions().get(0).getVerdictAction());
    }

    @Test
    @DisplayName("层级1: 命中官方特例召回 - 无论保质期均免费维修")
    void testLevel1_RecallHit_FreeRepair() {
        LocalDate report = LocalDate.of(2025, 5, 1);
        FunnelInput input = FunnelInput.builder()
                .brand("apple")
                .modelId("apple_iphone14plus")
                .modelName("iPhone 14 Plus")
                .salesRegion("CN_MAINLAND")
                .purchaseChannel("OFFICIAL")
                .isMainland(true)
                .purchaseDate(LocalDate.of(2023, 1, 1)) // 已过 1 年国标质保
                .reportDate(report)
                .faultItems(List.of(FaultItemParam.builder()
                        .faultCode("FAULT_CAMERA_BLURRY")
                        .faultName("后置相机无法对焦模糊")
                        .componentType("CAMERA")
                        .faultAttribution("NON_HUMAN")
                        .build()))
                .build();

        FunnelResult result = engine.evaluate(input, repairPrices, recallPrograms);

        assertNotNull(result);
        assertEquals(1, result.getVerdictLevel());
        assertEquals("OFFICIAL_FREE", result.getOverallVerdict());
        assertEquals(1, result.getItemDispositions().size());

        FaultItemDisposition disp = result.getItemDispositions().get(0);
        assertEquals("RECALL_FREE", disp.getVerdictAction());
        assertEquals(BigDecimal.ZERO, disp.getFinalRefFee());
        assertTrue(disp.getReasonSummary().contains("iPhone 14 Plus 后置相机服务计划"));
    }

    @Test
    @DisplayName("层级1: 7天内性能故障 - 法定退货退款")
    void testLevel1_StatutoryReturn_7Days() {
        LocalDate report = LocalDate.of(2025, 5, 5);
        FunnelInput input = FunnelInput.builder()
                .brand("apple")
                .modelId("apple_iphone14plus")
                .modelName("iPhone 14 Plus")
                .salesRegion("CN_MAINLAND")
                .purchaseChannel("OFFICIAL")
                .isMainland(true)
                .invoiceDate(LocalDate.of(2025, 5, 1)) // 4天前购买
                .reportDate(report)
                .faultItems(List.of(FaultItemParam.builder()
                        .faultCode("FAULT_SCREEN_LINE")
                        .faultName("屏幕出现绿线")
                        .componentType("PANEL")
                        .faultAttribution("NON_HUMAN")
                        .build()))
                .build();

        FunnelResult result = engine.evaluate(input, repairPrices, recallPrograms);

        assertNotNull(result);
        assertEquals(1, result.getVerdictLevel());
        FaultItemDisposition disp = result.getItemDispositions().get(0);
        assertEquals("RETURN", disp.getVerdictAction());
        assertEquals(BigDecimal.ZERO, disp.getFinalRefFee());
    }

    @Test
    @DisplayName("层级1: 15天内性能故障 - 法定免费换货或免费维修")
    void testLevel1_StatutoryReplace_15Days() {
        LocalDate report = LocalDate.of(2025, 5, 12);
        FunnelInput input = FunnelInput.builder()
                .brand("apple")
                .modelId("apple_iphone14plus")
                .modelName("iPhone 14 Plus")
                .salesRegion("CN_MAINLAND")
                .purchaseChannel("OFFICIAL")
                .isMainland(true)
                .invoiceDate(LocalDate.of(2025, 5, 1)) // 11天前购买
                .reportDate(report)
                .faultItems(List.of(FaultItemParam.builder()
                        .faultCode("FAULT_BATTERY_SHUTDOWN")
                        .faultName("电量剩余30%异常关机")
                        .componentType("BATTERY")
                        .faultAttribution("NON_HUMAN")
                        .build()))
                .build();

        FunnelResult result = engine.evaluate(input, repairPrices, recallPrograms);

        assertNotNull(result);
        assertEquals(1, result.getVerdictLevel());
        FaultItemDisposition disp = result.getItemDispositions().get(0);
        assertEquals("REPLACE", disp.getVerdictAction());
        assertEquals(BigDecimal.ZERO, disp.getFinalRefFee());
    }

    @Test
    @DisplayName("层级1: 质保期内责任待判 - 建议送检定责")
    void testLevel1_AttributionPending_Inspect() {
        LocalDate report = LocalDate.of(2025, 5, 1);
        FunnelInput input = FunnelInput.builder()
                .brand("apple")
                .modelId("apple_iphone14plus")
                .modelName("iPhone 14 Plus")
                .salesRegion("CN_MAINLAND")
                .purchaseChannel("OFFICIAL")
                .isMainland(true)
                .invoiceDate(LocalDate.of(2024, 11, 1)) // 6个月在保
                .reportDate(report)
                .faultItems(List.of(FaultItemParam.builder()
                        .faultCode("FAULT_SCREEN_TOUCH_FAIL")
                        .faultName("触摸偶尔失灵")
                        .componentType("PANEL")
                        .faultAttribution("PENDING")
                        .build()))
                .build();

        FunnelResult result = engine.evaluate(input, repairPrices, recallPrograms);

        assertNotNull(result);
        assertEquals(1, result.getVerdictLevel());
        FaultItemDisposition disp = result.getItemDispositions().get(0);
        assertEquals("OFFICIAL_INSPECT", disp.getVerdictAction());
    }

    @Test
    @DisplayName("层级2: 人为碎屏但有商业碎屏保 - 商业理赔（自付免赔额）")
    void testLevel2_CommercialInsurance_ScreenBroken() {
        LocalDate report = LocalDate.of(2025, 5, 1);
        FunnelInput input = FunnelInput.builder()
                .brand("apple")
                .modelId("apple_iphone14plus")
                .modelName("iPhone 14 Plus")
                .salesRegion("CN_MAINLAND")
                .purchaseChannel("OFFICIAL")
                .isMainland(true)
                .invoiceDate(LocalDate.of(2024, 8, 1))
                .reportDate(report)
                .faultItems(List.of(FaultItemParam.builder()
                        .faultCode("FAULT_SCREEN_DROP")
                        .faultName("意外摔落外屏碎裂")
                        .componentType("PANEL")
                        .faultAttribution("HUMAN_DAMAGE")
                        .build()))
                .warranties(List.of(WarrantyParam.builder()
                        .id(101L)
                        .provider("AppleCare+")
                        .warrantyType("ACCIDENTAL")
                        .startDate(LocalDate.of(2024, 8, 1))
                        .endDate(LocalDate.of(2026, 8, 1))
                        .claimRemainingCount(2)
                        .deductibleAmount(BigDecimal.valueOf(188.00))
                        .coverageScope("WHOLE")
                        .build()))
                .build();

        FunnelResult result = engine.evaluate(input, repairPrices, recallPrograms);

        assertNotNull(result);
        assertEquals(2, result.getVerdictLevel());
        assertEquals("COMMERCIAL_CLAIM", result.getOverallVerdict());
        FaultItemDisposition disp = result.getItemDispositions().get(0);
        assertEquals("COMMERCIAL_CLAIM", disp.getVerdictAction());
        assertEquals(BigDecimal.valueOf(188.00), disp.getFinalRefFee());
        assertTrue(disp.getReasonSummary().contains("AppleCare+"));
    }

    @Test
    @DisplayName("层级3: 出保且无人为商业险 - 官方比价与建议自费维修")
    void testLevel3_OutOfWarranty_OfficialPaidRepair() {
        LocalDate report = LocalDate.of(2025, 5, 1);
        FunnelInput input = FunnelInput.builder()
                .brand("apple")
                .modelId("apple_iphone14plus")
                .modelName("iPhone 14 Plus")
                .salesRegion("CN_MAINLAND")
                .purchaseChannel("OFFICIAL")
                .isMainland(true)
                .purchaseDate(LocalDate.of(2023, 1, 1)) // 出保
                .launchPrice(BigDecimal.valueOf(6999.00))
                .resaleValue(BigDecimal.valueOf(3200.00))
                .reportDate(report)
                .faultItems(List.of(FaultItemParam.builder()
                        .faultCode("FAULT_BATTERY_AGING")
                        .faultName("电池老化健康度75%")
                        .componentType("BATTERY")
                        .faultAttribution("NON_HUMAN")
                        .build()))
                .build();

        FunnelResult result = engine.evaluate(input, repairPrices, recallPrograms);

        assertNotNull(result);
        assertEquals(3, result.getVerdictLevel());
        assertEquals("RECOMMEND_REPAIR", result.getOverallVerdict());
        FaultItemDisposition disp = result.getItemDispositions().get(0);
        assertEquals("THIRD_PARTY", disp.getVerdictAction());
    }

    @Test
    @DisplayName("层级3: 维修费用远超设备残值 - 建议报废换新")
    void testLevel3_RepairCostExceedsValue_RecommendReplace() {
        LocalDate report = LocalDate.of(2025, 5, 1);
        FunnelInput input = FunnelInput.builder()
                .brand("apple")
                .modelId("apple_iphone14plus")
                .modelName("iPhone 14 Plus")
                .salesRegion("CN_MAINLAND")
                .purchaseChannel("OFFICIAL")
                .isMainland(true)
                .purchaseDate(LocalDate.of(2023, 1, 1))
                .launchPrice(BigDecimal.valueOf(6999.00))
                .resaleValue(BigDecimal.valueOf(1500.00)) // 残值仅1500
                .reportDate(report)
                .faultItems(List.of(FaultItemParam.builder()
                        .faultCode("FAULT_SCREEN_BROKEN")
                        .faultName("内外屏完全损毁")
                        .componentType("PANEL")
                        .faultAttribution("HUMAN_DAMAGE")
                        .build()))
                .build();

        FunnelResult result = engine.evaluate(input, repairPrices, recallPrograms);

        assertNotNull(result);
        assertEquals(3, result.getVerdictLevel());
        assertEquals("RECOMMEND_REPLACE", result.getOverallVerdict());
        FaultItemDisposition disp = result.getItemDispositions().get(0);
        assertEquals("RECOMMEND_REPLACE", disp.getVerdictAction());
    }

    @Test
    @DisplayName("私拆史拦截: 私拆设备丧失法定与官方保修权利，直接进入自费比价")
    void testUnauthorizedRepair_StrippedStatutoryWarranty() {
        LocalDate report = LocalDate.of(2025, 5, 1);
        FunnelInput input = FunnelInput.builder()
                .brand("apple")
                .modelId("apple_iphone14plus")
                .modelName("iPhone 14 Plus")
                .salesRegion("CN_MAINLAND")
                .purchaseChannel("OFFICIAL")
                .isMainland(true)
                .invoiceDate(LocalDate.of(2025, 4, 1)) // 1个月，本来在法定保期内
                .unauthorizedRepair(true) // 存在第三方私拆！
                .resaleValue(BigDecimal.valueOf(4000.00))
                .reportDate(report)
                .faultItems(List.of(FaultItemParam.builder()
                        .faultCode("FAULT_BATTERY_FAIL")
                        .faultName("电池鼓包")
                        .componentType("BATTERY")
                        .faultAttribution("NON_HUMAN")
                        .build()))
                .build();

        FunnelResult result = engine.evaluate(input, repairPrices, recallPrograms);

        assertNotNull(result);
        assertEquals(3, result.getVerdictLevel());
        FaultItemDisposition disp = result.getItemDispositions().get(0);
        assertEquals("THIRD_PARTY", disp.getVerdictAction());
        assertTrue(disp.getReasonSummary().contains("私拆"));
    }
}
