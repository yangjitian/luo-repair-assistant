package com.yudi.backend.demo;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.sql.Timestamp;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertNotNull;

@Tag("integration")
@SpringBootTest
public class DemoAccountInitTest {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void initDemoAccounts() {
        assertNotNull(jdbcTemplate);
        String rawPassword = "Demo@123456";
        String encoded = passwordEncoder.encode(rawPassword);
        Timestamp now = Timestamp.from(Instant.now());

        // 1. dm_admin@example.com (ADMIN)
        upsertUser("dm_admin@example.com", encoded, "演示管理员", "13800000001", "ADMIN", "ACTIVE", now);

        // 2. dm_consumer_a@example.com (CONSUMER)
        upsertUser("dm_consumer_a@example.com", encoded, "演示消费者A", "13800000002", "CONSUMER", "ACTIVE", now);

        // 3. dm_consumer_b@example.com (CONSUMER)
        upsertUser("dm_consumer_b@example.com", encoded, "演示消费者B", "13800000003", "CONSUMER", "ACTIVE", now);

        // 4. dm_disabled@example.com (CONSUMER, DISABLED)
        upsertUser("dm_disabled@example.com", encoded, "演示停用用户", "13800000004", "CONSUMER", "DISABLED", now);

        // Explicitly ensure dm_disabled is DISABLED as required by task
        jdbcTemplate.update("UPDATE sys_user SET status = 'DISABLED' WHERE user_account = 'dm_disabled@example.com'");

        System.out.println("=== Demo Accounts Initialized Successfully ===");
    }

    private void upsertUser(String account, String hash, String displayName, String phone, String role, String status, Timestamp now) {
        String sql = "INSERT INTO sys_user (user_account, password_hash, display_name, phone, role, status, created_at, updated_at) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?) " +
                "ON CONFLICT (user_account) DO UPDATE SET " +
                "password_hash = EXCLUDED.password_hash, " +
                "display_name = EXCLUDED.display_name, " +
                "phone = EXCLUDED.phone, " +
                "role = EXCLUDED.role, " +
                "status = EXCLUDED.status, " +
                "updated_at = EXCLUDED.updated_at";
        jdbcTemplate.update(sql, account, hash, displayName, phone, role, status, now, now);
    }
}
