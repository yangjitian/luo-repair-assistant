package com.yudi.backend.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.config.AppLogicProperties;
import com.yudi.backend.dto.UserQuoteCreateRequest;
import com.yudi.backend.dto.UserQuoteQueryRequest;
import com.yudi.backend.entity.UserQuote;
import com.yudi.backend.entity.WarrantyVerifyRecord;
import com.yudi.backend.enums.QuoteSourceType;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.exception.ThrowUtils;
import com.yudi.backend.mapper.UserQuoteMapper;
import com.yudi.backend.mapper.WarrantyVerifyRecordMapper;
import com.yudi.backend.service.UserQuoteService;
import com.yudi.backend.util.TimeUtils;
import com.yudi.backend.vo.PageVO;
import com.yudi.backend.vo.UserQuoteVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * 用户自填报价服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class UserQuoteServiceImpl implements UserQuoteService {

    private static final Set<String> ALLOWED_SOURCE_TYPES = Set.of("OFFICIAL", "THIRD_PARTY", "OTHER");
    private static final String THIRD_PARTY_WARNING = "第三方报价仅供参考，未经官方核实";

    private final UserQuoteMapper userQuoteMapper;
    private final WarrantyVerifyRecordMapper verifyRecordMapper;
    private final AppLogicProperties logicProperties;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createQuote(UserQuoteCreateRequest req, Long userId) {
        ThrowUtils.throwIf(req == null, ErrorCode.PARAMETER_NULL);
        ThrowUtils.throwIf(userId == null, ErrorCode.NOT_LOGIN);

        // 1. 定位核验记录
        Long recordId = req.getRecordId();
        if (recordId == null && req.getAssetId() != null) {
            WarrantyVerifyRecord latest = verifyRecordMapper.selectOne(
                    new LambdaQueryWrapper<WarrantyVerifyRecord>()
                            .eq(WarrantyVerifyRecord::getAssetId, req.getAssetId())
                            .eq(WarrantyVerifyRecord::getUserId, userId)
                            .orderByDesc(WarrantyVerifyRecord::getId)
                            .last("LIMIT 1")
            );
            if (latest != null) {
                recordId = latest.getId();
            }
        }
        ThrowUtils.throwIf(recordId == null, ErrorCode.PARAMETER_INVALID, "核验记录 ID 不能为空");

        WarrantyVerifyRecord record = verifyRecordMapper.selectById(recordId);
        if (record == null || !userId.equals(record.getUserId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "核验记录不存在");
        }

        // 2. 来源类型值域校验（对齐 SQL CHECK: ck_user_quote_source_type）
        String sourceType = req.getSourceType() != null ? req.getSourceType().trim().toUpperCase() : "";
        if (!ALLOWED_SOURCE_TYPES.contains(sourceType)) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "非法的报价来源类型（仅限 OFFICIAL / THIRD_PARTY / OTHER）");
        }

        // 3. 报价金额校验
        if (req.getAmount() == null || req.getAmount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "报价金额必须大于 0");
        }

        // 4. 报价日期校验（不得晚于今天，且未超过有效天数）
        LocalDate quotedOn = req.getQuotedOn();
        if (quotedOn == null) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "报价日期不能为空");
        }
        LocalDate today = TimeUtils.today();
        if (quotedOn.isAfter(today)) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "报价日期不得晚于今天");
        }

        int validDays = logicProperties.getQuoteValidDays();
        long daysDiff = ChronoUnit.DAYS.between(quotedOn, today);
        if (daysDiff > validDays) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "报价获取日期已超过有效期（最多 " + validDays + " 天）");
        }

        // 5. 单记录报价条数上限校验
        int maxCount = logicProperties.getQuoteMaxCount();
        Long currentCount = userQuoteMapper.selectCount(
                new LambdaQueryWrapper<UserQuote>().eq(UserQuote::getRecordId, record.getId())
        );
        if (currentCount != null && currentCount >= maxCount) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "该核验记录已达到最大报价登记数量（上限 " + maxCount + " 条）");
        }

        // 6. 持久化（只增，无 UPDATE/DELETE）
        UserQuote quote = new UserQuote();
        quote.setRecordId(record.getId());
        quote.setUserId(userId);
        quote.setSourceType(sourceType);
        quote.setAmount(req.getAmount());
        quote.setQuotedOn(quotedOn);
        quote.setNote(StrUtil.isNotBlank(req.getNote()) ? req.getNote().trim() : null);

        userQuoteMapper.insert(quote);

        log.info("用户登记自填维修报价: quoteId={}, recordId={}, sourceType={}, amount={}",
                quote.getId(), record.getId(), sourceType, req.getAmount());

        return quote.getId();
    }

    @Override
    public PageVO<UserQuoteVO> pageQuotes(UserQuoteQueryRequest req, Long userId) {
        ThrowUtils.throwIf(req == null || req.getRecordId() == null, ErrorCode.PARAMETER_NULL);
        ThrowUtils.throwIf(userId == null, ErrorCode.NOT_LOGIN);

        WarrantyVerifyRecord record = verifyRecordMapper.selectById(req.getRecordId());
        if (record == null || !userId.equals(record.getUserId())) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "核验记录不存在");
        }

        int validDays = logicProperties.getQuoteValidDays();

        Page<UserQuote> page = new Page<>(
                req.getPageNum() != null ? req.getPageNum() : 1,
                req.getPageSize() != null ? req.getPageSize() : 10
        );

        Page<UserQuote> resultPage = userQuoteMapper.selectPage(
                page,
                new LambdaQueryWrapper<UserQuote>()
                        .eq(UserQuote::getRecordId, req.getRecordId())
                        .eq(UserQuote::getUserId, userId)
                        .orderByDesc(UserQuote::getQuotedOn)
                        .orderByDesc(UserQuote::getId)
        );

        Page<UserQuote> finalPage = resultPage != null ? resultPage : page;
        if (finalPage.getRecords() == null || finalPage.getRecords().isEmpty()) {
            return new PageVO<>(Collections.emptyList(), 0L, (int) finalPage.getCurrent(), (int) finalPage.getSize());
        }

        LocalDate today = TimeUtils.today();
        List<UserQuoteVO> voList = finalPage.getRecords().stream()
                .map(q -> toVO(q, today, validDays))
                .toList();

        return new PageVO<>(voList, finalPage.getTotal(), (int) finalPage.getCurrent(), (int) finalPage.getSize());
    }

    private UserQuoteVO toVO(UserQuote quote, LocalDate today, int validDays) {
        String typeDesc = quote.getSourceType();
        try {
            typeDesc = QuoteSourceType.valueOf(quote.getSourceType()).getDescription();
        } catch (Exception ignored) {
        }

        boolean isExpired = false;
        if (quote.getQuotedOn() != null) {
            isExpired = ChronoUnit.DAYS.between(quote.getQuotedOn(), today) > validDays;
        }

        String warning = "THIRD_PARTY".equalsIgnoreCase(quote.getSourceType()) ? THIRD_PARTY_WARNING : null;

        return UserQuoteVO.builder()
                .id(quote.getId())
                .recordId(quote.getRecordId())
                .sourceType(quote.getSourceType())
                .sourceTypeDesc(typeDesc)
                .amount(quote.getAmount())
                .quotedOn(quote.getQuotedOn())
                .note(quote.getNote())
                .createdAt(quote.getCreatedAt())
                .isExpired(isExpired)
                .thirdPartyWarning(warning)
                .build();
    }
}
