package com.yudi.backend.vo;

import java.time.LocalDate;

/**
 * 消费者侧查询官方渠道基本信息出参。
 *
 * @param id                  渠道 ID
 * @param brandName           品牌名称
 * @param categoryCode        品类编码
 * @param officialHotline     官方客服电话
 * @param warrantyQueryUrl    保修状态查询链接（若通过白名单下发，否则为 null）
 * @param serviceMapUrl       服务网点查询链接
 * @param onlineRepairUrl     在线报修链接
 * @param mailRepairGuide     寄修指导说明
 * @param verifiedOn          核对日期（取自 brand_service_channel.verified_on）
 * @param warrantyQueryDomain 域名文字（取自白名单命中项或 URL 主机名）
 * @param queryUrlAllowed     查询链接是否通过白名单
 * @param reviewStale         是否已超复核周期（超 reviewCycleDays = 180 天）
 */
public record OfficialChannelLookupChannelVO(
        Long id,
        String brandName,
        String categoryCode,
        String officialHotline,
        String warrantyQueryUrl,
        String serviceMapUrl,
        String onlineRepairUrl,
        String mailRepairGuide,
        LocalDate verifiedOn,
        String warrantyQueryDomain,
        Boolean queryUrlAllowed,
        Boolean reviewStale
) {
    /**
     * 8 参兼容构造器（保留以兼容历史调用与测试）。
     */
    public OfficialChannelLookupChannelVO(
            Long id,
            String brandName,
            String categoryCode,
            String officialHotline,
            String warrantyQueryUrl,
            String serviceMapUrl,
            String onlineRepairUrl,
            String mailRepairGuide
    ) {
        this(id, brandName, categoryCode, officialHotline, warrantyQueryUrl, serviceMapUrl, onlineRepairUrl, mailRepairGuide, null, null, null, null);
    }
}
