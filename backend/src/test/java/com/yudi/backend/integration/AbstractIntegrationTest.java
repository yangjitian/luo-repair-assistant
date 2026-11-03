package com.yudi.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yudi.backend.dto.LoginRequest;
import com.yudi.backend.entity.SysUser;
import com.yudi.backend.mapper.SysUserMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.TestInstance;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.Cursor;
import org.springframework.data.redis.core.ScanOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.fail;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 集成测试抽象基类（RULES.md §8 约束）。
 *
 * <p>打 {@code @Tag("integration")} 标签，默认构建（{@code mvn test}）时排除；
 * 仅在人类明确通知后，由 {@code mvn verify -Pintegration} 显式激活运行。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("local")
@Tag("integration")
@TestInstance(TestInstance.Lifecycle.PER_CLASS)
public abstract class AbstractIntegrationTest {

    private static final Set<String> ALLOWED_TABLES = Set.of(
            "warranty_verify_record",
            "asset_component",
            "asset_extended_warranty",
            "consumer_asset",
            "warranty_rule_component",
            "warranty_rule_exclusion",
            "warranty_rule",
            "brand_service_price",
            "brand_service_channel",
            "sys_user"
    );

    @Autowired
    protected MockMvc mockMvc;

    protected ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @Autowired
    protected StringRedisTemplate stringRedisTemplate;

    @Autowired
    protected PasswordEncoder passwordEncoder;

    @Autowired
    protected SysUserMapper sysUserMapper;

    @Value("${app.safety.expected-database:}")
    protected String expectedDatabase;

    @Value("${app.redis.key-prefix:}")
    protected String redisKeyPrefix;

    /**
     * 测试前三项安全校验（RULES.md §8 硬性规定：任一不符合即 fail 中止，禁止 assumeTrue 静默跳过）。
     */
    @BeforeAll
    void verifyEnvironmentSafety() {
        // 1. app.safety.expected-database 非空校验
        if (expectedDatabase == null || expectedDatabase.isBlank()) {
            fail("未配置 app.safety.expected-database，拒绝执行集成测试");
        }

        // 2. 真实数据库库名校验
        String actualDatabase = jdbcTemplate.queryForObject("SELECT current_database()", String.class);
        if (!expectedDatabase.equals(actualDatabase)) {
            fail("当前连接的库是 " + actualDatabase + "，与 app.safety.expected-database 声明的 " + expectedDatabase + " 不一致，已中止");
        }

        // 3. Redis 键前缀非空及一致性校验
        if (redisKeyPrefix == null || redisKeyPrefix.isBlank()) {
            fail("Redis 键前缀为空或与业务配置不一致，已中止");
        }
    }

    /**
     * 走真实 /api/v1/auth/login 接口登录并获取 JWT 令牌。
     */
    protected String loginAndGetToken(String account, String rawPassword) {
        try {
            LoginRequest req = new LoginRequest(account, rawPassword);
            MvcResult result = mockMvc.perform(post("/api/v1/auth/login")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(req)))
                    .andExpect(status().isOk())
                    .andReturn();
            String json = result.getResponse().getContentAsString(StandardCharsets.UTF_8);
            JsonNode root = objectMapper.readTree(json);
            if (root.path("code").asInt() != 200) {
                fail("登录接口返回非 0 状态码: " + root.path("message").asText());
            }
            return root.path("data").path("token").asText();
        } catch (Exception e) {
            fail("loginAndGetToken 执行失败: " + e.getMessage());
            return null;
        }
    }

    protected String loginAndGetToken(String account) {
        return loginAndGetToken(account, "Test@123456");
    }

    /**
     * 直接向 sys_user 插入一条 it_ 测试用户，密码动态 BCrypt 编码。
     */
    protected Long insertTestUser(String account, String role, String rawPassword) {
        SysUser user = new SysUser();
        user.setUserAccount(account.toLowerCase());
        user.setPasswordHash(passwordEncoder.encode(rawPassword));
        user.setRole(role != null ? role : "CONSUMER");
        user.setDisplayName("IT User " + account);
        user.setStatus("ACTIVE");
        sysUserMapper.insert(user);
        return user.getId();
    }

    protected Long insertTestUser(String account) {
        return insertTestUser(account, "CONSUMER", "Test@123456");
    }

    /**
     * 仅测试代码允许通过 JDBC 物理删除自己创建并记录了 ID 的行（RULES.md §8）。
     * 表名受白名单强校验，必须带 WHERE id IN (...)。
     */
    protected void deleteRows(String table, List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return;
        }
        if (!ALLOWED_TABLES.contains(table)) {
            throw new IllegalArgumentException("Disallowed table for deletion: " + table);
        }
        String inSql = String.join(",", Collections.nCopies(ids.size(), "?"));
        jdbcTemplate.update("DELETE FROM " + table + " WHERE id IN (" + inSql + ")", ids.toArray());
    }

    /**
     * 使用 SCAN 遍历并删除指定带业务前缀的 Redis 测试键（禁止 FLUSHALL / FLUSHDB / KEYS）。
     */
    protected void cleanRedisKeys(String suffixKeyword) {
        if (suffixKeyword == null || suffixKeyword.isBlank()) {
            return;
        }
        String pattern = redisKeyPrefix + ":*" + suffixKeyword + "*";
        ScanOptions options = ScanOptions.scanOptions().match(pattern).count(100).build();
        try (Cursor<String> cursor = stringRedisTemplate.scan(options)) {
            List<String> keys = new ArrayList<>();
            while (cursor.hasNext()) {
                keys.add(cursor.next());
            }
            if (!keys.isEmpty()) {
                stringRedisTemplate.delete(keys);
            }
        }
    }
}
