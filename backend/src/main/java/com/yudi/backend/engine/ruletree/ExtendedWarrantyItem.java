package com.yudi.backend.engine.ruletree;

import java.time.LocalDate;
import java.util.List;

/**
 * 用户登记延保记录纯 record。
 *
 * @param id                延保记录 ID
 * @param coverageScope     覆盖范围 (WHOLE / COMPONENT)
 * @param coveredComponents 覆盖部件列表
 * @param effectiveEndDate  生效结束日
 * @param periodMonths      保障月数
 * @param status            状态 (ACTIVE / EXPIRED / VOID)
 */
public record ExtendedWarrantyItem(
        Long id,
        String coverageScope,
        List<String> coveredComponents,
        LocalDate effectiveEndDate,
        Integer periodMonths,
        String status
) {
    public boolean isActiveOn(LocalDate reportDate) {
        if (!"ACTIVE".equalsIgnoreCase(status)) {
            return false;
        }
        if (effectiveEndDate != null && reportDate != null && reportDate.isAfter(effectiveEndDate)) {
            return false;
        }
        return true;
    }

    public boolean coversComponent(String faultComponent) {
        if ("WHOLE".equalsIgnoreCase(coverageScope)) {
            return true;
        }
        if (coveredComponents != null && faultComponent != null) {
            return coveredComponents.contains(faultComponent);
        }
        return false;
    }
}
