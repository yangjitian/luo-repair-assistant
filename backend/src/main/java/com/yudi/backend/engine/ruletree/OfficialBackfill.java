package com.yudi.backend.engine.ruletree;

import java.time.LocalDate;

/**
 * 官方数据回填插槽纯 record。
 *
 * @param recordId      回填记录 ID
 * @param checkSource   回填来源（OFFICIAL_QUERY_PAGE / OFFICIAL_SERVICE_CALL / RECEIPT）
 * @param resultStatus  核实结果状态（COVERED / EXPIRED / NOT_FOUND / OTHER）
 * @param expireDate    官方查询到的到期日（选填）
 * @param inWarranty    官方查询显示是否在保（便捷布尔，由 resultStatus 推导或显式传入）
 * @param coverageScope 回填范围（承载 official_check_record.scope_component 原值）
 * @param checkDate     核查日期（checkedOn，不晚于今天）
 * @param isValid       是否在有效期内且与当前资产输入匹配
 * @param invalidReason 失效原因结构化说明（有效时为 null）
 */
public record OfficialBackfill(
        Long recordId,
        String checkSource,
        String resultStatus,
        LocalDate expireDate,
        Boolean inWarranty,
        String coverageScope,
        LocalDate checkDate,
        boolean isValid,
        String invalidReason
) {
    /**
     * 6 参便捷构造函数（保留以兼容历史构造与测试夹具）。
     */
    public OfficialBackfill(
            String checkSource,
            LocalDate expireDate,
            Boolean inWarranty,
            String coverageScope,
            LocalDate checkDate,
            boolean isValid
    ) {
        this(null, checkSource, inWarranty == null ? null : (inWarranty ? "COVERED" : "EXPIRED"),
                expireDate, inWarranty, coverageScope, checkDate, isValid, null);
    }

    /**
     * 别名方法，提供符合官方核验命名的到期日访问。
     */
    public LocalDate officialExpiryDate() {
        return expireDate;
    }

    /**
     * 别名方法，提供符合官方核验命名的核对日期访问。
     */
    public LocalDate checkedOn() {
        return checkDate;
    }
}
