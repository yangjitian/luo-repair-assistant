package com.yudi.backend;

import com.yudi.backend.common.LoginUser;
import com.yudi.backend.common.UserContext;
import com.yudi.backend.controller.PhoneModelController;
import com.yudi.backend.dto.FaultItemRequest;
import com.yudi.backend.dto.VerifyEvaluateRequest;
import com.yudi.backend.entity.PhoneModel;
import com.yudi.backend.entity.SysUser;
import com.yudi.backend.mapper.SysUserMapper;
import com.yudi.backend.service.VerifyService;
import com.yudi.backend.vo.FaultItemDispositionVO;
import com.yudi.backend.vo.PageVO;
import com.yudi.backend.vo.VerifyResultVO;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 真实数据库全链路端到端核验决策验收测试。
 * 覆盖 Task 5 要求的全部 7 大场景。
 */
@SpringBootTest
public class RealDataE2ETest {

    @Autowired
    private PhoneModelController phoneModelController;

    @Autowired
    private VerifyService verifyService;

    @Autowired
    private SysUserMapper sysUserMapper;

    private Long testUserId;

    @BeforeEach
    void setUp() {
        // 获取或初始化一个真实测试账号
        SysUser user = sysUserMapper.selectList(null).stream().findFirst().orElse(null);
        if (user != null) {
            testUserId = user.getId();
        } else {
            testUserId = 1L;
        }
        UserContext.set(new LoginUser(testUserId, "CONSUMER"));
    }

    @AfterEach
    void tearDown() {
        UserContext.clear();
    }

    @Test
    @DisplayName("场景 1: 大小写与别名归一化命中真实机型与报价")
    void testScenario1_CaseAndAliasNormalization() {
        // 1.1 测试搜索关键字：iphone 16 pro / IPHONE 16 PRO / 16p
        String[] keywords = {"iphone 16 pro", "IPHONE 16 PRO", "iPhone16Pro", "16p"};
        for (String kw : keywords) {
            PageVO<PhoneModel> page = phoneModelController.pageModels(null, null, kw, 1, 10).data();
            assertNotNull(page);
            assertFalse(page.getRecords().isEmpty(), "关键字 [" + kw + "] 应该命中机型");
            PhoneModel m = page.getRecords().get(0);
            assertEquals("apple_iphone16pro", m.getModelId(), "关键字 [" + kw + "] 应该归一化命中 apple_iphone16pro");
        }

        // 1.2 测试小米、华为、红米别名
        PageVO<PhoneModel> miPage = phoneModelController.pageModels(null, null, "XIAOMI 15", 1, 10).data();
        assertNotNull(miPage);
        assertFalse(miPage.getRecords().isEmpty());
        assertEquals("xiaomi_15", miPage.getRecords().get(0).getModelId());

        PageVO<PhoneModel> hwPage = phoneModelController.pageModels(null, null, "mate70p", 1, 10).data();
        assertNotNull(hwPage);
        assertFalse(hwPage.getRecords().isEmpty());
        assertEquals("huawei_mate70pro", hwPage.getRecords().get(0).getModelId());

        PageVO<PhoneModel> redmiPage = phoneModelController.pageModels(null, null, "k80", 1, 10).data();
        assertNotNull(redmiPage);
        assertFalse(redmiPage.getRecords().isEmpty());
        assertEquals("redmi_k80", redmiPage.getRecords().get(0).getModelId());

        // 1.3 提交决策核验接口，使用简称 16p
        VerifyEvaluateRequest req = new VerifyEvaluateRequest();
        req.setBrandName("Apple");
        req.setModelExact("16p");
        req.setPurchaseChannel("OFFICIAL");
        req.setProofType("INVOICE");
        req.setStartDate(LocalDate.of(2024, 10, 1));
        req.setFaultItems(List.of(
                FaultItemRequest.builder()
                        .faultCode("FAULT_SCREEN_LINE")
                        .faultName("屏幕绿线触控失灵")
                        .componentType("PANEL")
                        .faultAttribution("NON_HUMAN")
                        .severity("HIGH")
                        .build()
        ));

        VerifyResultVO res = verifyService.evaluate(req, testUserId);
        assertNotNull(res);
        assertEquals("apple_iphone16pro", res.getEvidencePackage().get("modelId") != null ? res.getEvidencePackage().get("modelId") : res.getAssetModelSnapshot().contains("iPhone 16 Pro") ? "apple_iphone16pro" : "");
        assertEquals("LOCAL_RULE", res.getDataSourceGrade());
    }

