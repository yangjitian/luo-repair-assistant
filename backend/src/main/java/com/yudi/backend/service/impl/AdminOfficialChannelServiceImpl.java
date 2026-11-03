package com.yudi.backend.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.dto.AdminChannelQueryRequest;
import com.yudi.backend.dto.AdminChannelSaveRequest;
import com.yudi.backend.dto.ChannelPriceSaveDTO;
import com.yudi.backend.entity.BrandServiceChannel;
import com.yudi.backend.entity.BrandServicePrice;
import com.yudi.backend.enums.ComponentType;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.exception.ThrowUtils;
import com.yudi.backend.mapper.BrandServiceChannelMapper;
import com.yudi.backend.mapper.BrandServicePriceMapper;
import com.yudi.backend.service.AdminOfficialChannelService;
import com.yudi.backend.vo.AdminChannelDetailVO;
import com.yudi.backend.vo.AdminChannelVO;
import com.yudi.backend.vo.ChannelPriceVO;
import com.yudi.backend.vo.PageVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 官方渠道及保外价目管理服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminOfficialChannelServiceImpl implements AdminOfficialChannelService {

    private final BrandServiceChannelMapper channelMapper;
    private final BrandServicePriceMapper priceMapper;

    @Override
    public PageVO<AdminChannelVO> pageChannels(AdminChannelQueryRequest req) {
        LambdaQueryWrapper<BrandServiceChannel> wrapper = new LambdaQueryWrapper<>();

        if (StrUtil.isNotBlank(req.getKeyword())) {
            wrapper.like(BrandServiceChannel::getBrandName, req.getKeyword().trim());
        }
        if (StrUtil.isNotBlank(req.getCategoryCode())) {
            wrapper.eq(BrandServiceChannel::getCategoryCode, req.getCategoryCode().trim());
        }

        Long total = channelMapper.selectCount(wrapper);
        long page = req.getPage() != null && req.getPage() > 0 ? req.getPage() : 1L;
        long size = req.getSize() != null && req.getSize() > 0 ? Math.min(req.getSize(), 50) : 10L;

        if (total == null || total == 0L) {
            return new PageVO<>(Collections.emptyList(), 0L, page, size);
        }

        wrapper.orderByDesc(BrandServiceChannel::getId);
        long offset = (page - 1) * size;
        wrapper.last("LIMIT " + size + " OFFSET " + offset);
        List<BrandServiceChannel> records = channelMapper.selectList(wrapper);

        List<Long> channelIds = records.stream().map(BrandServiceChannel::getId).toList();
        Map<Long, Long> priceCountMap = channelIds.isEmpty()
                ? Collections.emptyMap()
                : priceMapper.selectList(new LambdaQueryWrapper<BrandServicePrice>().in(BrandServicePrice::getChannelId, channelIds))
                .stream().collect(Collectors.groupingBy(BrandServicePrice::getChannelId, Collectors.counting()));

        List<AdminChannelVO> voList = records.stream().map(ch -> {
            AdminChannelVO vo = BeanUtil.copyProperties(ch, AdminChannelVO.class);
            vo.setPriceCount(priceCountMap.getOrDefault(ch.getId(), 0L).intValue());
            return vo;
        }).toList();

        return new PageVO<>(voList, total, page, size);
    }

    @Override
    public AdminChannelDetailVO getChannelDetail(Long id) {
        BrandServiceChannel channel = requireChannel(id);
        AdminChannelDetailVO detailVO = BeanUtil.copyProperties(channel, AdminChannelDetailVO.class);

        List<BrandServicePrice> prices = priceMapper.selectList(
                new LambdaQueryWrapper<BrandServicePrice>()
                        .eq(BrandServicePrice::getChannelId, id)
                        .orderByAsc(BrandServicePrice::getId)
        );
        List<ChannelPriceVO> priceVOs = prices.stream()
                .map(p -> new ChannelPriceVO(p.getServiceItemName(), p.getComponentType(), p.getReferencePrice(), p.getPriceNote()))
                .toList();
        detailVO.setPrices(priceVOs);
        detailVO.setPriceCount(priceVOs.size());

        return detailVO;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createChannel(AdminChannelSaveRequest req, Long userId) {
        validateChannelRequest(req);

        String brand = req.getBrandName().trim();
        String category = req.getCategoryCode().trim();

        // 唯一性约束查重
        Long count = channelMapper.selectCount(new LambdaQueryWrapper<BrandServiceChannel>()
                .eq(BrandServiceChannel::getBrandName, brand)
                .eq(BrandServiceChannel::getCategoryCode, category));
        if (count != null && count > 0) {
            throw new BusinessException(ErrorCode.ADMIN_CHANNEL_DUPLICATE);
        }

        BrandServiceChannel channel = BeanUtil.copyProperties(req, BrandServiceChannel.class);
        channel.setBrandName(brand);
        channel.setCategoryCode(category);
        channel.setOfficialHotline(StrUtil.trimToNull(req.getOfficialHotline()));
        channel.setWarrantyQueryUrl(StrUtil.trimToNull(req.getWarrantyQueryUrl()));
        channel.setServiceMapUrl(StrUtil.trimToNull(req.getServiceMapUrl()));
        channel.setOnlineRepairUrl(StrUtil.trimToNull(req.getOnlineRepairUrl()));
        channel.setMailRepairGuide(StrUtil.trimToNull(req.getMailRepairGuide()));
        channel.setRemark(StrUtil.trimToNull(req.getRemark()));

        channelMapper.insert(channel);
        savePrices(channel.getId(), req.getPrices());

        log.info("管理员 {} 新建官方渠道 {} - {}", userId, brand, category);
        return channel.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateChannel(Long id, AdminChannelSaveRequest req, Long userId) {
        BrandServiceChannel existing = requireChannel(id);
        validateChannelRequest(req);

        String brand = req.getBrandName().trim();
        String category = req.getCategoryCode().trim();

        // 唯一性查重（排除自身）
        Long count = channelMapper.selectCount(new LambdaQueryWrapper<BrandServiceChannel>()
                .eq(BrandServiceChannel::getBrandName, brand)
                .eq(BrandServiceChannel::getCategoryCode, category)
                .ne(BrandServiceChannel::getId, id));
        if (count != null && count > 0) {
            throw new BusinessException(ErrorCode.ADMIN_CHANNEL_DUPLICATE);
        }

        existing.setBrandName(brand);
        existing.setCategoryCode(category);
        existing.setOfficialHotline(StrUtil.trimToNull(req.getOfficialHotline()));
        existing.setWarrantyQueryUrl(StrUtil.trimToNull(req.getWarrantyQueryUrl()));
        existing.setServiceMapUrl(StrUtil.trimToNull(req.getServiceMapUrl()));
        existing.setOnlineRepairUrl(StrUtil.trimToNull(req.getOnlineRepairUrl()));
        existing.setMailRepairGuide(StrUtil.trimToNull(req.getMailRepairGuide()));
        existing.setRemark(StrUtil.trimToNull(req.getRemark()));

        channelMapper.updateById(existing);

        // 全量替换价目：同事务先删后插
        priceMapper.delete(new LambdaQueryWrapper<BrandServicePrice>().eq(BrandServicePrice::getChannelId, id));
        savePrices(id, req.getPrices());

        log.info("管理员 {} 更新官方渠道 {} - {}", userId, brand, category);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteChannel(Long id, Long userId) {
        BrandServiceChannel channel = requireChannel(id);

        // 删除渠道时在同一事务内先删价目
        priceMapper.delete(new LambdaQueryWrapper<BrandServicePrice>().eq(BrandServicePrice::getChannelId, id));
        channelMapper.deleteById(id);

        log.info("管理员 {} 物理删除官方渠道 {} - {}", userId, channel.getBrandName(), channel.getCategoryCode());
    }

    private BrandServiceChannel requireChannel(Long id) {
        ThrowUtils.throwIf(id == null, ErrorCode.ADMIN_CHANNEL_NOT_FOUND);
        BrandServiceChannel channel = channelMapper.selectById(id);
        if (channel == null) {
            throw new BusinessException(ErrorCode.ADMIN_CHANNEL_NOT_FOUND);
        }
        return channel;
    }

    private void validateChannelRequest(AdminChannelSaveRequest req) {
        validateUrl(req.getWarrantyQueryUrl(), "保修查询入口链接");
        validateUrl(req.getServiceMapUrl(), "服务网点入口链接");
        validateUrl(req.getOnlineRepairUrl(), "在线报修入口链接");

        if (req.getPrices() != null) {
            Set<String> itemNames = new HashSet<>();
            for (ChannelPriceSaveDTO p : req.getPrices()) {
                String name = p.getServiceItemName().trim();
                if (!itemNames.add(name)) {
                    throw new BusinessException(ErrorCode.PARAMETER_ERROR, "同一渠道内维修项名称不能重复: " + name);
                }
                if (p.getReferencePrice() == null || p.getReferencePrice().compareTo(BigDecimal.ZERO) < 0) {
                    throw new BusinessException(ErrorCode.PARAMETER_ERROR, "参考价不能为负数");
                }
                if (StrUtil.isNotBlank(p.getComponentType())) {
                    try {
                        ComponentType.valueOf(p.getComponentType().trim());
                    } catch (Exception e) {
                        throw new BusinessException(ErrorCode.PARAMETER_ERROR, "部件类型不合法: " + p.getComponentType());
                    }
                }
            }
        }
    }

    private void validateUrl(String url, String fieldName) {
        if (StrUtil.isNotBlank(url)) {
            String trimmed = url.trim();
            if (!trimmed.startsWith("http://") && !trimmed.startsWith("https://")) {
                throw new BusinessException(ErrorCode.PARAMETER_ERROR, fieldName + "必须以 http:// 或 https:// 开头");
            }
        }
    }

    private void savePrices(Long channelId, List<ChannelPriceSaveDTO> prices) {
        if (prices != null) {
            for (ChannelPriceSaveDTO p : prices) {
                BrandServicePrice price = new BrandServicePrice();
                price.setChannelId(channelId);
                price.setServiceItemName(p.getServiceItemName().trim());
                price.setComponentType(StrUtil.trimToNull(p.getComponentType()));
                price.setReferencePrice(p.getReferencePrice());
                price.setPriceNote(StrUtil.trimToNull(p.getPriceNote()));
                priceMapper.insert(price);
            }
        }
    }
}
