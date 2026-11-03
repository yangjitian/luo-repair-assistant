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
 * IT-4: 保修核验主链路集成测试（规则配置 -> 资产建档 -> 评估 -> 校验 DB 记录及 jsonb 类型）。
 */
public class VerifyMainPipelineIT extends AbstractIntegrationTest {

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
    @DisplayName("IT-4: 核验主链路：发布规则 -> 档案挂载部件 -> 提交核验 -> 断言 L6 状态与 DB jsonb 真实类型")
    void testVerifyMainPipeline() throws Exception {
        // 1. 插入已发布的 it_ 规则
        Long ruleId = jdbcTemplate.queryForObject(
                "INSERT INTO warranty_rule (rule_code, version_no, brand_name, category_code, applicable_models, applicable_channels, authority_level, effective_start_date, effective_end_date, start_date_priority, fulfillment_mode, source_url, is_published, published_at, row_version) " +
                        "VALUES (?, 1, ?, 'PHONE', '[]'::jsonb, '[]'::jsonb, 2, '2020-01-01', NULL, '[\"INVOICE\", \"RECEIVE\", \"PURCHASE\"]'::jsonb, 'REPAIR', 'https://example.com/policy', true, now(), 0) RETURNING id",
                Long.class,
                "IT_PIPE_RULE_P6", "IT_PIPE_BRAND"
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

        // 2. 创建测试用户并登录
        Long userId = insertTestUser("it_verify_pipeline@test.com");
        createdUserIds.add(userId);
        String token = loginAndGetToken("it_verify_pipeline@test.com");

        // 3. 用户创建在保档案（购买于 2 个月前）
        AssetCreateRequest assetReq = new AssetCreateRequest();
        assetReq.setCategoryCode("PHONE");
        assetReq.setBrandName("IT_PIPE_BRAND");
        assetReq.setModelExact("IT-Pipeline-Phone");
        assetReq.setPurchaseChannel("OFFICIAL");
        assetReq.setPurchaseDate(LocalDate.now().minusMonths(2));
        assetReq.setPaidAmount(new BigDecimal("3999.00"));
        assetReq.setCurrentRefPrice(new BigDecimal("3599.00"));

        MvcResult assetRes = mockMvc.perform(post("/api/v1/assets")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(assetReq)))
                .andExpect(status().isOk())
                .andReturn();
        long assetId = objectMapper.readTree(assetRes.getResponse().getContentAsString(StandardCharsets.UTF_8)).path("data").asLong();
        createdAssetIds.add(assetId);

        // 4. 挂载 PANEL 核心部件
        ComponentCreateRequest compReq = new ComponentCreateRequest();
        compReq.setComponentType("PANEL");
        compReq.setComponentName("原厂屏幕总成");

        MvcResult compRes = mockMvc.perform(post("/api/v1/assets/" + assetId + "/components")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(compReq)))
                .andExpect(status().isOk())
                .andReturn();
        long compId = objectMapper.readTree(compRes.getResponse().getContentAsString(StandardCharsets.UTF_8)).path("data").asLong();
        createdComponentIds.add(compId);

        // 5. 提交核验：申报日当天，排除项 LIQUID_DAMAGE 回答 FALSE
        VerifyEvaluateRequest evalReq = new VerifyEvaluateRequest();
        evalReq.setAssetId(assetId);
        evalReq.setFaultComponent("PANEL");
        evalReq.setReportDate(LocalDate.now());
        evalReq.setFactAnswers(Map.of("LIQUID_DAMAGE", "FALSE"));

        MvcResult evalRes = mockMvc.perform(post("/api/v1/verify/evaluate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(evalReq)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode evalJson = objectMapper.readTree(evalRes.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertEquals(200, evalJson.path("code").asInt(), "核验应返回 200 成功码");
        JsonNode data = evalJson.path("data");

        // 断言结论状态与快照
        assertEquals(6, data.path("verdictLevel").asInt(), "在保且无排除条件应判定为第 6 级");
        assertEquals("PRELIM_ELIGIBLE", data.path("verdictStatus").asText());
        assertEquals("IT_PIPE_BRAND", data.path("assetBrandSnapshot").asText(), "资产品牌快照必须正确记录");

        // 6. DB 层真实落库与 jsonb 原生类型断言
        Long recordId = jdbcTemplate.queryForObject(
                "SELECT id FROM warranty_verify_record WHERE asset_id = ? ORDER BY id DESC LIMIT 1",
                Long.class,
                assetId
        );
        assertNotNull(recordId, "核验必须在 warranty_verify_record 中落库");
        createdRecordIds.add(recordId);

        Map<String, Object> jsonTypes = jdbcTemplate.queryForMap(
                "SELECT jsonb_typeof(fact_answers) AS fa_type, jsonb_typeof(evidence_package) AS ep_type FROM warranty_verify_record WHERE id = ?",
                recordId
        );
        assertEquals("object", jsonTypes.get("fa_type"), "fact_answers 底层必须是合法的 jsonb object");
        assertEquals("object", jsonTypes.get("ep_type"), "evidence_package 底层必须是合法的 jsonb object");
    }
}
