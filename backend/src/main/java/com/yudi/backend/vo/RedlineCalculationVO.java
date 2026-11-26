package com.yudi.backend.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

/**
 * 经济性红线计算结果视图对象。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RedlineCalculationVO {

    /** 计算记录 ID（对应 redline_calculation.id） */
    private Long id;

    /** 关联的核验记录 ID */
    private Long recordId;

    /** 所选维修项目名称 */
    private String serviceItemName;

    /** 维修参考价（分子） */
    private BigDecimal referencePrice;

    /** 同款新品参考价（分母，可空） */
    private BigDecimal newPrice;

    /** 购买价（仅对照展示，不设报警阈值） */
    private BigDecimal paidAmount;

    /** 维修/新品价比值（四位小数） */
    private BigDecimal ratio;

    /** 参考线阈值（如 0.65） */
    private BigDecimal threshold;

    /** 相对参考线关系：ABOVE / BELOW / EQUAL */
    private String relation;

    /** 相对关系中文描述 */
    private String relationDesc;

    /** 是否建议换新（严格大于阈值时为 true） */
    private Boolean suggestReplace;

    /** 价格来源等级：OFFICIAL_VERIFIED / LIBRARY_ONLY */
    private String priceSourceGrade;

    /** 价格来源等级描述 */
    private String priceSourceGradeDesc;

    /** 价目来源链接（可空） */
    private String priceSourceUrl;

    /** 价目核验日期（可空） */
    private LocalDate priceVerifiedOn;

    /** 入口来源：DEFAULT / SELF_PAID_CONFIRMED */
    private String entrySource;

    /** 入口来源描述 */
    private String entrySourceDesc;

    /** 本次计算时间 */
    private LocalDateTime calculatedAt;

    /** 分母新品参考价是否未经系统核实（固定为 true） */
    private Boolean newPriceUnverified;

    /** 固定免责说明句 */
    private String disclaimer;

    /** 首次计算时间（聚合 MIN） */
    private LocalDateTime firstCalculatedAt;

    /** 最近计算时间（聚合 MAX） */
    private LocalDateTime latestCalculatedAt;

    /** 累计计算次数（聚合 COUNT） */
    private Integer calculationCount;

    /** 是否成功执行了红线计算（缺新品价时为 false） */
    private Boolean evaluated;

    /** 计算状态原因码（OK / MISSING_NEW_PRICE） */
    private String reason;
}
