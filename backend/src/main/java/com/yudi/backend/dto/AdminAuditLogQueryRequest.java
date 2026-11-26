package com.yudi.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

import java.time.LocalDate;

@Data
public class AdminAuditLogQueryRequest {

    private String brand;
    private String model;
    private Integer verdictLevel;
    private Boolean degradedOnly;
    private LocalDate startDate;
    private LocalDate endDate;

    @Min(1)
    private long page = 1;

    @Min(1)
    @Max(100)
    private long size = 20;
}
