package com.yudi.backend.controller;

import com.yudi.backend.common.BaseResponse;
import com.yudi.backend.common.UserContext;
import com.yudi.backend.dto.ComponentCreateRequest;
import com.yudi.backend.dto.ComponentUpdateRequest;
import com.yudi.backend.service.AssetComponentService;
import com.yudi.backend.vo.ComponentVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 资产核心部件接口。
 */
@Tag(name = "核心部件", description = "核心部件列表、添加、修改、删除")
@RestController
@RequestMapping("/api/v1/assets/{assetId}/components")
@RequiredArgsConstructor
public class AssetComponentController {

    private final AssetComponentService assetComponentService;

    @Operation(summary = "查询核心部件列表")
    @GetMapping
    public BaseResponse<List<ComponentVO>> listComponents(@PathVariable("assetId") Long assetId) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(assetComponentService.listComponents(assetId, userId));
    }

    @Operation(summary = "添加核心部件")
    @PostMapping
    public BaseResponse<Long> createComponent(
            @PathVariable("assetId") Long assetId,
            @Valid @RequestBody ComponentCreateRequest request
    ) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(assetComponentService.createComponent(assetId, request, userId));
    }

    @Operation(summary = "修改核心部件")
    @PutMapping("/{componentId}")
    public BaseResponse<Void> updateComponent(
            @PathVariable("assetId") Long assetId,
            @PathVariable("componentId") Long componentId,
            @Valid @RequestBody ComponentUpdateRequest request
    ) {
        Long userId = UserContext.require().userId();
        assetComponentService.updateComponent(assetId, componentId, request, userId);
        return BaseResponse.success();
    }

    @Operation(summary = "删除核心部件")
    @DeleteMapping("/{componentId}")
    public BaseResponse<Void> deleteComponent(
            @PathVariable("assetId") Long assetId,
            @PathVariable("componentId") Long componentId
    ) {
        Long userId = UserContext.require().userId();
        assetComponentService.deleteComponent(assetId, componentId, userId);
        return BaseResponse.success();
    }
}
