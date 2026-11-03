package com.yudi.backend.vo;

import java.util.List;

/**
 * 消费者侧官方渠道与价目 lookup 响应体。
 */
public record OfficialChannelLookupVO(
        OfficialChannelLookupChannelVO channel,
        List<OfficialChannelLookupPriceVO> prices
) {
}
