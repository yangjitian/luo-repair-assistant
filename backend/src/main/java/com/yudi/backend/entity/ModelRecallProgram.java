package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yudi.backend.handler.JsonbListTypeHandler;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 官方特例召回与通病服务计划实体，对应 model_recall_program 表。
 */
@Data
@TableName(value = "model_recall_program", autoResultMap = true)
public class ModelRecallProgram {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属主品牌 */
    private String brand;

    /** 精确机型 ID（可选） */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String modelId;

    /** 机型匹配模式/名称（支持通配或关键词） */
    private String modelPattern;

    /** 适用机型清单 JSON 数组 */
    @TableField(value = "applicable_models", typeHandler = JsonbListTypeHandler.class)
    private List<String> applicableModels;

    /** 计划名称，如「iPhone 14 Plus 后置相机服务计划」 */
    private String programName;

    /** 涉及部件类型，与 ComponentType 对齐 */
    private String faultComponent;

    /** 故障特征或关键词匹配模式 */
    private String faultPattern;

    /** 故障现象关键词 JSON 数组 */
    @TableField(value = "symptom_keywords", typeHandler = JsonbListTypeHandler.class)
    private List<String> symptomKeywords;

    /** 免费延保天数上限（为空表示长期有效） */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer freeUntilDays;

    /** 官方受理条件说明 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String claimCondition;

    /** 官方公告链接 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String sourceUrl;

    /** 计划生效起始日 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDate effectiveStartDate;

    /** 计划截止日期（空表示长期有效） */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDate effectiveEndDate;

    /** 是否启用 */
    private Boolean enabled;

    private Long updatedBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
