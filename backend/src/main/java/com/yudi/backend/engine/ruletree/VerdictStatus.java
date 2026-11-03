package com.yudi.backend.engine.ruletree;

/**
 * 六级判定结论状态枚举。
 * 严格与 RULES.md §5.4 及数据库 ck_verify_record_level_status 一致。
 */
public enum VerdictStatus {
    PRELIM_ELIGIBLE,
    PRELIM_INELIGIBLE,
    INSUFFICIENT_INFO,
    MANUAL_VERIFY
}
