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
 * 品类两级字典实体。
 */
@Data
@TableName("category_dict")
public class CategoryDict {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 品类编码（唯一），如 PHONE / LAPTOP */
    private String code;

    /** 品类显示名称 */
    private String name;

    /** 父品类编码（可空，可清空，无父类时为 NULL） */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String parentCode;

    /** 是否启用 */
    private Boolean enabled;

    /** 排序序号 */
    private Integer sortOrder;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
