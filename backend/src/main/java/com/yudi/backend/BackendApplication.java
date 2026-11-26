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
 * <p>启动前将 JVM 默认时区固定为 Asia/Shanghai，保证无时区 TIMESTAMP 时间一致。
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
