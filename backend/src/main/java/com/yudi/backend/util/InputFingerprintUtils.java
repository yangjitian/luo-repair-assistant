package com.yudi.backend.util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.LocalDate;
import java.util.Map;
import java.util.TreeMap;

/**
 * 保修核验输入指纹纯函数计算工具。
 * 对关键输入取 SHA-256 哈希（64 字符十六进制），改变任一输入则指纹改变。
 */
public final class InputFingerprintUtils {

    private InputFingerprintUtils() {
        // 工具类私有构造
    }

    /**
     * 十二项关键输入载荷 Record。
     */
    public record FingerprintPayload(
            String brandCanonicalName,
            String categoryCode,
            String modelExact,
            String salesRegion,
            String purchaseChannel,
            LocalDate purchaseDate,
            LocalDate receiveDate,
            LocalDate invoiceDate,
            LocalDate activationDate,
            String sourceType,
            String faultComponent,
            Map<String, String> factAnswers,
            String ruleCode,
            Integer ruleVersionNo,
            Long officialBackfillRecordId,
            LocalDate reportDate
    ) {
    }

    /**
     * 计算输入指纹 SHA-256（64 位小写十六进制字符串）。
     */
    public static String calculateFingerprint(FingerprintPayload payload) {
        if (payload == null) {
            return sha256Hex("");
        }

        StringBuilder sb = new StringBuilder(256);
        // 1. 品牌规范名
        sb.append(normalizeStr(payload.brandCanonicalName())).append('|');
        // 2. 品类
        sb.append(normalizeStr(payload.categoryCode())).append('|');
        // 3. 型号
        sb.append(normalizeStr(payload.modelExact())).append('|');
        // 4. 地区
        sb.append(normalizeStr(payload.salesRegion())).append('|');
        // 5. 渠道
        sb.append(normalizeStr(payload.purchaseChannel())).append('|');
        // 6. 各类日期
        sb.append(dateToStr(payload.purchaseDate())).append(';')
                .append(dateToStr(payload.receiveDate())).append(';')
                .append(dateToStr(payload.invoiceDate())).append(';')
                .append(dateToStr(payload.activationDate())).append('|');
        // 7. 来源类型
        sb.append(normalizeStr(payload.sourceType())).append('|');
        // 8. 部件
        sb.append(normalizeStr(payload.faultComponent())).append('|');
        // 9. 排除答案（按 key 字典序排序）
        if (payload.factAnswers() != null && !payload.factAnswers().isEmpty()) {
            TreeMap<String, String> sortedMap = new TreeMap<>(payload.factAnswers());
            sortedMap.forEach((k, v) -> sb.append(k).append('=').append(v).append(';'));
        }
        sb.append('|');
        // 10. 命中规则编码与版本
        sb.append(normalizeStr(payload.ruleCode())).append('#')
                .append(payload.ruleVersionNo() != null ? payload.ruleVersionNo() : "").append('|');
        // 11. 参与比对的回填编号 (recordId)
        sb.append(payload.officialBackfillRecordId() != null ? payload.officialBackfillRecordId() : "").append('|');
        // 12. 申报日
        sb.append(dateToStr(payload.reportDate()));

        return sha256Hex(sb.toString());
    }

    private static String normalizeStr(String s) {
        return s != null ? s.trim() : "";
    }

    private static String dateToStr(LocalDate d) {
        return d != null ? d.toString() : "";
    }

    private static String sha256Hex(String text) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(text.getBytes(StandardCharsets.UTF_8));
            StringBuilder hexString = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 algorithm not available", e);
        }
    }
}
