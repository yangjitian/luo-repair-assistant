package com.yudi.backend.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.config.AppLogicProperties;
import com.yudi.backend.entity.BrandServiceChannel;
import com.yudi.backend.entity.BrandServicePrice;
import com.yudi.backend.entity.OfficialSourceDomain;
import com.yudi.backend.exception.ThrowUtils;
import com.yudi.backend.mapper.BrandServiceChannelMapper;
import com.yudi.backend.mapper.BrandServicePriceMapper;
import com.yudi.backend.mapper.OfficialSourceDomainMapper;
import com.yudi.backend.service.OfficialChannelService;
import com.yudi.backend.util.NormalizeUtils;
import com.yudi.backend.util.SourceDomainValidator;
import com.yudi.backend.util.TimeUtils;
import com.yudi.backend.vo.OfficialChannelLookupChannelVO;
import com.yudi.backend.vo.OfficialChannelLookupPriceVO;
import com.yudi.backend.vo.OfficialChannelLookupVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;

/**
 * 消费者侧官方售后渠道服务实现。
 */
@Service
public class OfficialChannelServiceImpl implements OfficialChannelService {

    private final BrandServiceChannelMapper channelMapper;
    private final BrandServicePriceMapper priceMapper;
    private final OfficialSourceDomainMapper domainMapper;
    private final AppLogicProperties logicProperties;

    @Autowired
    public OfficialChannelServiceImpl(
            BrandServiceChannelMapper channelMapper,
            BrandServicePriceMapper priceMapper,
            @Autowired(required = false) OfficialSourceDomainMapper domainMapper,
            @Autowired(required = false) AppLogicProperties logicProperties
    ) {
        this.channelMapper = channelMapper;
        this.priceMapper = priceMapper;
        this.domainMapper = domainMapper;
        this.logicProperties = logicProperties;
    }

    /**
     * 2 参兼容构造（供既有单测夹具使用）。
     */
    public OfficialChannelServiceImpl(
            BrandServiceChannelMapper channelMapper,
            BrandServicePriceMapper priceMapper
    ) {
        this(channelMapper, priceMapper, null, null);
    }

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

        // 域名白名单与新鲜度判定
        String rawQueryUrl = matched.getWarrantyQueryUrl();
        String queryDomain = null;
        boolean queryUrlAllowed = false;
        if (domainMapper != null) {
            List<OfficialSourceDomain> enabledDomains = domainMapper.selectList(
                    new LambdaQueryWrapper<OfficialSourceDomain>().eq(OfficialSourceDomain::getEnabled, true)
            );
            if (StrUtil.isNotBlank(rawQueryUrl)) {
                queryDomain = SourceDomainValidator.extractHost(rawQueryUrl);
                queryUrlAllowed = SourceDomainValidator.isAllowedQueryUrl(rawQueryUrl, enabledDomains);
            }
        }

        LocalDate verifiedOn = matched.getVerifiedOn();
        boolean reviewStale = false;
        if (verifiedOn != null) {
            int cycleDays = (logicProperties != null && logicProperties.getReviewCycleDays() != null)
                    ? logicProperties.getReviewCycleDays() : 180;
            long days = ChronoUnit.DAYS.between(verifiedOn, TimeUtils.today());
            reviewStale = days > cycleDays;
        }

        // 未通过白名单时不抛异常，改为不下发该链接并由前端通用提示；已通过则正常下发
        String deliveredQueryUrl = queryUrlAllowed ? rawQueryUrl : null;

        OfficialChannelLookupChannelVO channelVO = new OfficialChannelLookupChannelVO(
                matched.getId(),
                matched.getBrandName(),
                matched.getCategoryCode(),
                matched.getOfficialHotline(),
                deliveredQueryUrl,
                matched.getServiceMapUrl(),
                matched.getOnlineRepairUrl(),
                matched.getMailRepairGuide(),
                verifiedOn,
                queryDomain,
                queryUrlAllowed,
                reviewStale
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
