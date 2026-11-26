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
 * 核验单项故障判定明细实体，对应 verify_record_fault_item 表。
 */
@Data
@TableName("verify_record_fault_item")
public class VerifyRecordFaultItem {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 关联主核验记录 ID */
    private Long recordId;

    /** 故障标准编码（若自定义则为 FAULT_CUSTOM_OTHER） */
    private String faultCode;

    /** 故障名称或自定义描述 */
    private String faultName;

    /** 故障分组 */
    private String faultGroup;

    /** 物理部件类型编码（ComponentType） */
    private String componentType;

    /** 责任属性：NON_HUMAN / HUMAN_DAMAGE / PENDING / SOFTWARE */
    private String faultAttribution;

    /** 严重度：LOW / MEDIUM / HIGH */
    private String severity;

    /** 命中漏斗层级：0 拦截需核验 / 1 法定三包与特例召回 / 2 商业保障理赔 / 3 自费性价比决策 */
    private Integer hitTier;

    /** 单项处置动作：RECALL_FREE / FREE_REPAIR / REPLACE / RETURN / INSPECT / COMMERCIAL_CLAIM / OFFICIAL_PAID / THIRD_PARTY / RECOMMEND_REPLACE / RECOMMEND_RECYCLE / NEED_OFFLINE_QUOTE */
    private String verdictAction;

    /** 官方备件参考价 */
    private BigDecimal officialPartPrice;

    /** 官方人工费 */
    private BigDecimal officialLaborFee;

    /** 官方维修总指导价（备件+人工） */
    private BigDecimal officialTotalFee;

    /** 第三方参考预估费用 */
    private BigDecimal thirdPartyEstFee;

    /** 商业险自付服务费（免赔额） */
    private BigDecimal insuranceDeductible;

    /** 最终参考处置费用 */
    private BigDecimal finalRefFee;

    /** 单项依据与结论摘要 */
    private String reasonSummary;

    /** 排序号 */
    private Integer sortOrder;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;
}
