package com.yudi.backend.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 输入指纹纯函数工具单测（C50）。
 */
class InputFingerprintUtilsTest {

    private InputFingerprintUtils.FingerprintPayload createStandardPayload() {
        Map<String, String> answers = new LinkedHashMap<>();
        answers.put("WATER_DAMAGE", "FALSE");
        answers.put("DISASSEMBLED", "FALSE");

        return new InputFingerprintUtils.FingerprintPayload(
                "Apple",
                "PHONE",
                "iPhone 15",
                "CN_MAINLAND",
                "OFFICIAL_DIRECT",
                LocalDate.of(2023, 9, 22),
                LocalDate.of(2023, 9, 23),
                LocalDate.of(2023, 9, 22),
                LocalDate.of(2023, 9, 23),
                "FIRST_HAND",
                "SCREEN",
                answers,
                "IT_PHONE_STD",
                1,
                100L,
                LocalDate.of(2024, 1, 15)
        );
    }

    @Test
    @DisplayName("指纹计算确定性与长度64位验证")
    void testDeterminismAndLength() {
        InputFingerprintUtils.FingerprintPayload p1 = createStandardPayload();
        InputFingerprintUtils.FingerprintPayload p2 = createStandardPayload();

        String fp1 = InputFingerprintUtils.calculateFingerprint(p1);
        String fp2 = InputFingerprintUtils.calculateFingerprint(p2);

        assertNotNull(fp1);
        assertEquals(64, fp1.length());
        assertEquals(fp1, fp2);
    }

    @Test
    @DisplayName("排除项无序Map计算指纹一致性")
    void testFactAnswersOrderInsensitive() {
        Map<String, String> m1 = new HashMap<>();
        m1.put("WATER_DAMAGE", "FALSE");
        m1.put("DISASSEMBLED", "FALSE");

        Map<String, String> m2 = new LinkedHashMap<>();
        m2.put("DISASSEMBLED", "FALSE");
        m2.put("WATER_DAMAGE", "FALSE");

        InputFingerprintUtils.FingerprintPayload p1 = new InputFingerprintUtils.FingerprintPayload(
                "Apple", "PHONE", "iPhone 15", "CN_MAINLAND", "OFFICIAL_DIRECT",
                LocalDate.of(2023, 9, 22), null, null, null,
                "FIRST_HAND", "SCREEN", m1, "IT_PHONE_STD", 1, 100L, LocalDate.of(2024, 1, 15)
        );
        InputFingerprintUtils.FingerprintPayload p2 = new InputFingerprintUtils.FingerprintPayload(
                "Apple", "PHONE", "iPhone 15", "CN_MAINLAND", "OFFICIAL_DIRECT",
                LocalDate.of(2023, 9, 22), null, null, null,
                "FIRST_HAND", "SCREEN", m2, "IT_PHONE_STD", 1, 100L, LocalDate.of(2024, 1, 15)
        );

        assertEquals(InputFingerprintUtils.calculateFingerprint(p1), InputFingerprintUtils.calculateFingerprint(p2));
    }

