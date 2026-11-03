package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 延保记录实体，对应 asset_extended_warranty 表。
 */
@Data
@TableName("asset_extended_warranty")
public class AssetExtendedWarranty {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 所属商品档案 ID */
    private Long assetId;

    /** 延保服务提供方，如「官方延保服务」 */
    private String provider;

    /** 延保单号/保单号 */
    private String policyNo;

    /** 延保起算日 */
    private LocalDate startDate;

    /** 延保到期日 */
    private LocalDate endDate;

    /** 延保购买金额（元） */
    private BigDecimal amount;

    /** 备注说明 */
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
