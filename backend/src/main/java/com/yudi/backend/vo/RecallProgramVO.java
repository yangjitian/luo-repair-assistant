package com.yudi.backend.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecallProgramVO {

    private Long id;
    private String programName;
    private String brand;
    private String modelId;
    private String modelPattern;
    private List<String> applicableModels;
    private String faultComponent;
    private String faultPattern;
    private List<String> symptomKeywords;
    private Integer freeUntilDays;
    private String claimCondition;
    private String announcementUrl;
    private LocalDate effectiveStartDate;
    private LocalDate effectiveEndDate;
    private Boolean enabled;
    private Long updatedBy;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
