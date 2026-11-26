package com.yudi.backend.config;

import com.baomidou.mybatisplus.core.handlers.MetaObjectHandler;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.OptimisticLockerInnerInterceptor;
import org.apache.ibatis.reflection.MetaObject;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.yudi.backend.util.TimeUtils;

import java.time.LocalDateTime;

/**
 * MyBatis-Plus 全局配置。
 */
@Configuration
public class MybatisPlusConfig {

    @Bean
    public MybatisPlusInterceptor mybatisPlusInterceptor() {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new OptimisticLockerInnerInterceptor());
        return interceptor;
    }

    @Bean
    public MetaObjectHandler auditFieldMetaObjectHandler() {
        return new AuditFieldMetaObjectHandler();
    }

    /**
     * created_at / updated_at 自动填充。
     *
     * <p>时间取 {@code LocalDateTime.now()}，JVM 时区已在启动时固定为 Asia/Shanghai；
     * DB 侧同名列也有 DEFAULT，两处都兜底，但以代码写入值为准。
     */
    static class AuditFieldMetaObjectHandler implements MetaObjectHandler {

        private static final String CREATED_AT = "createdAt";

        private static final String UPDATED_AT = "updatedAt";

        @Override
        public void insertFill(MetaObject metaObject) {
            LocalDateTime now = TimeUtils.now();
            strictInsertFill(metaObject, CREATED_AT, LocalDateTime.class, now);
            strictInsertFill(metaObject, UPDATED_AT, LocalDateTime.class, now);
        }

        @Override
        public void updateFill(MetaObject metaObject) {
            strictUpdateFill(metaObject, UPDATED_AT, LocalDateTime.class, TimeUtils.now());
        }
    }
}