    @Test
    @DisplayName("C50: 改变十二项输入中任一项，指纹必然改变")
    void testC50ModifyingAnyInputChangesFingerprint() {
        InputFingerprintUtils.FingerprintPayload base = createStandardPayload();
        String baseFp = InputFingerprintUtils.calculateFingerprint(base);

        // 1. 改变品牌
        assertNotEquals(baseFp, InputFingerprintUtils.calculateFingerprint(new InputFingerprintUtils.FingerprintPayload(
                "Huawei", base.categoryCode(), base.modelExact(), base.salesRegion(), base.purchaseChannel(),
                base.purchaseDate(), base.receiveDate(), base.invoiceDate(), base.activationDate(),
                base.sourceType(), base.faultComponent(), base.factAnswers(), base.ruleCode(), base.ruleVersionNo(),
                base.officialBackfillRecordId(), base.reportDate()
        )));

        // 2. 改变品类
        assertNotEquals(baseFp, InputFingerprintUtils.calculateFingerprint(new InputFingerprintUtils.FingerprintPayload(
                base.brandCanonicalName(), "TABLET", base.modelExact(), base.salesRegion(), base.purchaseChannel(),
                base.purchaseDate(), base.receiveDate(), base.invoiceDate(), base.activationDate(),
                base.sourceType(), base.faultComponent(), base.factAnswers(), base.ruleCode(), base.ruleVersionNo(),
                base.officialBackfillRecordId(), base.reportDate()
        )));

        // 3. 改变型号
        assertNotEquals(baseFp, InputFingerprintUtils.calculateFingerprint(new InputFingerprintUtils.FingerprintPayload(
                base.brandCanonicalName(), base.categoryCode(), "iPhone 15 Pro", base.salesRegion(), base.purchaseChannel(),
                base.purchaseDate(), base.receiveDate(), base.invoiceDate(), base.activationDate(),
                base.sourceType(), base.faultComponent(), base.factAnswers(), base.ruleCode(), base.ruleVersionNo(),
                base.officialBackfillRecordId(), base.reportDate()
        )));

        // 4. 改变地区
        assertNotEquals(baseFp, InputFingerprintUtils.calculateFingerprint(new InputFingerprintUtils.FingerprintPayload(
                base.brandCanonicalName(), base.categoryCode(), base.modelExact(), "HK", base.purchaseChannel(),
                base.purchaseDate(), base.receiveDate(), base.invoiceDate(), base.activationDate(),
                base.sourceType(), base.faultComponent(), base.factAnswers(), base.ruleCode(), base.ruleVersionNo(),
                base.officialBackfillRecordId(), base.reportDate()
        )));

        // 5. 改变渠道
        assertNotEquals(baseFp, InputFingerprintUtils.calculateFingerprint(new InputFingerprintUtils.FingerprintPayload(
                base.brandCanonicalName(), base.categoryCode(), base.modelExact(), base.salesRegion(), "THIRD_PARTY",
                base.purchaseDate(), base.receiveDate(), base.invoiceDate(), base.activationDate(),
                base.sourceType(), base.faultComponent(), base.factAnswers(), base.ruleCode(), base.ruleVersionNo(),
                base.officialBackfillRecordId(), base.reportDate()
        )));

        // 6. 改变购买日期
        assertNotEquals(baseFp, InputFingerprintUtils.calculateFingerprint(new InputFingerprintUtils.FingerprintPayload(
                base.brandCanonicalName(), base.categoryCode(), base.modelExact(), base.salesRegion(), base.purchaseChannel(),
                base.purchaseDate().plusDays(1), base.receiveDate(), base.invoiceDate(), base.activationDate(),
                base.sourceType(), base.faultComponent(), base.factAnswers(), base.ruleCode(), base.ruleVersionNo(),
                base.officialBackfillRecordId(), base.reportDate()
        )));

        // 7. 改变来源类型
        assertNotEquals(baseFp, InputFingerprintUtils.calculateFingerprint(new InputFingerprintUtils.FingerprintPayload(
                base.brandCanonicalName(), base.categoryCode(), base.modelExact(), base.salesRegion(), base.purchaseChannel(),
                base.purchaseDate(), base.receiveDate(), base.invoiceDate(), base.activationDate(),
                "SECOND_HAND", base.faultComponent(), base.factAnswers(), base.ruleCode(), base.ruleVersionNo(),
                base.officialBackfillRecordId(), base.reportDate()
        )));

        // 8. 改变部件
        assertNotEquals(baseFp, InputFingerprintUtils.calculateFingerprint(new InputFingerprintUtils.FingerprintPayload(
                base.brandCanonicalName(), base.categoryCode(), base.modelExact(), base.salesRegion(), base.purchaseChannel(),
                base.purchaseDate(), base.receiveDate(), base.invoiceDate(), base.activationDate(),
                base.sourceType(), "BATTERY", base.factAnswers(), base.ruleCode(), base.ruleVersionNo(),
                base.officialBackfillRecordId(), base.reportDate()
        )));

        // 9. 改变排除答案
        Map<String, String> answers2 = new HashMap<>(base.factAnswers());
        answers2.put("WATER_DAMAGE", "TRUE");
        assertNotEquals(baseFp, InputFingerprintUtils.calculateFingerprint(new InputFingerprintUtils.FingerprintPayload(
                base.brandCanonicalName(), base.categoryCode(), base.modelExact(), base.salesRegion(), base.purchaseChannel(),
                base.purchaseDate(), base.receiveDate(), base.invoiceDate(), base.activationDate(),
                base.sourceType(), base.faultComponent(), answers2, base.ruleCode(), base.ruleVersionNo(),
                base.officialBackfillRecordId(), base.reportDate()
        )));

        // 10. 改变命中规则或版本
        assertNotEquals(baseFp, InputFingerprintUtils.calculateFingerprint(new InputFingerprintUtils.FingerprintPayload(
                base.brandCanonicalName(), base.categoryCode(), base.modelExact(), base.salesRegion(), base.purchaseChannel(),
                base.purchaseDate(), base.receiveDate(), base.invoiceDate(), base.activationDate(),
                base.sourceType(), base.faultComponent(), base.factAnswers(), "IT_PHONE_STD", 2,
                base.officialBackfillRecordId(), base.reportDate()
        )));

        // 11. 改变回填编号
        assertNotEquals(baseFp, InputFingerprintUtils.calculateFingerprint(new InputFingerprintUtils.FingerprintPayload(
                base.brandCanonicalName(), base.categoryCode(), base.modelExact(), base.salesRegion(), base.purchaseChannel(),
                base.purchaseDate(), base.receiveDate(), base.invoiceDate(), base.activationDate(),
                base.sourceType(), base.faultComponent(), base.factAnswers(), base.ruleCode(), base.ruleVersionNo(),
                999L, base.reportDate()
        )));

        // 12. 改变申报日
        assertNotEquals(baseFp, InputFingerprintUtils.calculateFingerprint(new InputFingerprintUtils.FingerprintPayload(
                base.brandCanonicalName(), base.categoryCode(), base.modelExact(), base.salesRegion(), base.purchaseChannel(),
                base.purchaseDate(), base.receiveDate(), base.invoiceDate(), base.activationDate(),
                base.sourceType(), base.faultComponent(), base.factAnswers(), base.ruleCode(), base.ruleVersionNo(),
                base.officialBackfillRecordId(), base.reportDate().plusDays(1)
        )));
    }
}
