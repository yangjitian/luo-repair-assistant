package com.yudi.backend.integration;

import com.fasterxml.jackson.databind.JsonNode;
import com.yudi.backend.dto.AssetCreateRequest;
import com.yudi.backend.dto.ComponentCreateRequest;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * IT-6: 排除条件与第 2 级判定回归集成测试（P3 排除条件落库与解析回归防护）。
 */
public class ExclusionLevelTwoIT extends AbstractIntegrationTest {

    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdRuleIds = new ArrayList<>();
    private final List<Long> createdRuleCompIds = new ArrayList<>();
    private final List<Long> createdRuleExclIds = new ArrayList<>();
    private final List<Long> createdAssetIds = new ArrayList<>();
    private final List<Long> createdComponentIds = new ArrayList<>();
    private final List<Long> createdRecordIds = new ArrayList<>();

    @AfterEach
    void tearDown() {
        if (!createdRecordIds.isEmpty()) {
            deleteRows("warranty_verify_record", createdRecordIds);
            createdRecordIds.clear();
        }
        if (!createdComponentIds.isEmpty()) {
            deleteRows("asset_component", createdComponentIds);
            createdComponentIds.clear();
        }
        if (!createdAssetIds.isEmpty()) {
            deleteRows("consumer_asset", createdAssetIds);
            createdAssetIds.clear();
        }
        if (!createdRuleExclIds.isEmpty()) {
            deleteRows("warranty_rule_exclusion", createdRuleExclIds);
            createdRuleExclIds.clear();
        }
        if (!createdRuleCompIds.isEmpty()) {
            deleteRows("warranty_rule_component", createdRuleCompIds);
            createdRuleCompIds.clear();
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
    @DisplayName("IT-6: 排除条件回归：规则定义 LIQUID_DAMAGE -> 提交 TRUE -> 命中第 2 级 PRELIM_INELIGIBLE 且落库")
    void testExclusionLevelTwo() throws Exception {
        // 1. 插入含 LIQUID_DAMAGE 排除条件的已发布规则
        Long ruleId = jdbcTemplate.queryForObject(
                "INSERT INTO warranty_rule (rule_code, version_no, brand_name, category_code, applicable_models, applicable_channels, authority_level, effective_start_date, effective_end_date, start_date_priority, fulfillment_mode, source_url, is_published, published_at, row_version) " +
                        "VALUES (?, 1, ?, 'PHONE', '[]'::jsonb, '[]'::jsonb, 2, '2020-01-01', NULL, '[\"PURCHASE\"]'::jsonb, 'REPAIR', 'https://example.com/excl', true, now(), 0) RETURNING id",
                Long.class,
                "IT_EXCL_RULE_P6", "IT_EXCL_BRAND"
        );
        createdRuleIds.add(ruleId);

        Long compRuleId = jdbcTemplate.queryForObject(
                "INSERT INTO warranty_rule_component (rule_id, component_type, warranty_months) VALUES (?, 'PANEL', 12) RETURNING id",
                Long.class,
                ruleId
        );
        createdRuleCompIds.add(compRuleId);

        Long exclRuleId = jdbcTemplate.queryForObject(
                "INSERT INTO warranty_rule_exclusion (rule_id, exclusion_code, exclusion_label) VALUES (?, 'LIQUID_DAMAGE', '进水受潮') RETURNING id",
                Long.class,
                ruleId
        );
        createdRuleExclIds.add(exclRuleId);

        // 2. 创建用户并建档挂载部件
        Long userId = insertTestUser("it_excl_consumer@test.com");
        createdUserIds.add(userId);
        String token = loginAndGetToken("it_excl_consumer@test.com");

        AssetCreateRequest assetReq = new AssetCreateRequest();
        assetReq.setCategoryCode("PHONE");
        assetReq.setBrandName("IT_EXCL_BRAND");
        assetReq.setModelExact("IT-Excl-Model");
        assetReq.setPurchaseDate(LocalDate.now().minusMonths(1));
        assetReq.setCurrentRefPrice(new BigDecimal("2999.00"));

        MvcResult assetRes = mockMvc.perform(post("/api/v1/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(assetReq)))
                .andExpect(status().isOk())
                .andReturn();
        long assetId = objectMapper.readTree(assetRes.getResponse().getContentAsString(StandardCharsets.UTF_8)).path("data").asLong();
        createdAssetIds.add(assetId);

        ComponentCreateRequest compReq = new ComponentCreateRequest();
        compReq.setComponentType("PANEL");
        compReq.setComponentName("原装外屏");

        MvcResult compRes = mockMvc.perform(post("/api/v1/assets/" + assetId + "/components")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(compReq)))
                .andExpect(status().isOk())
                .andReturn();
        long compId = objectMapper.readTree(compRes.getResponse().getContentAsString(StandardCharsets.UTF_8)).path("data").asLong();
        createdComponentIds.add(compId);

        // 3. 提交核验：LIQUID_DAMAGE = TRUE
        VerifyEvaluateRequest evalReq = new VerifyEvaluateRequest();
        evalReq.setAssetId(assetId);
        evalReq.setFaultComponent("PANEL");
        evalReq.setReportDate(LocalDate.now());
        evalReq.setFactAnswers(Map.of("LIQUID_DAMAGE", "TRUE"));

        MvcResult evalRes = mockMvc.perform(post("/api/v1/verify/evaluate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(evalReq)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode evalJson = objectMapper.readTree(evalRes.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertEquals(200, evalJson.path("code").asInt());
        assertEquals(2, evalJson.path("data").path("verdictLevel").asInt(), "进水确认 TRUE 时必须命中第 2 级");
        assertEquals("PRELIM_INELIGIBLE", evalJson.path("data").path("verdictStatus").asText());

        // 4. 检查 DB 中的 fact_answers 与 jsonb_typeof
        Long recordId = jdbcTemplate.queryForObject(
                "SELECT id FROM warranty_verify_record WHERE asset_id = ? ORDER BY id DESC LIMIT 1",
                Long.class,
                assetId
        );
        assertNotNull(recordId);
        createdRecordIds.add(recordId);

        String factsJson = jdbcTemplate.queryForObject(
                "SELECT fact_answers::text FROM warranty_verify_record WHERE id = ?",
                String.class,
                recordId
        );
        assertNotNull(factsJson);
        JsonNode factsNode = objectMapper.readTree(factsJson);
        assertEquals("TRUE", factsNode.path("LIQUID_DAMAGE").asText(), "落库的 fact_answers 必须完整包含 LIQUID_DAMAGE: TRUE");
    }
}
