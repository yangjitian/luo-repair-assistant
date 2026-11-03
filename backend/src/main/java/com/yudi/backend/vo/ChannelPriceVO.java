package com.yudi.backend.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 官方保外参考价目出参。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChannelPriceVO {

    private String serviceItemName;

    private String componentType;

    private BigDecimal referencePrice;

    private String priceNote;
}
