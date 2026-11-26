package com.yudi.backend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.config.AppRedlineProperties;
import com.yudi.backend.dto.RedlineCalculateRequest;
import com.yudi.backend.dto.RedlineCalculationQueryRequest;
import com.yudi.backend.entity.BrandServiceChannel;
import com.yudi.backend.entity.BrandServicePrice;
import com.yudi.backend.entity.ConsumerAsset;
import com.yudi.backend.entity.RedlineCalculation;
import com.yudi.backend.entity.WarrantyVerifyRecord;
import com.yudi.backend.enums.PriceSourceGrade;
import com.yudi.backend.enums.RedlineEntrySource;
import com.yudi.backend.enums.RedlineRelation;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.mapper.BrandServiceChannelMapper;
import com.yudi.backend.mapper.BrandServicePriceMapper;
import com.yudi.backend.mapper.ConsumerAssetMapper;
import com.yudi.backend.mapper.RedlineCalculationMapper;
import com.yudi.backend.mapper.WarrantyVerifyRecordMapper;
import com.yudi.backend.service.impl.RedlineCalculationServiceImpl;
import com.yudi.backend.vo.PageVO;
import com.yudi.backend.vo.RedlineCalculationVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * 经济性红线计算服务单元测试（纯 Mockito / 零连库 / 零 SpringBootTest）。
 * 覆盖 C43、C44、C45、C46、MISSING_NEW_PRICE、归属校验等。
 */
@ExtendWith(MockitoExtension.class)
class RedlineCalculationServiceTest {

    @Mock
    private RedlineCalculationMapper redlineCalculationMapper;
    @Mock
    private WarrantyVerifyRecordMapper warrantyVerifyRecordMapper;
    @Mock
    private ConsumerAssetMapper assetMapper;
    @Mock
    private BrandServicePriceMapper priceMapper;
    @Mock
    private BrandServiceChannelMapper channelMapper;
    @Mock
    private AppRedlineProperties appRedlineProperties;

    @InjectMocks
    private RedlineCalculationServiceImpl redlineCalculationService;

    private final Long userId = 1L;
    private final Long recordId = 100L;
    private final Long assetId = 10L;
    private final Long priceId = 5L;

    @BeforeEach
    void setUp() {
        lenient().when(appRedlineProperties.repairNewRatio()).thenReturn(new BigDecimal("0.65"));
    }

    private WarrantyVerifyRecord createMockRecord(int level) {
        WarrantyVerifyRecord record = new WarrantyVerifyRecord();
        record.setId(recordId);
        record.setUserId(userId);
        record.setAssetId(assetId);
        record.setVerdictLevel(level);
        return record;
    }

    private ConsumerAsset createMockAsset() {
        ConsumerAsset asset = new ConsumerAsset();
        asset.setId(assetId);
        asset.setUserId(userId);
        asset.setBrandName("测试品牌");
        asset.setCategoryCode("PHONE");
        asset.setCurrentRefPrice(new BigDecimal("1000.00"));
        asset.setPaidAmount(new BigDecimal("1200.00"));
        asset.setIsDeleted(0);
        asset.setServiceStatus("NORMAL");
        return asset;
    }

    private BrandServicePrice createMockPrice(BigDecimal refPrice, String sourceUrl, LocalDate verifiedOn) {
        BrandServicePrice price = new BrandServicePrice();
        price.setId(priceId);
        price.setChannelId(2L);
        price.setServiceItemName("更换屏幕总成");
        price.setReferencePrice(refPrice);
        price.setPriceNote("官方原装");
        price.setSourceUrl(sourceUrl);
        price.setVerifiedOn(verifiedOn);
        return price;
    }

    private BrandServiceChannel createMockChannel() {
        BrandServiceChannel channel = new BrandServiceChannel();
        channel.setId(2L);
        channel.setBrandName("测试品牌");
        channel.setCategoryCode("PHONE");
        return channel;
    }

