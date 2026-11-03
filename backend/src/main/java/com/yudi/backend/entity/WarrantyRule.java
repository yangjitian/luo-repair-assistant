package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.yudi.backend.handler.JsonbListTypeHandler;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 版本化保修规则主表实体。
 */
@Data
@TableName(value = "warranty_rule", autoResultMap = true)
public class WarrantyRule {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String ruleCode;

    private Integer versionNo;

    private String brandName;

    private String categoryCode;

    @TableField(value = "applicable_models", typeHandler = JsonbListTypeHandler.class)
    private List<String> applicableModels;

    @TableField(value = "applicable_channels", typeHandler = JsonbListTypeHandler.class)
    private List<String> applicableChannels;

    private Integer authorityLevel;

    private LocalDate effectiveStartDate;

    private LocalDate effectiveEndDate;

    @TableField(value = "start_date_priority", typeHandler = JsonbListTypeHandler.class)
    private List<String> startDatePriority;

    private String fulfillmentMode;

    private String sourceUrl;

    private String policySnapshotText;

    private Boolean isPublished;

    private LocalDateTime publishedAt;

    @Version
    private Integer rowVersion;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
