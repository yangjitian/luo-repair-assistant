package com.yudi.backend.engine.funnel;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 附加保障与商业险输入参数。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class WarrantyParam {

    private Long id;

    private String provider;

    /** 保障类型：EXTENDED 官方延保 / SCREEN 碎屏险 / ACCIDENTAL 意外保 / CARE 综合全保 */
    private String warrantyType;

    private LocalDate startDate;

    private LocalDate endDate;

    /** 自付服务费/免赔额（元） */
    private BigDecimal deductibleAmount;

    /** 剩余可用理赔次数 */
    private Integer claimRemainingCount;

    /** 覆盖范围：WHOLE / COMPONENTS */
    private String coverageScope;

    /** 覆盖的具体部件编码列表 */
    private List<String> coveredComponents;
}
