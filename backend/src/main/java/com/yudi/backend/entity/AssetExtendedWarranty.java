package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yudi.backend.handler.JsonbListTypeHandler;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 延保与附加保障记录实体，对应 asset_extended_warranty 表。
 */
@Data
@TableName(value = "asset_extended_warranty", autoResultMap = true)
public class AssetExtendedWarranty {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 所属商品档案 ID */
    private Long assetId;

    /** 延保服务提供方，如「官方延保服务」 */
    private String provider;

    /** 延保单号/保单号 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String policyNo;

    /** 保障类型：EXTENDED 官方延保 / SCREEN 碎屏险 / ACCIDENTAL 意外保 / CARE 官方综合全保 */
    private String warrantyType;

    /** 延保起算日 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDate startDate;

    /** 延保到期日 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDate endDate;

    /** 延保购买金额（元） */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal amount;

    /** 自付服务费/免赔额（元），如荣耀碎屏宝 98 元、华为 Care+ 168 元 */
    private BigDecimal deductibleAmount;

    /** 总保障理赔次数上限 */
    private Integer claimLimitCount;

    /** 剩余可用理赔次数 */
    private Integer claimRemainingCount;

    /** 延保覆盖范围：WHOLE / COMPONENTS / UNKNOWN */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String coverageScope;

    /** 延保覆盖的具体部件列表 JSONB 数组 */
    @TableField(value = "covered_components", typeHandler = JsonbListTypeHandler.class, updateStrategy = FieldStrategy.ALWAYS)
    private List<String> coveredComponents;

    /** 备注说明 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
