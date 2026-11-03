package com.yudi.backend.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 保修核验记录详情 VO（从数据库回溯的完整审计快照）。
 */
@Data
public class VerifyRecordDetailVO {

    private Long id;

    private Long assetId;

    private Long userId;

    private String assetBrandSnapshot;

    private String assetModelSnapshot;

    private String faultComponent;

    private String faultComponentName;

    private String faultDesc;

    private LocalDate reportDate;

    private Map<String, String> factAnswers;

    private Long matchedRuleId;

    private String ruleCode;

    private Integer ruleVersionNo;

    private LocalDate calcStartDate;

    private LocalDate calcExpDate;

    private Integer appliedWarrantyMonths;

    private String warrantySource;

    private Integer verdictLevel;

    private String verdictStatus;

    private Map<String, Object> evidencePackage;

    private Map<String, Object> nextAction;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
