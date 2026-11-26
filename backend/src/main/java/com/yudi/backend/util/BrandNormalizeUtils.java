package com.yudi.backend.util;

import com.yudi.backend.engine.ruletree.BrandNormalizer;

/**
 * 品牌归一化流水线工具类。
 * 委托至引擎层纯函数 BrandNormalizer，确保全系统归一化逻辑单一来源。
 */
public final class BrandNormalizeUtils {

    private BrandNormalizeUtils() {
    }

    /**
     * 对品牌输入文本执行归一化
     *
     * @param raw 原始品牌名称
     * @return 归一化后的别名键（小写、无空白、无标点）
     */
    public static String normalize(String raw) {
        return BrandNormalizer.normalize(raw);
    }

    /**
     * 将任意品牌文本（中英文、别名、大小写、有无空格）归一化至系统支持的 6 大主品牌英文标识：
     * apple, xiaomi, huawei, honor, vivo, oppo
     *
     * @param raw 原始品牌名称
     * @return 6大品牌标准小写标识，未知则返回去空白转小写值
     */
    public static String toCanonicalBrand(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String s = raw.trim().toLowerCase();
        if (s.contains("苹果") || s.contains("apple") || s.contains("iphone")) {
            return "apple";
        }
        if (s.contains("小米") || s.contains("xiaomi") || s.contains("红米") || s.contains("redmi")) {
            return "xiaomi";
        }
        if (s.contains("华为") || s.contains("huawei")) {
            return "huawei";
        }
        if (s.contains("荣耀") || s.contains("honor")) {
            return "honor";
        }
        if (s.contains("vivo") || s.contains("iqoo") || s.contains("维沃")) {
            return "vivo";
        }
        if (s.contains("oppo") || s.contains("一加") || s.contains("oneplus") || s.contains("realme") || s.contains("真我")) {
            return "oppo";
        }
        return s.replaceAll("\\s+", "");
    }
}
