package com.yudi.backend.demo;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * 验证 DemoAccountInitTest 必须被标记为 @Tag("integration")，
 * 避免在离线构建中被 Surefire 误拉起并执行数据库 DML。
 */
class DemoAccountInitTagTest {

    @Test
    @DisplayName("DemoAccountInitTest 必须打 @Tag('integration') 标签以防离线构建触发 DML")
    void demoAccountInitTest_mustHaveIntegrationTag() {
        Tag tag = DemoAccountInitTest.class.getAnnotation(Tag.class);
        assertNotNull(tag, "DemoAccountInitTest 缺失 @Tag 标签");
        assertEquals("integration", tag.value(), "DemoAccountInitTest 标签必须为 'integration'");
    }
}
