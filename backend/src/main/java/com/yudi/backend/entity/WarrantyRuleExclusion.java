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
 * 规则下的免责排除条件实体。
 */
@Data
@TableName("warranty_rule_exclusion")
public class WarrantyRuleExclusion {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long ruleId;

    private String exclusionCode;

    private String exclusionLabel;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String hintText;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String clauseRef;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
