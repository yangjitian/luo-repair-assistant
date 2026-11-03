package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yudi.backend.handler.JsonbMapTypeHandler;
import com.yudi.backend.handler.JsonbObjectTypeHandler;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 保修六级核验记录实体（只增不改，不可逻辑删除，不设乐观锁版本）。
 * 遵循 RULES.md §3.4、§5.4 以及 init.sql 约束规范。
 */
@Data
@TableName(value = "warranty_verify_record", autoResultMap = true)
public class WarrantyVerifyRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long assetId;

    private Long userId;

    private String assetBrandSnapshot;

    private String assetModelSnapshot;

    private String faultComponent;

    private String faultComponentName;

    private String faultDesc;

    private LocalDate reportDate;

    @TableField(value = "fact_answers", typeHandler = JsonbMapTypeHandler.class)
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

    @TableField(value = "evidence_package", typeHandler = JsonbObjectTypeHandler.class)
    private Map<String, Object> evidencePackage;

    @TableField(value = "next_action", typeHandler = JsonbObjectTypeHandler.class)
    private Map<String, Object> nextAction;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
