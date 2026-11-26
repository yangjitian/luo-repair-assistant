package com.yudi.backend.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 脱敏后的核验记录审计视图 VO（不含任何手机号、序列号或明文账号 PII）。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminAuditLogVO {

    private Long id;
    private String userMask;
    private String assetBrandSnapshot;
    private String assetModelSnapshot;
    private String decisionFunnelVersion;
    private Integer verdictLevel;
    private String verdictStatus;
    private String overallVerdict;
    private String overallAdvice;
    private String coreReason;
    private String dataSourceGrade;
    private boolean degraded;
    private String faultComponent;
    private String faultComponentName;
    private BigDecimal estimatedOfficialRepairFee;
    private BigDecimal currentResaleValue;
    private BigDecimal intactResaleValue;
    private String replaceRecommendation;
    private String replaceReason;
    private LocalDate calcStartDate;
    private LocalDate calcExpDate;
    private LocalDate reportDate;
    private List<FaultItemDispositionVO> faultDispositions;
    private Map<String, String> factAnswers;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
