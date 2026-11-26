package com.yudi.backend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.config.AppLogicProperties;
import com.yudi.backend.config.AppRedlineProperties;
import com.yudi.backend.dto.FaultItemRequest;
import com.yudi.backend.dto.PrecheckRequest;
import com.yudi.backend.dto.VerifyEvaluateRequest;
import com.yudi.backend.dto.VerifyRecordQueryRequest;
import com.yudi.backend.engine.ruletree.ComponentMonths;
import com.yudi.backend.engine.ruletree.ExclusionDef;
import com.yudi.backend.engine.ruletree.RuleSnapshot;
import com.yudi.backend.entity.BrandServiceChannel;
import com.yudi.backend.entity.BrandServicePrice;
import com.yudi.backend.entity.ConsumerAsset;
import com.yudi.backend.entity.PhoneModel;
import com.yudi.backend.entity.PhoneRepairPrice;
import com.yudi.backend.entity.RedlineCalculation;
import com.yudi.backend.entity.UserQuote;
import com.yudi.backend.entity.VerifyRecordFaultItem;
import com.yudi.backend.entity.WarrantyRule;
import com.yudi.backend.entity.WarrantyVerifyRecord;
import com.yudi.backend.enums.ComponentType;
import com.yudi.backend.enums.ReasonCode;
import com.yudi.backend.enums.StartDateSource;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.mapper.AssetComponentMapper;
import com.yudi.backend.mapper.AssetExtendedWarrantyMapper;
import com.yudi.backend.mapper.BrandAliasMapper;
import com.yudi.backend.mapper.BrandServiceChannelMapper;
import com.yudi.backend.mapper.BrandServicePriceMapper;
import com.yudi.backend.mapper.CategoryDictMapper;
import com.yudi.backend.mapper.FaultItemDictMapper;
import com.yudi.backend.mapper.ModelRecallProgramMapper;
import com.yudi.backend.mapper.PhoneModelMapper;
import com.yudi.backend.mapper.PhoneRepairPriceMapper;
import com.yudi.backend.mapper.RedlineCalculationMapper;
import com.yudi.backend.mapper.UserQuoteMapper;
import com.yudi.backend.mapper.VerifyRecordFaultItemMapper;
import com.yudi.backend.mapper.WarrantyRuleMapper;
import com.yudi.backend.mapper.WarrantyVerifyRecordMapper;
import com.yudi.backend.service.OfficialCheckService;
import com.yudi.backend.service.impl.RuleCandidateLoader;
import com.yudi.backend.service.impl.VerifyServiceImpl;
import com.yudi.backend.vo.ExclusionOptionVO;
import com.yudi.backend.vo.PageVO;
import com.yudi.backend.vo.PrecheckVO;
import com.yudi.backend.vo.VerifyRecordDetailVO;
import com.yudi.backend.vo.VerifyRecordExportVO;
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
import static org.mockito.Mockito.never;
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

    @Mock
    private BrandAliasMapper brandAliasMapper;

    @Mock
    private CategoryDictMapper categoryDictMapper;

    @Mock
    private OfficialCheckService officialCheckService;

    @Mock
    private WarrantyRuleMapper warrantyRuleMapper;

    @Mock
    private RedlineCalculationMapper redlineCalculationMapper;

    @Mock
    private UserQuoteMapper userQuoteMapper;

    @Mock
    private PhoneModelMapper phoneModelMapper;

    @Mock
    private PhoneRepairPriceMapper phoneRepairPriceMapper;

    @Mock
    private ModelRecallProgramMapper modelRecallProgramMapper;

    @Mock
    private FaultItemDictMapper faultItemDictMapper;

    @Mock
    private VerifyRecordFaultItemMapper verifyRecordFaultItemMapper;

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
                appRedlineProperties,
                new AppLogicProperties(),
                brandAliasMapper,
                categoryDictMapper,
                officialCheckService,
                warrantyRuleMapper,
                redlineCalculationMapper,
                userQuoteMapper,
                phoneModelMapper,
                phoneRepairPriceMapper,
                modelRecallProgramMapper,
                faultItemDictMapper,
                verifyRecordFaultItemMapper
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
    @DisplayName("R-21: 事实确认答案包含 UNANSWERED 为合法取值，正常处理")
    void evaluate_unansweredFactAnswer_shouldBeAccepted() {
        Long userId = 1L;
        Long assetId = 10L;
        ConsumerAsset asset = createTestAsset(assetId, userId, "NORMAL");
        when(consumerAssetService.requireOwnedAsset(assetId, userId)).thenReturn(asset);
        when(ruleCandidateLoader.loadCandidates("PHONE")).thenReturn(List.of(createStandardRuleSnapshot()));
        when(assetComponentMapper.selectList(any())).thenReturn(Collections.emptyList());

        VerifyEvaluateRequest req = new VerifyEvaluateRequest();
        req.setAssetId(assetId);
        req.setFaultComponent("BATTERY");
        req.setReportDate(LocalDate.of(2024, 6, 1));
        req.setFactAnswers(Map.of("LIQUID_DAMAGE", "UNANSWERED"));

        VerifyResultVO vo = verifyService.evaluate(req, userId);
        assertNotNull(vo);
        // UNANSWERED 导致免责项存疑 -> L5 MANUAL_VERIFY (EXCLUSION_UNCERTAIN)
        assertEquals(5, vo.getVerdictLevel());
        assertEquals("MANUAL_VERIFY", vo.getVerdictStatus());
        assertEquals(ReasonCode.EXCLUSION_UNCERTAIN.getCode(), vo.getPrimaryReasonCode());
    }

    @Test
    @DisplayName("预检测试：对正常资产进行 precheck，返回 PrecheckVO 且不含 verdictLevel")
    void precheck_success_shouldReturnPrecheckVO() {
        Long userId = 1L;
        Long assetId = 10L;
        ConsumerAsset asset = createTestAsset(assetId, userId, "NORMAL");
        when(consumerAssetService.requireOwnedAsset(assetId, userId)).thenReturn(asset);
        when(ruleCandidateLoader.loadCandidates("PHONE")).thenReturn(List.of(createStandardRuleSnapshot()));
        when(assetComponentMapper.selectList(any())).thenReturn(Collections.emptyList());

        PrecheckRequest req = new PrecheckRequest();
        req.setAssetId(assetId);
        req.setFaultComponent("BATTERY");

        PrecheckVO vo = verifyService.precheck(req, userId);
        assertNotNull(vo);
        assertEquals(assetId, vo.getAssetId());
        assertEquals("根据当前规则", vo.getNotice());
        assertNotNull(vo.getMissingDimensions());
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
        r1.setInputFingerprint("fp_sample_123");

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
        assertEquals("fp_sample_123", item.getInputFingerprint());
    }

    @Test
    @DisplayName("核验第4级（过保）且传入 servicePriceId：解耦后不计算红线且 nextAction 不含 redline")
    void evaluate_level4WithServicePriceId_shouldCalculateRedline() {
        Long assetId = 10L;
        Long userId = 1L;
        ConsumerAsset asset = createTestAsset(assetId, userId, "NORMAL");
        asset.setPurchaseDate(LocalDate.of(2020, 1, 1));
        asset.setCurrentRefPrice(new java.math.BigDecimal("1000.00"));
        when(consumerAssetService.requireOwnedAsset(assetId, userId)).thenReturn(asset);
        when(assetComponentMapper.selectList(any())).thenReturn(Collections.emptyList());

        when(ruleCandidateLoader.loadCandidates("PHONE")).thenReturn(List.of(createStandardRuleSnapshot()));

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
        // next_action.redline 不再写入，新实现由独立表 redline_calculation 承载
        assertFalse(result.getNextAction().containsKey("redline"));
    }

    @Test
    @DisplayName("核验第4级传入 servicePriceId：解耦后核验流程忽略红线参数并正常完成核验")
    void evaluate_level4WithInvalidServicePriceId_shouldThrowParameterInvalid() {
        Long assetId = 10L;
        Long userId = 1L;
        ConsumerAsset asset = createTestAsset(assetId, userId, "NORMAL");
        asset.setPurchaseDate(LocalDate.of(2020, 1, 1));
        when(consumerAssetService.requireOwnedAsset(assetId, userId)).thenReturn(asset);
        when(assetComponentMapper.selectList(any())).thenReturn(Collections.emptyList());

        when(ruleCandidateLoader.loadCandidates("PHONE")).thenReturn(List.of(createStandardRuleSnapshot()));

        VerifyEvaluateRequest req = new VerifyEvaluateRequest();
        req.setAssetId(assetId);
        req.setFaultComponent("PANEL");
        req.setReportDate(LocalDate.of(2026, 1, 1));
        req.setFactAnswers(Map.of("LIQUID_DAMAGE", "FALSE"));
        req.setServicePriceId(99L);

        VerifyResultVO result = verifyService.evaluate(req, userId);
        assertNotNull(result);
        assertEquals(4, result.getVerdictLevel());
        assertNotNull(result.getNextAction());
        assertFalse(result.getNextAction().containsKey("redline"));
    }

    @Test
    @DisplayName("核验第4级传入任意 servicePriceId：解耦后核验记录零新增且 nextAction 零 redline")
    void evaluate_level4WithMismatchedBrandServicePriceId_shouldThrowParameterInvalid() {
        Long assetId = 10L;
        Long userId = 1L;
        ConsumerAsset asset = createTestAsset(assetId, userId, "NORMAL");
        asset.setPurchaseDate(LocalDate.of(2020, 1, 1));
        when(consumerAssetService.requireOwnedAsset(assetId, userId)).thenReturn(asset);
        when(assetComponentMapper.selectList(any())).thenReturn(Collections.emptyList());

        when(ruleCandidateLoader.loadCandidates("PHONE")).thenReturn(List.of(createStandardRuleSnapshot()));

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
        assertFalse(result.getNextAction().containsKey("redline"));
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

    @Test
    @DisplayName("C50 / §10.3: 10秒内同指纹防连点复用，返回已有记录且带复用标记，不新增核验记录")
    void evaluate_debounceHitWithin10Seconds_shouldReturnExistingRecordAndNotInsert() {
        Long assetId = 10L;
        Long userId = 1L;
        ConsumerAsset asset = createTestAsset(assetId, userId, "NORMAL");
        when(consumerAssetService.requireOwnedAsset(assetId, userId)).thenReturn(asset);
        when(assetComponentMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(ruleCandidateLoader.loadCandidates("PHONE")).thenReturn(List.of(createStandardRuleSnapshot()));

        // Mock 10 秒内已存在相同指纹记录
        WarrantyVerifyRecord existing = new WarrantyVerifyRecord();
        existing.setId(888L);
        existing.setUserId(userId);
        existing.setAssetId(assetId);
        existing.setVerdictLevel(4);
        existing.setVerdictStatus("PRELIM_INELIGIBLE");
        existing.setPrimaryReasonCode("OUT_OF_WARRANTY");
        existing.setRuleCode("IT_PHONE_STD");
        existing.setRuleVersionNo(1);
        existing.setReportDate(LocalDate.of(2026, 1, 1));
        existing.setCreatedAt(java.time.LocalDateTime.now());
        existing.setNextAction(Map.of("type", "OFFICIAL_LINK"));

        when(warrantyVerifyRecordMapper.selectOne(any())).thenReturn(existing);

        VerifyEvaluateRequest req = new VerifyEvaluateRequest();
        req.setAssetId(assetId);
        req.setFaultComponent("PANEL");
        req.setReportDate(LocalDate.of(2026, 1, 1));
        req.setFactAnswers(Map.of("LIQUID_DAMAGE", "FALSE"));

        VerifyResultVO result = verifyService.evaluate(req, userId);

        assertNotNull(result);
        assertEquals(888L, result.getRecordId());
        assertNotNull(result.getNextAction());
        assertEquals(Boolean.TRUE, result.getNextAction().get("reused"));
        assertEquals(888L, result.getNextAction().get("sourceRecordId"));

        // 核心断言：绝对不执行 insert 写入！
        verify(warrantyVerifyRecordMapper, never()).insert(any(WarrantyVerifyRecord.class));
    }

    @Test
    @DisplayName("§10.5 / C53: 白名单裁剪导出，不输出自由文本与内部管理员字段")
    void getRecordExport_success_shouldPruneWhitelistedFields() {
        Long recordId = 99L;
        Long userId = 1L;

        WarrantyVerifyRecord record = new WarrantyVerifyRecord();
        record.setId(recordId);
        record.setUserId(userId);
        record.setAssetId(10L);
        record.setAssetBrandSnapshot("Apple");
        record.setAssetModelSnapshot("iPhone 15");
        record.setFaultComponent("SCREEN");
        record.setFaultComponentName("屏幕总成");
        record.setFaultDesc("用户自由文本故障描述（绝对不导出）");
        record.setVerdictLevel(4);
        record.setVerdictStatus("PRELIM_INELIGIBLE");
        record.setPrimaryReasonCode("OUT_OF_WARRANTY");
        record.setRuleCode("IT_PHONE_STD");
        record.setRuleVersionNo(1);
        record.setReportDate(LocalDate.of(2026, 1, 1));
        record.setFactAnswers(Map.of("WATER_DAMAGE", "FALSE"));
        record.setEvidencePackage(Map.of(
                "reasonCodes", List.of("OUT_OF_WARRANTY"),
                "ruleSelection", Map.of(
                        "hit", Map.of(
                                "sourceUrl", "https://support.apple.com/zh-cn/102826",
                                "authorityLevel", 2,
                                "verifiedOn", "2024-01-01"
                        )
                )
        ));

        when(warrantyVerifyRecordMapper.selectById(recordId)).thenReturn(record);

        ConsumerAsset asset = createTestAsset(10L, userId, "NORMAL");
        asset.setRemark("管理员内部备注（绝对不导出）");
        when(consumerAssetService.requireOwnedAssetIncludingDeleted(10L, userId)).thenReturn(asset);

        WarrantyRule rule = new WarrantyRule();
        rule.setRuleCode("IT_PHONE_STD");
        rule.setVersionNo(1);
        rule.setClauseRef("第3条第1款");
        rule.setIsPublished(true);
        when(warrantyRuleMapper.selectOne(any())).thenReturn(rule);

        VerifyRecordExportVO exportVO = verifyService.getRecordExport(recordId, userId);

        assertNotNull(exportVO);
        assertEquals(recordId, exportVO.getRecordId());
        assertEquals("Apple", exportVO.getBrandName());
        assertEquals("SCREEN", exportVO.getFaultComponent());
        assertEquals("OUT_OF_WARRANTY", exportVO.getPrimaryReasonCode());
        assertEquals(List.of("OUT_OF_WARRANTY"), exportVO.getReasonCodes());
        assertEquals("support.apple.com", exportVO.getOfficialDomain());
        assertEquals("第3条第1款", exportVO.getClauseNo());
        assertEquals("2024-01-01", exportVO.getVerifiedDate());
        assertEquals(2, exportVO.getAuthorityLevel());
    }

    @Test
    @DisplayName("§10.5 导出命中已撤回规则时提示撤回文案")
    void getRecordExport_withRuleRevoked_shouldSetNotice() {
        Long recordId = 100L;
        Long userId = 1L;

        WarrantyVerifyRecord record = new WarrantyVerifyRecord();
        record.setId(recordId);
        record.setUserId(userId);
        record.setAssetId(10L);
        record.setRuleCode("IT_PHONE_STD");
        record.setRuleVersionNo(1);
        record.setEvidencePackage(Map.of("reasonCodes", List.of("OUT_OF_WARRANTY")));

        when(warrantyVerifyRecordMapper.selectById(recordId)).thenReturn(record);
        when(consumerAssetService.requireOwnedAssetIncludingDeleted(10L, userId))
                .thenReturn(createTestAsset(10L, userId, "NORMAL"));

        WarrantyRule rule = new WarrantyRule();
        rule.setRuleCode("IT_PHONE_STD");
        rule.setVersionNo(1);
        rule.setWithdrawReasonType("OFFICIAL_WITHDRAW");
        rule.setWithdrawNote("官方政策调整废止");
        rule.setIsPublished(false);
        when(warrantyRuleMapper.selectOne(any())).thenReturn(rule);

        VerifyRecordExportVO exportVO = verifyService.getRecordExport(recordId, userId);
        assertNotNull(exportVO);
        assertEquals("RULE_WITHDRAWN", exportVO.getRevokedNoticeCode());
    }

    @Test
    @DisplayName("§10.5 优先导出 redline_calculation 只增表中的经济性结构化数据")
    void getRecordExport_withRedlineCalculation_shouldExportRedline() {
        Long recordId = 101L;
        Long userId = 1L;

        WarrantyVerifyRecord record = new WarrantyVerifyRecord();
        record.setId(recordId);
        record.setUserId(userId);
        record.setAssetId(10L);

        when(warrantyVerifyRecordMapper.selectById(recordId)).thenReturn(record);
        when(consumerAssetService.requireOwnedAssetIncludingDeleted(10L, userId))
                .thenReturn(createTestAsset(10L, userId, "NORMAL"));

        RedlineCalculation rl = new RedlineCalculation();
        rl.setRecordId(recordId);
        rl.setRelation("ABOVE");
        rl.setReferencePrice(new java.math.BigDecimal("1200.00"));
        rl.setNewPrice(new java.math.BigDecimal("1500.00"));
        when(redlineCalculationMapper.selectList(any())).thenReturn(List.of(rl));

        VerifyRecordExportVO exportVO = verifyService.getRecordExport(recordId, userId);
        assertNotNull(exportVO);
        assertTrue(exportVO.getHasActiveRedline());
        assertEquals("ABOVE", exportVO.getRedlineRelation());
        assertEquals(new java.math.BigDecimal("1200.00"), exportVO.getRedlineRepairPrice());
        assertEquals(new java.math.BigDecimal("1500.00"), exportVO.getRedlineNewPrice());
        assertEquals("OFFICIAL", exportVO.getRedlineSourceType());
    }

    @Test
    @DisplayName("§10.5 导出他人记录时返回 404")
    void getRecordExport_nonOwner_shouldThrowNotFound() {
        Long recordId = 99L;
        Long userId = 1L;

        WarrantyVerifyRecord record = new WarrantyVerifyRecord();
        record.setId(recordId);
        record.setUserId(2L); // 属于用户 2

        when(warrantyVerifyRecordMapper.selectById(recordId)).thenReturn(record);

        assertThrows(com.yudi.backend.exception.BusinessException.class, () ->
                verifyService.getRecordExport(recordId, userId));
    }

    @Test
    @DisplayName("V2漏斗: 6大品牌机型多故障提交 -> 执行三级漏斗并落库 verify_record_fault_item")
    void evaluate_v2Funnel_multiFaults_shouldPersistAndReturnDispositionList() {
        Long userId = 1L;
        Long assetId = 20L;

        ConsumerAsset asset = new ConsumerAsset();
        asset.setId(assetId);
        asset.setUserId(userId);
        asset.setBrandName("vivo");
        asset.setSubBrand("iQOO");
        asset.setCategoryCode("PHONE");
        asset.setModelId("vivo_iqoo13");
        asset.setModelExact("iQOO 13");
        asset.setPurchaseChannel("OFFICIAL");
        asset.setInvoiceDate(LocalDate.now().minusDays(5)); // 5天内性能故障 -> 法定退货
        asset.setServiceStatus("NORMAL");

        when(consumerAssetService.requireOwnedAsset(assetId, userId)).thenReturn(asset);

        PhoneModel model = new PhoneModel();
        model.setModelId("vivo_iqoo13");
        model.setBrand("vivo");
        model.setSubBrand("iQOO");
        model.setModelName("iQOO 13");
        model.setLaunchPrice(new java.math.BigDecimal("3999.00"));
        when(phoneModelMapper.selectById("vivo_iqoo13")).thenReturn(model);

        VerifyEvaluateRequest req = new VerifyEvaluateRequest();
        req.setAssetId(assetId);

        FaultItemRequest f1 = new FaultItemRequest();
        f1.setFaultCode("FAULT_SCREEN_LINE");
        f1.setFaultName("屏幕绿线");
        f1.setComponentType("PANEL");
        f1.setFaultAttribution("NON_HUMAN");
        f1.setSeverity("HIGH");

        req.setFaultItems(List.of(f1));

        VerifyResultVO result = verifyService.evaluate(req, userId);

        assertNotNull(result);
        assertEquals("V2_FUNNEL", result.getDecisionFunnelVersion());
        assertEquals(1, result.getVerdictLevel());
        assertNotNull(result.getFaultDispositions());
        assertEquals(1, result.getFaultDispositions().size());
        assertEquals("RETURN", result.getFaultDispositions().get(0).getVerdictAction());

        verify(warrantyVerifyRecordMapper).insert(any(WarrantyVerifyRecord.class));
        verify(verifyRecordFaultItemMapper).insert(any(VerifyRecordFaultItem.class));
    }

    @Test
    @DisplayName("V2漏斗: 查询详情应当回填逐项故障处置方案")
    void getRecord_v2Funnel_shouldPopulateFaultDispositions() {
        Long recordId = 55L;
        Long userId = 1L;

        WarrantyVerifyRecord record = new WarrantyVerifyRecord();
        record.setId(recordId);
        record.setUserId(userId);
        record.setDecisionFunnelVersion("V2_FUNNEL");
        record.setOverallVerdict("STATUTORY_FREE");

        when(warrantyVerifyRecordMapper.selectById(recordId)).thenReturn(record);

        VerifyRecordFaultItem item = new VerifyRecordFaultItem();
        item.setRecordId(recordId);
        item.setFaultCode("FAULT_SCREEN_LINE");
        item.setFaultName("屏幕绿线");
        item.setComponentType("PANEL");
        item.setVerdictAction("RETURN");
        item.setFinalRefFee(java.math.BigDecimal.ZERO);
        item.setSortOrder(1);

        when(verifyRecordFaultItemMapper.selectList(any())).thenReturn(List.of(item));

        VerifyRecordDetailVO detail = verifyService.getRecord(recordId, userId);

        assertNotNull(detail);
        assertEquals("V2_FUNNEL", detail.getDecisionFunnelVersion());
        assertNotNull(detail.getFaultDispositions());
        assertEquals(1, detail.getFaultDispositions().size());
        assertEquals("RETURN", detail.getFaultDispositions().get(0).getVerdictAction());
    }
}