    @Test
    @DisplayName("场景 2: 前置逻辑冲突拦截 (发布日矛盾 & 无凭二手填发票)")
    void testScenario2_LogicalConflictInterception() {
        // 2.1 起算日早于国内官方发布日 (iPhone 16 Pro 发布于 2024-09-20，填 2024-01-01)
        VerifyEvaluateRequest reqEarly = new VerifyEvaluateRequest();
        reqEarly.setBrandName("Apple");
        reqEarly.setModelExact("iPhone 16 Pro");
        reqEarly.setPurchaseChannel("OFFICIAL");
        reqEarly.setProofType("INVOICE");
        reqEarly.setStartDate(LocalDate.of(2024, 1, 1)); // 早于发布日
        reqEarly.setFaultItems(List.of(
                FaultItemRequest.builder()
                        .faultCode("FAULT_SCREEN")
                        .faultName("屏幕异常")
                        .componentType("PANEL")
                        .faultAttribution("NON_HUMAN")
                        .severity("HIGH")
                        .build()
        ));

        VerifyResultVO resEarly = verifyService.evaluate(reqEarly, testUserId);
        assertNotNull(resEarly);
        assertEquals("INFO_CONFLICT", resEarly.getOverallVerdict());
        assertEquals(0, resEarly.getVerdictLevel());
        assertTrue(resEarly.getCoreReason().contains("早于该机型国内官方发布日"));
        assertFalse(resEarly.getFaultDispositions().isEmpty());
        assertEquals("INFO_CONFLICT", resEarly.getFaultDispositions().get(0).getVerdictAction());

        // 2.2 选“无凭证二手”却填写“官方发票”
        VerifyEvaluateRequest reqSecondHand = new VerifyEvaluateRequest();
        reqSecondHand.setBrandName("Xiaomi");
        reqSecondHand.setModelExact("Xiaomi 14");
        reqSecondHand.setPurchaseChannel("SECOND_HAND");
        reqSecondHand.setProofType("INVOICE");
        reqSecondHand.setStartDate(LocalDate.of(2024, 5, 1));
        reqSecondHand.setFaultItems(List.of(
                FaultItemRequest.builder()
                        .faultCode("FAULT_BATTERY")
                        .faultName("电池衰减")
                        .componentType("BATTERY")
                        .faultAttribution("NON_HUMAN")
                        .severity("MEDIUM")
                        .build()
        ));

        VerifyResultVO resSecond = verifyService.evaluate(reqSecondHand, testUserId);
        assertNotNull(resSecond);
        assertEquals("INFO_CONFLICT", resSecond.getOverallVerdict());
        assertEquals(0, resSecond.getVerdictLevel());
        assertTrue(resSecond.getCoreReason().contains("凭据与渠道冲突"));
    }

