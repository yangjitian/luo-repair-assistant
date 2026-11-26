package com.yudi.backend.controller.admin;

import com.yudi.backend.common.BaseResponse;
import com.yudi.backend.common.UserContext;
import com.yudi.backend.entity.DecisionConfig;
import com.yudi.backend.service.DecisionConfigService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@Tag(name = "管理端 - 决策与折旧参数配置", description = "可视化配置换新推荐阈值、物损扣减权重与品牌机龄折旧率曲线")
@RestController
@RequestMapping("/api/admin/decision-config")
@RequiredArgsConstructor
public class AdminDecisionConfigController {

    private final DecisionConfigService decisionConfigService;

    @Operation(summary = "获取全量决策与折旧配置")
    @GetMapping
    public BaseResponse<List<DecisionConfig>> listAllConfigs() {
        return BaseResponse.success(decisionConfigService.listAllConfigs());
    }

    @Operation(summary = "更新指定配置项并即时刷新缓存")
    @PutMapping("/{configKey}")
    public BaseResponse<DecisionConfig> updateConfig(
            @PathVariable("configKey") String configKey,
            @RequestBody Map<String, Object> configValue
    ) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(decisionConfigService.updateConfig(configKey, configValue, userId));
    }

    @Operation(summary = "恢复系统默认参数配置")
    @PostMapping("/reset")
    public BaseResponse<List<DecisionConfig>> resetDefaults() {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(decisionConfigService.resetAllDefaults(userId));
    }
}
