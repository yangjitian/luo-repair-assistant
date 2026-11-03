package com.yudi.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.yudi.backend.dto.LoginRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * IT-2: 完整认证链路集成测试（插入 it_ 用户 -> 登录 -> GET /me -> 校验 Redis 登录态）。
 */
public class AuthPipelineIT extends AbstractIntegrationTest {

    private final List<Long> createdUserIds = new ArrayList<>();

    @AfterEach
    void tearDown() {
        if (!createdUserIds.isEmpty()) {
            for (Long uid : createdUserIds) {
                cleanRedisKeys(String.valueOf(uid));
            }
            deleteRows("sys_user", createdUserIds);
            createdUserIds.clear();
        }
    }

    @Test
    @DisplayName("IT-2: 认证链路验证：插入用户 -> 登录获取 Token -> GET /me 校验账号 -> Redis 登录态落库")
    void testAuthPipeline() throws Exception {
        String testAccount = "it_auth_pipeline@test.com";
        String rawPassword = "Test@123456";

        // 1. 插入 it_ 测试用户
        Long userId = insertTestUser(testAccount, "CONSUMER", rawPassword);
        createdUserIds.add(userId);
        assertNotNull(userId, "插入测试用户 ID 不能为空");

        // 2. 走真实接口 POST /api/v1/auth/login 登录
        LoginRequest loginReq = new LoginRequest(testAccount, rawPassword);
        MvcResult loginResult = mockMvc.perform(post("/api/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(loginReq)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode loginJson = objectMapper.readTree(loginResult.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertEquals(200, loginJson.path("code").asInt(), "登录应返回 200 成功码");
        String token = loginJson.path("data").path("token").asText();
        long expiresIn = loginJson.path("data").path("expiresIn").asLong();

        assertNotNull(token);
        assertFalse(token.isBlank(), "登录必须返回有效 token 字符串");
        assertTrue(expiresIn > 0, "expiresIn 必须大于 0");

        // 3. 调用 GET /api/v1/auth/me 校验令牌在拦截器链路中的解析
        MvcResult meResult = mockMvc.perform(get("/api/v1/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode meJson = objectMapper.readTree(meResult.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertEquals(200, meJson.path("code").asInt(), "获取当前用户应返回 200 成功码");
        assertEquals(testAccount, meJson.path("data").path("userAccount").asText(), "返回的 userAccount 应与插入一致");
        assertEquals("CONSUMER", meJson.path("data").path("role").asText(), "角色应为 CONSUMER");

        // 4. 断言 Redis 中已存在该用户的登录态键 {prefix}:login:token:{userId}
        String expectedRedisKey = redisKeyPrefix + ":login:token:" + userId;
        Boolean existsInRedis = stringRedisTemplate.hasKey(expectedRedisKey);
        assertTrue(Boolean.TRUE.equals(existsInRedis), "Redis 中必须存在键 " + expectedRedisKey);
    }
}
