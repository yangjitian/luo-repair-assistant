package com.yudi.backend.service;

import com.yudi.backend.dto.AdminRuleQueryRequest;
import com.yudi.backend.dto.AdminRuleSaveRequest;
import com.yudi.backend.vo.AdminRuleDetailVO;
import com.yudi.backend.vo.AdminRuleVO;
import com.yudi.backend.vo.PageVO;

/**
 * 管理员保修规则服务接口。
 */
public interface AdminWarrantyRuleService {

    /**
     * 分页查询规则列表。
     */
    PageVO<AdminRuleVO> pageRules(AdminRuleQueryRequest req);

    /**
     * 查询规则详情（含部件与免责排除项）。
     */
    AdminRuleDetailVO getRuleDetail(Long id);

    /**
     * 新建规则草稿。
     */
    Long createDraft(AdminRuleSaveRequest req, Long userId);

    /**
     * 修改规则草稿（仅限从未发布过的草稿）。
     */
    void updateDraft(Long id, AdminRuleSaveRequest req, Long userId);

    /**
     * 发布规则版本（严格经过三项前置校验）。
     */
    void publishRule(Long id, Integer rowVersion, Long userId);

    /**
     * 撤回规则版本。
     */
    void withdrawRule(Long id, Integer rowVersion, Long userId);

    /**
     * 基于已有版本派生新版本草稿（改政策唯一入口，自动收口源版本）。
     */
    Long deriveNewVersion(Long id, Integer rowVersion, Long userId);

    /**
     * 物理删除草稿（仅限从未发布过的草稿）。
     */
    void deleteDraft(Long id, Long userId);
}
