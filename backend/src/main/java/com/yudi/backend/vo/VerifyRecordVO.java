package com.yudi.backend.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 保修核验记录轻量列表 VO（不含庞大的证据包与原始答案）。
 */
@Data
public class VerifyRecordVO {

    private Long id;

    private Long assetId;

    private String assetBrandSnapshot;

    private String assetModelSnapshot;

    private String faultComponent;

    private String faultComponentName;

    private LocalDate reportDate;

    private Integer verdictLevel;

    private String verdictStatus;

    private String ruleCode;

    private Integer ruleVersionNo;

    private LocalDate calcStartDate;

    private LocalDate calcExpDate;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
