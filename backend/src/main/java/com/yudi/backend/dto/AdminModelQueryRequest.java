package com.yudi.backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import lombok.Data;

@Data
public class AdminModelQueryRequest {

    private String brand;
    private String series;
    private String keyword;
    private String tier;
    private String status;

    /** ALL / MISSING_PRICE / MISSING_RESALE / UNVERIFIED / ANY_GAP */
    private String gapType = "ALL";

    @Min(1)
    private long page = 1;

    @Min(1)
    @Max(200)
    private long size = 20;
}
