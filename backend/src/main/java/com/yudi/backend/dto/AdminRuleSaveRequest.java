package com.yudi.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * 管理员规则新建/编辑草稿请求体。
 */
@Data
public class AdminRuleSaveRequest {

    @NotBlank(message = "规则编码不能为空")
    @Pattern(regexp = "^[A-Z][A-Z0-9_]{1,31}$", message = "编码需为大写字母开头的大写字母或数字或下划线，最长 32 位")
    private String ruleCode;

    @NotBlank(message = "品牌名称不能为空")
    @Size(max = 64, message = "品牌名称最多 64 个字符")
    private String brandName;

    @NotBlank(message = "品类编码不能为空")
    @Size(max = 32, message = "品类编码最多 32 个字符")
    private String categoryCode;

    private List<String> applicableModels = new ArrayList<>();

    private List<String> applicableChannels = new ArrayList<>();

    @NotNull(message = "权威等级不能为空")
    @Min(value = 1, message = "权威等级为 1 至 4")
    @Max(value = 4, message = "权威等级为 1 至 4")
    private Integer authorityLevel;

    @NotNull(message = "政策生效起始日不能为空")
    private LocalDate effectiveStartDate;

    private LocalDate effectiveEndDate;

    private List<String> startDatePriority = new ArrayList<>();

    private String fulfillmentMode;

    private String sourceUrl;

    @Size(max = 20000, message = "政策原文快照最多 20000 字符")
    private String policySnapshotText;

    @Valid
    private List<RuleComponentSaveDTO> components = new ArrayList<>();

    @Valid
    private List<RuleExclusionSaveDTO> exclusions = new ArrayList<>();

    private Integer rowVersion;
}
