package com.yudi.backend.controller.admin;

import com.yudi.backend.common.BaseResponse;
import com.yudi.backend.common.UserContext;
import com.yudi.backend.dto.AdminBrandSaveRequest;
import com.yudi.backend.service.AdminBrandService;
import com.yudi.backend.vo.BrandPolicyVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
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

@Tag(name = "管理端 - 品牌政策与官方通道", description = "维护品牌质保政策、人工费规则、商业险自付及官方通道外链")
@RestController
@RequestMapping("/api/admin/brands")
@RequiredArgsConstructor
public class AdminBrandController {

    private final AdminBrandService adminBrandService;

    @Operation(summary = "查询品牌政策列表")
    @GetMapping
    public BaseResponse<List<BrandPolicyVO>> listBrands(
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "status", required = false) String status
    ) {
        return BaseResponse.success(adminBrandService.listAllBrands(keyword, status));
    }

    @Operation(summary = "获取品牌政策详情")
    @GetMapping("/{id}")
    public BaseResponse<BrandPolicyVO> getBrandDetail(@PathVariable("id") Long id) {
        return BaseResponse.success(adminBrandService.getBrandDetail(id));
    }

    @Operation(summary = "新增品牌政策")
    @PostMapping
    public BaseResponse<Long> createBrand(@Valid @RequestBody AdminBrandSaveRequest request) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(adminBrandService.createBrand(request, userId));
    }

    @Operation(summary = "编辑品牌政策")
    @PutMapping("/{id}")
    public BaseResponse<Void> updateBrand(
            @PathVariable("id") Long id,
            @Valid @RequestBody AdminBrandSaveRequest request
    ) {
        Long userId = UserContext.require().userId();
        adminBrandService.updateBrand(id, request, userId);
        return BaseResponse.success();
    }

    @Operation(summary = "切换品牌启用状态")
    @PatchMapping("/{id}/status")
    public BaseResponse<Void> toggleStatus(
            @PathVariable("id") Long id,
            @RequestBody Map<String, String> body
    ) {
        Long userId = UserContext.require().userId();
        String status = body != null ? body.get("status") : "ACTIVE";
        adminBrandService.toggleStatus(id, status, userId);
        return BaseResponse.success();
    }
}
