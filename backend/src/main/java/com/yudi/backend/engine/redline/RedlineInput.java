package com.yudi.backend.engine.redline;

import java.math.BigDecimal;

/**
 * 经济性红线引擎输入。
 *
 * @param repairPrice     官方保外维修参考价
 * @param newPrice        商品当前新品参考价
 * @param threshold       换新决策阈值（由业务层从配置注入，引擎不读取配置）
 * @param serviceItemName 维修项目名称
 * @param priceNote       价目备注说明
 */
public record RedlineInput(
        BigDecimal repairPrice,
        BigDecimal newPrice,
        BigDecimal threshold,
        String serviceItemName,
        String priceNote
) {
}
