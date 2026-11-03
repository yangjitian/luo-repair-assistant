package com.yudi.backend.vo;

import java.math.BigDecimal;

/**
 * 消费者侧查询官方保外价目出参（含主键 id 供核验提交）。
 */
public record OfficialChannelLookupPriceVO(
        Long id,
        String serviceItemName,
        String componentType,
        BigDecimal referencePrice,
        String priceNote
) {
}
