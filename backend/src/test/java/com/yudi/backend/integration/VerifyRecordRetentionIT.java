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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * IT-5: 档案删除后核验历史留存测试（逻辑删除不影响历史展示，快照数据完备）。
 */
public class VerifyRecordRetentionIT extends AbstractIntegrationTest {

    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdRuleIds = new ArrayList<>();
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
        if (!createdRuleIds.isEmpty()) {
            deleteRows("warranty_rule", createdRuleIds);
            createdRuleIds.clear();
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
    @DisplayName("IT-5: 档案删了记录还在：逻辑删除档案 -> GET /records?assetId= 仍能查到历史且 brand 快照完好 -> 详情正常")
    void testVerifyRecordRetention() throws Exception {
        // 1. 创建用户并登录
        Long userId = insertTestUser("it_retention_user@test.com");
        createdUserIds.add(userId);
        String token = loginAndGetToken("it_retention_user@test.com");

        // 2. 插入兜底规则
        Long ruleId = jdbcTemplate.queryForObject(
                "INSERT INTO warranty_rule (rule_code, version_no, brand_name, category_code, applicable_models, applicable_channels, authority_level, effective_start_date, effective_end_date, start_date_priority, fulfillment_mode, source_url, is_published, published_at, row_version) " +
                        "VALUES (?, 1, ?, 'LAPTOP', '[]'::jsonb, '[]'::jsonb, 2, '2020-01-01', NULL, '[\"PURCHASE\"]'::jsonb, 'REPAIR', 'https://example.com', true, now(), 0) RETURNING id",
                Long.class,
                "IT_RETENTION_RULE", "IT_RETENTION_BRAND"
        );
        createdRuleIds.add(ruleId);

        // 3. 建档并核验
        AssetCreateRequest assetReq = new AssetCreateRequest();
        assetReq.setCategoryCode("LAPTOP");
        assetReq.setBrandName("IT_RETENTION_BRAND");
        assetReq.setModelExact("IT-Laptop-2026");
        assetReq.setPurchaseDate(LocalDate.now().minusMonths(6));
        assetReq.setCurrentRefPrice(new BigDecimal("6999.00"));

        MvcResult assetRes = mockMvc.perform(post("/api/v1/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(assetReq)))
                .andExpect(status().isOk())
                .andReturn();
        long assetId = objectMapper.readTree(assetRes.getResponse().getContentAsString(StandardCharsets.UTF_8)).path("data").asLong();
        createdAssetIds.add(assetId);

        VerifyEvaluateRequest evalReq = new VerifyEvaluateRequest();
        evalReq.setAssetId(assetId);
        evalReq.setFaultComponent("WHOLE");
        evalReq.setReportDate(LocalDate.now());
        evalReq.setFactAnswers(Map.of());

        MvcResult evalRes = mockMvc.perform(post("/api/v1/verify/evaluate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(evalReq)))
                .andExpect(status().isOk())
                .andReturn();
        assertEquals(200, objectMapper.readTree(evalRes.getResponse().getContentAsString(StandardCharsets.UTF_8)).path("code").asInt());

        Long recordId = jdbcTemplate.queryForObject(
                "SELECT id FROM warranty_verify_record WHERE asset_id = ? ORDER BY id DESC LIMIT 1",
                Long.class,
                assetId
        );
        assertNotNull(recordId);
        createdRecordIds.add(recordId);

        // 4. 逻辑删除档案
        mockMvc.perform(delete("/api/v1/assets/" + assetId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());

        // 5. 校验 GET /api/v1/verify/records?assetId= 仍能查到该记录，且 assetBrandSnapshot 不为空
        MvcResult listRes = mockMvc.perform(get("/api/v1/verify/records")
                        .param("assetId", String.valueOf(assetId))
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode listJson = objectMapper.readTree(listRes.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertEquals(200, listJson.path("code").asInt());
        JsonNode records = listJson.path("data").path("records");
        assertFalse(records.isEmpty(), "档案删除后，其历史核验记录仍必须可查");
        assertEquals("IT_RETENTION_BRAND", records.get(0).path("assetBrandSnapshot").asText(), "历史记录快照品牌不可被逻辑删除打空");

        // 6. 校验详情接口 GET /api/v1/verify/records/{id} 正常
        MvcResult detailRes = mockMvc.perform(get("/api/v1/verify/records/" + recordId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode detailJson = objectMapper.readTree(detailRes.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertEquals(200, detailJson.path("code").asInt());
        assertEquals("IT_RETENTION_BRAND", detailJson.path("data").path("assetBrandSnapshot").asText());
    }
}
