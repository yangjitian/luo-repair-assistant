package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 官方渠道核实结果状态枚举（official_check_record.result_status）。
 * 对应 SQL CHECK: ('COVERED', 'EXPIRED', 'NOT_FOUND', 'OTHER')
 */
@Getter
public enum OfficialCheckResultStatus {

    COVERED("官方显示在保"),
    EXPIRED("官方显示过保"),
    NOT_FOUND("官方未查到信息"),
    OTHER("其他核验结果");

    private final String description;

    OfficialCheckResultStatus(String description) {
        this.description = description;
    }
}
