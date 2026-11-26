package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * 经济性红线独立计算只增表实体。
 */
@Data
@TableName("redline_calculation")
public class RedlineCalculation {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联的核验记录 ID */
    private Long recordId;

    /** 归属用户 ID */
    private Long userId;

    /** 维修参考价（分子） */
    private BigDecimal referencePrice;

    /** 新品参考价（分母，可空） */
    private BigDecimal newPrice;

    /** 维修/新品价比值（四位小数，可空） */
    private BigDecimal ratio;

    /** 参考线阈值（固定 0.65） */
    private BigDecimal threshold;

    /** 相对参考线关系：ABOVE / BELOW / EQUAL */
    private String relation;

    /** 价格来源等级：OFFICIAL_VERIFIED / LIBRARY_ONLY */
    private String priceSourceGrade;

    /** 入口来源：DEFAULT / SELF_PAID_CONFIRMED */
    private String entrySource;

    /** 计算执行时间 */
    private LocalDateTime calculatedAt;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
