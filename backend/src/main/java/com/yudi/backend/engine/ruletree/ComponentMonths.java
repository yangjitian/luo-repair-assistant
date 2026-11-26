package com.yudi.backend.engine.ruletree;

import com.yudi.backend.enums.ComponentType;
import com.yudi.backend.enums.PeriodUnit;

/**
 * 规则快照中的部件保修期限定义。
 */
public record ComponentMonths(
        ComponentType componentType,
        Integer warrantyMonths,
        PeriodUnit periodUnit,
        String startDateHint
) {
    /**
     * 兼容既有 2 参数便捷构造（默认为月单位）
     */
    public ComponentMonths(ComponentType componentType, Integer warrantyMonths) {
        this(componentType, warrantyMonths, PeriodUnit.MONTH, null);
    }
}
