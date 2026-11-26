package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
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

    /** 品类编码，如 PHONE / LAPTOP，服务层校验 category_dict */
    private String categoryCode;

    /** 品牌名称，如「小米」 */
    private String brandName;

    /** 子品牌，如「Redmi」「iQOO」「一加」「realme」 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String subBrand;

    /** 关联机型库 ID，对应 phone_model.model_id */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String modelId;

    /** 系列名称，如「数字系列」 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String seriesName;

    /** 精确型号，如「14 Pro」 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String modelExact;

    /** 序列号掩码，如 3872****91，仅存掩码 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String serialNoMask;

    /** 购买渠道：OFFICIAL / AUTH_STORE / THIRD_PARTY / OVERSEAS / SECOND_HAND */
    private String purchaseChannel;

    /** 购买日期 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDate purchaseDate;

    /** 签收日期 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDate receiveDate;

    /** 开票日期 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDate invoiceDate;

    /** 实付金额（元） */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal paidAmount;

    /** 同类新品当前参考价（元） */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal currentRefPrice;

    /** 服务状态：NORMAL / FAULTY / INQUIRING / SOLD / SCRAPPED */
    private String serviceStatus;

    /** 销售地区：CN_MAINLAND / CN_HK / CN_MO / CN_TW / OVERSEAS / UNKNOWN (NOT NULL，非空字段) */
    private String salesRegion;

    /** 激活日期，用户可清空 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDate activationDate;

    /** 购买凭证类型：INVOICE / RECEIVE / ACTIVATION / PURCHASE / ORDER / WARRANTY_CARD / NONE */
    private String proofType;

    /** 手填凭证号，VO 只返回掩码，用户可清空 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String proofRef;

    /** 档案来源类型：NEW / SECOND_HAND / REFURBISHED */
    private String sourceType;

    /** 维修史：FALSE 无私拆（默认）/ TRUE 有私拆或第三方维修 */
    private Boolean unauthorizedRepair;

    /** 备注说明 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String remark;

    /** 逻辑删除标记：0 未删除 / 1 已删除 */
    @TableLogic
    private Integer isDeleted;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
