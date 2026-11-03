package com.yudi.backend.integration;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.fail;

/**
 * IT-1: 数据库表存在性集成测试。
 */
public class TableExistenceIT extends AbstractIntegrationTest {

    @Test
    @DisplayName("IT-1: 校验 public schema 下 10 张核心业务表完整存在")
    void testTableExistence() {
        List<String> expectedTables = List.of(
                "sys_user",
                "brand_service_channel",
                "brand_service_price",
                "consumer_asset",
                "asset_component",
                "asset_extended_warranty",
                "warranty_rule",
                "warranty_rule_component",
                "warranty_rule_exclusion",
                "warranty_verify_record"
        );

        List<String> actualTables = jdbcTemplate.queryForList(
                "SELECT table_name FROM information_schema.tables WHERE table_schema = 'public' AND table_type = 'BASE TABLE'",
                String.class
        );

        List<String> missing = expectedTables.stream()
                .filter(t -> !actualTables.contains(t))
                .toList();

        if (!missing.isEmpty()) {
            fail("数据库缺少表: " + missing + "，请先在目标库执行 backend/sql/init.sql");
        }
    }
}