    @Test
    @DisplayName("C43: 同场景连续计算两次 -> 插入两行、聚合次数为2、核验记录零新增")
    void test_C43_calculateTwice_twoInserts_aggregateCountTwo_verifyRecordNotTouched() {
        WarrantyVerifyRecord record = createMockRecord(4);
        ConsumerAsset asset = createMockAsset();
        BrandServicePrice price = createMockPrice(new BigDecimal("700.00"), "https://brand.com/price", LocalDate.of(2024, 1, 1));
        BrandServiceChannel channel = createMockChannel();

        when(warrantyVerifyRecordMapper.selectById(recordId)).thenReturn(record);
        when(assetMapper.selectById(assetId)).thenReturn(asset);
        when(priceMapper.selectById(priceId)).thenReturn(price);
        when(channelMapper.selectById(2L)).thenReturn(channel);

        List<RedlineCalculation> mockHistory = new ArrayList<>();
        when(redlineCalculationMapper.insert(any(RedlineCalculation.class))).thenAnswer(inv -> {
            RedlineCalculation c = inv.getArgument(0);
            c.setId((long) (mockHistory.size() + 1));
            mockHistory.add(c);
            return 1;
        });
        when(redlineCalculationMapper.selectList(any())).thenAnswer(inv -> new ArrayList<>(mockHistory));

        RedlineCalculateRequest req = new RedlineCalculateRequest();
        req.setRecordId(recordId);
        req.setServicePriceId(priceId);
        req.setEntrySource("DEFAULT");

        // 第一次计算
        RedlineCalculationVO vo1 = redlineCalculationService.calculate(req, userId);
        assertNotNull(vo1);
        assertEquals(1, vo1.getCalculationCount());

        // 第二次计算
        RedlineCalculationVO vo2 = redlineCalculationService.calculate(req, userId);
        assertNotNull(vo2);
        assertEquals(2, vo2.getCalculationCount());

        // 验证 redlineCalculationMapper 插入了 2 次
        verify(redlineCalculationMapper, times(2)).insert(any(RedlineCalculation.class));
        // 验证核验记录表零插入、零修改、零删除
        verify(warrantyVerifyRecordMapper, times(0)).insert(any(WarrantyVerifyRecord.class));
        verify(warrantyVerifyRecordMapper, times(0)).updateById(any(WarrantyVerifyRecord.class));
        verify(warrantyVerifyRecordMapper, times(0)).deleteById(any(Long.class));
    }

    @Test
    @DisplayName("C44: L6在保结论红线计算 -> 默认不开放，未显式确认自费时拦截；显式确认后以 SELF_PAID_CONFIRMED 落库")
    void test_C44_level6_requiresSelfPaidConfirmed() {
        WarrantyVerifyRecord record = createMockRecord(6);
        ConsumerAsset asset = createMockAsset();
        BrandServicePrice price = createMockPrice(new BigDecimal("600.00"), "https://brand.com/price", LocalDate.of(2024, 1, 1));
        BrandServiceChannel channel = createMockChannel();

        when(warrantyVerifyRecordMapper.selectById(recordId)).thenReturn(record);
        when(assetMapper.selectById(assetId)).thenReturn(asset);
        when(priceMapper.selectById(priceId)).thenReturn(price);
        when(channelMapper.selectById(2L)).thenReturn(channel);

        RedlineCalculateRequest req = new RedlineCalculateRequest();
        req.setRecordId(recordId);
        req.setServicePriceId(priceId);
        req.setEntrySource("DEFAULT"); // 未确认自费

        // 1. 未确认自费 -> 抛异常拦截
        BusinessException ex = assertThrows(BusinessException.class, () -> redlineCalculationService.calculate(req, userId));
        assertEquals(ErrorCode.PARAMETER_INVALID.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("确认自费对比"));

        // 2. 显式确认自费 (SELF_PAID_CONFIRMED) -> 计算成功且落库
        req.setEntrySource("SELF_PAID_CONFIRMED");
        when(redlineCalculationMapper.selectList(any())).thenReturn(Collections.emptyList());

        RedlineCalculationVO vo = redlineCalculationService.calculate(req, userId);
        assertNotNull(vo);
        assertEquals(RedlineEntrySource.SELF_PAID_CONFIRMED.name(), vo.getEntrySource());

        ArgumentCaptor<RedlineCalculation> captor = ArgumentCaptor.forClass(RedlineCalculation.class);
        verify(redlineCalculationMapper).insert(captor.capture());
        assertEquals(RedlineEntrySource.SELF_PAID_CONFIRMED.name(), captor.getValue().getEntrySource());
    }

