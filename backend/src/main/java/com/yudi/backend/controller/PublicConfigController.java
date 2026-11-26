package com.yudi.backend.controller;

import com.yudi.backend.common.BaseResponse;
import com.yudi.backend.service.AdminBrandService;
import com.yudi.backend.service.DecisionConfigService;
import com.yudi.backend.vo.BrandPolicyVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 公共配置与只读字典下发接口，供用户端与管理端保持完全一致的参数与品牌列表。
 */
@Tag(name = "公共只读配置", description = "下发决策参数配置与已启用品牌官方通道")
@RestController
@RequestMapping("/api/public")
@RequiredArgsConstructor
public class PublicConfigController {

    private final DecisionConfigService decisionConfigService;
    private final AdminBrandService adminBrandService;

    @Operation(summary = "获取实时生效的决策与折旧参数配置")
    @GetMapping("/decision-config")
    public BaseResponse<Map<String, Object>> getDecisionConfig() {
        return BaseResponse.success(decisionConfigService.getPublicDecisionConfig());
    }

    @Operation(summary = "获取当前已启用的品牌及官方服务通道列表")
    @GetMapping("/brands")
    public BaseResponse<List<BrandPolicyVO>> listPublicBrands() {
        return BaseResponse.success(adminBrandService.listActivePublicBrands());
    }
}
