package com.yudi.backend.engine.redline;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * 经济性红线计算引擎（纯函数，无状态，不依赖 Spring / 外部存储）。
 *
 * <p>核心公式（RULES.md §5.6）：
 * <pre>
 *   repairPrice = brand_service_price.reference_price
 *   newPrice    = consumer_asset.current_ref_price
 *   suggestReplace = repairPrice > newPrice × threshold   // 严格大于
 * </pre>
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
                    serviceItemName,
                    priceNote
            );
        }

        BigDecimal effectiveRepairPrice = repairPrice != null ? repairPrice : BigDecimal.ZERO;
        BigDecimal ratio = effectiveRepairPrice.divide(newPrice, 4, RoundingMode.HALF_UP);

        // 严格大于 newPrice * threshold 时建议换新；恰好相等（如 65%）时不触发
        boolean suggestReplace = threshold != null
                && effectiveRepairPrice.compareTo(newPrice.multiply(threshold)) > 0;

        return new RedlineResult(
                true,
                "OK",
                repairPrice,
                newPrice,
                ratio,
                threshold,
                suggestReplace,
                serviceItemName,
                priceNote
        );
    }
}
