package com.yudi.backend.service;

import com.yudi.backend.vo.OfficialChannelLookupVO;

/**
 * 消费者侧官方售后渠道服务接口。
 */
public interface OfficialChannelService {

    /**
     * 根据品牌、品类和可选故障部件查询官方渠道及对应保外维修价目。
     *
     * @param brandName     设备品牌
     * @param categoryCode  设备品类
     * @param componentType 可选故障部件类型（非空时仅返回匹配部件或不限部件的价目）
     * @return 官方渠道及价目结果（查无渠道返回 200 + channel=null，不抛 404）
     */
    OfficialChannelLookupVO lookupChannel(String brandName, String categoryCode, String componentType);
}
