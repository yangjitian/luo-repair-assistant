package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 商品核心部件实体，对应 asset_component 表。
 */
@Data
@TableName("asset_component")
public class AssetComponent {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 所属商品档案 ID */
    private Long assetId;

    /** 部件类型编码：WHOLE / MAINBOARD / PANEL / BATTERY / ADAPTER / CHARGING_CASE / EARBUD_UNIT */
    private String componentType;

    /** 部件名称，如「屏幕」 */
    private String componentName;

    /** 规格备注，如「120Hz 高刷屏」 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String specNote;

    /** 用户手填保修月数（1-600），与 customExpiryDate 互斥 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private Integer warrantyMonths;

    /** 用户手填部件到期日，与 warrantyMonths 互斥 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDate customExpiryDate;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
