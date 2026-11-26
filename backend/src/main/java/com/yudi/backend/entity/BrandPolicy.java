package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yudi.backend.handler.JsonbListTypeHandler;
import com.yudi.backend.handler.JsonbObjectTypeHandler;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 品牌质保政策与官方服务通道实体，对应 brand_policy 表。
 */
@Data
@TableName(value = "brand_policy", autoResultMap = true)
public class BrandPolicy {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 标准品牌小写主键，如 huawei / apple / xiaomi */
    private String brand;

    /** 中文展示品牌名 */
    private String brandCn;

    /** 子品牌归并列表 */
    @TableField(value = "sub_brands", typeHandler = JsonbListTypeHandler.class)
    private List<String> subBrands;

    /** 整机基础质保天数，默认 365 */
    private Integer baseWarrantyDays;

    /** 保修起算优先规则：INVOICE_FIRST / ACTIVATION_FIRST / PURCHASE_DATE */
    private String warrantyStartRule;

    /** 是否支持无凭据核保 */
    private Boolean allowNoInvoice;

    /** 无凭据起算规则 */
    private String noInvoiceRule;

    /** 官方报价是否已包含人工费 */
    private Boolean laborIncluded;

    /** 分部件人工费配置 JSON（screen / battery / back_glass / motherboard） */
    @TableField(value = "labor_fee_by_part", typeHandler = JsonbObjectTypeHandler.class)
    private Map<String, Object> laborFeeByPart;

    /** 商业保障/Care+ 自付额规则 JSON */
    @TableField(value = "care_service_rules", typeHandler = JsonbObjectTypeHandler.class)
    private Map<String, Object> careServiceRules;

    /** 官方保修状态查询链接 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String warrantyQueryUrl;

    /** 官方服务中心网点链接 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String serviceCenterUrl;

    /** 官方备件公开报价查询链接 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String sparePartPriceUrl;

    /** 官方客服热线 */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String officialSupportPhone;

    /** 状态：ACTIVE / DISABLED */
    private String status;

    private Long updatedBy;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
