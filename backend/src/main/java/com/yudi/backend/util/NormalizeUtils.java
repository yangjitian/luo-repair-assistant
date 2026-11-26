package com.yudi.backend.util;

import com.yudi.backend.engine.ruletree.BrandNormalizer;

/**
 * 字符串归一化工具类。
 * <p>
 * 统一委托至 BrandNormalizer 纯函数。
 */
public final class NormalizeUtils {

    private NormalizeUtils() {
    }

    public static String normalize(String s) {
        return BrandNormalizer.normalize(s);
    }
}
