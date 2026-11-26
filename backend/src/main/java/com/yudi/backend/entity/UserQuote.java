package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 用户自填维修报价实体。
 */
@Data
@TableName("user_quote")
public class UserQuote {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联的核验记录 ID */
    private Long recordId;

    /** 归属用户 ID */
    private Long userId;

    /** 报价来源类型：OFFICIAL / THIRD_PARTY / OTHER */
    private String sourceType;

    /** 报价金额（元） */
    private BigDecimal amount;

    /** 报价获取日期 */
    private LocalDate quotedOn;

    /** 备注说明（可清空） */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String note;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