    @Test
    @DisplayName("C45: 维修 650.00 / 新品 1000.00 / 阈值 0.65 -> 恰好等于阈值，relation 为 EQUAL (持平)，suggestReplace 为 false")
    void test_C45_exactlyThreshold_relationEqual_suggestReplaceFalse() {
        WarrantyVerifyRecord record = createMockRecord(4);
        ConsumerAsset asset = createMockAsset(); // 新品 1000.00
        BrandServicePrice price = createMockPrice(new BigDecimal("650.00"), "https://brand.com/price", LocalDate.of(2024, 1, 1));
        BrandServiceChannel channel = createMockChannel();

        when(warrantyVerifyRecordMapper.selectById(recordId)).thenReturn(record);
        when(assetMapper.selectById(assetId)).thenReturn(asset);
        when(priceMapper.selectById(priceId)).thenReturn(price);
        when(channelMapper.selectById(2L)).thenReturn(channel);
        when(redlineCalculationMapper.selectList(any())).thenReturn(Collections.emptyList());

        RedlineCalculateRequest req = new RedlineCalculateRequest();
        req.setRecordId(recordId);
        req.setServicePriceId(priceId);

        RedlineCalculationVO vo = redlineCalculationService.calculate(req, userId);
        assertNotNull(vo);
        assertEquals(RedlineRelation.EQUAL.name(), vo.getRelation());
        assertEquals("持平参考线", vo.getRelationDesc());
        assertFalse(vo.getSuggestReplace(), "恰好等于 65% 时不触发换新倾向");
        assertEquals(new BigDecimal("0.6500"), vo.getRatio());
    }

    @Test
    @DisplayName("C46: 来源等级推导 -> source_url与verified_on齐全为 OFFICIAL_VERIFIED；任一缺失为 LIBRARY_ONLY 且文案不含官方")
    void test_C46_priceSourceGrade_officialVerifiedVsLibraryOnly() {
        WarrantyVerifyRecord record = createMockRecord(4);
        ConsumerAsset asset = createMockAsset();
        BrandServiceChannel channel = createMockChannel();

        when(warrantyVerifyRecordMapper.selectById(recordId)).thenReturn(record);
        when(assetMapper.selectById(assetId)).thenReturn(asset);
        when(channelMapper.selectById(2L)).thenReturn(channel);
        when(redlineCalculationMapper.selectList(any())).thenReturn(Collections.emptyList());

        // 1. 均具备 -> OFFICIAL_VERIFIED
        BrandServicePrice priceOfficial = createMockPrice(new BigDecimal("500.00"), "https://brand.com", LocalDate.of(2024, 1, 1));
        when(priceMapper.selectById(priceId)).thenReturn(priceOfficial);

        RedlineCalculateRequest req = new RedlineCalculateRequest();
        req.setRecordId(recordId);
        req.setServicePriceId(priceId);

        RedlineCalculationVO voOfficial = redlineCalculationService.calculate(req, userId);
        assertEquals(PriceSourceGrade.OFFICIAL_VERIFIED.name(), voOfficial.getPriceSourceGrade());
        assertEquals("官方渠道核实价目", voOfficial.getPriceSourceGradeDesc());

        // 2. 缺 source_url -> LIBRARY_ONLY
        BrandServicePrice priceNoUrl = createMockPrice(new BigDecimal("500.00"), null, LocalDate.of(2024, 1, 1));
        when(priceMapper.selectById(priceId)).thenReturn(priceNoUrl);

        RedlineCalculationVO voNoUrl = redlineCalculationService.calculate(req, userId);
        assertEquals(PriceSourceGrade.LIBRARY_ONLY.name(), voNoUrl.getPriceSourceGrade());
        assertEquals("价目库公开参考价", voNoUrl.getPriceSourceGradeDesc());
        assertFalse(voNoUrl.getPriceSourceGradeDesc().contains("官方"));

        // 3. 缺 verified_on -> LIBRARY_ONLY
        BrandServicePrice priceNoDate = createMockPrice(new BigDecimal("500.00"), "https://brand.com", null);
        when(priceMapper.selectById(priceId)).thenReturn(priceNoDate);

        RedlineCalculationVO voNoDate = redlineCalculationService.calculate(req, userId);
        assertEquals(PriceSourceGrade.LIBRARY_ONLY.name(), voNoDate.getPriceSourceGrade());
        assertFalse(voNoDate.getPriceSourceGradeDesc().contains("官方"));
    }

