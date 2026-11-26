package com.yudi.backend.engine.ruletree;

import java.text.Normalizer;
import java.util.Locale;

/**
 * 纯函数品牌名归一化单一来源。
 * 流水线：NFKC → 去空白 → 去标点 → 转小写，无外部框架与存储依赖。
 */
public final class BrandNormalizer {

    private BrandNormalizer() {
    }

    /**
     * 对品牌输入文本执行归一化流水线
     *
     * @param raw 原始品牌输入
     * @return 归一化后的别名键
     */
    public static String normalize(String raw) {
        if (raw == null || raw.isBlank()) {
            return "";
        }
        // 1. NFKC 标准化（全角转半角等）
        String nfkc = Normalizer.normalize(raw.trim(), Normalizer.Form.NFKC);
        // 2. 去空白
        String noWhitespace = nfkc.replaceAll("\\s+", "");
        // 3. 去标点符号（包含 ASCII 与 Unicode 标点）
        String noPunctuation = noWhitespace.replaceAll("[\\p{Punct}\\p{P}]+", "");
        // 4. 转小写
        return noPunctuation.toLowerCase(Locale.ROOT);
    }
}
