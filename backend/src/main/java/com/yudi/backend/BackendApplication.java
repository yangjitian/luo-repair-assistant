package com.yudi.backend;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

import java.time.ZoneId;
import java.util.TimeZone;

/**
 * 应用入口。
 *
 * <p>启动前把 JVM 默认时区固定为 Asia/Shanghai：RULES.md §3.3 要求「时间为东八区墙钟时间」，
 * {@code LocalDateTime.now()} 依赖 JVM 默认时区，而数据库列是 TIMESTAMP（不带时区），
 * 两者必须同源，否则换台机器写入的 created_at 会差几个小时。
 */
@SpringBootApplication
@MapperScan("com.yudi.backend.mapper")
@ConfigurationPropertiesScan
public class BackendApplication {

    public static void main(String[] args) {
        TimeZone.setDefault(TimeZone.getTimeZone(ZoneId.of("Asia/Shanghai")));
        SpringApplication.run(BackendApplication.class, args);
    }

}
