package com.yudi.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.math.BigDecimal;

/**
 * 经济性红线业务配置项。
 *
 * @param repairNewRatio 维修价占新品参考价换新建议阈值（RULES.md §5.6）
 */
@ConfigurationProperties(prefix = "app.redline")
public record AppRedlineProperties(BigDecimal repairNewRatio) {
}
