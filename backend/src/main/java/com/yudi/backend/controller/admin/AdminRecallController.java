package com.yudi.backend.controller.admin;

import com.yudi.backend.common.BaseResponse;
import com.yudi.backend.common.UserContext;
import com.yudi.backend.dto.AdminRecallSaveRequest;
import com.yudi.backend.service.AdminRecallService;
import com.yudi.backend.vo.RecallProgramVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "管理端 - 召回与通病特例", description = "官方免费延保/召回计划维护，直连用户端一级漏斗")
@RestController
@RequestMapping("/api/admin/recalls")
@RequiredArgsConstructor
public class AdminRecallController {

    private final AdminRecallService adminRecallService;

    @Operation(summary = "查询召回与特例计划列表")
    @GetMapping
    public BaseResponse<List<RecallProgramVO>> listRecalls(
            @RequestParam(value = "brand", required = false) String brand,
            @RequestParam(value = "faultComponent", required = false) String faultComponent,
            @RequestParam(value = "enabled", required = false) Boolean enabled,
            @RequestParam(value = "keyword", required = false) String keyword
    ) {
        return BaseResponse.success(adminRecallService.listRecalls(brand, faultComponent, enabled, keyword));
    }

    @Operation(summary = "新增召回计划")
    @PostMapping
    public BaseResponse<Long> createRecall(@Valid @RequestBody AdminRecallSaveRequest request) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(adminRecallService.createRecall(request, userId));
    }

    @Operation(summary = "编辑召回计划")
    @PutMapping("/{id}")
    public BaseResponse<Void> updateRecall(
            @PathVariable("id") Long id,
            @Valid @RequestBody AdminRecallSaveRequest request
    ) {
        Long userId = UserContext.require().userId();
        adminRecallService.updateRecall(id, request, userId);
        return BaseResponse.success();
    }

    @Operation(summary = "启用/停用召回计划")
    @PatchMapping("/{id}/status")
    public BaseResponse<Void> toggleEnabled(
            @PathVariable("id") Long id,
            @RequestBody Map<String, Boolean> body
    ) {
        Long userId = UserContext.require().userId();
        boolean enabled = body != null && Boolean.TRUE.equals(body.get("enabled"));
        adminRecallService.toggleEnabled(id, enabled, userId);
        return BaseResponse.success();
    }

    @Operation(summary = "删除召回计划")
    @DeleteMapping("/{id}")
    public BaseResponse<Void> deleteRecall(@PathVariable("id") Long id) {
        Long userId = UserContext.require().userId();
        adminRecallService.deleteRecall(id, userId);
        return BaseResponse.success();
    }
}
