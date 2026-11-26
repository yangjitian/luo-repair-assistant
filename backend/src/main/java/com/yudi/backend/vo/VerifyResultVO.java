package com.yudi.backend.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 保修核验评定结果 VO。
 */
@Data
public class VerifyResultVO {

    private Long recordId;

    /** 关联的消费品档案 ID */
    private Long assetId;

    /** 漏斗引擎版本：V2_FUNNEL / V1_LEGACY */
    private String decisionFunnelVersion;

    /** 整机综合判定结论（如 STATUTORY_FREE / COMMERCIAL_CLAIM / RECOMMEND_REPAIR / RECOMMEND_REPLACE / INFO_CONFLICT） */
    private String overallVerdict;

    /** 整机行动总建议（如“优先走官方召回免费修屏幕，电池自费官方换新”） */
    private String overallAdvice;

    /** 一句话核心理由 */
    private String coreReason;

    /** 数据来源与置信度等级：LOCAL_RULE / NETWORK_REF / FALLBACK_RULE */
    private String dataSourceGrade;

    /** 逐项故障处置清单（多故障支持） */
    private List<FaultItemDispositionVO> faultDispositions;

    /** 汇总后的预维修官方估价（元） */
    private BigDecimal estimatedOfficialRepairFee;

    /** 机型残值与物损折减评估快照 */
    private ResaleAssessmentVO resaleAssessment;

    /** 预修官方估价 / 完好基线残值比例 */
    private BigDecimal repairToIntactRatio;

    /** 预修官方估价 / 物损折减后当前残值比例 */
    private BigDecimal repairToCurrentRatio;

    /** 换新推荐等级：NONE / CONSIDER / STRONG_RECOMMEND */
    private String replaceRecommendation;

    /** 一句话换新算账理由 */
    private String replaceReason;

    /** 考虑换新阈值（默认 0.35） */
    private BigDecimal replaceConsiderRatio;

    /** 强烈建议换新阈值（默认 0.50） */
    private BigDecimal replaceRecommendRatio;

    /** 官方服务直达外链（由品牌政策配置驱动） */
    private OfficialServiceLinksVO officialServiceLinks;

    private Integer verdictLevel;

    private String verdictStatus;

    private String ruleCode;

    private Integer ruleVersionNo;

    private Long matchedRuleId;

    private List<String> matchedRuleIds;

    private String primaryReasonCode;

    private List<String> reasonCodes;

    private String evidenceGrade;

    private LocalDate calcStartDate;

    private LocalDate calcExpDate;

    private Integer appliedWarrantyMonths;

    private String warrantySource;

    private LocalDate reportDate;

    private String assetBrandSnapshot;

    private String assetModelSnapshot;

    private Map<String, Object> evidencePackage;

    private Map<String, Object> nextAction;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;
}
