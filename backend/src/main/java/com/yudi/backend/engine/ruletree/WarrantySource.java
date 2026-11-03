package com.yudi.backend.engine.ruletree;

/**
 * 最终生效保修期限的数据来源：RULE（规则默认/回退整机）或 USER（用户在档案中手填）。
 */
public enum WarrantySource {
    RULE,
    USER
}
