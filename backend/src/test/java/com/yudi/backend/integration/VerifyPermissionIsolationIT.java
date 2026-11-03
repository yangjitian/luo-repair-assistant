package com.yudi.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.yudi.backend.dto.AssetCreateRequest;
import com.yudi.backend.dto.VerifyEvaluateRequest;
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
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * IT-8: 越权隔离集成测试（用户 B 查用户 A 的核验记录详情返回 404，用户 B 用用户 A 的档案发起核验返回 404）。
 */
public class VerifyPermissionIsolationIT extends AbstractIntegrationTest {

    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdAssetIds = new ArrayList<>();
    private final List<Long> createdRecordIds = new ArrayList<>();

    @AfterEach
    void tearDown() {
        if (!createdRecordIds.isEmpty()) {
            deleteRows("warranty_verify_record", createdRecordIds);
            createdRecordIds.clear();
        }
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
    @DisplayName("IT-8: 越权隔离：用户 B 查用户 A 的 recordId -> 404 VERIFY_SNAPSHOT_NOT_FOUND；用户 B 用用户 A 的 assetId 发起核验 -> 404 ASSET_NOT_FOUND")
    void testVerifyPermissionIsolation() throws Exception {
        // 1. 创建两个独立用户 A 与 B
        Long userAId = insertTestUser("it_iso_owner_a@test.com");
        Long userBId = insertTestUser("it_iso_user_b@test.com");
        createdUserIds.add(userAId);
        createdUserIds.add(userBId);

        String tokenA = loginAndGetToken("it_iso_owner_a@test.com");
        String tokenB = loginAndGetToken("it_iso_user_b@test.com");

        // 2. 用户 A 创建档案
        AssetCreateRequest assetReq = new AssetCreateRequest();
        assetReq.setCategoryCode("PHONE");
        assetReq.setBrandName("IT_ISO_BRAND");
        assetReq.setModelExact("IT-Iso-Phone");
        assetReq.setPurchaseDate(LocalDate.now().minusMonths(3));
        assetReq.setCurrentRefPrice(new BigDecimal("1999.00"));

        MvcResult assetRes = mockMvc.perform(post("/api/v1/assets")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(assetReq)))
                .andExpect(status().isOk())
                .andReturn();
        long assetAId = objectMapper.readTree(assetRes.getResponse().getContentAsString(StandardCharsets.UTF_8)).path("data").asLong();
        createdAssetIds.add(assetAId);

        // 3. 用户 A 发起核验产生记录 A
        VerifyEvaluateRequest evalReq = new VerifyEvaluateRequest();
        evalReq.setAssetId(assetAId);
        evalReq.setFaultComponent("WHOLE");
        evalReq.setReportDate(LocalDate.now());
        evalReq.setFactAnswers(Map.of());

        MvcResult evalRes = mockMvc.perform(post("/api/v1/verify/evaluate")
                        .header("Authorization", "Bearer " + tokenA)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(evalReq)))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(200, objectMapper.readTree(evalRes.getResponse().getContentAsString(StandardCharsets.UTF_8)).path("code").asInt());

        Long recordAId = jdbcTemplate.queryForObject(
                "SELECT id FROM warranty_verify_record WHERE asset_id = ? ORDER BY id DESC LIMIT 1",
                Long.class,
                assetAId
        );
        assertNotNull(recordAId);
        createdRecordIds.add(recordAId);

        // 4. 用户 B 尝试越权查询用户 A 的核验记录详情 -> 必须返回 404 (VERIFY_SNAPSHOT_NOT_FOUND)
        MvcResult getRecordByBRes = mockMvc.perform(get("/api/v1/verify/records/" + recordAId)
                        .header("Authorization", "Bearer " + tokenB))
                .andExpect(status().isNotFound())
                .andReturn();

        JsonNode getRecordByBJson = objectMapper.readTree(getRecordByBRes.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertEquals(404, getRecordByBJson.path("code").asInt(), "越权查看核验记录必须返回 404");

        // 5. 用户 B 尝试用用户 A 的 assetAId 发起核验 -> 必须返回 404 (ASSET_NOT_FOUND)
        VerifyEvaluateRequest evilEvalReq = new VerifyEvaluateRequest();
        evilEvalReq.setAssetId(assetAId);
        evilEvalReq.setFaultComponent("WHOLE");
        evilEvalReq.setReportDate(LocalDate.now());
        evilEvalReq.setFactAnswers(Map.of());

        MvcResult evilEvalRes = mockMvc.perform(post("/api/v1/verify/evaluate")
                        .header("Authorization", "Bearer " + tokenB)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(evilEvalReq)))
                .andExpect(status().isNotFound())
                .andReturn();

        JsonNode evilEvalJson = objectMapper.readTree(evilEvalRes.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertEquals(404, evilEvalJson.path("code").asInt(), "使用他人档案发起核验必须返回 404");
    }
}
