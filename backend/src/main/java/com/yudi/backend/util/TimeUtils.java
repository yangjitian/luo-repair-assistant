package com.yudi.backend.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * 业务全局时间与时区工具类。
 * <p>
 * JVM 与数据库时区固定为 Asia/Shanghai。
 * 业务服务统一使用本类获取系统当前日期与时间，避免直接调用裸 {@link LocalDate#now()}
 * 导致在未显式设置时区的测试、容器或海外部署环境下产生跨日误判。
 */
public final class TimeUtils {

    public static final ZoneId ZONE_SHANGHAI = ZoneId.of("Asia/Shanghai");

    private TimeUtils() {
    }

    /**
     * 获取东八区（Asia/Shanghai）当前日期。
     */
    public static LocalDate today() {
        return LocalDate.now(ZONE_SHANGHAI);
    }

    /**
     * 获取东八区（Asia/Shanghai）当前时间。
     */
    public static LocalDateTime now() {
        return LocalDateTime.now(ZONE_SHANGHAI);
    }
}
