package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yudi.backend.handler.JsonbNumberListTypeHandler;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 机型档案实体，对应 phone_model 表。
 */
@Data
@TableName(value = "phone_model", autoResultMap = true)
public class PhoneModel {

    /** 机型唯一标识，如 vivo_iqoo13、apple_iphone16pro */
    @TableId
    private String modelId;

    /** 所属品牌标识：apple / huawei / xiaomi / oppo / vivo / honor 或自定义品牌 */
    private String brand;

    /** 归属服务主体品牌，逻辑关联 brand_policy.brand */
    private String serviceBrand;

    /** 子品牌归属：vivo/iQOO, OPPO/一加/realme, Apple, Xiaomi/Redmi, 荣耀, 华为 */
    private String subBrand;

    /** 产品系列，如 iQOO 数字、Find、Mate、数字系列 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String series;

    /** 机型商业全称，如 iQOO 13、iPhone 16 Pro */
    private String modelName;

    /** 国内官方正式发布日期 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDate releaseDate;

    /** 上市指导价（元） */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal launchPrice;

    /** 二手参考残值（元） */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private BigDecimal resaleValue;

    /** 二手参考残值区间 [min, max] */
    @TableField(value = "resale_value_range", typeHandler = JsonbNumberListTypeHandler.class)
    private List<BigDecimal> resaleValueRange;

    /** 机身形态：bar / foldable */
    private String formFactor;

    /** 大版本系统更新支持状态：TRUE 支持 / FALSE 已停更 */
    private Boolean osSupported;

    /** 是否折叠屏：TRUE 折叠屏 / FALSE 直板机 */
    private Boolean isFoldable;

    /** 置信度/重要等级：P0 / P1 / P2 */
    private String tier;

    /** 管理员是否已核实 */
    private Boolean verified;

    /** 上架状态：ACTIVE / INACTIVE */
    private String status;

    /** 来源链接 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String sourceUrl;

    /** 抓取或核验日期 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDate queriedDate;

    /** 检索别名（小写逗号分隔，如 16p,iphone16pro,苹果16pro） */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String aliases;

    /** 逻辑删除标记：0 正常 / 1 已删除 */
    @TableLogic
    private Integer isDeleted;

    private Long updatedBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
