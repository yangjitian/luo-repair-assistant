package com.yudi.backend.util;

/**
 * 字符串归一化工具类。
 *
 * <p>规则与 RuleTreeEngine 保持严格一致：去首尾空格、去全部内部空格、转小写。
 */
public final class NormalizeUtils {

    private NormalizeUtils() {
    }

    public static String normalize(String s) {
        if (s == null) {
            return "";
        }
        return s.trim().replaceAll("\\s+", "").toLowerCase();
    }
}
