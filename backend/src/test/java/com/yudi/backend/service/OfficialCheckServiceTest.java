package com.yudi.backend.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.config.AppLogicProperties;
import com.yudi.backend.dto.OfficialCheckCreateRequest;
import com.yudi.backend.dto.OfficialCheckQueryRequest;
import com.yudi.backend.engine.ruletree.OfficialBackfill;
import com.yudi.backend.entity.ConsumerAsset;
import com.yudi.backend.entity.OfficialCheckRecord;
import com.yudi.backend.entity.OfficialSourceDomain;
import com.yudi.backend.enums.ComponentType;
import com.yudi.backend.enums.OfficialCheckResultStatus;
import com.yudi.backend.enums.OfficialCheckSource;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.mapper.ConsumerAssetMapper;
import com.yudi.backend.mapper.OfficialCheckRecordMapper;
import com.yudi.backend.service.impl.OfficialCheckServiceImpl;
import com.yudi.backend.util.SourceDomainValidator;
import com.yudi.backend.vo.OfficialCheckRecordVO;
import com.yudi.backend.vo.PageVO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 官方核验回填业务服务单测（纯 Mockito，零 Spring，零连库）。
 */
@ExtendWith(MockitoExtension.class)
class OfficialCheckServiceTest {

    @Mock
    private OfficialCheckRecordMapper recordMapper;

    @Mock
    private ConsumerAssetMapper assetMapper;

    private AppLogicProperties logicProperties;
    private OfficialCheckServiceImpl service;

    @BeforeEach
    void setUp() {
        logicProperties = new AppLogicProperties();
        logicProperties.setBackfillValidDays(90);
        logicProperties.setDateToleranceDays(3);
        logicProperties.setReviewCycleDays(180);

        service = new OfficialCheckServiceImpl(recordMapper, assetMapper, logicProperties);
    }

    private ConsumerAsset createTestAsset(Long id, Long userId) {
        ConsumerAsset asset = new ConsumerAsset();
        asset.setId(id);
        asset.setUserId(userId);
        asset.setBrandName("小米");
        asset.setModelExact("Xiaomi 14");
        asset.setCategoryCode("PHONE");
        asset.setSalesRegion("CN_MAINLAND");
        asset.setPurchaseDate(LocalDate.of(2024, 1, 1));
        asset.setReceiveDate(LocalDate.of(2024, 1, 3));
        asset.setInvoiceDate(LocalDate.of(2024, 1, 1));
        asset.setActivationDate(LocalDate.of(2024, 1, 2));
        asset.setSourceType("NEW");
        asset.setServiceStatus("NORMAL");
        asset.setSerialNoMask("1234****5678");
        asset.setProofRef("INV-999999");
        return asset;
    }

    @Test
    @DisplayName("新增回填成功：只增落库，快照不含 serialNoMask 与 proofRef")
    void create_success_shouldInsertRecordWithCorrectSnapshot() {
        Long userId = 100L;
        Long assetId = 1L;
        ConsumerAsset asset = createTestAsset(assetId, userId);
        when(assetMapper.selectById(assetId)).thenReturn(asset);

        OfficialCheckCreateRequest req = new OfficialCheckCreateRequest();
        req.setAssetId(assetId);
        req.setCheckSource("OFFICIAL_QUERY_PAGE");
        req.setResultStatus("COVERED");
        req.setScopeComponent("WHOLE");
        req.setOfficialExpiryDate(LocalDate.of(2025, 1, 1));
        req.setCheckedOn(LocalDate.now());
        req.setNote("官网查询显示在保");

        service.create(req, userId);

        ArgumentCaptor<OfficialCheckRecord> captor = ArgumentCaptor.forClass(OfficialCheckRecord.class);
        verify(recordMapper).insert(captor.capture());

        OfficialCheckRecord inserted = captor.getValue();
        assertEquals(assetId, inserted.getAssetId());
        assertEquals(userId, inserted.getUserId());
        assertEquals("OFFICIAL_QUERY_PAGE", inserted.getCheckSource());
        assertEquals("COVERED", inserted.getResultStatus());
        assertEquals("WHOLE", inserted.getScopeComponent());
        assertEquals(LocalDate.of(2025, 1, 1), inserted.getOfficialExpiryDate());
        assertEquals("官网查询显示在保", inserted.getNote());

        Map<String, Object> snapshot = inserted.getBasisSnapshot();
        assertNotNull(snapshot);
        assertEquals("小米", snapshot.get("brandName"));
        assertEquals("Xiaomi 14", snapshot.get("modelExact"));
        assertEquals("PHONE", snapshot.get("categoryCode"));
        assertEquals("CN_MAINLAND", snapshot.get("salesRegion"));
        assertEquals("NEW", snapshot.get("sourceType"));
        // 关键断言：绝对不包含 serialNoMask 与 proofRef
        assertFalse(snapshot.containsKey("serialNoMask"));
        assertFalse(snapshot.containsKey("proofRef"));
    }

