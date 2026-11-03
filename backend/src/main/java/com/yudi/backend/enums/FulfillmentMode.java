package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 履约方式：REPLACE 换新 / REPAIR 维修 / ONSITE 上门。
 */
@Getter
public enum FulfillmentMode {

    REPLACE("换新"),
    REPAIR("维修"),
    ONSITE("上门");

    private final String description;

    FulfillmentMode(String description) {
        this.description = description;
    }
}
