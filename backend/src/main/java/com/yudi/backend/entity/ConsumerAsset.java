package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 个人消费品数字档案主表实体，对应 consumer_asset 表。
 */
@Data
@TableName("consumer_asset")
public class ConsumerAsset {

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /** 归属用户 ID */
    private Long userId;

    /** 品类编码，如 PHONE / LAPTOP */
    private String categoryCode;

    /** 品牌名称，如「小米」 */
    private String brandName;

    /** 系列名称，如「数字系列」 */
    private String seriesName;

    /** 精确型号，如「14 Pro」 */
    private String modelExact;

    /** 序列号掩码，如 3872****91，仅存掩码 */
    private String serialNoMask;

    /** 购买渠道：OFFICIAL / AUTH_STORE / THIRD_PARTY / OVERSEAS / SECOND_HAND */
    private String purchaseChannel;

    /** 购买日期 */
    private LocalDate purchaseDate;

    /** 签收日期 */
    private LocalDate receiveDate;

    /** 开票日期 */
    private LocalDate invoiceDate;

    /** 实付金额（元） */
    private BigDecimal paidAmount;

    /** 同类新品当前参考价（元） */
    private BigDecimal currentRefPrice;

    /** 服务状态：NORMAL / FAULTY / INQUIRING / SOLD / SCRAPPED */
    private String serviceStatus;

    /** 备注说明 */
    private String remark;

    /** 逻辑删除标记：0 未删除 / 1 已删除 */
    @TableLogic
    private Integer isDeleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
