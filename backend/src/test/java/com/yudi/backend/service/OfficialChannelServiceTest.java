package com.yudi.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yudi.backend.entity.BrandServiceChannel;
import com.yudi.backend.entity.BrandServicePrice;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.mapper.BrandServiceChannelMapper;
import com.yudi.backend.mapper.BrandServicePriceMapper;
import com.yudi.backend.service.impl.OfficialChannelServiceImpl;
import com.yudi.backend.vo.OfficialChannelLookupVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;

/**
 * 消费者侧官方售后渠道查询服务单元测试。
 */
@ExtendWith(MockitoExtension.class)
class OfficialChannelServiceTest {

    @Mock
    private BrandServiceChannelMapper channelMapper;

    @Mock
    private BrandServicePriceMapper priceMapper;

    private OfficialChannelService officialChannelService;

    @BeforeEach
    void setUp() {
        officialChannelService = new OfficialChannelServiceImpl(channelMapper, priceMapper);
    }

    @Test
    @DisplayName("查询官方渠道成功：品牌归一化匹配并返回专属部件与通用部件价目")
    void lookupChannel_successWithComponentType_shouldReturnMatchingPrices() {
        BrandServiceChannel channel = new BrandServiceChannel();
        channel.setId(10L);
        channel.setBrandName("小米");
        channel.setCategoryCode("PHONE");
        channel.setOfficialHotline("400-100-5678");
        channel.setWarrantyQueryUrl("https://service.example.com/query");

        when(channelMapper.selectList(any())).thenReturn(List.of(channel));

        BrandServicePrice p1 = new BrandServicePrice();
        p1.setId(1L);
        p1.setChannelId(10L);
        p1.setServiceItemName("更换屏幕总成");
        p1.setComponentType("PANEL");
        p1.setReferencePrice(new BigDecimal("599.00"));

        BrandServicePrice p2 = new BrandServicePrice();
        p2.setId(2L);
        p2.setChannelId(10L);
        p2.setServiceItemName("人工检测费");
        p2.setComponentType(null); // 通用
        p2.setReferencePrice(new BigDecimal("50.00"));

        when(priceMapper.selectList(any())).thenReturn(List.of(p1, p2));

        // 传入带空格的品牌名称进行归一化验证
        OfficialChannelLookupVO vo = officialChannelService.lookupChannel("  小 米 ", "PHONE", "PANEL");

        assertNotNull(vo);
        assertNotNull(vo.channel());
        assertEquals(10L, vo.channel().id());
        assertEquals("小米", vo.channel().brandName());
        assertEquals("400-100-5678", vo.channel().officialHotline());
        assertEquals(2, vo.prices().size());
        assertEquals(1L, vo.prices().get(0).id());
        assertEquals("更换屏幕总成", vo.prices().get(0).serviceItemName());
        assertEquals(new BigDecimal("599.00"), vo.prices().get(0).referencePrice());
    }

    @Test
    @DisplayName("查询官方渠道不存在：返回 200 + channel=null，不抛 404")
    void lookupChannel_channelNotFound_shouldReturnNullChannelWithoutException() {
        when(channelMapper.selectList(any())).thenReturn(Collections.emptyList());

        OfficialChannelLookupVO vo = officialChannelService.lookupChannel("未知品牌", "PHONE", null);

        assertNotNull(vo);
        assertNull(vo.channel(), "查无官方渠道时 channel 应为 null");
        assertTrue(vo.prices().isEmpty(), "查无官方渠道时 prices 应为空列表");
    }

    @Test
    @DisplayName("参数为空：抛 400 PARAMETER_INVALID")
    void lookupChannel_blankParam_shouldThrowParameterInvalid() {
        assertThrows(BusinessException.class, () -> officialChannelService.lookupChannel("", "PHONE", null));
        assertThrows(BusinessException.class, () -> officialChannelService.lookupChannel("小米", "  ", null));
    }
}
