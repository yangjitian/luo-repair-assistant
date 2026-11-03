package com.yudi.backend.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.dto.AdminRuleSaveRequest;
import com.yudi.backend.dto.RuleComponentSaveDTO;
import com.yudi.backend.dto.RuleExclusionSaveDTO;
import com.yudi.backend.entity.WarrantyRule;
import com.yudi.backend.entity.WarrantyRuleComponent;
import com.yudi.backend.entity.WarrantyRuleExclusion;
import com.yudi.backend.enums.AuthorityLevel;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.mapper.WarrantyRuleComponentMapper;
import com.yudi.backend.mapper.WarrantyRuleExclusionMapper;
import com.yudi.backend.mapper.WarrantyRuleMapper;
import com.yudi.backend.service.impl.AdminWarrantyRuleServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * 管理员保修规则服务单元测试套件（用例 3 至 17）。
 */
@ExtendWith(MockitoExtension.class)
class AdminWarrantyRuleServiceTest {

    @Mock
    private WarrantyRuleMapper warrantyRuleMapper;
    @Mock
    private WarrantyRuleComponentMapper warrantyRuleComponentMapper;
    @Mock
    private WarrantyRuleExclusionMapper warrantyRuleExclusionMapper;

    private AdminWarrantyRuleServiceImpl ruleService;

    @BeforeEach
    void setUp() {
        ruleService = new AdminWarrantyRuleServiceImpl(
                warrantyRuleMapper,
                warrantyRuleComponentMapper,
                warrantyRuleExclusionMapper
        );
    }

    @Test
    @DisplayName("用例 3: ADMIN 新建草稿 -> 200，返回 id，versionNo=1，isPublished=false，publishedAt=null")
    void case03_createDraft_version1() {
        when(warrantyRuleMapper.selectList(any())).thenReturn(Collections.emptyList());

        AdminRuleSaveRequest req = createSampleRequest("IT_PHONE_STD", 2);
        req.setEffectiveStartDate(LocalDate.of(2025, 1, 1));

        ArgumentCaptor<WarrantyRule> captor = ArgumentCaptor.forClass(WarrantyRule.class);
        ruleService.createDraft(req, 100L);

        verify(warrantyRuleMapper).insert(captor.capture());
        WarrantyRule saved = captor.getValue();
        assertEquals("IT_PHONE_STD", saved.getRuleCode());
        assertEquals(1, saved.getVersionNo());
        assertFalse(saved.getIsPublished());
        assertNull(saved.getPublishedAt());
        assertEquals(0, saved.getRowVersion());
    }

    @Test
    @DisplayName("用例 4: 同 rule_code 再建草稿 -> versionNo=2，多版草稿并存")
    void case04_createDraft_version2() {
        WarrantyRule v1 = new WarrantyRule();
        v1.setRuleCode("IT_PHONE_STD");
        v1.setVersionNo(1);
        when(warrantyRuleMapper.selectList(any())).thenReturn(List.of(v1));

        AdminRuleSaveRequest req = createSampleRequest("IT_PHONE_STD", 2);
        req.setEffectiveStartDate(LocalDate.of(2025, 6, 1));

        ArgumentCaptor<WarrantyRule> captor = ArgumentCaptor.forClass(WarrantyRule.class);
        ruleService.createDraft(req, 100L);

        verify(warrantyRuleMapper).insert(captor.capture());
        WarrantyRule saved = captor.getValue();
        assertEquals(2, saved.getVersionNo());
        assertFalse(saved.getIsPublished());
    }

    @Test
    @DisplayName("用例 5: 草稿缺 source_url 时发布 -> 400，文案指向政策来源链接")
    void case05_publish_missingSourceUrl_throws400() {
        WarrantyRule rule = new WarrantyRule();
        rule.setId(1L);
        rule.setRuleCode("IT_PHONE_STD");
        rule.setVersionNo(1);
        rule.setIsPublished(false);
        rule.setRowVersion(0);
        rule.setSourceUrl(null); // 缺失来源链接
        when(warrantyRuleMapper.selectById(1L)).thenReturn(rule);

        BusinessException ex = assertThrows(BusinessException.class, () -> ruleService.publishRule(1L, 0, 100L));
        assertEquals(ErrorCode.ADMIN_RULE_PUBLISH_INVALID.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("政策来源链接"));
    }

