package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.baomidou.mybatisplus.annotation.Version;
import com.yudi.backend.handler.JsonbListTypeHandler;
import com.yudi.backend.handler.JsonbObjectTypeHandler;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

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

    @TableField(value = "applicable_regions", typeHandler = JsonbListTypeHandler.class)
    private List<String> applicableRegions;

    private Integer authorityLevel;

    private LocalDate effectiveStartDate;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDate effectiveEndDate;

    @TableField(value = "start_date_priority", typeHandler = JsonbListTypeHandler.class)
    private List<String> startDatePriority;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String fulfillmentMode;

    /** 是否支持无凭证核保：TRUE 支持 / FALSE 拒保 */
    private Boolean allowNoInvoice;

    /** 无凭据起算规则：MANUFACTURE_DATE_PLUS_90_DAYS / RECEIPT_DATE / RELEASE_DATE */
    private String noInvoiceRule;

    /** 品牌基准保外人工费（元）：Apple 为 0，OPPO/vivo 50，小米 40，荣耀 80 */
    private BigDecimal defaultLaborFee;

    /** 官方 Care/碎屏险自付额与折叠屏差异化规则快照 JSONB */
    @TableField(value = "care_service_rules", typeHandler = JsonbObjectTypeHandler.class)
    private Map<String, Object> careServiceRules;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String sourceUrl;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String policySnapshotText;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String clauseRef;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDate verifiedOn;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Long verifiedBy;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDate nextReviewOn;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String evidenceNote;

    private String transferable;

    private String changeType;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String correctionNote;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String withdrawReasonType;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String withdrawNote;

    private Boolean isPublished;

    private LocalDateTime publishedAt;

    @Version
    private Integer rowVersion;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
