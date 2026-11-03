package com.yudi.backend.vo;

import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 部件出参对象。
 */
@Data
public class ComponentVO {

    private Long id;

    private Long assetId;

    private String componentType;

    private String componentName;

    private String specNote;

    private Integer warrantyMonths;

    private LocalDate customExpiryDate;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;
}
