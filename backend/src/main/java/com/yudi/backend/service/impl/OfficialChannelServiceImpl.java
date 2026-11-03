package com.yudi.backend.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.entity.BrandServiceChannel;
import com.yudi.backend.entity.BrandServicePrice;
import com.yudi.backend.exception.ThrowUtils;
import com.yudi.backend.mapper.BrandServiceChannelMapper;
import com.yudi.backend.mapper.BrandServicePriceMapper;
import com.yudi.backend.service.OfficialChannelService;
import com.yudi.backend.util.NormalizeUtils;
import com.yudi.backend.vo.OfficialChannelLookupChannelVO;
import com.yudi.backend.vo.OfficialChannelLookupPriceVO;
import com.yudi.backend.vo.OfficialChannelLookupVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.List;

/**
 * 消费者侧官方售后渠道服务实现。
 */
@Service
@RequiredArgsConstructor
public class OfficialChannelServiceImpl implements OfficialChannelService {

    private final BrandServiceChannelMapper channelMapper;
    private final BrandServicePriceMapper priceMapper;

    @Override
    public OfficialChannelLookupVO lookupChannel(String brandName, String categoryCode, String componentType) {
        ThrowUtils.throwIf(StrUtil.isBlank(brandName), ErrorCode.PARAMETER_INVALID, "品牌名称不能为空");
        ThrowUtils.throwIf(StrUtil.isBlank(categoryCode), ErrorCode.PARAMETER_INVALID, "品类编码不能为空");

        String normCategory = categoryCode.trim();
        String normBrand = NormalizeUtils.normalize(brandName);

        // 查指定品类下的全部官方渠道，在内存中使用与引擎完全一致的归一化算法比对品牌
        List<BrandServiceChannel> channels = channelMapper.selectList(
                new LambdaQueryWrapper<BrandServiceChannel>().eq(BrandServiceChannel::getCategoryCode, normCategory)
        );

        BrandServiceChannel matched = channels.stream()
                .filter(c -> NormalizeUtils.normalize(c.getBrandName()).equals(normBrand))
                .findFirst()
                .orElse(null);

        // 查不到官方渠道属于业务常态，返回 200 + channel=null，绝不抛 404
        if (matched == null) {
            return new OfficialChannelLookupVO(null, Collections.emptyList());
        }

        LambdaQueryWrapper<BrandServicePrice> priceWrapper = new LambdaQueryWrapper<BrandServicePrice>()
                .eq(BrandServicePrice::getChannelId, matched.getId());

        if (StrUtil.isNotBlank(componentType)) {
            // 给了故障部件：返回该部件专属价目 + 不限部件（component_type IS NULL）的通用价目
            priceWrapper.and(w -> w.eq(BrandServicePrice::getComponentType, componentType.trim())
                    .or()
                    .isNull(BrandServicePrice::getComponentType));
        }

        priceWrapper.orderByAsc(BrandServicePrice::getId);
        List<BrandServicePrice> priceEntities = priceMapper.selectList(priceWrapper);

        OfficialChannelLookupChannelVO channelVO = new OfficialChannelLookupChannelVO(
                matched.getId(),
                matched.getBrandName(),
                matched.getCategoryCode(),
                matched.getOfficialHotline(),
                matched.getWarrantyQueryUrl(),
                matched.getServiceMapUrl(),
                matched.getOnlineRepairUrl(),
                matched.getMailRepairGuide()
        );

        List<OfficialChannelLookupPriceVO> priceVOs = priceEntities.stream()
                .map(p -> new OfficialChannelLookupPriceVO(
                        p.getId(),
                        p.getServiceItemName(),
                        p.getComponentType(),
                        p.getReferencePrice(),
                        p.getPriceNote()
                ))
                .toList();

        return new OfficialChannelLookupVO(channelVO, priceVOs);
    }
}
