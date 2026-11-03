package com.yudi.backend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.config.AppRedlineProperties;
import com.yudi.backend.dto.VerifyEvaluateRequest;
import com.yudi.backend.dto.VerifyRecordQueryRequest;
import com.yudi.backend.engine.ruletree.ComponentMonths;
import com.yudi.backend.engine.ruletree.ExclusionDef;
import com.yudi.backend.engine.ruletree.RuleSnapshot;
import com.yudi.backend.entity.BrandServiceChannel;
import com.yudi.backend.entity.BrandServicePrice;
import com.yudi.backend.entity.ConsumerAsset;
import com.yudi.backend.entity.WarrantyVerifyRecord;
import com.yudi.backend.enums.ComponentType;
import com.yudi.backend.enums.StartDateSource;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.mapper.AssetComponentMapper;
import com.yudi.backend.mapper.AssetExtendedWarrantyMapper;
import com.yudi.backend.mapper.BrandServiceChannelMapper;
import com.yudi.backend.mapper.BrandServicePriceMapper;
import com.yudi.backend.mapper.WarrantyVerifyRecordMapper;
import com.yudi.backend.service.impl.RuleCandidateLoader;
import com.yudi.backend.service.impl.VerifyServiceImpl;
import com.yudi.backend.vo.ExclusionOptionVO;
import com.yudi.backend.vo.PageVO;
import com.yudi.backend.vo.VerifyRecordDetailVO;
import com.yudi.backend.vo.VerifyRecordVO;
import com.yudi.backend.vo.VerifyResultVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * VerifyService 核心业务场景纯单元测试（不连外部服务与云数据库）。
 */
@ExtendWith(MockitoExtension.class)
class VerifyServiceTest {

    @Mock
    private ConsumerAssetService consumerAssetService;

    @Mock
    private AssetComponentMapper assetComponentMapper;

    @Mock
    private AssetExtendedWarrantyMapper assetExtendedWarrantyMapper;

    @Mock
    private WarrantyVerifyRecordMapper warrantyVerifyRecordMapper;

    @Mock
    private RuleCandidateLoader ruleCandidateLoader;

    @Mock
    private BrandServiceChannelMapper channelMapper;

    @Mock
    private BrandServicePriceMapper priceMapper;

    @Mock
    private AppRedlineProperties appRedlineProperties;

    private VerifyService verifyService;

    @BeforeEach
    void setUp() {
        verifyService = new VerifyServiceImpl(
                consumerAssetService,
                assetComponentMapper,
                assetExtendedWarrantyMapper,
                warrantyVerifyRecordMapper,
                ruleCandidateLoader,
                channelMapper,
                priceMapper,
                appRedlineProperties
        );
    }

    private ConsumerAsset createTestAsset(Long id, Long userId, String serviceStatus) {
        ConsumerAsset asset = new ConsumerAsset();
        asset.setId(id);
        asset.setUserId(userId);
        asset.setBrandName("测试品牌");
        asset.setCategoryCode("PHONE");
        asset.setModelExact("Model-X");
        asset.setPurchaseChannel("OFFICIAL");
        asset.setPurchaseDate(LocalDate.of(2024, 1, 1));
        asset.setReceiveDate(LocalDate.of(2024, 1, 2));
        asset.setInvoiceDate(LocalDate.of(2024, 1, 1));
        asset.setServiceStatus(serviceStatus);
        return asset;
    }

    private RuleSnapshot createStandardRuleSnapshot() {
        return new RuleSnapshot(
                100L,
                "IT_PHONE_STD",
                1,
                "测试品牌",
                "PHONE",
                Collections.emptyList(),
                Collections.emptyList(),
                1,
                LocalDate.of(2020, 1, 1),
                null,
                List.of(StartDateSource.INVOICE, StartDateSource.RECEIVE, StartDateSource.PURCHASE),
                List.of(new ComponentMonths(ComponentType.WHOLE, 12), new ComponentMonths(ComponentType.BATTERY, 24)),
                List.of(new ExclusionDef("LIQUID_DAMAGE", "液体侵入")),
                "https://example.com/policy",
                "REPAIR"
        );
    }

