package com.yudi.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.dto.AdminChannelSaveRequest;
import com.yudi.backend.dto.ChannelPriceSaveDTO;
import com.yudi.backend.entity.BrandServiceChannel;
import com.yudi.backend.entity.BrandServicePrice;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.mapper.BrandServiceChannelMapper;
import com.yudi.backend.mapper.BrandServicePriceMapper;
import com.yudi.backend.service.impl.AdminOfficialChannelServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 官方渠道及保外价目服务单元测试套件（用例 18 至 20）。
 */
@ExtendWith(MockitoExtension.class)
class AdminOfficialChannelServiceTest {

    @Mock
    private BrandServiceChannelMapper channelMapper;
    @Mock
    private BrandServicePriceMapper priceMapper;

    private AdminOfficialChannelServiceImpl channelService;

    @BeforeEach
    void setUp() {
        channelService = new AdminOfficialChannelServiceImpl(channelMapper, priceMapper);
    }

    @Test
    @DisplayName("用例 18: 新建渠道 + 2 条价目；再编辑为 1 条价目 -> 全量替换价目")
    void case18_createChannelWithPrices_thenUpdateToOne() {
        when(channelMapper.selectCount(any())).thenReturn(0L);

        AdminChannelSaveRequest createReq = new AdminChannelSaveRequest();
        createReq.setBrandName("IT_TEST_BRAND");
        createReq.setCategoryCode("PHONE");
        createReq.setOfficialHotline("400-000-0000");

        List<ChannelPriceSaveDTO> initialPrices = new ArrayList<>();
        ChannelPriceSaveDTO p1 = new ChannelPriceSaveDTO();
        p1.setServiceItemName("屏幕总成更换");
        p1.setComponentType("PANEL");
        p1.setReferencePrice(new BigDecimal("699.00"));
        initialPrices.add(p1);

        ChannelPriceSaveDTO p2 = new ChannelPriceSaveDTO();
        p2.setServiceItemName("电池更换");
        p2.setComponentType("BATTERY");
        p2.setReferencePrice(new BigDecimal("199.00"));
        initialPrices.add(p2);

        createReq.setPrices(initialPrices);

        channelService.createChannel(createReq, 100L);

        // 验证创建时插入了 1 个渠道和 2 条价目
        verify(channelMapper).insert(any(BrandServiceChannel.class));
        verify(priceMapper, times(2)).insert(any(BrandServicePrice.class));

        // 模拟更新：渠道已存在
        BrandServiceChannel existing = new BrandServiceChannel();
        existing.setId(10L);
        existing.setBrandName("IT_TEST_BRAND");
        existing.setCategoryCode("PHONE");
        when(channelMapper.selectById(10L)).thenReturn(existing);

        AdminChannelSaveRequest updateReq = new AdminChannelSaveRequest();
        updateReq.setBrandName("IT_TEST_BRAND");
        updateReq.setCategoryCode("PHONE");
        updateReq.setOfficialHotline("400-000-1111");

        List<ChannelPriceSaveDTO> updatedPrices = new ArrayList<>();
        ChannelPriceSaveDTO p3 = new ChannelPriceSaveDTO();
        p3.setServiceItemName("主板维修");
        p3.setComponentType("MAINBOARD");
        p3.setReferencePrice(new BigDecimal("999.00"));
        updatedPrices.add(p3);

        updateReq.setPrices(updatedPrices);

        channelService.updateChannel(10L, updateReq, 100L);

        // 验证更新时删除了旧价目并插入了新的 1 条价目
        verify(priceMapper).delete(any(LambdaQueryWrapper.class));
        verify(priceMapper, times(3)).insert(any(BrandServicePrice.class)); // 前面 2 次 + 这次 1 次
        verify(channelMapper).updateById(existing);
    }

    @Test
    @DisplayName("用例 19: 新建与已有记录同 (品牌, 品类) 的渠道 -> 抛出 ADMIN_CHANNEL_DUPLICATE")
    void case19_duplicateBrandAndCategory_throwsException() {
        when(channelMapper.selectCount(any())).thenReturn(1L);

        AdminChannelSaveRequest req = new AdminChannelSaveRequest();
        req.setBrandName("IT_TEST_BRAND");
        req.setCategoryCode("PHONE");

        BusinessException ex = assertThrows(BusinessException.class, () ->
                channelService.createChannel(req, 100L)
        );

        assertEquals(ErrorCode.ADMIN_CHANNEL_DUPLICATE.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("用例 20: 删除渠道 -> 同事务先删价目再删渠道")
    void case20_deleteChannel_cascadesPrices() {
        BrandServiceChannel channel = new BrandServiceChannel();
        channel.setId(20L);
        channel.setBrandName("IT_TEST_BRAND");
        channel.setCategoryCode("PHONE");
        when(channelMapper.selectById(20L)).thenReturn(channel);

        channelService.deleteChannel(20L, 100L);

        verify(priceMapper).delete(any(LambdaQueryWrapper.class));
        verify(channelMapper).deleteById(20L);
    }
}
