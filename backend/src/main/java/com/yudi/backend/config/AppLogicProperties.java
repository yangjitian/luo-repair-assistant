package com.yudi.backend.config;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.validation.annotation.Validated;

/**
 * 业务治理参数配置类。
 * 集中配置校验阈值与治理参数，缺失或越界则启动校验失败。
 */
@Data
@Component
@Validated
@ConfigurationProperties(prefix = "app.logic")
public class AppLogicProperties {

    /**
     * 规则摘录最大字符数（默认 500）
     */
    @NotNull(message = "app.logic.excerpt-max-chars 不能为空")
    @Min(value = 1, message = "app.logic.excerpt-max-chars 必须大于 0")
    @Max(value = 5000, message = "app.logic.excerpt-max-chars 不能超过 5000")
    private Integer excerptMaxChars = 500;

    /**
     * 规则复核周期天数（默认 180）
     */
    @NotNull(message = "app.logic.review-cycle-days 不能为空")
    @Min(value = 1, message = "app.logic.review-cycle-days 必须大于 0")
    @Max(value = 730, message = "app.logic.review-cycle-days 不能超过 730")
    private Integer reviewCycleDays = 180;

    /**
     * 排除项数量软上限（默认 10）
     */
    @NotNull(message = "app.logic.exclusion-soft-limit 不能为空")
    @Min(value = 1, message = "app.logic.exclusion-soft-limit 必须大于 0")
    @Max(value = 100, message = "app.logic.exclusion-soft-limit 不能超过 100")
    private Integer exclusionSoftLimit = 10;

    /**
     * 宽限期/天数单位最大值（默认 365）
     */
    @NotNull(message = "app.logic.day-unit-max 不能为空")
    @Min(value = 1, message = "app.logic.day-unit-max 必须大于 0")
    @Max(value = 3650, message = "app.logic.day-unit-max 不能超过 3650")
    private Integer dayUnitMax = 365;

    /**
     * 日期比较容差天数（默认 3 天）
     */
    @NotNull(message = "app.logic.date-tolerance-days 不能为空")
    @Min(value = 0, message = "app.logic.date-tolerance-days 不能小于 0")
    @Max(value = 30, message = "app.logic.date-tolerance-days 不能超过 30")
    private Integer dateToleranceDays = 3;

    /**
     * 回填结果有效期天数（默认 90 天）
     */
    @NotNull(message = "app.logic.backfill-valid-days 不能为空")
    @Min(value = 1, message = "app.logic.backfill-valid-days 必须大于 0")
    @Max(value = 365, message = "app.logic.backfill-valid-days 不能超过 365")
    private Integer backfillValidDays = 90;

    /**
     * 防连点去重秒数（默认 10 秒）
     */
    @NotNull(message = "app.logic.debounce-seconds 不能为空")
    @Min(value = 1, message = "app.logic.debounce-seconds 必须大于 0")
    @Max(value = 60, message = "app.logic.debounce-seconds 不能超过 60")
    private Integer debounceSeconds = 10;

    /**
     * 排除项预填有效期天数（默认 90 天）
     */
    @NotNull(message = "app.logic.exclusion-prefill-valid-days 不能为空")
    @Min(value = 1, message = "app.logic.exclusion-prefill-valid-days 必须大于 0")
    @Max(value = 365, message = "app.logic.exclusion-prefill-valid-days 不能超过 365")
    private Integer exclusionPrefillValidDays = 90;

    /**
     * 单记录最大报价条数（默认 5 条）
     */
    @NotNull(message = "app.logic.quote-max-count 不能为空")
    @Min(value = 1, message = "app.logic.quote-max-count 必须大于 0")
    @Max(value = 50, message = "app.logic.quote-max-count 不能超过 50")
    private Integer quoteMaxCount = 5;

    /**
     * 报价有效期天数（默认 30 天）
     */
    @NotNull(message = "app.logic.quote-valid-days 不能为空")
    @Min(value = 1, message = "app.logic.quote-valid-days 必须大于 0")
    @Max(value = 365, message = "app.logic.quote-valid-days 不能超过 365")
    private Integer quoteValidDays = 30;
}