    @Test
    @DisplayName("新增回填：资产不存在或不属于当前用户 -> 抛出异常")
    void create_assetNotFoundOrNotOwner_shouldThrow() {
        Long userId = 100L;
        Long assetId = 1L;

        // 1. 资产不存在
        when(assetMapper.selectById(assetId)).thenReturn(null);
        OfficialCheckCreateRequest req = new OfficialCheckCreateRequest();
        req.setAssetId(assetId);
        req.setCheckSource("OFFICIAL_QUERY_PAGE");
        req.setResultStatus("COVERED");
        req.setScopeComponent("WHOLE");
        req.setCheckedOn(LocalDate.now());

        BusinessException ex1 = assertThrows(BusinessException.class, () -> service.create(req, userId));
        assertEquals(ErrorCode.ASSET_NOT_FOUND.getCode(), ex1.getCode());

        // 2. 资产属于他人
        ConsumerAsset otherAsset = createTestAsset(assetId, 999L);
        when(assetMapper.selectById(assetId)).thenReturn(otherAsset);

        BusinessException ex2 = assertThrows(BusinessException.class, () -> service.create(req, userId));
        assertEquals(ErrorCode.NO_PERMISSION.getCode(), ex2.getCode());
    }

    @Test
    @DisplayName("新增回填：已售出或已报废资产 -> 抛出 ASSET_STATUS_INVALID")
    void create_soldOrScrappedAsset_shouldThrow() {
        Long userId = 100L;
        Long assetId = 1L;
        ConsumerAsset asset = createTestAsset(assetId, userId);
        asset.setServiceStatus("SOLD");
        when(assetMapper.selectById(assetId)).thenReturn(asset);

        OfficialCheckCreateRequest req = new OfficialCheckCreateRequest();
        req.setAssetId(assetId);
        req.setCheckSource("OFFICIAL_QUERY_PAGE");
        req.setResultStatus("COVERED");
        req.setScopeComponent("WHOLE");
        req.setCheckedOn(LocalDate.now());

        BusinessException ex = assertThrows(BusinessException.class, () -> service.create(req, userId));
        assertEquals(ErrorCode.ASSET_STATUS_INVALID.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("新增回填：值域校验拦截（来源、状态、7值范围、未来日期、备注字数）")
    void create_valueRangeValidation_shouldThrow() {
        Long userId = 100L;
        Long assetId = 1L;

        // 非法来源
        OfficialCheckCreateRequest reqBadSource = new OfficialCheckCreateRequest();
        reqBadSource.setAssetId(assetId);
        reqBadSource.setCheckSource("THIRD_PARTY_WEB");
        reqBadSource.setResultStatus("COVERED");
        reqBadSource.setScopeComponent("WHOLE");
        reqBadSource.setCheckedOn(LocalDate.now());
        assertThrows(BusinessException.class, () -> service.create(reqBadSource, userId));

        // 非法状态
        OfficialCheckCreateRequest reqBadStatus = new OfficialCheckCreateRequest();
        reqBadStatus.setAssetId(assetId);
        reqBadStatus.setCheckSource("OFFICIAL_QUERY_PAGE");
        reqBadStatus.setResultStatus("UNKNOWN");
        reqBadStatus.setScopeComponent("WHOLE");
        reqBadStatus.setCheckedOn(LocalDate.now());
        assertThrows(BusinessException.class, () -> service.create(reqBadStatus, userId));

        // 非法范围（不在 7 值内）
        OfficialCheckCreateRequest reqBadScope = new OfficialCheckCreateRequest();
        reqBadScope.setAssetId(assetId);
        reqBadScope.setCheckSource("OFFICIAL_QUERY_PAGE");
        reqBadScope.setResultStatus("COVERED");
        reqBadScope.setScopeComponent("CAMERA_MODULE");
        reqBadScope.setCheckedOn(LocalDate.now());
        assertThrows(BusinessException.class, () -> service.create(reqBadScope, userId));

        // 核验日期在未来
        OfficialCheckCreateRequest reqFuture = new OfficialCheckCreateRequest();
        reqFuture.setAssetId(assetId);
        reqFuture.setCheckSource("OFFICIAL_QUERY_PAGE");
        reqFuture.setResultStatus("COVERED");
        reqFuture.setScopeComponent("WHOLE");
        reqFuture.setCheckedOn(LocalDate.now().plusDays(1));
        assertThrows(BusinessException.class, () -> service.create(reqFuture, userId));

        // 备注超长
        OfficialCheckCreateRequest reqLongNote = new OfficialCheckCreateRequest();
        reqLongNote.setAssetId(assetId);
        reqLongNote.setCheckSource("OFFICIAL_QUERY_PAGE");
        reqLongNote.setResultStatus("COVERED");
        reqLongNote.setScopeComponent("WHOLE");
        reqLongNote.setCheckedOn(LocalDate.now());
        reqLongNote.setNote("a".repeat(201));
        assertThrows(BusinessException.class, () -> service.create(reqLongNote, userId));
    }

    @Test
    @DisplayName("分页查询：成功返回 PageVO 并正确映射中文描述与有效性状态")
    void page_success_shouldReturnPageVO() {
        Long userId = 100L;
        Long assetId = 1L;
        ConsumerAsset asset = createTestAsset(assetId, userId);
        when(assetMapper.selectById(assetId)).thenReturn(asset);

        OfficialCheckRecord r = new OfficialCheckRecord();
        r.setId(10L);
        r.setAssetId(assetId);
        r.setUserId(userId);
        r.setCheckSource("OFFICIAL_QUERY_PAGE");
        r.setResultStatus("COVERED");
        r.setScopeComponent("WHOLE");
        r.setCheckedOn(LocalDate.now());
        r.setBasisSnapshot(buildTestSnapshot(asset));

        Page<OfficialCheckRecord> pageResult = new Page<>(1, 10);
        pageResult.setRecords(List.of(r));
        pageResult.setTotal(1);

        when(recordMapper.selectPage(any(), any())).thenReturn(pageResult);

        OfficialCheckQueryRequest query = new OfficialCheckQueryRequest();
        query.setAssetId(assetId);
        query.setPageNum(1L);
        query.setPageSize(10L);

        PageVO<OfficialCheckRecordVO> voPage = service.page(query, userId);
        assertNotNull(voPage);
        assertEquals(1, voPage.getTotal());
        assertEquals(1, voPage.getRecords().size());

        OfficialCheckRecordVO vo = voPage.getRecords().get(0);
        assertEquals("官方保修查询网页", vo.getCheckSourceDesc());
        assertEquals("官方显示在保", vo.getResultStatusDesc());
        assertEquals(Boolean.TRUE, vo.getIsValid());
    }

    @Test
    @DisplayName("单条详情：他人记录返回 404")
    void getById_otherUserRecord_shouldThrow404() {
        Long userId = 100L;
        Long recordId = 55L;

        OfficialCheckRecord record = new OfficialCheckRecord();
        record.setId(recordId);
        record.setUserId(999L); // 他人记录
        when(recordMapper.selectById(recordId)).thenReturn(record);

        BusinessException ex = assertThrows(BusinessException.class, () -> service.getById(recordId, userId));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("findLatestBackfill 四项有效性判定：全部通过 -> isValid = true")
    void findLatestBackfill_allCriteriaPass_shouldBeValid() {
        Long userId = 100L;
        Long assetId = 1L;
        ConsumerAsset asset = createTestAsset(assetId, userId);

        OfficialCheckRecord record = new OfficialCheckRecord();
        record.setId(77L);
        record.setAssetId(assetId);
        record.setUserId(userId);
        record.setCheckSource("OFFICIAL_QUERY_PAGE");
        record.setResultStatus("COVERED");
        record.setScopeComponent("WHOLE");
        record.setOfficialExpiryDate(LocalDate.of(2025, 1, 1));
        record.setCheckedOn(LocalDate.now().minusDays(10)); // 10天前，未超90天
        record.setBasisSnapshot(buildTestSnapshot(asset));

        when(recordMapper.selectList(any())).thenReturn(List.of(record));

        OfficialBackfill backfill = service.findLatestBackfill(asset, ComponentType.WHOLE, LocalDate.now());
        assertNotNull(backfill);
        assertTrue(backfill.isValid());
        assertNull(backfill.invalidReason());
        assertEquals("COVERED", backfill.resultStatus());
        assertEquals(Boolean.TRUE, backfill.inWarranty());
    }

    @Test
    @DisplayName("findLatestBackfill：快照关键字段不一致 -> isValid = false, BASIS_MISMATCH")
    void findLatestBackfill_basisMismatch_shouldBeInvalid() {
        Long userId = 100L;
        Long assetId = 1L;
        ConsumerAsset asset = createTestAsset(assetId, userId);

        Map<String, Object> oldSnapshot = buildTestSnapshot(asset);
        oldSnapshot.put("modelExact", "Xiaomi 13"); // 型号变化

        OfficialCheckRecord record = new OfficialCheckRecord();
        record.setId(78L);
        record.setAssetId(assetId);
        record.setUserId(userId);
        record.setCheckSource("OFFICIAL_QUERY_PAGE");
        record.setResultStatus("COVERED");
        record.setScopeComponent("WHOLE");
        record.setCheckedOn(LocalDate.now().minusDays(10));
        record.setBasisSnapshot(oldSnapshot);

        when(recordMapper.selectList(any())).thenReturn(List.of(record));

        OfficialBackfill backfill = service.findLatestBackfill(asset, ComponentType.WHOLE, LocalDate.now());
        assertNotNull(backfill);
        assertFalse(backfill.isValid());
        assertEquals("BASIS_MISMATCH", backfill.invalidReason());
    }

    @Test
    @DisplayName("findLatestBackfill：超过 90 天有效期 -> isValid = false, EXPIRED")
    void findLatestBackfill_exceeds90Days_shouldBeInvalid() {
        Long userId = 100L;
        Long assetId = 1L;
        ConsumerAsset asset = createTestAsset(assetId, userId);

        OfficialCheckRecord record = new OfficialCheckRecord();
        record.setId(79L);
        record.setAssetId(assetId);
        record.setUserId(userId);
        record.setCheckSource("OFFICIAL_QUERY_PAGE");
        record.setResultStatus("COVERED");
        record.setScopeComponent("WHOLE");
        record.setCheckedOn(LocalDate.now().minusDays(95)); // 95 天前
        record.setBasisSnapshot(buildTestSnapshot(asset));

        when(recordMapper.selectList(any())).thenReturn(List.of(record));

        OfficialBackfill backfill = service.findLatestBackfill(asset, ComponentType.WHOLE, LocalDate.now());
        assertNotNull(backfill);
        assertFalse(backfill.isValid());
        assertEquals("EXPIRED", backfill.invalidReason());
    }

    @Test
    @DisplayName("findLatestBackfill：状态为 OTHER -> isValid = false, RESULT_STATUS_OTHER")
    void findLatestBackfill_resultStatusOther_shouldBeInvalid() {
        Long userId = 100L;
        Long assetId = 1L;
        ConsumerAsset asset = createTestAsset(assetId, userId);

        OfficialCheckRecord record = new OfficialCheckRecord();
        record.setId(80L);
        record.setAssetId(assetId);
        record.setUserId(userId);
        record.setCheckSource("OFFICIAL_SERVICE_CALL");
        record.setResultStatus("OTHER");
        record.setScopeComponent("WHOLE");
        record.setCheckedOn(LocalDate.now().minusDays(5));
        record.setBasisSnapshot(buildTestSnapshot(asset));

        when(recordMapper.selectList(any())).thenReturn(List.of(record));

        OfficialBackfill backfill = service.findLatestBackfill(asset, ComponentType.WHOLE, LocalDate.now());
        assertNotNull(backfill);
        assertFalse(backfill.isValid());
        assertEquals("RESULT_STATUS_OTHER", backfill.invalidReason());
    }

    @Test
    @DisplayName("SourceDomainValidator: isAllowedQueryUrl 纯判定方法验证")
    void test_sourceDomainValidator_isAllowedQueryUrl() {
        OfficialSourceDomain d1 = new OfficialSourceDomain();
        d1.setDomain("apple.com");
        d1.setIncludeSubdomains(true);
        d1.setEnabled(true);

        OfficialSourceDomain d2 = new OfficialSourceDomain();
        d2.setDomain("mi.com");
        d2.setIncludeSubdomains(false);
        d2.setEnabled(true);

        List<OfficialSourceDomain> domains = List.of(d1, d2);

        // 1. 精确匹配
        assertTrue(SourceDomainValidator.isAllowedQueryUrl("https://apple.com/support", domains));
        assertTrue(SourceDomainValidator.isAllowedQueryUrl("https://mi.com/service", domains));

        // 2. 子域名匹配
        assertTrue(SourceDomainValidator.isAllowedQueryUrl("https://checkcoverage.apple.com/cn/zh", domains));
        assertFalse(SourceDomainValidator.isAllowedQueryUrl("https://service.mi.com/query", domains)); // mi.com 不含子域名

        // 3. 非 https 协议拒绝
        assertFalse(SourceDomainValidator.isAllowedQueryUrl("http://apple.com/support", domains));

        // 4. 含 @ 用户信息拒绝
        assertFalse(SourceDomainValidator.isAllowedQueryUrl("https://user@apple.com/support", domains));

        // 5. IP / localhost 拒绝
        assertFalse(SourceDomainValidator.isAllowedQueryUrl("https://127.0.0.1/query", domains));
        assertFalse(SourceDomainValidator.isAllowedQueryUrl("https://localhost/query", domains));

        // 6. 白名单外域名拒绝
        assertFalse(SourceDomainValidator.isAllowedQueryUrl("https://phishing-apple.com/query", domains));
    }

    private Map<String, Object> buildTestSnapshot(ConsumerAsset asset) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("brandName", asset.getBrandName());
        map.put("modelExact", asset.getModelExact());
        map.put("categoryCode", asset.getCategoryCode());
        map.put("salesRegion", asset.getSalesRegion());
        map.put("purchaseDate", asset.getPurchaseDate() != null ? asset.getPurchaseDate().toString() : null);
        map.put("receiveDate", asset.getReceiveDate() != null ? asset.getReceiveDate().toString() : null);
        map.put("invoiceDate", asset.getInvoiceDate() != null ? asset.getInvoiceDate().toString() : null);
        map.put("activationDate", asset.getActivationDate() != null ? asset.getActivationDate().toString() : null);
        map.put("sourceType", asset.getSourceType());
        return map;
    }
}
