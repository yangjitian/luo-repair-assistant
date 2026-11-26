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
 * 品牌官方保外参考价目实体。
 */
@Data
@TableName("brand_service_price")
public class BrandServicePrice {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long channelId;

    private String serviceItemName;

    private String componentType;

    private BigDecimal referencePrice;

    private String priceNote;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String sourceUrl;

    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDate verifiedOn;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
