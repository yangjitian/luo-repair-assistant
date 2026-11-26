package com.yudi.backend.vo;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 官方核验回填记录出参 VO。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Schema(description = "官方核实回填记录出参")
public class OfficialCheckRecordVO {

    @Schema(description = "回填记录 ID", example = "1")
    private Long id;

    @Schema(description = "资产 ID", example = "10")
    private Long assetId;

    @Schema(description = "用户 ID", example = "100")
    private Long userId;

    @Schema(description = "核实来源代码", example = "OFFICIAL_QUERY_PAGE")
    private String checkSource;

    @Schema(description = "核实来源中文", example = "官网查询页")
    private String checkSourceDesc;

    @Schema(description = "核实状态代码", example = "COVERED")
    private String resultStatus;

    @Schema(description = "核实状态中文", example = "在保")
    private String resultStatusDesc;

    @Schema(description = "核验范围部件代码", example = "WHOLE")
    private String scopeComponent;

    @Schema(description = "官方到期日", example = "2026-12-31")
    private LocalDate officialExpiryDate;

    @Schema(description = "核对日期", example = "2026-11-08")
    private LocalDate checkedOn;

    @Schema(description = "备注说明", example = "官方客服电话核实")
    private String note;

    @Schema(description = "登记时的关键字段快照（不含序列号与凭证号）")
    private Map<String, Object> basisSnapshot;

    @Schema(description = "当前是否有效（基于范围、状态、快照与时效判定）")
    private Boolean isValid;

    @Schema(description = "失效原因结构化说明（有效时为 null）")
    private String invalidReason;

    @Schema(description = "创建时间")
    private LocalDateTime createdAt;

    @Schema(description = "更新时间")
    private LocalDateTime updatedAt;
}