    @Test
    @DisplayName("MISSING_NEW_PRICE: 新品价为 null 或 0 -> evaluated 为 false，reason 为 MISSING_NEW_PRICE，跳过落库 insert 零调用，不抛异常")
    void test_missingNewPrice_evaluatedFalse_reasonMissingNewPrice() {
        WarrantyVerifyRecord record = createMockRecord(4);
        ConsumerAsset asset = createMockAsset();
        asset.setCurrentRefPrice(null); // 缺新品参考价
        BrandServicePrice price = createMockPrice(new BigDecimal("500.00"), "https://brand.com", LocalDate.of(2024, 1, 1));
        BrandServiceChannel channel = createMockChannel();

        when(warrantyVerifyRecordMapper.selectById(recordId)).thenReturn(record);
        when(assetMapper.selectById(assetId)).thenReturn(asset);
        when(priceMapper.selectById(priceId)).thenReturn(price);
        when(channelMapper.selectById(2L)).thenReturn(channel);
        when(redlineCalculationMapper.selectList(any())).thenReturn(Collections.emptyList());

        RedlineCalculateRequest req = new RedlineCalculateRequest();
        req.setRecordId(recordId);
        req.setServicePriceId(priceId);

        RedlineCalculationVO vo = redlineCalculationService.calculate(req, userId);
        assertNotNull(vo);
        assertFalse(vo.getEvaluated());
        assertEquals("MISSING_NEW_PRICE", vo.getReason());
        assertNull(vo.getRatio());
        assertNull(vo.getRelation());
        assertFalse(vo.getSuggestReplace());
        // P0-1: 缺少新品参考价不构成成功计算，跳过落库，严禁违反 relation NOT NULL 约束
        verify(redlineCalculationMapper, times(0)).insert(any(RedlineCalculation.class));
    }

