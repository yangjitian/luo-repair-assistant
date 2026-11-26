package com.yudi.backend.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用户自填报价视图对象。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserQuoteVO {

    private Long id;

    private Long recordId;

    /** 报价来源类型：OFFICIAL / THIRD_PARTY / OTHER */
    private String sourceType;

    /** 报价来源中文描述 */
    private String sourceTypeDesc;

    /** 报价金额（元） */
    private BigDecimal amount;

    /** 报价获取日期 */
    private LocalDate quotedOn;

    /** 备注说明 */
    private String note;

    /** 登记时间 */
    private LocalDateTime createdAt;

    /** 报价是否已超期（超过 quoteValidDays 30 天） */
    private Boolean isExpired;

    /** 第三方报价提示文案 */
    private String thirdPartyWarning;
}
