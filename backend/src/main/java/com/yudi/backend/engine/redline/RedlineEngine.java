package com.yudi.backend.engine.redline;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 经济性红线计算引擎（纯函数，无状态，不依赖外部框架与存储）。
 * 核心公式：维修价严格大于新品价乘以阈值时倾向于换新。
 */
public class RedlineEngine {

    public RedlineResult evaluate(RedlineInput input) {
        if (input == null) {
            throw new IllegalArgumentException("RedlineInput cannot be null");
        }

        BigDecimal repairPrice = input.repairPrice();
        BigDecimal newPrice = input.newPrice();
        BigDecimal threshold = input.threshold();
        String serviceItemName = input.serviceItemName();
        String priceNote = input.priceNote();

        // 缺新品参考价或新品价小于等于 0 时不计算红线
        if (newPrice == null || newPrice.compareTo(BigDecimal.ZERO) <= 0) {
            return new RedlineResult(
                    false,
                    "MISSING_NEW_PRICE",
                    repairPrice,
                    newPrice,
                    null,
                    threshold,
                    false,
                    null,
                    serviceItemName,
                    priceNote
            );
        }

        BigDecimal effectiveRepairPrice = repairPrice != null ? repairPrice : BigDecimal.ZERO;
        BigDecimal ratio = effectiveRepairPrice.divide(newPrice, 4, RoundingMode.HALF_UP);

        // 严格大于 newPrice * threshold 时为 ABOVE（建议换新）；恰好相等时为 EQUAL（持平，不触发）；低于为 BELOW
        boolean suggestReplace = false;
        String relation = null;
        if (threshold != null) {
            BigDecimal thresholdAmount = newPrice.multiply(threshold);
            int cmp = effectiveRepairPrice.compareTo(thresholdAmount);
            if (cmp > 0) {
                suggestReplace = true;
                relation = "ABOVE";
            } else if (cmp == 0) {
                suggestReplace = false;
                relation = "EQUAL";
            } else {
                suggestReplace = false;
                relation = "BELOW";
            }
        }

        return new RedlineResult(
                true,
                "OK",
                repairPrice,
                newPrice,
                ratio,
                threshold,
                suggestReplace,
                relation,
                serviceItemName,
                priceNote
        );
    }
}
