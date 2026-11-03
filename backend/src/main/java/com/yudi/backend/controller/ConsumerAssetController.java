package com.yudi.backend.controller;

import com.yudi.backend.common.BaseResponse;
import com.yudi.backend.common.UserContext;
import com.yudi.backend.dto.AssetCreateRequest;
import com.yudi.backend.dto.AssetQueryRequest;
import com.yudi.backend.dto.AssetUpdateRequest;
import com.yudi.backend.service.ConsumerAssetService;
import com.yudi.backend.vo.AssetDetailVO;
import com.yudi.backend.vo.AssetStatsVO;
import com.yudi.backend.vo.AssetVO;
import com.yudi.backend.vo.PageVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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
 * 消费品档案接口。
 */
@Tag(name = "消费品档案", description = "档案列表、统计、详情、新建、编辑、逻辑删除")
@RestController
@RequestMapping("/api/v1/assets")
@RequiredArgsConstructor
public class ConsumerAssetController {

    private final ConsumerAssetService consumerAssetService;

    @Operation(summary = "分页查询档案列表", description = "支持关键字搜索（品牌/系列/型号）、品类筛选、服务状态筛选，仅返回当前用户数据")
    @GetMapping
    public BaseResponse<PageVO<AssetVO>> pageAssets(@Valid @ModelAttribute AssetQueryRequest request) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(consumerAssetService.pageAssets(request, userId));
    }

    @Operation(summary = "查询各服务状态统计", description = "统计当前用户全部、正常、故障、询价中、已售出、已报废数量")
    @GetMapping("/stats")
    public BaseResponse<AssetStatsVO> getStats() {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(consumerAssetService.getStats(userId));
    }

    @Operation(summary = "新建档案", description = "创建当前用户的消费品档案")
    @PostMapping
    public BaseResponse<Long> createAsset(@Valid @RequestBody AssetCreateRequest request) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(consumerAssetService.createAsset(request, userId));
    }

    @Operation(summary = "查询档案详情", description = "包含基础信息、挂载的核心部件列表、延保记录列表")
    @GetMapping("/{id}")
    public BaseResponse<AssetDetailVO> getAssetDetail(@PathVariable("id") Long id) {
        Long userId = UserContext.require().userId();
        return BaseResponse.success(consumerAssetService.getAssetDetail(id, userId));
    }

    @Operation(summary = "编辑更新档案", description = "覆盖更新可编辑字段")
    @PutMapping("/{id}")
    public BaseResponse<Void> updateAsset(@PathVariable("id") Long id, @Valid @RequestBody AssetUpdateRequest request) {
        Long userId = UserContext.require().userId();
        consumerAssetService.updateAsset(id, request, userId);
        return BaseResponse.success();
    }

    @Operation(summary = "逻辑删除档案", description = "逻辑删除当前用户档案，历史核验与子表保留")
    @DeleteMapping("/{id}")
    public BaseResponse<Void> deleteAsset(@PathVariable("id") Long id) {
        Long userId = UserContext.require().userId();
        consumerAssetService.deleteAsset(id, userId);
        return BaseResponse.success();
    }
}
