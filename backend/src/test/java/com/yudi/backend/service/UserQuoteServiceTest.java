package com.yudi.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.config.AppLogicProperties;
import com.yudi.backend.dto.UserQuoteCreateRequest;
import com.yudi.backend.dto.UserQuoteQueryRequest;
import com.yudi.backend.entity.UserQuote;
import com.yudi.backend.entity.WarrantyVerifyRecord;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.mapper.UserQuoteMapper;
import com.yudi.backend.mapper.WarrantyVerifyRecordMapper;
import com.yudi.backend.service.impl.UserQuoteServiceImpl;
import com.yudi.backend.vo.PageVO;
import com.yudi.backend.vo.UserQuoteVO;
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
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 用户自填报价服务单元测试（纯 Mockito / 零连库 / 零 SpringBootTest）。
 * 覆盖用户自填报价与数据字典约束。
 */
@ExtendWith(MockitoExtension.class)
class UserQuoteServiceTest {

    @Mock
    private UserQuoteMapper userQuoteMapper;

    @Mock
    private WarrantyVerifyRecordMapper verifyRecordMapper;

    @Mock
    private AppLogicProperties logicProperties;

    @InjectMocks
    private UserQuoteServiceImpl userQuoteService;

    private final Long userId = 1L;
    private final Long recordId = 100L;
    private final Long assetId = 10L;

    private WarrantyVerifyRecord createMockRecord() {
        WarrantyVerifyRecord record = new WarrantyVerifyRecord();
        record.setId(recordId);
        record.setUserId(userId);
        record.setAssetId(assetId);
        return record;
    }

    @Test
    @DisplayName("正常登记官方售后报价：只增落库并返回 ID")
    void createQuote_success_official() {
        WarrantyVerifyRecord record = createMockRecord();
        when(verifyRecordMapper.selectById(recordId)).thenReturn(record);
        when(logicProperties.getQuoteValidDays()).thenReturn(30);
        when(logicProperties.getQuoteMaxCount()).thenReturn(5);
        when(userQuoteMapper.selectCount(any())).thenReturn(0L);

        UserQuoteCreateRequest req = new UserQuoteCreateRequest();
        req.setRecordId(recordId);
        req.setSourceType("OFFICIAL");
        req.setAmount(new BigDecimal("350.00"));
        req.setQuotedOn(LocalDate.now().minusDays(5));
        req.setNote("官方售后网点报价");

        Long quoteId = userQuoteService.createQuote(req, userId);

        ArgumentCaptor<UserQuote> captor = ArgumentCaptor.forClass(UserQuote.class);
        verify(userQuoteMapper, times(1)).insert(captor.capture());
        UserQuote inserted = captor.getValue();
        assertEquals(recordId, inserted.getRecordId());
        assertEquals(userId, inserted.getUserId());
        assertEquals("OFFICIAL", inserted.getSourceType());
        assertEquals(new BigDecimal("350.00"), inserted.getAmount());
        assertEquals(LocalDate.now().minusDays(5), inserted.getQuotedOn());
        assertEquals("官方售后网点报价", inserted.getNote());
    }

    @Test
    @DisplayName("未传 recordId 时按 assetId 倒序自动定位最新核验记录")
    void createQuote_fallbackAssetId() {
        WarrantyVerifyRecord record = createMockRecord();
        when(verifyRecordMapper.selectOne(any())).thenReturn(record);
        when(verifyRecordMapper.selectById(recordId)).thenReturn(record);
        when(logicProperties.getQuoteValidDays()).thenReturn(30);
        when(logicProperties.getQuoteMaxCount()).thenReturn(5);
        when(userQuoteMapper.selectCount(any())).thenReturn(1L);

        UserQuoteCreateRequest req = new UserQuoteCreateRequest();
        req.setAssetId(assetId);
        req.setSourceType("THIRD_PARTY");
        req.setAmount(new BigDecimal("200.00"));
        req.setQuotedOn(LocalDate.now());

        userQuoteService.createQuote(req, userId);

        verify(verifyRecordMapper, times(1)).selectOne(any());
        verify(userQuoteMapper, times(1)).insert(any(UserQuote.class));
    }

