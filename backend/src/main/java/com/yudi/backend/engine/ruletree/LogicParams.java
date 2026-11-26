package com.yudi.backend.engine.ruletree;

/**
 * 纯函数引擎业务逻辑参数 record。
 * 由外部读取后组装传入引擎，引擎不依赖外部框架配置类。
 */
public record LogicParams(
        int excerptMaxChars,
        int reviewCycleDays,
        int exclusionSoftLimit,
        int dayUnitMax,
        int dateToleranceDays,
        int backfillValidDays,
        int debounceSeconds,
        int exclusionPrefillValidDays
) {
    public static LogicParams defaultParams() {
        return new LogicParams(500, 180, 10, 365, 3, 90, 10, 90);
    }
}
