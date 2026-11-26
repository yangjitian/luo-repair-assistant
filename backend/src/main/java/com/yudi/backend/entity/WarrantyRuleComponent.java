package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 规则下的部件级保修期限实体。
 */
@Data
@TableName("warranty_rule_component")
public class WarrantyRuleComponent {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long ruleId;

    private String componentType;

    private Integer warrantyMonths;

    private String periodUnit;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String startDateHint;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
