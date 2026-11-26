package com.yudi.backend.controller.admin;

import com.yudi.backend.common.BaseResponse;
import com.yudi.backend.common.UserContext;
import com.yudi.backend.dto.AdminModelImportRequest;
import com.yudi.backend.dto.AdminModelQueryRequest;
import com.yudi.backend.dto.AdminModelSaveRequest;
import com.yudi.backend.service.AdminModelService;
import com.yudi.backend.vo.AdminModelDetailVO;
import com.yudi.backend.vo.AdminModelImportResultVO;
import com.yudi.backend.vo.AdminModelVO;
import com.yudi.backend.vo.PageVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "管理端 - 机型与备件报价库", description = "机型档案、备件报价维护、JSON 批量导入导出及即时缓存刷新")
@RestController
@RequestMapping("/api/admin/models")
@RequiredArgsConstructor
public class AdminModelController {

    private final AdminModelService adminModelService;

    @Operation(summary = "分页检索机型库（含数据缺口筛选）")
    @GetMapping
    public BaseResponse<PageVO<AdminModelVO>> pageModels(@Valid @ModelAttribute AdminModelQueryRequest request) {
        return BaseResponse.success(adminModelService.pageModels(request));
    }

    @Operation(summary = "获取机型及报价详情")
    @GetMapping("/{modelId}")
    public BaseResponse<AdminModelDetailVO> getModelDetail(@PathVariable("modelId") String modelId) {
        return BaseResponse.success(adminModelService.getModelDetail(modelId));
    }

    @Operation(summary = "新增机型及备件报价")
    @PostMapping
    public BaseResponse<String> createModel(@Valid @RequestBody AdminModelSaveRequest request) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(adminModelService.createModel(request, userId));
    }

    @Operation(summary = "编辑机型及备件报价")
    @PutMapping("/{modelId}")
    public BaseResponse<Void> updateModel(
            @PathVariable("modelId") String modelId,
            @Valid @RequestBody AdminModelSaveRequest request
    ) {
        Long userId = UserContext.require().userId();
        adminModelService.updateModel(modelId, request, userId);
        return BaseResponse.success();
    }

    @Operation(summary = "切换机型上下架状态")
    @PatchMapping("/{modelId}/status")
    public BaseResponse<Void> toggleStatus(
            @PathVariable("modelId") String modelId,
            @RequestBody Map<String, String> body
    ) {
        Long userId = UserContext.require().userId();
        String status = body != null ? body.get("status") : "ACTIVE";
        adminModelService.toggleStatus(modelId, status, userId);
        return BaseResponse.success();
    }

    @Operation(summary = "软删除机型")
    @DeleteMapping("/{modelId}")
    public BaseResponse<Void> deleteModel(@PathVariable("modelId") String modelId) {
        Long userId = UserContext.require().userId();
        adminModelService.softDeleteModel(modelId, userId);
        return BaseResponse.success();
    }

    @Operation(summary = "JSON 批量预校验与导入机型")
    @PostMapping("/import")
    public BaseResponse<AdminModelImportResultVO> importModels(@Valid @RequestBody AdminModelImportRequest request) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(adminModelService.importModels(request, userId));
    }

    @Operation(summary = "导出标准 JSON 格式机型与报价库")
    @GetMapping("/export")
    public BaseResponse<List<AdminModelDetailVO>> exportModels(@Valid @ModelAttribute AdminModelQueryRequest request) {
        return BaseResponse.success(adminModelService.exportModels(request));
    }
}
