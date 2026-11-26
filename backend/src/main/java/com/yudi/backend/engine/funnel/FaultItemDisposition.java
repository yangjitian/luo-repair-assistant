package com.yudi.backend.engine.funnel;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 单项故障走完三级漏斗后的判定结果与处置方案。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FaultItemDisposition {

    /** 故障编码 */
    private String faultCode;

    /** 故障名称 */
    private String faultName;

    /** 故障分组 */
    private String faultGroup;

    /** 部件类型（PANEL, BATTERY, MAINBOARD 等） */
    private String componentType;

    /** 责任属性 */
    private String faultAttribution;

    /** 严重度 */
    private String severity;

    /** 命中层级：0 拦截需核验 / 1 法定三包与特例召回 / 2 商业保障理赔 / 3 自费性价比决策 */
    private Integer hitTier;

    /** 处置动作编码：RECALL_FREE / FREE_REPAIR / REPLACE / RETURN / INSPECT / COMMERCIAL_CLAIM / OFFICIAL_PAID / THIRD_PARTY / RECOMMEND_REPLACE / RECOMMEND_RECYCLE / NEED_OFFLINE_QUOTE / INFO_CONFLICT */
    private String verdictAction;

    /** 处置动作中文名，如「官方免费召回维修」 */
    private String actionName;

    /** 处置动作描述 */
    private String actionDesc;

    /** 官方备件参考价 */
    private BigDecimal officialPartPrice;

    /** 官方人工费 */
    private BigDecimal officialLaborFee;

    /** 官方维修指导总价（备件+人工） */
    private BigDecimal officialTotalFee;

    /** 第三方参考预估费用 */
    private BigDecimal thirdPartyEstFee;

    /** 商业险自付服务费（免赔额） */
    private BigDecimal insuranceDeductible;

    /** 建议支出的参考费用（0 表示免费） */
    private BigDecimal finalRefFee;

    /** 核心判定依据与处置建议摘要 */
    private String reasonSummary;

    /** 排序号 */
    private Integer sortOrder;

    /** 命中官方召回时的公告链接（可选） */
    private String recallAnnouncementUrl;
}
