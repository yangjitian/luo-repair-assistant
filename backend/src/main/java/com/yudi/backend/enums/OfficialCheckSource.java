package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 官方渠道核实来源枚举（official_check_record.check_source）。
 * 对应 SQL CHECK: ('OFFICIAL_QUERY_PAGE', 'OFFICIAL_SERVICE_CALL', 'RECEIPT')
 */
@Getter
public enum OfficialCheckSource {

    OFFICIAL_QUERY_PAGE("官方保修查询网页"),
    OFFICIAL_SERVICE_CALL("官方客服热线电话"),
    RECEIPT("售后服务工单凭证");

    private final String description;

    OfficialCheckSource(String description) {
        this.description = description;
    }
}