    @Test
    @DisplayName("场景 3: 一级法定三包 / 特例召回测试")
    void testScenario3_Tier1StatutoryAndRecall() {
        LocalDate today = LocalDate.now();

        // 3.1 购机 7 天内非人为故障 -> 法定退货/换机
        VerifyEvaluateRequest req7Days = new VerifyEvaluateRequest();
        req7Days.setBrandName("Huawei");
        req7Days.setModelExact("HUAWEI Mate 70 Pro");
        req7Days.setPurchaseChannel("OFFICIAL");
        req7Days.setProofType("RECEIPT");
        req7Days.setStartDate(today.minusDays(3));
        req7Days.setFaultItems(List.of(
                FaultItemRequest.builder()
                        .faultCode("FAULT_SCREEN_LINE")
                        .faultName("屏幕线条")
                        .componentType("PANEL")
                        .faultAttribution("NON_HUMAN")
                        .severity("HIGH")
                        .build()
        ));

        VerifyResultVO res7Days = verifyService.evaluate(req7Days, testUserId);
        assertNotNull(res7Days);
        assertEquals(1, res7Days.getVerdictLevel());
        FaultItemDispositionVO d1 = res7Days.getFaultDispositions().get(0);
        assertEquals("RETURN", d1.getVerdictAction());
        assertEquals(BigDecimal.ZERO, d1.getFinalRefFee());

        // 3.2 质保期内责任待定 -> 送官方检测定责
        VerifyEvaluateRequest reqPending = new VerifyEvaluateRequest();
        reqPending.setBrandName("vivo");
        reqPending.setModelExact("iQOO 13");
        reqPending.setPurchaseChannel("OFFICIAL");
        reqPending.setProofType("INVOICE");
        reqPending.setStartDate(today.minusMonths(2));
        reqPending.setFaultItems(List.of(
                FaultItemRequest.builder()
                        .faultCode("FAULT_SPEAKER")
                        .faultName("扬声器无声")
                        .componentType("SPEAKER")
                        .faultAttribution("PENDING")
                        .severity("MEDIUM")
                        .build()
        ));

        VerifyResultVO resPending = verifyService.evaluate(reqPending, testUserId);
        assertNotNull(resPending);
        assertEquals(1, resPending.getVerdictLevel());
        FaultItemDispositionVO dPending = resPending.getFaultDispositions().get(0);
        assertEquals("OFFICIAL_INSPECT", dPending.getVerdictAction());
        assertTrue(dPending.getActionDesc().contains("送官方检测定责"));
    }

    @Test
    @DisplayName("场景 4: 二级商业保障理赔测试")
    void testScenario4_Tier2CommercialClaim() {
        LocalDate today = LocalDate.now();

        // 购机 2 年已出保，人为碎屏，但挂载碎屏险
        VerifyEvaluateRequest req = new VerifyEvaluateRequest();
        req.setBrandName("Apple");
        req.setModelExact("iPhone 14");
        req.setPurchaseChannel("OFFICIAL");
        req.setProofType("INVOICE");
        req.setStartDate(today.minusYears(2));
        req.setWarrantyType("ACCIDENTAL_SCREEN");
        req.setWarrantyEndDate(today.plusMonths(6));
        req.setDeductibleAmount(BigDecimal.valueOf(188.00));
        req.setFaultItems(List.of(
                FaultItemRequest.builder()
                        .faultCode("FAULT_SCREEN_BROKEN")
                        .faultName("外屏碎裂")
                        .componentType("PANEL")
                        .faultAttribution("HUMAN_DAMAGE")
                        .severity("HIGH")
                        .build()
        ));

        VerifyResultVO res = verifyService.evaluate(req, testUserId);
        assertNotNull(res);
        assertEquals(2, res.getVerdictLevel());
        assertEquals("COMMERCIAL_CLAIM", res.getOverallVerdict());
        FaultItemDispositionVO d = res.getFaultDispositions().get(0);
        assertEquals("COMMERCIAL_CLAIM", d.getVerdictAction());
        assertNotNull(d.getInsuranceDeductible());
        assertEquals(0, new BigDecimal("188.00").compareTo(d.getInsuranceDeductible()));
    }

    @Test
    @DisplayName("场景 5: 三级自费比价决策测试 (真实机型报价比价)")
    void testScenario5_Tier3OutPocketPriceComparison() {
        LocalDate today = LocalDate.now();

        // 已过保、无保险的 iPhone 15 Pro，人为碎屏
        VerifyEvaluateRequest req = new VerifyEvaluateRequest();
        req.setBrandName("Apple");
        req.setModelExact("iPhone 15 Pro");
        req.setPurchaseChannel("OFFICIAL");
        req.setProofType("INVOICE");
        req.setStartDate(today.minusYears(2));
        req.setFaultItems(List.of(
                FaultItemRequest.builder()
                        .faultCode("FAULT_SCREEN_BROKEN")
                        .faultName("屏幕碎裂")
                        .componentType("PANEL")
                        .faultAttribution("HUMAN_DAMAGE")
                        .severity("HIGH")
                        .build()
        ));

        VerifyResultVO res = verifyService.evaluate(req, testUserId);
        assertNotNull(res);
        assertEquals(3, res.getVerdictLevel());
        assertEquals("LOCAL_RULE", res.getDataSourceGrade());

        FaultItemDispositionVO d = res.getFaultDispositions().get(0);
        assertNotNull(d.getOfficialPartPrice(), "必须带出官方备件指导价");
        assertTrue(d.getOfficialPartPrice().compareTo(BigDecimal.ZERO) > 0);
        assertNotNull(d.getOfficialTotalFee(), "必须计算官方维修总费用");
        assertTrue(d.getReasonSummary().contains("官方"));
    }

