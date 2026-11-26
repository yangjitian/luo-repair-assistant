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
 * 用户端未命中机型队列表实体，对应 unmatched_model_queue 表。
 */
@Data
@TableName("unmatched_model_queue")
public class UnmatchedModelQueue {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String rawBrand;

    private String rawModel;

    private String normalizedKey;

    private Integer hitCount;

    private LocalDateTime lastQueriedAt;

    /** PENDING / ADDED / IGNORED */
    private String status;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String linkedModelId;

    private Long updatedBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
