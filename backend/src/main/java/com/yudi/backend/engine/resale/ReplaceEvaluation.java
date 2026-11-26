package com.yudi.backend.engine.resale;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * 「预修官方估价 vs 机型残值」换新推荐评估结果。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReplaceEvaluation {

    /** 推荐等级：NONE / CONSIDER / STRONG_RECOMMEND */
    private String recommendationLevel;

    /** 是否属于建议换新（STRONG_RECOMMEND 时为 true） */
    private boolean suggestReplace;

    /** 预修官方估价占完好基线残值比例（0.7492 表示 74.9%） */
    private BigDecimal repairToIntactRatio;

    /** 预修官方估价占物损后当前残值比例 */
    private BigDecimal repairToCurrentRatio;

    /** 生效的「考虑换新」阈值 */
    private BigDecimal considerRatioThreshold;

    /** 生效的「强烈建议换新」阈值 */
    private BigDecimal recommendRatioThreshold;

    /** 一句话算账理由 */
    private String reason;
}