    @Test
    @DisplayName("场景 6: 多故障混合核验测试 (人为碎屏 + 待定主板)")
    void testScenario6_MultiFaultMixedEvaluation() {
        LocalDate today = LocalDate.now();

        VerifyEvaluateRequest req = new VerifyEvaluateRequest();
        req.setBrandName("Xiaomi");
        req.setModelExact("Xiaomi 15");
        req.setPurchaseChannel("OFFICIAL");
        req.setProofType("INVOICE");
        req.setStartDate(today.minusMonths(3)); // 在保
        req.setFaultItems(List.of(
                FaultItemRequest.builder()
                        .faultCode("FAULT_SCREEN_BROKEN")
                        .faultName("屏幕碎裂")
                        .componentType("PANEL")
                        .faultAttribution("HUMAN_DAMAGE") // 人为损坏，不走在保免费
                        .severity("HIGH")
                        .build(),
                FaultItemRequest.builder()
                        .faultCode("FAULT_BATTERY")
                        .faultName("电池无故异常掉电")
                        .componentType("BATTERY")
                        .faultAttribution("NON_HUMAN") // 非人为，在保免费
                        .severity("MEDIUM")
                        .build()
        ));

        VerifyResultVO res = verifyService.evaluate(req, testUserId);
        assertNotNull(res);
        assertEquals(2, res.getFaultDispositions().size(), "逐项清单必须包含 2 项故障卡片");

        // 电池项命中一级在保免费
        FaultItemDispositionVO batteryDisp = res.getFaultDispositions().stream()
                .filter(f -> "BATTERY".equals(f.getComponentType()))
                .findFirst().orElseThrow();
        assertEquals(1, batteryDisp.getHitTier());
        assertEquals("FREE_REPAIR", batteryDisp.getVerdictAction());

        // 屏幕项人为损坏命中自费三级
        FaultItemDispositionVO screenDisp = res.getFaultDispositions().stream()
                .filter(f -> "PANEL".equals(f.getComponentType()))
                .findFirst().orElseThrow();
        assertEquals(3, screenDisp.getHitTier());
        assertTrue(screenDisp.getOfficialTotalFee().compareTo(BigDecimal.ZERO) > 0);

        // 整机总建议包含两项分析
        assertTrue(res.getOverallAdvice().contains("在国家法定或厂商官方保修期内"));
        assertTrue(res.getOverallAdvice().contains("清单："));
    }

    @Test
    @DisplayName("场景 7: 未收录机型降级兜底测试 (显式标注当前不含价格评估)")
    void testScenario7_UncatalogedModelFallback() {
        LocalDate today = LocalDate.now();

        VerifyEvaluateRequest req = new VerifyEvaluateRequest();
        req.setBrandName("Smartisan");
        req.setModelExact("Nut R1 坚果手机");
        req.setPurchaseChannel("OFFICIAL");
        req.setProofType("INVOICE");
        req.setStartDate(today.minusYears(4)); // 已过保冷门机型
        req.setFaultItems(List.of(
                FaultItemRequest.builder()
                        .faultCode("FAULT_SCREEN")
                        .faultName("屏幕老化")
                        .componentType("PANEL")
                        .faultAttribution("NON_HUMAN")
                        .severity("MEDIUM")
                        .build()
        ));

        VerifyResultVO res = verifyService.evaluate(req, testUserId);
        assertNotNull(res);
        assertEquals(3, res.getVerdictLevel());
        assertEquals("FALLBACK_RULE", res.getDataSourceGrade());

        FaultItemDispositionVO d = res.getFaultDispositions().get(0);
        assertTrue(d.getActionDesc().contains("当前不含价格评估") || d.getActionName().contains("当前不含价格评估") || d.getReasonSummary().contains("当前不含价格评估"),
                "未收录机型必须显式标注“当前不含价格评估”");
    }
}
