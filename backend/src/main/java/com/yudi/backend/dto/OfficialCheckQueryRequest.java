package com.yudi.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 分页查询官方核实回填入参。
 */
@Data
@Schema(description = "分页查询官方核实回填入参")
public class OfficialCheckQueryRequest {

    @NotNull(message = "资产ID不能为空")
    @Schema(description = "资产 ID", example = "1")
    private Long assetId;

    @Schema(description = "可选按部件范围筛选（7 值 ComponentType）", example = "WHOLE")
    private String scopeComponent;

    @Min(value = 1, message = "页码最小为 1")
    @Schema(description = "当前页码", example = "1")
    private Long pageNum = 1L;

    @Min(value = 1, message = "每页条数最小为 1")
    @Max(value = 100, message = "每页条数最大为 100")
    @Schema(description = "每页大小", example = "10")
    private Long pageSize = 10L;
}
