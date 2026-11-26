package com.yudi.backend.engine.funnel;

import com.yudi.backend.engine.resale.ReplaceEvaluation;
import com.yudi.backend.engine.resale.ResaleAssessment;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 新三级漏斗核验引擎最终综合评定结果。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FunnelResult {

    /** 漏斗版本标识，固定 V2_FUNNEL */
    private String decisionFunnelVersion;

    /** 整机综合判定结论（如 STATUTORY_FREE / COMMERCIAL_CLAIM / RECOMMEND_REPAIR / RECOMMEND_REPLACE / INFO_CONFLICT） */
    private String overallVerdict;

    /** 整机行动总建议（如“优先走官方召回免费修屏幕，电池自费官方换新”） */
    private String overallAdvice;

    /** 一句话核心理由 */
    private String coreReason;

    /** 数据来源与置信度等级：LOCAL_RULE 本地规则核验 / NETWORK_REF 网络参考数据 / FALLBACK_RULE 通用规则兜底 */
    private String dataSourceGrade;

    /** 实际采用的起算日 */
    private LocalDate calcStartDate;

    /** 实际生效的保修到期日 */
    private LocalDate calcExpDate;

    /** 采用的保修月数 */
    private Integer appliedWarrantyMonths;

    /** 期限来源：RULE / USER / DEFAULT */
    private String warrantySource;

    /** 最终综合判定级别：0 拦截 / 1 法定与召回 / 2 商业保障 / 3 自费决策 */
    private Integer verdictLevel;

    /** 综合判定结论状态字符串 */
    private String verdictStatus;

    /** 主原因码 */
    private String primaryReasonCode;

    /** 逐项故障处置清单 */
    private List<FaultItemDisposition> itemDispositions;

    /** 汇总后的预维修官方估价（元，Tier1=0，Tier2=自付额，Tier3=按部件去重+一次最高工时） */
    private BigDecimal estimatedOfficialRepairFee;

    /** 机型残值与物损折减评估结果 */
    private ResaleAssessment resaleAssessment;

    /** 换新推荐评估结果 */
    private ReplaceEvaluation replaceEvaluation;

    /** 命中的官方特例召回公告链接（如有） */
    private String recallAnnouncementUrl;

    /** 证据快照包 */
    private Map<String, Object> evidencePackage;

    /** 下一步引导动作 */
    private Map<String, Object> nextAction;
}
