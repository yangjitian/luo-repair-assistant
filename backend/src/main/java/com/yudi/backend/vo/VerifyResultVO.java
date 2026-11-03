package com.yudi.backend.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 保修核验评定结果 VO（刚算出来返回给调用方的结构）。
 */
@Data
public class VerifyResultVO {

    private Long recordId;

    private Integer verdictLevel;

    private String verdictStatus;

    private String ruleCode;

    private Integer ruleVersionNo;

    private Long matchedRuleId;

    private LocalDate calcStartDate;

    private LocalDate calcExpDate;

    private Integer appliedWarrantyMonths;

    private String warrantySource;

    private LocalDate reportDate;

    private String assetBrandSnapshot;

    private String assetModelSnapshot;

    private Map<String, Object> evidencePackage;

    private Map<String, Object> nextAction;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
