package com.yudi.backend.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;

/**
 * 新增官方核实回填入参。
 */
@Data
@Schema(description = "新增官方核实回填请求")
public class OfficialCheckCreateRequest {

    @NotNull(message = "资产ID不能为空")
    @Schema(description = "资产 ID", example = "1")
    private Long assetId;

    @NotBlank(message = "核实来源（checkSource）不能为空")
    @Schema(description = "核实来源：OFFICIAL_QUERY_PAGE / OFFICIAL_SERVICE_CALL / RECEIPT", example = "OFFICIAL_QUERY_PAGE")
    private String checkSource;

    @NotBlank(message = "核实结果状态（resultStatus）不能为空")
    @Schema(description = "核实状态：COVERED / EXPIRED / NOT_FOUND / OTHER", example = "COVERED")
    private String resultStatus;

    @NotBlank(message = "核验范围（scopeComponent）不能为空")
    @Schema(description = "核查部件范围（7 值 ComponentType）", example = "WHOLE")
    private String scopeComponent;

    @Schema(description = "官方到期日（选填）", example = "2026-12-31")
    private LocalDate officialExpiryDate;

    @NotNull(message = "核对日期（checkedOn）不能为空")
    @Schema(description = "用户核实日期（不得晚于今天）", example = "2026-11-08")
    private LocalDate checkedOn;

    @Size(max = 200, message = "备注最多200字")
    @Schema(description = "备注说明（不进导出结构）", example = "官方客服电话确认为整机在保")
    private String note;
}
