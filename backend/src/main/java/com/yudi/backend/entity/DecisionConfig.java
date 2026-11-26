package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yudi.backend.handler.JsonbObjectTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

/**
 * 决策与折旧参数配置实体，对应 decision_config 表。
 */
@Data
@TableName(value = "decision_config", autoResultMap = true)
public class DecisionConfig {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String configKey;

    private String configName;

    @TableField(value = "config_value", typeHandler = JsonbObjectTypeHandler.class)
    private Map<String, Object> configValue;

    private String description;

    private Long updatedBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
