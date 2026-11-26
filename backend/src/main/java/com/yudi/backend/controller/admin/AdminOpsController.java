package com.yudi.backend.controller.admin;

import com.yudi.backend.common.BaseResponse;
import com.yudi.backend.common.UserContext;
import com.yudi.backend.dto.AdminAuditLogQueryRequest;
import com.yudi.backend.service.AdminOpsService;
import com.yudi.backend.vo.AdminAuditLogVO;
import com.yudi.backend.vo.AdminDashboardOverviewVO;
import com.yudi.backend.vo.PageVO;
import com.yudi.backend.vo.UnmatchedQueueVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Tag(name = "管理端 - 运营看板、未命中队列与审计日志", description = "全局指标聚合、未命中机型反哺队列及脱敏核验审计")
@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
public class AdminOpsController {

    private final AdminOpsService adminOpsService;

    @Operation(summary = "运营看板总览数据")
    @GetMapping("/dashboard/overview")
    public BaseResponse<AdminDashboardOverviewVO> getDashboardOverview() {
        return BaseResponse.success(adminOpsService.getDashboardOverview());
    }

    @Operation(summary = "分页查询未命中机型队列")
    @GetMapping("/unmatched-queue")
    public BaseResponse<PageVO<UnmatchedQueueVO>> pageUnmatchedQueue(
            @RequestParam(value = "status", required = false, defaultValue = "PENDING") String status,
            @RequestParam(value = "page", defaultValue = "1") long page,
            @RequestParam(value = "size", defaultValue = "20") long size
    ) {
        return BaseResponse.success(adminOpsService.pageUnmatchedQueue(status, page, size));
    }

    @Operation(summary = "忽略指定未命中机型队列记录")
    @PatchMapping("/unmatched-queue/{id}/ignore")
    public BaseResponse<Void> ignoreUnmatchedModel(@PathVariable("id") Long id) {
        Long userId = UserContext.require().userId();
        adminOpsService.ignoreUnmatchedModel(id, userId);
        return BaseResponse.success();
    }

    @Operation(summary = "只读分页查询脱敏核验审计记录")
    @GetMapping("/audit-logs")
    public BaseResponse<PageVO<AdminAuditLogVO>> pageAuditLogs(@Valid @ModelAttribute AdminAuditLogQueryRequest request) {
        return BaseResponse.success(adminOpsService.pageAuditLogs(request));
    }

    @Operation(summary = "查询脱敏核验审计详情")
    @GetMapping("/audit-logs/{id}")
    public BaseResponse<AdminAuditLogVO> getAuditLogDetail(@PathVariable("id") Long id) {
        return BaseResponse.success(adminOpsService.getAuditLogDetail(id));
    }
}
