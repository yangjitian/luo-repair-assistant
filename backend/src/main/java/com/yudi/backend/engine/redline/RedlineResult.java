package com.yudi.backend.engine.redline;

import java.math.BigDecimal;

/**
 * 经济性红线引擎评估结果。
 *
 * @param evaluated       是否成功执行了红线计算（缺少新品价时为 false）
 * @param reason          状态原因码：OK / MISSING_NEW_PRICE
 * @param repairPrice     输入的维修参考价
 * @param newPrice        输入的新品参考价
 * @param ratio           维修价占新品价比例（保留4位小数；evaluated 为 false 时为 null）
 * @param threshold       采用的红线阈值
 * @param suggestReplace  是否建议换新（repairPrice > newPrice * threshold 时为 true）
 * @param serviceItemName 维修项目名称
 * @param priceNote       价目备注说明
 */
public record RedlineResult(
        boolean evaluated,
        String reason,
        BigDecimal repairPrice,
        BigDecimal newPrice,
        BigDecimal ratio,
        BigDecimal threshold,
        boolean suggestReplace,
        String serviceItemName,
        String priceNote
) {
}
