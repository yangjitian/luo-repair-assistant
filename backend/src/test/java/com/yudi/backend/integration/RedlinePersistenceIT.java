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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * IT-7: 经济性红线落库集成测试（恰好 65% 不建议换新、略高 65% 建议换新，断言直接读取 DB 真实落库字段）。
 */
public class RedlinePersistenceIT extends AbstractIntegrationTest {

    private final List<Long> createdUserIds = new ArrayList<>();
    private final List<Long> createdRuleIds = new ArrayList<>();
    private final List<Long> createdRuleCompIds = new ArrayList<>();
    private final List<Long> createdChannelIds = new ArrayList<>();
    private final List<Long> createdPriceIds = new ArrayList<>();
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
        if (!createdPriceIds.isEmpty()) {
            deleteRows("brand_service_price", createdPriceIds);
            createdPriceIds.clear();
        }
        if (!createdChannelIds.isEmpty()) {
            deleteRows("brand_service_channel", createdChannelIds);
            createdChannelIds.clear();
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
    @DisplayName("IT-7: 经济性红线落库：新品 1000.00 / 维修 650.00 -> suggestReplace=false；维修 650.01 -> suggestReplace=true (读 DB 真实 jsonb)")
    void testRedlinePersistence() throws Exception {
        // 1. 插入已发布规则（过保基准）
        Long ruleId = jdbcTemplate.queryForObject(
                "INSERT INTO warranty_rule (rule_code, version_no, brand_name, category_code, applicable_models, applicable_channels, authority_level, effective_start_date, effective_end_date, start_date_priority, fulfillment_mode, source_url, is_published, published_at, row_version) " +
                        "VALUES (?, 1, ?, 'PHONE', '[]'::jsonb, '[]'::jsonb, 2, '2020-01-01', NULL, '[\"PURCHASE\"]'::jsonb, 'REPAIR', 'https://example.com/rl', true, now(), 0) RETURNING id",
                Long.class,
                "IT_RL_RULE_P6", "IT_REDLINE_BRAND"
        );
        createdRuleIds.add(ruleId);

        Long compRuleId = jdbcTemplate.queryForObject(
                "INSERT INTO warranty_rule_component (rule_id, component_type, warranty_months) VALUES (?, 'PANEL', 12) RETURNING id",
                Long.class,
                ruleId
        );
        createdRuleCompIds.add(compRuleId);

        // 2. 插入官方渠道及两条保外价目：650.00 与 650.01
        Long channelId = jdbcTemplate.queryForObject(
                "INSERT INTO brand_service_channel (brand_name, category_code, official_hotline) VALUES (?, 'PHONE', '400-888-9999') RETURNING id",
                Long.class,
                "IT_REDLINE_BRAND"
        );
        createdChannelIds.add(channelId);

        Long price650Id = jdbcTemplate.queryForObject(
                "INSERT INTO brand_service_price (channel_id, service_item_name, component_type, reference_price) VALUES (?, '屏幕更换(650.00)', 'PANEL', 650.00) RETURNING id",
                Long.class,
                channelId
        );
        createdPriceIds.add(price650Id);

        Long price65001Id = jdbcTemplate.queryForObject(
                "INSERT INTO brand_service_price (channel_id, service_item_name, component_type, reference_price) VALUES (?, '屏幕更换(650.01)', 'PANEL', 650.01) RETURNING id",
                Long.class,
                channelId
        );
        createdPriceIds.add(price65001Id);

        // 3. 用户建档：购买日期 2020-01-01（超期过保，必为第 4 级），新品参考价 1000.00
        Long userId = insertTestUser("it_redline_consumer@test.com");
        createdUserIds.add(userId);
        String token = loginAndGetToken("it_redline_consumer@test.com");

        AssetCreateRequest assetReq = new AssetCreateRequest();
        assetReq.setCategoryCode("PHONE");
        assetReq.setBrandName("IT_REDLINE_BRAND");
        assetReq.setModelExact("IT-Redline-Phone");
        assetReq.setPurchaseDate(LocalDate.of(2020, 1, 1));
        assetReq.setCurrentRefPrice(new BigDecimal("1000.00"));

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
        compReq.setComponentName("原厂屏幕");

        MvcResult compRes = mockMvc.perform(post("/api/v1/assets/" + assetId + "/components")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(compReq)))
                .andExpect(status().isOk())
                .andReturn();
        long compId = objectMapper.readTree(compRes.getResponse().getContentAsString(StandardCharsets.UTF_8)).path("data").asLong();
        createdComponentIds.add(compId);

        // 4. 第一轮核验：传入 650.00 价目 -> 恰好 65% 不建议换新
        VerifyEvaluateRequest evalReq650 = new VerifyEvaluateRequest();
        evalReq650.setAssetId(assetId);
        evalReq650.setFaultComponent("PANEL");
        evalReq650.setReportDate(LocalDate.now());
        evalReq650.setFactAnswers(Map.of());
        evalReq650.setServicePriceId(price650Id);

        MvcResult evalRes650 = mockMvc.perform(post("/api/v1/verify/evaluate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(evalReq650)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode evalJson650 = objectMapper.readTree(evalRes650.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertEquals(200, evalJson650.path("code").asInt());
        assertEquals(4, evalJson650.path("data").path("verdictLevel").asInt());

        Long record650Id = jdbcTemplate.queryForObject(
                "SELECT id FROM warranty_verify_record WHERE asset_id = ? ORDER BY id DESC LIMIT 1",
                Long.class,
                assetId
        );
        assertNotNull(record650Id);
        createdRecordIds.add(record650Id);

        // 直接从 DB 读取 next_action 字段
        String nextActionDb650 = jdbcTemplate.queryForObject(
                "SELECT next_action::text FROM warranty_verify_record WHERE id = ?",
                String.class,
                record650Id
        );
        assertNotNull(nextActionDb650);
        JsonNode redlineNode650 = objectMapper.readTree(nextActionDb650).path("redline");
        assertTrue(redlineNode650.path("evaluated").asBoolean(), "红线必须已执行计算");
        assertFalse(redlineNode650.path("suggestReplace").asBoolean(), "650.00 恰好 65% 时 suggestReplace 必须为 false");
        assertEquals(0.65, redlineNode650.path("ratio").asDouble(), 0.0001);

        // 5. 第二轮核验：传入 650.01 价目 -> 略高于 65% 触发建议换新
        VerifyEvaluateRequest evalReq65001 = new VerifyEvaluateRequest();
        evalReq65001.setAssetId(assetId);
        evalReq65001.setFaultComponent("PANEL");
        evalReq65001.setReportDate(LocalDate.now());
        evalReq65001.setFactAnswers(Map.of());
        evalReq65001.setServicePriceId(price65001Id);

        MvcResult evalRes65001 = mockMvc.perform(post("/api/v1/verify/evaluate")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(evalReq65001)))
                .andExpect(status().isOk())
                .andReturn();

        JsonNode evalJson65001 = objectMapper.readTree(evalRes65001.getResponse().getContentAsString(StandardCharsets.UTF_8));
        assertEquals(200, evalJson65001.path("code").asInt());

        Long record65001Id = jdbcTemplate.queryForObject(
                "SELECT id FROM warranty_verify_record WHERE asset_id = ? ORDER BY id DESC LIMIT 1",
                Long.class,
                assetId
        );
        assertNotNull(record65001Id);
        createdRecordIds.add(record65001Id);

        // 直接从 DB 读取 next_action 字段断言
        String nextActionDb65001 = jdbcTemplate.queryForObject(
                "SELECT next_action::text FROM warranty_verify_record WHERE id = ?",
                String.class,
                record65001Id
        );
        assertNotNull(nextActionDb65001);
        JsonNode redlineNode65001 = objectMapper.readTree(nextActionDb65001).path("redline");
        assertTrue(redlineNode65001.path("evaluated").asBoolean());
        assertTrue(redlineNode65001.path("suggestReplace").asBoolean(), "650.01 略高 65% 时 suggestReplace 必须为 true");
        assertEquals(0.65, redlineNode65001.path("ratio").asDouble(), 0.0001);
    }
}