    @Test
    @DisplayName("安全性校验: 他人核验记录查询或计算 -> 抛 404 NOT_FOUND")
    void test_ownershipCheck_otherUserRecord_throwsNotFound() {
        WarrantyVerifyRecord record = createMockRecord(4);
        record.setUserId(999L); // 他人记录
        when(warrantyVerifyRecordMapper.selectById(recordId)).thenReturn(record);

        RedlineCalculateRequest req = new RedlineCalculateRequest();
        req.setRecordId(recordId);
        req.setServicePriceId(priceId);

        BusinessException ex = assertThrows(BusinessException.class, () -> redlineCalculationService.calculate(req, userId));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("资产状态校验: 资产已报废 SCRAPPED 或已售出 SOLD -> 抛 ASSET_STATUS_INVALID")
    void test_assetStatusInvalid_soldOrScrapped_throwsException() {
        WarrantyVerifyRecord record = createMockRecord(4);
        ConsumerAsset asset = createMockAsset();
        asset.setServiceStatus("SCRAPPED");

        when(warrantyVerifyRecordMapper.selectById(recordId)).thenReturn(record);
        when(assetMapper.selectById(assetId)).thenReturn(asset);

        RedlineCalculateRequest req = new RedlineCalculateRequest();
        req.setRecordId(recordId);
        req.setServicePriceId(priceId);

        BusinessException ex = assertThrows(BusinessException.class, () -> redlineCalculationService.calculate(req, userId));
        assertEquals(ErrorCode.ASSET_STATUS_INVALID.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("品牌品类匹配校验: 维修价目与设备品牌品类不符 -> 抛 400 PARAMETER_INVALID")
    void test_brandCategoryMismatch_throwsParameterInvalid() {
        WarrantyVerifyRecord record = createMockRecord(4);
        ConsumerAsset asset = createMockAsset(); // 品牌: 测试品牌, 品类: PHONE
        BrandServicePrice price = createMockPrice(new BigDecimal("500.00"), null, null);
        BrandServiceChannel channel = new BrandServiceChannel();
        channel.setId(2L);
        channel.setBrandName("其他品牌"); // 品牌不匹配
        channel.setCategoryCode("PHONE");

        when(warrantyVerifyRecordMapper.selectById(recordId)).thenReturn(record);
        when(assetMapper.selectById(assetId)).thenReturn(asset);
        when(priceMapper.selectById(priceId)).thenReturn(price);
        when(channelMapper.selectById(2L)).thenReturn(channel);

        RedlineCalculateRequest req = new RedlineCalculateRequest();
        req.setRecordId(recordId);
        req.setServicePriceId(priceId);

        BusinessException ex = assertThrows(BusinessException.class, () -> redlineCalculationService.calculate(req, userId));
        assertEquals(ErrorCode.PARAMETER_INVALID.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("不匹配"));
    }

    @Test
    @DisplayName("历史记录分页查询 pageCalculations 与单条最新查询 getLatestCalculation 正常工作")
    void test_pageAndLatestCalculation_success() {
        WarrantyVerifyRecord record = createMockRecord(4);
        ConsumerAsset asset = createMockAsset();
        when(warrantyVerifyRecordMapper.selectById(recordId)).thenReturn(record);

        RedlineCalculation c1 = new RedlineCalculation();
        c1.setId(10L);
        c1.setRecordId(recordId);
        c1.setUserId(userId);
        c1.setReferencePrice(new BigDecimal("600.00"));
        c1.setNewPrice(new BigDecimal("1000.00"));
        c1.setRatio(new BigDecimal("0.6000"));
        c1.setThreshold(new BigDecimal("0.65"));
        c1.setRelation("BELOW");
        c1.setPriceSourceGrade("LIBRARY_ONLY");
        c1.setEntrySource("DEFAULT");
        c1.setCalculatedAt(LocalDateTime.now().minusHours(1));

        Page<RedlineCalculation> mockPage = new Page<>(1, 10);
        mockPage.setRecords(List.of(c1));
        mockPage.setTotal(1);
        when(redlineCalculationMapper.selectPage(any(), any())).thenReturn(mockPage);
        when(assetMapper.selectById(assetId)).thenReturn(asset);

        RedlineCalculationQueryRequest qReq = new RedlineCalculationQueryRequest();
        qReq.setRecordId(recordId);

        PageVO<RedlineCalculationVO> pageVO = redlineCalculationService.pageCalculations(qReq, userId);
        assertNotNull(pageVO);
        assertEquals(1, pageVO.getTotal());
        assertEquals(1, pageVO.getRecords().size());
        assertEquals("低于参考线（倾向维修）", pageVO.getRecords().get(0).getRelationDesc());

        // 测试 getLatestCalculation
        when(redlineCalculationMapper.selectList(any())).thenReturn(List.of(c1));
        RedlineCalculationVO latestVO = redlineCalculationService.getLatestCalculation(recordId, userId);
        assertNotNull(latestVO);
        assertEquals(10L, latestVO.getId());
        assertEquals(1, latestVO.getCalculationCount());
    }
}
