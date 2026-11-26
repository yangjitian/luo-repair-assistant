package com.yudi.backend.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 保修核验记录轻量列表 VO（不含庞大的证据包与原始答案）。
 */
@Data
public class VerifyRecordVO {

    private Long id;

    private Long assetId;

    private String assetBrandSnapshot;

    private String assetModelSnapshot;

    /** 漏斗版本标识：V2_FUNNEL / V1_LEGACY */
    private String decisionFunnelVersion;

    /** 整机综合判定结论 */
    private String overallVerdict;

    /** 整机行动总建议 */
    private String overallAdvice;

    private String faultComponent;

    private String faultComponentName;

    private LocalDate reportDate;

    private Integer verdictLevel;

    private String verdictStatus;

    private String primaryReasonCode;

    private String ruleCode;

    private Integer ruleVersionNo;

    private List<String> matchedRuleIds;

    private LocalDate calcStartDate;

    private LocalDate calcExpDate;

    private String inputFingerprint;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
