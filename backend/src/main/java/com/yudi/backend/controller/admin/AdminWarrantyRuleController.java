package com.yudi.backend.controller.admin;

import com.yudi.backend.common.BaseResponse;
import com.yudi.backend.common.UserContext;
import com.yudi.backend.dto.AdminRowVersionRequest;
import com.yudi.backend.dto.AdminRuleQueryRequest;
import com.yudi.backend.dto.AdminRuleSaveRequest;
import com.yudi.backend.service.AdminWarrantyRuleService;
import com.yudi.backend.vo.AdminRuleDetailVO;
import com.yudi.backend.vo.AdminRuleVO;
import com.yudi.backend.vo.PageVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理员保修规则控制器。
 * 拦截器自动对 /api/v1/admin/** 实施 ADMIN 角色校验。
 */
@RestController
@RequestMapping("/api/v1/admin/rules")
@RequiredArgsConstructor
public class AdminWarrantyRuleController {

    private final AdminWarrantyRuleService adminWarrantyRuleService;

    @GetMapping
    public BaseResponse<PageVO<AdminRuleVO>> pageRules(@ModelAttribute AdminRuleQueryRequest req) {
        return BaseResponse.success(adminWarrantyRuleService.pageRules(req));
    }

    @GetMapping("/{id}")
    public BaseResponse<AdminRuleDetailVO> getRuleDetail(@PathVariable Long id) {
        return BaseResponse.success(adminWarrantyRuleService.getRuleDetail(id));
    }

    @PostMapping
    public BaseResponse<Long> createDraft(@Valid @RequestBody AdminRuleSaveRequest req) {
        Long userId = UserContext.require().userId();
        Long ruleId = adminWarrantyRuleService.createDraft(req, userId);
        return BaseResponse.success(ruleId);
    }

    @PutMapping("/{id}")
    public BaseResponse<Void> updateDraft(@PathVariable Long id, @Valid @RequestBody AdminRuleSaveRequest req) {
        Long userId = UserContext.require().userId();
        adminWarrantyRuleService.updateDraft(id, req, userId);
        return BaseResponse.success(null);
    }

    @PostMapping("/{id}/publish")
    public BaseResponse<Void> publishRule(
            @PathVariable Long id,
            @RequestBody(required = false) AdminRowVersionRequest req
    ) {
        Long userId = UserContext.require().userId();
        Integer rowVersion = req != null ? req.getRowVersion() : null;
        adminWarrantyRuleService.publishRule(id, rowVersion, userId);
        return BaseResponse.success(null);
    }

    @PostMapping("/{id}/withdraw")
    public BaseResponse<Void> withdrawRule(
            @PathVariable Long id,
            @RequestBody(required = false) AdminRowVersionRequest req
    ) {
        Long userId = UserContext.require().userId();
        Integer rowVersion = req != null ? req.getRowVersion() : null;
        adminWarrantyRuleService.withdrawRule(id, rowVersion, userId);
        return BaseResponse.success(null);
    }

    @PostMapping({"/{id}/new-version", "/{id}/derive"})
    public BaseResponse<Long> deriveNewVersion(
            @PathVariable Long id,
            @RequestBody(required = false) AdminRowVersionRequest req
    ) {
        Long userId = UserContext.require().userId();
        Integer rowVersion = req != null ? req.getRowVersion() : null;
        Long newId = adminWarrantyRuleService.deriveNewVersion(id, rowVersion, userId);
        return BaseResponse.success(newId);
    }

    @DeleteMapping("/{id}")
    public BaseResponse<Void> deleteDraft(@PathVariable Long id) {
        Long userId = UserContext.require().userId();
        adminWarrantyRuleService.deleteDraft(id, userId);
        return BaseResponse.success(null);
    }
}
