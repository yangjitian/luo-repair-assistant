package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 品牌别名归一化映射实体。
 */
@Data
@TableName("brand_alias")
public class BrandAlias {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 规范品牌名 */
    private String canonicalName;

    /** 规范化后的别名字段（唯一，经 NFKC/小写/去空白标点） */
    private String aliasNorm;

    /** 是否启用 */
    private Boolean enabled;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
