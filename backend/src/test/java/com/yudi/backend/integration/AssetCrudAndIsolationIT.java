package com.yudi.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.yudi.backend.dto.AssetCreateRequest;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * IT-3: 档案 CRUD 与用户归属隔离集成测试。
 */
public class AssetCrudAndIsolationIT extends AbstractIntegrationTest {

    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdAssetIds = new ArrayList<>();

    @AfterEach
    void tearDown() {
        if (!createdAssetIds.isEmpty()) {
            deleteRows("consumer_asset", createdAssetIds);
            createdAssetIds.clear();
        }
        if (!createdUserIds.isEmpty()) {
            for (Long uid : createdUserIds) {
                cleanRedisKeys(String.valueOf(uid));
            }
            deleteRows("sys_user", createdUserIds);
            createdUserIds.clear();
        }
    }

    @Test
    @DisplayName("IT-3: 档案 CRUD + 归属隔离：用户 A 创建 -> A 查得到 -> 用户 B 查返回 404 -> A 逻辑删除 -> A 查返回 404 且 DB is_deleted=1")
    void testAssetCrudAndIsolation() throws Exception {
        // 1. 创建用户 A 与用户 B 并登录
        Long userAId = insertTestUser("it_asset_owner_a@test.com");
        Long userBId = insertTestUser("it_asset_user_b@test.com");
        createdUserIds.add(userAId);
        createdUserIds.add(userBId);

        String tokenA = loginAndGetToken("it_asset_owner_a@test.com");
        String tokenB = loginAndGetToken("it_asset_user_b@test.com");

        // 2. 用户 A 创建档案
        AssetCreateRequest req = new AssetCreateRequest();
        req.setCategoryCode("PHONE");
        req.setBrandName("IT_TEST_BRAND");
        req.setModelExact("IT-Test-Phone-Model");
        req.setPurchaseChannel("OFFICIAL");
        req.setPurchaseDate(LocalDate.now().minusMonths(1));
        req.setPaidAmount(new BigDecimal("4999.00"));
        req.setCurrentRefPrice(new BigDecimal("3999.00"));

        MvcResult createResult = mockMvc.perform(post("/api/v1/assets")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(req)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode createJson = objectMapper.readTree(createResult.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertEquals(200, createJson.path("code").asInt(), "建档接口应返回 200 成功码");
        long assetId = createJson.path("data").asLong();
        createdAssetIds.add(assetId);
        assertNotNull(assetId, "创建的 assetId 不能为空");

        // 3. 用户 A 查询档案 -> 成功返回
        MvcResult getByAResult = mockMvc.perform(get("/api/v1/assets/" + assetId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode getByAJson = objectMapper.readTree(getByAResult.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertEquals(200, getByAJson.path("code").asInt());
        assertEquals("IT_TEST_BRAND", getByAJson.path("data").path("brandName").asText());

        // 4. 用户 B 查询用户 A 的档案 -> 必须返回 404 ASSET_NOT_FOUND（RULES.md §3.5 归属隔离返回 404 而不是 403）
        MvcResult getByBResult = mockMvc.perform(get("/api/v1/assets/" + assetId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound())
                .andReturn();

        JsonNode getByBJson = objectMapper.readTree(getByBResult.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertEquals(404, getByBJson.path("code").asInt(), "越权查看档案必须返回 404 错误码");

        // 5. 用户 A 调用 DELETE 逻辑删除
        MvcResult deleteResult = mockMvc.perform(delete("/api/v1/assets/" + assetId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode deleteJson = objectMapper.readTree(deleteResult.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertEquals(200, deleteJson.path("code").asInt(), "删除档案应返回 200 成功码");

        // 6. 用户 A 再次查询已删除档案 -> 返回 404
        mockMvc.perform(get("/api/v1/assets/" + assetId)
                        .header("Authorization", "Bearer " + tokenA))
                .andExpect(status().isNotFound());

        // 7. 直接用 JDBC 校验数据库底层真实字段 is_deleted = 1
        Integer isDeleted = jdbcTemplate.queryForObject(
                "SELECT is_deleted FROM consumer_asset WHERE id = ?",
                Integer.class,
                assetId
        );
        assertEquals(1, isDeleted, "逻辑删除后 DB 中的 is_deleted 字段必须为 1");
    }
}
