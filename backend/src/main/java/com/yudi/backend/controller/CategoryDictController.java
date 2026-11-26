package com.yudi.backend.controller;

import com.yudi.backend.common.BaseResponse;
import com.yudi.backend.service.CategoryDictService;
import com.yudi.backend.vo.CategoryVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 消费者品类只读字典接口。
 * 面向普通登录用户，仅返回启用状态的品类字典项。
 */
@Tag(name = "公共字典接口")
@RestController
@RequestMapping("/api/v1/dicts")
@RequiredArgsConstructor
public class CategoryDictController {

    private final CategoryDictService categoryDictService;

    @Operation(summary = "获取启用品类列表", description = "查询所有处于启用状态的设备品类字典，用于普通用户端下拉与展示")
    @GetMapping("/categories")
    public BaseResponse<List<CategoryVO>> listCategories() {
        return BaseResponse.success(categoryDictService.listEnabledCategories());
    }
}
