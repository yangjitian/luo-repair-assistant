package com.yudi.backend.vo;

/**
 * 消费者侧查询官方渠道基本信息出参。
 */
public record OfficialChannelLookupChannelVO(
        Long id,
        String brandName,
        String categoryCode,
        String officialHotline,
        String warrantyQueryUrl,
        String serviceMapUrl,
        String onlineRepairUrl,
        String mailRepairGuide
) {
}
