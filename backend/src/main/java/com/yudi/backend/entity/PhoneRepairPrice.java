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
 * 机型维修价格明细实体，对应 phone_repair_price 表。
 */
@Data
@TableName("phone_repair_price")
public class PhoneRepairPrice {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联 phone_model.model_id */
    private String modelId;

    /** 标准化部件键：screen / battery / back_glass / motherboard / other_damage */
    private String partKey;

    /** 部件大类：屏幕 / 主板 / 电池 / 后盖 / 前置摄像头等 12 类 */
    private String partCategory;

    /** 备件细项名称，如 屏幕外层玻璃维修、屏幕总成（指导价） */
    private String partDetail;

    /** 官方正价（元），未列出或未核实时为空 */
    private BigDecimal priceCny;

    /** 官方活动优惠价（元），需严格小于 priceCny */
    private BigDecimal promoPrice;

    /** 优惠适用条件 */
    private String promoCondition;

    /** 主板/存储分档标签（BY_VARIANT 模式） */
    private String variantLabel;

    /** 报价模式：STANDARD / BY_VARIANT / OTHER_DAMAGE */
    private String pricingMode;

    /** 官方人工费（元） */
    private BigDecimal laborFee;

    /** 价格性质：官方保外 / 活动价 / 第三方参考 */
    private String priceType;

    /** 价格口径或活动说明 */
    private String priceNote;

    /** 来源链接 */
    private String sourceUrl;

    /** 来源类型：官方 / 第三方 / 网络参考 */
    private String sourceType;

    /** 查询日期 */
    private LocalDate queriedDate;

    /** 核验状态：已核实 / 官方未列出 / 未核实 */
    private String status;

    private Long updatedBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