    @Test
    @DisplayName("核验成功：正常在保，落库记录为第6级并正确记录品牌型号快照")
    void evaluate_success_shouldPersistAndReturnLevel6() {
        Long userId = 1L;
        Long assetId = 10L;
        ConsumerAsset asset = createTestAsset(assetId, userId, "NORMAL");

        when(consumerAssetService.requireOwnedAsset(assetId, userId)).thenReturn(asset);
        when(ruleCandidateLoader.loadCandidates("PHONE")).thenReturn(List.of(createStandardRuleSnapshot()));
        when(assetComponentMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(assetExtendedWarrantyMapper.selectCount(any())).thenReturn(1L);

        VerifyEvaluateRequest req = new VerifyEvaluateRequest();
        req.setAssetId(assetId);
        req.setFaultComponent("BATTERY");
        req.setFaultComponentName("电池模组");
        req.setFaultDesc("电量跳变");
        req.setReportDate(LocalDate.of(2024, 6, 1));
        req.setFactAnswers(Map.of("LIQUID_DAMAGE", "FALSE"));

        VerifyResultVO vo = verifyService.evaluate(req, userId);

        assertNotNull(vo);
        assertEquals(6, vo.getVerdictLevel());
        assertEquals("PRELIM_ELIGIBLE", vo.getVerdictStatus());
        assertEquals("测试品牌", vo.getAssetBrandSnapshot());
        assertEquals("Model-X", vo.getAssetModelSnapshot());
        assertEquals(LocalDate.of(2024, 1, 1), vo.getCalcStartDate());
        assertEquals(LocalDate.of(2026, 1, 1), vo.getCalcExpDate());
        assertEquals(24, vo.getAppliedWarrantyMonths());
        assertEquals("RULE", vo.getWarrantySource());

        ArgumentCaptor<WarrantyVerifyRecord> captor = ArgumentCaptor.forClass(WarrantyVerifyRecord.class);
        verify(warrantyVerifyRecordMapper).insert(captor.capture());
        WarrantyVerifyRecord saved = captor.getValue();
        assertEquals(assetId, saved.getAssetId());
        assertEquals(userId, saved.getUserId());
        assertEquals(6, saved.getVerdictLevel());
        assertEquals("PRELIM_ELIGIBLE", saved.getVerdictStatus());
        assertEquals("测试品牌", saved.getAssetBrandSnapshot());
        assertEquals("Model-X", saved.getAssetModelSnapshot());
        assertEquals("BATTERY", saved.getFaultComponent());
        assertNotNull(saved.getNextAction());
        assertTrue(saved.getNextAction().containsKey("extendedWarranty"));
    }

    @Test
    @DisplayName("核验拒绝：商品服务状态为已售出（SOLD）应抛出 ASSET_STATUS_INVALID")
    void evaluate_soldAsset_shouldThrowAssetStatusInvalid() {
        Long userId = 1L;
        Long assetId = 10L;
        ConsumerAsset asset = createTestAsset(assetId, userId, "SOLD");
        when(consumerAssetService.requireOwnedAsset(assetId, userId)).thenReturn(asset);

        VerifyEvaluateRequest req = new VerifyEvaluateRequest();
        req.setAssetId(assetId);
        req.setFaultComponent("WHOLE");
        req.setReportDate(LocalDate.now());

        BusinessException ex = assertThrows(BusinessException.class, () -> verifyService.evaluate(req, userId));
        assertEquals(ErrorCode.ASSET_STATUS_INVALID.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("核验拒绝：申报日晚于今天应抛出 PARAMETER_INVALID")
    void evaluate_futureReportDate_shouldThrowParameterInvalid() {
        Long userId = 1L;
        Long assetId = 10L;
        ConsumerAsset asset = createTestAsset(assetId, userId, "NORMAL");
        when(consumerAssetService.requireOwnedAsset(assetId, userId)).thenReturn(asset);

        VerifyEvaluateRequest req = new VerifyEvaluateRequest();
        req.setAssetId(assetId);
        req.setFaultComponent("WHOLE");
        req.setReportDate(LocalDate.now().plusDays(1)); // 未来日期

        BusinessException ex = assertThrows(BusinessException.class, () -> verifyService.evaluate(req, userId));
        assertEquals(ErrorCode.PARAMETER_INVALID.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("申报日不能晚于今天"));
    }

    @Test
    @DisplayName("核验拒绝：事实确认答案包含非法值（如 YES）应抛出 PARAMETER_INVALID")
    void evaluate_invalidFactAnswerValue_shouldThrowParameterInvalid() {
        Long userId = 1L;
        Long assetId = 10L;
        ConsumerAsset asset = createTestAsset(assetId, userId, "NORMAL");
        when(consumerAssetService.requireOwnedAsset(assetId, userId)).thenReturn(asset);

        VerifyEvaluateRequest req = new VerifyEvaluateRequest();
        req.setAssetId(assetId);
        req.setFaultComponent("WHOLE");
        req.setReportDate(LocalDate.now());
        req.setFactAnswers(Map.of("LIQUID_DAMAGE", "YES")); // 非法值

        BusinessException ex = assertThrows(BusinessException.class, () -> verifyService.evaluate(req, userId));
        assertEquals(ErrorCode.PARAMETER_INVALID.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("事实确认项答案必须为 TRUE / FALSE / UNKNOWN"));
    }

    @Test
    @DisplayName("获取排除条件题目：商品服务状态为已售出（SOLD）应抛出 ASSET_STATUS_INVALID")
    void listExclusions_soldAsset_shouldThrowAssetStatusInvalid() {
        Long userId = 1L;
        Long assetId = 10L;
        ConsumerAsset asset = createTestAsset(assetId, userId, "SOLD");
        when(consumerAssetService.requireOwnedAsset(assetId, userId)).thenReturn(asset);

        BusinessException ex = assertThrows(BusinessException.class, () -> verifyService.listExclusions(assetId, "BATTERY", userId));
        assertEquals(ErrorCode.ASSET_STATUS_INVALID.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("获取排除条件题目：命中规则成功返回 exclusion 列表")
    void listExclusions_success_shouldReturnOptionList() {
        Long userId = 1L;
        Long assetId = 10L;
        ConsumerAsset asset = createTestAsset(assetId, userId, "NORMAL");

        when(consumerAssetService.requireOwnedAsset(assetId, userId)).thenReturn(asset);
        when(ruleCandidateLoader.loadCandidates("PHONE")).thenReturn(List.of(createStandardRuleSnapshot()));
        when(assetComponentMapper.selectList(any())).thenReturn(Collections.emptyList());

        List<ExclusionOptionVO> options = verifyService.listExclusions(assetId, "BATTERY", userId);

        assertNotNull(options);
        assertEquals(1, options.size());
        assertEquals("LIQUID_DAMAGE", options.get(0).getCode());
        assertEquals("液体侵入", options.get(0).getLabel());
    }

    @Test
    @DisplayName("获取记录详情：非本人记录应抛出 404 VERIFY_SNAPSHOT_NOT_FOUND")
    void getRecord_otherUserRecord_shouldThrowSnapshotNotFound() {
        Long currentUserId = 1L;
        Long otherUserId = 2L;
        Long recordId = 88L;

        WarrantyVerifyRecord record = new WarrantyVerifyRecord();
        record.setId(recordId);
        record.setUserId(otherUserId);

        when(warrantyVerifyRecordMapper.selectById(recordId)).thenReturn(record);

        BusinessException ex = assertThrows(BusinessException.class, () -> verifyService.getRecord(recordId, currentUserId));
        assertEquals(ErrorCode.VERIFY_SNAPSHOT_NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("分页查询核验记录：返回轻量 VO 列表，不带庞大证据包")
    void pageRecords_success_shouldReturnLightweightList() {
        Long userId = 1L;
        VerifyRecordQueryRequest req = new VerifyRecordQueryRequest();
        req.setPage(1L);
        req.setSize(10L);

        WarrantyVerifyRecord r1 = new WarrantyVerifyRecord();
        r1.setId(101L);
        r1.setUserId(userId);
        r1.setAssetId(5L);
        r1.setAssetBrandSnapshot("测试品牌");
        r1.setAssetModelSnapshot("IT-14 Pro");
        r1.setFaultComponent("PANEL");
        r1.setVerdictLevel(4);
        r1.setVerdictStatus("PRELIM_INELIGIBLE");

        Page<WarrantyVerifyRecord> pageResult = new Page<>(1, 10, 1);
        pageResult.setRecords(List.of(r1));

        when(warrantyVerifyRecordMapper.selectCount(any())).thenReturn(1L);
        when(warrantyVerifyRecordMapper.selectPage(any(), any())).thenReturn(pageResult);

        PageVO<VerifyRecordVO> result = verifyService.pageRecords(req, userId);

        assertNotNull(result);
        assertEquals(1, result.getTotal());
        assertEquals(1, result.getRecords().size());
        VerifyRecordVO item = result.getRecords().get(0);
        assertEquals(101L, item.getId());
        assertEquals("测试品牌", item.getAssetBrandSnapshot());
        assertEquals(4, item.getVerdictLevel());
    }

    @Test
    @DisplayName("核验第4级（过保）且传入 servicePriceId：成功计算红线并写入 nextAction")
    void evaluate_level4WithServicePriceId_shouldCalculateRedline() {
        Long assetId = 10L;
        Long userId = 1L;
        ConsumerAsset asset = createTestAsset(assetId, userId, "NORMAL");
        asset.setPurchaseDate(LocalDate.of(2020, 1, 1));
        asset.setCurrentRefPrice(new java.math.BigDecimal("1000.00"));
        when(consumerAssetService.requireOwnedAsset(assetId, userId)).thenReturn(asset);
        when(assetComponentMapper.selectList(any())).thenReturn(Collections.emptyList());

        when(ruleCandidateLoader.loadCandidates("PHONE")).thenReturn(List.of(createStandardRuleSnapshot()));

        BrandServicePrice mockPrice = new BrandServicePrice();
        mockPrice.setId(5L);
        mockPrice.setChannelId(1L);
        mockPrice.setServiceItemName("更换屏幕总成");
        mockPrice.setComponentType("PANEL");
        mockPrice.setReferencePrice(new java.math.BigDecimal("600.00"));
        mockPrice.setPriceNote("含工时");
        when(priceMapper.selectById(5L)).thenReturn(mockPrice);

        BrandServiceChannel mockChannel = new BrandServiceChannel();
        mockChannel.setId(1L);
        mockChannel.setBrandName("测试品牌");
        mockChannel.setCategoryCode("PHONE");
        when(channelMapper.selectById(1L)).thenReturn(mockChannel);

        when(appRedlineProperties.repairNewRatio()).thenReturn(new java.math.BigDecimal("0.65"));

        VerifyEvaluateRequest req = new VerifyEvaluateRequest();
        req.setAssetId(assetId);
        req.setFaultComponent("PANEL");
        req.setReportDate(LocalDate.of(2026, 1, 1));
        req.setFactAnswers(Map.of("LIQUID_DAMAGE", "FALSE"));
        req.setServicePriceId(5L);

        VerifyResultVO result = verifyService.evaluate(req, userId);

        assertNotNull(result);
        assertEquals(4, result.getVerdictLevel());
        assertNotNull(result.getNextAction());
        assertTrue(result.getNextAction().containsKey("redline"));

        @SuppressWarnings("unchecked")
        Map<String, Object> redline = (Map<String, Object>) result.getNextAction().get("redline");
        assertEquals(true, redline.get("evaluated"));
        assertEquals("OK", redline.get("reason"));
        assertEquals(new java.math.BigDecimal("600.00"), redline.get("repairPrice"));
        assertEquals(new java.math.BigDecimal("1000.00"), redline.get("newPrice"));
        assertEquals(false, redline.get("suggestReplace"));
    }

    @Test
    @DisplayName("核验第4级传入不存在的 servicePriceId：抛 400 PARAMETER_INVALID")
    void evaluate_level4WithInvalidServicePriceId_shouldThrowParameterInvalid() {
        Long assetId = 10L;
        Long userId = 1L;
        ConsumerAsset asset = createTestAsset(assetId, userId, "NORMAL");
        asset.setPurchaseDate(LocalDate.of(2020, 1, 1));
        when(consumerAssetService.requireOwnedAsset(assetId, userId)).thenReturn(asset);
        when(assetComponentMapper.selectList(any())).thenReturn(Collections.emptyList());

        when(ruleCandidateLoader.loadCandidates("PHONE")).thenReturn(List.of(createStandardRuleSnapshot()));

        when(priceMapper.selectById(99L)).thenReturn(null);

        VerifyEvaluateRequest req = new VerifyEvaluateRequest();
        req.setAssetId(assetId);
        req.setFaultComponent("PANEL");
        req.setReportDate(LocalDate.of(2026, 1, 1));
        req.setFactAnswers(Map.of("LIQUID_DAMAGE", "FALSE"));
        req.setServicePriceId(99L);

        BusinessException ex = assertThrows(BusinessException.class, () -> verifyService.evaluate(req, userId));
        assertEquals(ErrorCode.PARAMETER_INVALID.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("所选维修项不存在"));
    }

    @Test
    @DisplayName("核验第4级传入品牌品类不匹配的 servicePriceId：抛 400 PARAMETER_INVALID")
    void evaluate_level4WithMismatchedBrandServicePriceId_shouldThrowParameterInvalid() {
        Long assetId = 10L;
        Long userId = 1L;
        ConsumerAsset asset = createTestAsset(assetId, userId, "NORMAL");
        asset.setPurchaseDate(LocalDate.of(2020, 1, 1));
        when(consumerAssetService.requireOwnedAsset(assetId, userId)).thenReturn(asset);
        when(assetComponentMapper.selectList(any())).thenReturn(Collections.emptyList());

        when(ruleCandidateLoader.loadCandidates("PHONE")).thenReturn(List.of(createStandardRuleSnapshot()));

        BrandServicePrice mockPrice = new BrandServicePrice();
        mockPrice.setId(5L);
        mockPrice.setChannelId(2L);
        when(priceMapper.selectById(5L)).thenReturn(mockPrice);

        BrandServiceChannel mockChannel = new BrandServiceChannel();
        mockChannel.setId(2L);
        mockChannel.setBrandName("其他品牌");
        mockChannel.setCategoryCode("PHONE");
        when(channelMapper.selectById(2L)).thenReturn(mockChannel);

        VerifyEvaluateRequest req = new VerifyEvaluateRequest();
        req.setAssetId(assetId);
        req.setFaultComponent("PANEL");
        req.setReportDate(LocalDate.of(2026, 1, 1));
        req.setFactAnswers(Map.of("LIQUID_DAMAGE", "FALSE"));
        req.setServicePriceId(5L);

        BusinessException ex = assertThrows(BusinessException.class, () -> verifyService.evaluate(req, userId));
        assertEquals(ErrorCode.PARAMETER_INVALID.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("所选维修项与设备品牌或品类不匹配"));
    }

    @Test
    @DisplayName("非第4级（如第6级）传入 servicePriceId：忽略并记录日志，nextAction 不含 redline")
    void evaluate_nonLevel4WithServicePriceId_shouldIgnoreRedline() {
        Long assetId = 10L;
        Long userId = 1L;
        ConsumerAsset asset = createTestAsset(assetId, userId, "NORMAL");
        // 刚买 1 个月，在保 -> 第 6 级
        asset.setPurchaseDate(LocalDate.of(2024, 1, 1));
        when(consumerAssetService.requireOwnedAsset(assetId, userId)).thenReturn(asset);
        when(assetComponentMapper.selectList(any())).thenReturn(Collections.emptyList());

        when(ruleCandidateLoader.loadCandidates("PHONE")).thenReturn(List.of(createStandardRuleSnapshot()));

        VerifyEvaluateRequest req = new VerifyEvaluateRequest();
        req.setAssetId(assetId);
        req.setFaultComponent("PANEL");
        req.setReportDate(LocalDate.of(2024, 2, 1));
        req.setFactAnswers(Map.of("LIQUID_DAMAGE", "FALSE"));
        req.setServicePriceId(5L);

        VerifyResultVO result = verifyService.evaluate(req, userId);

        assertNotNull(result);
        assertEquals(6, result.getVerdictLevel());
        assertNotNull(result.getNextAction());
        assertFalse(result.getNextAction().containsKey("redline"));
    }
}