    @Test
    @DisplayName("用例 6: 补上 source_url 后发布 v1 -> 200，isPublished=true，publishedAt 有值")
    void case06_publish_success() {
        WarrantyRule rule = new WarrantyRule();
        rule.setId(1L);
        rule.setRuleCode("IT_PHONE_STD");
        rule.setVersionNo(1);
        rule.setBrandName("测试品牌");
        rule.setCategoryCode("PHONE");
        rule.setAuthorityLevel(2);
        rule.setEffectiveStartDate(LocalDate.of(2025, 1, 1));
        rule.setEffectiveEndDate(null);
        rule.setIsPublished(false);
        rule.setSourceUrl("https://example.com/policy");
        rule.setRowVersion(0);

        when(warrantyRuleMapper.selectById(1L)).thenReturn(rule);
        when(warrantyRuleMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(warrantyRuleMapper.updateById(any(WarrantyRule.class))).thenReturn(1);

        ruleService.publishRule(1L, 0, 100L);

        assertTrue(rule.getIsPublished());
        assertNotNull(rule.getPublishedAt());
    }

    @Test
    @DisplayName("用例 7: 对已发布的 v1 调用 PUT -> 400 已发布版本不可修改")
    void case07_update_publishedRule_throws400() {
        WarrantyRule rule = new WarrantyRule();
        rule.setId(1L);
        rule.setIsPublished(true);
        rule.setPublishedAt(LocalDateTime.now());
        rule.setRowVersion(0);
        when(warrantyRuleMapper.selectById(1L)).thenReturn(rule);

        AdminRuleSaveRequest req = createSampleRequest("IT_PHONE_STD", 2);
        req.setRowVersion(0);

        BusinessException ex = assertThrows(BusinessException.class, () -> ruleService.updateDraft(1L, req, 100L));
        assertEquals(ErrorCode.ADMIN_RULE_ALREADY_PUBLISHED.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("用例 8: 对已发布的 v1 直接发布 -> 400 该版本已发布")
    void case08_publish_alreadyPublished_throws400() {
        WarrantyRule rule = new WarrantyRule();
        rule.setId(1L);
        rule.setIsPublished(true);
        when(warrantyRuleMapper.selectById(1L)).thenReturn(rule);

        BusinessException ex = assertThrows(BusinessException.class, () -> ruleService.publishRule(1L, 0, 100L));
        assertEquals(ErrorCode.ADMIN_RULE_ALREADY_PUBLISHED.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("用例 9: 发布 v2 草稿且上一版本未收口 -> 400 上一版本生效区间尚未收口")
    void case09_publish_v2_prevNotClosed_throws400() {
        WarrantyRule v2 = new WarrantyRule();
        v2.setId(2L);
        v2.setRuleCode("IT_PHONE_STD");
        v2.setVersionNo(2);
        v2.setEffectiveStartDate(LocalDate.of(2025, 6, 1));
        v2.setIsPublished(false);
        v2.setSourceUrl("https://example.com/policy");
        v2.setRowVersion(0);
        when(warrantyRuleMapper.selectById(2L)).thenReturn(v2);

        // 上一版 v1 的 effectiveEndDate 为空（未收口）
        WarrantyRule v1 = new WarrantyRule();
        v1.setId(1L);
        v1.setRuleCode("IT_PHONE_STD");
        v1.setVersionNo(1);
        v1.setEffectiveStartDate(LocalDate.of(2025, 1, 1));
        v1.setEffectiveEndDate(null);

        when(warrantyRuleMapper.selectList(any())).thenReturn(List.of(v1));

        BusinessException ex = assertThrows(BusinessException.class, () -> ruleService.publishRule(2L, 0, 100L));
        assertEquals(ErrorCode.ADMIN_RULE_PUBLISH_INVALID.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("尚未收口"));
    }

    @Test
    @DisplayName("用例 10: 对 v1 派生新版本 -> 200，源版本自动收口，新草稿 versionNo=2，publishedAt=null")
    void case10_deriveNewVersion_success() {
        WarrantyRule v1 = new WarrantyRule();
        v1.setId(1L);
        v1.setRuleCode("IT_PHONE_STD");
        v1.setVersionNo(1);
        v1.setBrandName("测试品牌");
        v1.setCategoryCode("PHONE");
        v1.setAuthorityLevel(2);
        v1.setEffectiveStartDate(LocalDate.of(2025, 1, 1));
        v1.setEffectiveEndDate(null); // 未收口
        v1.setIsPublished(true);
        v1.setPublishedAt(LocalDateTime.of(2025, 1, 1, 10, 0));
        v1.setRowVersion(1);

        when(warrantyRuleMapper.selectById(1L)).thenReturn(v1);
        when(warrantyRuleMapper.updateById(any(WarrantyRule.class))).thenReturn(1);
        when(warrantyRuleMapper.selectList(any())).thenReturn(List.of(v1));
        when(warrantyRuleComponentMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(warrantyRuleExclusionMapper.selectList(any())).thenReturn(Collections.emptyList());

        ruleService.deriveNewVersion(1L, 1, 100L);

        // 验证源版本 v1 的失效日被收口
        assertNotNull(v1.getEffectiveEndDate());
    }

    @Test
    @DisplayName("用例 12: 构造同品牌+品类+权威等级且区间重叠规则发布 -> 400 提示冲突编码及区间")
    void case12_publish_overlapInterval_throws400() {
        WarrantyRule ruleToPublish = new WarrantyRule();
        ruleToPublish.setId(2L);
        ruleToPublish.setRuleCode("RULE_B");
        ruleToPublish.setVersionNo(1);
        ruleToPublish.setBrandName("测试品牌");
        ruleToPublish.setCategoryCode("PHONE");
        ruleToPublish.setAuthorityLevel(2);
        ruleToPublish.setEffectiveStartDate(LocalDate.of(2025, 3, 1));
        ruleToPublish.setEffectiveEndDate(LocalDate.of(2025, 8, 1));
        ruleToPublish.setSourceUrl("https://example.com/b");
        ruleToPublish.setIsPublished(false);
        ruleToPublish.setRowVersion(0);
        when(warrantyRuleMapper.selectById(2L)).thenReturn(ruleToPublish);

        // 已有一条同品牌+品类+权威等级的已发布规则 RULE_A，区间 [2025-01-01 ~ 2025-06-01]
        WarrantyRule conflictRule = new WarrantyRule();
        conflictRule.setId(1L);
        conflictRule.setRuleCode("RULE_A");
        conflictRule.setVersionNo(1);
        conflictRule.setEffectiveStartDate(LocalDate.of(2025, 1, 1));
        conflictRule.setEffectiveEndDate(LocalDate.of(2025, 6, 1));

        // 查更早版本空，查已发布规则命中 conflictRule
        when(warrantyRuleMapper.selectList(any()))
                .thenReturn(Collections.emptyList()) // earlier versions check
                .thenReturn(List.of(conflictRule));  // other published rules check

        BusinessException ex = assertThrows(BusinessException.class, () -> ruleService.publishRule(2L, 0, 100L));
        assertEquals(ErrorCode.ADMIN_RULE_PUBLISH_INVALID.getCode(), ex.getCode());
        assertTrue(ex.getMessage().contains("RULE_A#v1"));
        assertTrue(ex.getMessage().contains("存在重叠"));
    }

    @Test
    @DisplayName("用例 13: 权威等级不同时，重叠区间规则可成功发布 -> 200")
    void case13_publish_differentAuthority_success() {
        WarrantyRule ruleToPublish = new WarrantyRule();
        ruleToPublish.setId(2L);
        ruleToPublish.setRuleCode("RULE_B");
        ruleToPublish.setVersionNo(1);
        ruleToPublish.setBrandName("测试品牌");
        ruleToPublish.setCategoryCode("PHONE");
        ruleToPublish.setAuthorityLevel(3); // 等级为 3（渠道承诺）
        ruleToPublish.setEffectiveStartDate(LocalDate.of(2025, 3, 1));
        ruleToPublish.setEffectiveEndDate(null);
        ruleToPublish.setSourceUrl("https://example.com/b");
        ruleToPublish.setIsPublished(false);
        ruleToPublish.setRowVersion(0);
        when(warrantyRuleMapper.selectById(2L)).thenReturn(ruleToPublish);

        when(warrantyRuleMapper.selectList(any())).thenReturn(Collections.emptyList());
        when(warrantyRuleMapper.updateById(any(WarrantyRule.class))).thenReturn(1);

        ruleService.publishRule(2L, 0, 100L);
        assertTrue(ruleToPublish.getIsPublished());
    }

    @Test
    @DisplayName("用例 14: 撤回规则 -> 200，isPublished=false 但 publishedAt 保留")
    void case14_withdraw_success() {
        LocalDateTime originalPublishedAt = LocalDateTime.of(2025, 1, 1, 12, 0);
        WarrantyRule rule = new WarrantyRule();
        rule.setId(1L);
        rule.setRuleCode("IT_PHONE_STD");
        rule.setVersionNo(1);
        rule.setIsPublished(true);
        rule.setPublishedAt(originalPublishedAt);
        rule.setRowVersion(1);

        when(warrantyRuleMapper.selectById(1L)).thenReturn(rule);
        when(warrantyRuleMapper.updateById(any(WarrantyRule.class))).thenReturn(1);

        ruleService.withdrawRule(1L, 1, 100L);

        assertFalse(rule.getIsPublished());
        assertEquals(originalPublishedAt, rule.getPublishedAt());
    }

    @Test
    @DisplayName("用例 15: 删除已发布过的规则 -> 400；删除从未发布的草稿 -> 200")
    void case15_delete_rules() {
        // 15a: 已发布过的（published_at != null），即便当前处于撤回态也不允许删除
        WarrantyRule publishedOnce = new WarrantyRule();
        publishedOnce.setId(1L);
        publishedOnce.setIsPublished(false);
        publishedOnce.setPublishedAt(LocalDateTime.now());
        when(warrantyRuleMapper.selectById(1L)).thenReturn(publishedOnce);

        BusinessException ex = assertThrows(BusinessException.class, () -> ruleService.deleteDraft(1L, 100L));
        assertEquals(ErrorCode.ADMIN_RULE_NOT_DRAFT.getCode(), ex.getCode());

        // 15b: 从未发布过的草稿（published_at == null）允许删除
        WarrantyRule pureDraft = new WarrantyRule();
        pureDraft.setId(2L);
        pureDraft.setIsPublished(false);
        pureDraft.setPublishedAt(null);
        when(warrantyRuleMapper.selectById(2L)).thenReturn(pureDraft);

        ruleService.deleteDraft(2L, 100L);
        verify(warrantyRuleMapper).deleteById(2L);
        verify(warrantyRuleComponentMapper).delete(any());
        verify(warrantyRuleExclusionMapper).delete(any());
    }

    @Test
    @DisplayName("用例 16: 乐观锁并发冲突 -> 409，提示已被他人修改")
    void case16_optimisticLock_conflict_throws409() {
        WarrantyRule rule = new WarrantyRule();
        rule.setId(1L);
        rule.setIsPublished(false);
        rule.setPublishedAt(null);
        rule.setRowVersion(2); // 当前数据库版本是 2
        when(warrantyRuleMapper.selectById(1L)).thenReturn(rule);

        AdminRuleSaveRequest req = createSampleRequest("IT_PHONE_STD", 2);
        req.setRowVersion(1); // 客户端带着旧版本 1 提交

        BusinessException ex = assertThrows(BusinessException.class, () -> ruleService.updateDraft(1L, req, 100L));
        assertEquals(ErrorCode.ADMIN_RULE_VERSION_CONFLICT.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("用例 17: 编辑草稿子表 -> 子表全量覆盖替换")
    void case17_updateDraft_subTablesReplaced() {
        WarrantyRule rule = new WarrantyRule();
        rule.setId(1L);
        rule.setRuleCode("IT_PHONE_STD");
        rule.setVersionNo(1);
        rule.setIsPublished(false);
        rule.setPublishedAt(null);
        rule.setRowVersion(0);
        when(warrantyRuleMapper.selectById(1L)).thenReturn(rule);
        when(warrantyRuleMapper.updateById(any(WarrantyRule.class))).thenReturn(1);

        AdminRuleSaveRequest req = createSampleRequest("IT_PHONE_STD", 2);
        req.setRowVersion(0);

        ruleService.updateDraft(1L, req, 100L);

        // 验证先 delete 后 insert
        verify(warrantyRuleComponentMapper).delete(any());
        verify(warrantyRuleExclusionMapper).delete(any());
        verify(warrantyRuleComponentMapper).insert(any(WarrantyRuleComponent.class));
        verify(warrantyRuleExclusionMapper).insert(any(WarrantyRuleExclusion.class));
    }

    private AdminRuleSaveRequest createSampleRequest(String ruleCode, int authorityLevel) {
        AdminRuleSaveRequest req = new AdminRuleSaveRequest();
        req.setRuleCode(ruleCode);
        req.setBrandName("测试品牌");
        req.setCategoryCode("PHONE");
        req.setAuthorityLevel(authorityLevel);
        req.setEffectiveStartDate(LocalDate.of(2025, 1, 1));
        req.setStartDatePriority(List.of("INVOICE", "RECEIVE", "PURCHASE"));

        RuleComponentSaveDTO comp = new RuleComponentSaveDTO();
        comp.setComponentType("WHOLE");
        comp.setWarrantyMonths(12);
        req.setComponents(new ArrayList<>(List.of(comp)));

        RuleExclusionSaveDTO exc = new RuleExclusionSaveDTO();
        exc.setExclusionCode("LIQUID_DAMAGE");
        exc.setExclusionLabel("液体侵入");
        req.setExclusions(new ArrayList<>(List.of(exc)));

        return req;
    }
}