    @Test
    @DisplayName("未登录或参数为空抛异常")
    void createQuote_nullParam() {
        assertThrows(BusinessException.class, () -> userQuoteService.createQuote(null, userId));
        assertThrows(BusinessException.class, () -> userQuoteService.createQuote(new UserQuoteCreateRequest(), null));
    }

    @Test
    @DisplayName("核验记录不存在或非本人所有抛 NOT_FOUND")
    void createQuote_recordNotFoundOrForbidden() {
        when(verifyRecordMapper.selectById(recordId)).thenReturn(null);
        UserQuoteCreateRequest req = new UserQuoteCreateRequest();
        req.setRecordId(recordId);
        req.setSourceType("OFFICIAL");
        req.setAmount(new BigDecimal("100.00"));
        req.setQuotedOn(LocalDate.now());

        BusinessException ex1 = assertThrows(BusinessException.class, () -> userQuoteService.createQuote(req, userId));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex1.getCode());

        WarrantyVerifyRecord otherRecord = createMockRecord();
        otherRecord.setUserId(999L);
        when(verifyRecordMapper.selectById(recordId)).thenReturn(otherRecord);
        BusinessException ex2 = assertThrows(BusinessException.class, () -> userQuoteService.createQuote(req, userId));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex2.getCode());
    }

    @Test
    @DisplayName("报价来源非法值域校验拦截")
    void createQuote_invalidSourceType() {
        WarrantyVerifyRecord record = createMockRecord();
        when(verifyRecordMapper.selectById(recordId)).thenReturn(record);

        UserQuoteCreateRequest req = new UserQuoteCreateRequest();
        req.setRecordId(recordId);
        req.setSourceType("UNAUTHORIZED_TYPE");
        req.setAmount(new BigDecimal("100.00"));
        req.setQuotedOn(LocalDate.now());

        BusinessException ex = assertThrows(BusinessException.class, () -> userQuoteService.createQuote(req, userId));
        assertEquals(ErrorCode.PARAMETER_INVALID.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("非法的报价来源类型"));
    }

    @Test
    @DisplayName("金额必须大于0")
    void createQuote_invalidAmount() {
        WarrantyVerifyRecord record = createMockRecord();
        when(verifyRecordMapper.selectById(recordId)).thenReturn(record);

        UserQuoteCreateRequest req = new UserQuoteCreateRequest();
        req.setRecordId(recordId);
        req.setSourceType("OFFICIAL");
        req.setAmount(BigDecimal.ZERO);
        req.setQuotedOn(LocalDate.now());

        BusinessException ex = assertThrows(BusinessException.class, () -> userQuoteService.createQuote(req, userId));
        assertEquals(ErrorCode.PARAMETER_INVALID.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("报价金额必须大于 0"));
    }

    @Test
    @DisplayName("报价日期不能在未来")
    void createQuote_futureQuotedOn() {
        WarrantyVerifyRecord record = createMockRecord();
        when(verifyRecordMapper.selectById(recordId)).thenReturn(record);

        UserQuoteCreateRequest req = new UserQuoteCreateRequest();
        req.setRecordId(recordId);
        req.setSourceType("OFFICIAL");
        req.setAmount(new BigDecimal("100.00"));
        req.setQuotedOn(LocalDate.now().plusDays(1));

        BusinessException ex = assertThrows(BusinessException.class, () -> userQuoteService.createQuote(req, userId));
        assertEquals(ErrorCode.PARAMETER_INVALID.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("不得晚于今天"));
    }

    @Test
    @DisplayName("报价日期超过30天有效期拦截")
    void createQuote_expiredQuotedOn() {
        WarrantyVerifyRecord record = createMockRecord();
        when(verifyRecordMapper.selectById(recordId)).thenReturn(record);
        when(logicProperties.getQuoteValidDays()).thenReturn(30);

        UserQuoteCreateRequest req = new UserQuoteCreateRequest();
        req.setRecordId(recordId);
        req.setSourceType("OFFICIAL");
        req.setAmount(new BigDecimal("100.00"));
        req.setQuotedOn(LocalDate.now().minusDays(31));

        BusinessException ex = assertThrows(BusinessException.class, () -> userQuoteService.createQuote(req, userId));
        assertEquals(ErrorCode.PARAMETER_INVALID.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("已超过有效期"));
    }

    @Test
    @DisplayName("单记录报价数量达到上限拦截")
    void createQuote_reachMaxCount() {
        WarrantyVerifyRecord record = createMockRecord();
        when(verifyRecordMapper.selectById(recordId)).thenReturn(record);
        when(logicProperties.getQuoteValidDays()).thenReturn(30);
        when(logicProperties.getQuoteMaxCount()).thenReturn(5);
        when(userQuoteMapper.selectCount(any())).thenReturn(5L);

        UserQuoteCreateRequest req = new UserQuoteCreateRequest();
        req.setRecordId(recordId);
        req.setSourceType("OTHER");
        req.setAmount(new BigDecimal("100.00"));
        req.setQuotedOn(LocalDate.now());

        BusinessException ex = assertThrows(BusinessException.class, () -> userQuoteService.createQuote(req, userId));
        assertEquals(ErrorCode.PARAMETER_INVALID.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("已达到最大报价登记数量"));
    }

    @Test
    @DisplayName("分页查询用户报价：第三方报价附带警示，超期标记")
    void pageQuotes_success() {
        WarrantyVerifyRecord record = createMockRecord();
        when(verifyRecordMapper.selectById(recordId)).thenReturn(record);
        when(logicProperties.getQuoteValidDays()).thenReturn(30);

        UserQuote q1 = new UserQuote();
        q1.setId(1L);
        q1.setRecordId(recordId);
        q1.setUserId(userId);
        q1.setSourceType("THIRD_PARTY");
        q1.setAmount(new BigDecimal("180.00"));
        q1.setQuotedOn(LocalDate.now().minusDays(2));
        q1.setCreatedAt(LocalDateTime.now());

        UserQuote q2 = new UserQuote();
        q2.setId(2L);
        q2.setRecordId(recordId);
        q2.setUserId(userId);
        q2.setSourceType("OFFICIAL");
        q2.setAmount(new BigDecimal("400.00"));
        q2.setQuotedOn(LocalDate.now().minusDays(35)); // 超过 30 天
        q2.setCreatedAt(LocalDateTime.now().minusDays(1));

        Page<UserQuote> resultPage = new Page<>(1, 10);
        resultPage.setRecords(List.of(q1, q2));
        resultPage.setTotal(2);

        when(userQuoteMapper.selectPage(any(), any())).thenReturn(resultPage);

        UserQuoteQueryRequest queryReq = new UserQuoteQueryRequest();
        queryReq.setRecordId(recordId);
        queryReq.setPageNum(1);
        queryReq.setPageSize(10);

        PageVO<UserQuoteVO> pageVO = userQuoteService.pageQuotes(queryReq, userId);
        assertNotNull(pageVO);
        assertEquals(2, pageVO.getRecords().size());

        UserQuoteVO vo1 = pageVO.getRecords().get(0);
        assertEquals("THIRD_PARTY", vo1.getSourceType());
        assertFalse(vo1.getIsExpired());
        assertNotNull(vo1.getThirdPartyWarning());
        assertTrue(vo1.getThirdPartyWarning().contains("第三方报价仅供参考"));

        UserQuoteVO vo2 = pageVO.getRecords().get(1);
        assertEquals("OFFICIAL", vo2.getSourceType());
        assertTrue(vo2.getIsExpired());
        assertNull(vo2.getThirdPartyWarning());
    }

    @Test
    @DisplayName("分页查询核验记录归属错误抛 404")
    void pageQuotes_recordNotFound() {
        when(verifyRecordMapper.selectById(recordId)).thenReturn(null);

        UserQuoteQueryRequest queryReq = new UserQuoteQueryRequest();
        queryReq.setRecordId(recordId);

        BusinessException ex = assertThrows(BusinessException.class, () -> userQuoteService.pageQuotes(queryReq, userId));
        assertEquals(ErrorCode.NOT_FOUND.getCode(), ex.getCode());
    }
}
