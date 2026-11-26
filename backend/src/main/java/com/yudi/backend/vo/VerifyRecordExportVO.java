package com.yudi.backend.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 保修核验记录打印与导出专用白名单裁剪 VO。
 * 遵循严格白名单裁剪，不输出自由文本备注与设备序列号等敏感数据。
 */
@Data
public class VerifyRecordExportVO {

    private Long recordId;

    /** 漏斗版本标识：V2_FUNNEL / V1_LEGACY */
    private String decisionFunnelVersion;

    /** 整机综合判定结论 */
    private String overallVerdict;

    /** 整机行动总建议 */
    private String overallAdvice;

    /** 一句话核心理由 */
    private String coreReason;

    private String brandName;

    private String categoryCode;

    private String modelExact;

    private String salesRegion;

    private String sourceType;

    private LocalDate purchaseDate;

    private LocalDate receiveDate;

    private LocalDate invoiceDate;

    private LocalDate activationDate;

    private LocalDate reportDate;

    private Integer verdictLevel;

    private String verdictStatus;

    private String primaryReasonCode;

    private List<String> reasonCodes;

    private LocalDate calcStartDate;

    private LocalDate calcExpDate;

    private Integer appliedWarrantyMonths;

    private String warrantySource;

    private String faultComponent;

    private String faultComponentName;

    private String ruleCode;

    private Integer ruleVersionNo;

    private List<String> matchedRuleIds;

    private String officialDomain;

    private String clauseNo;

    private String verifiedDate;

    private Integer authorityLevel;

    private Map<String, String> factAnswers;

    private Map<String, Object> officialBackfill;

    private String revokedNoticeCode;

    private Boolean hasActiveRedline;

    private String redlineRelation;

    private BigDecimal redlineRepairPrice;

    private BigDecimal redlineNewPrice;

    private BigDecimal redlineRatio;

    private String redlineSourceType;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
