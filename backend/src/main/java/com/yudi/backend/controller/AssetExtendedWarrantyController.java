package com.yudi.backend.controller;

import com.yudi.backend.common.BaseResponse;
import com.yudi.backend.common.UserContext;
import com.yudi.backend.dto.ExtendedWarrantyCreateRequest;
import com.yudi.backend.dto.ExtendedWarrantyUpdateRequest;
import com.yudi.backend.service.AssetExtendedWarrantyService;
import com.yudi.backend.vo.ExtendedWarrantyVO;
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
 * 资产延保记录接口。
 */
@Tag(name = "延保记录", description = "延保列表、添加、修改、删除")
@RestController
@RequestMapping("/api/v1/assets/{assetId}/extended-warranties")
@RequiredArgsConstructor
public class AssetExtendedWarrantyController {

    private final AssetExtendedWarrantyService assetExtendedWarrantyService;

    @Operation(summary = "查询延保记录列表")
    @GetMapping
    public BaseResponse<List<ExtendedWarrantyVO>> listExtendedWarranties(@PathVariable("assetId") Long assetId) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(assetExtendedWarrantyService.listExtendedWarranties(assetId, userId));
    }

    @Operation(summary = "添加延保记录")
    @PostMapping
    public BaseResponse<Long> createExtendedWarranty(
            @PathVariable("assetId") Long assetId,
            @Valid @RequestBody ExtendedWarrantyCreateRequest request
    ) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(assetExtendedWarrantyService.createExtendedWarranty(assetId, request, userId));
    }

    @Operation(summary = "修改延保记录")
    @PutMapping("/{warrantyId}")
    public BaseResponse<Void> updateExtendedWarranty(
            @PathVariable("assetId") Long assetId,
            @PathVariable("warrantyId") Long warrantyId,
            @Valid @RequestBody ExtendedWarrantyUpdateRequest request
    ) {
        Long userId = UserContext.require().userId();
        assetExtendedWarrantyService.updateExtendedWarranty(assetId, warrantyId, request, userId);
        return BaseResponse.success();
    }

    @Operation(summary = "删除延保记录")
    @DeleteMapping("/{warrantyId}")
    public BaseResponse<Void> deleteExtendedWarranty(
            @PathVariable("assetId") Long assetId,
            @PathVariable("warrantyId") Long warrantyId
    ) {
        Long userId = UserContext.require().userId();
        assetExtendedWarrantyService.deleteExtendedWarranty(assetId, warrantyId, userId);
        return BaseResponse.success();
    }
}
