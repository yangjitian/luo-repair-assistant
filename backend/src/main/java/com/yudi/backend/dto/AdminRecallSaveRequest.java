package com.yudi.backend.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;

/**
 * 管理端新增/编辑官方召回与通病特例计划请求体。
 */
@Data
public class AdminRecallSaveRequest {

    @NotBlank(message = "召回计划名称不能为空")
    @Size(max = 128, message = "计划名称最长 128 字符")
    private String programName;

    @NotBlank(message = "品牌不能为空")
    @Size(max = 32, message = "品牌最长 32 字符")
    private String brand;

    /** 精确或泛化适用机型名称 / modelId 列表 */
    private List<String> applicableModels;

    /** 部件编码：PANEL / BATTERY / MAINBOARD / CAMERA / SPEAKER / CHARGING_PORT / BACK_COVER / WHOLE */
    @NotBlank(message = "涉及部件不能为空")
    @Size(max = 32, message = "部件编码最长 32 字符")
    private String faultComponent;

    /** 故障关键词数组，如 ["绿线", "无故黑屏"] */
    private List<String> symptomKeywords;

    /** 免费延保天数上限（为空表示长期/不限购机天数） */
    @Min(value = 1, message = "免费延保天数必须大于 0")
    private Integer freeUntilDays;

    private String claimCondition;

    @Size(max = 512, message = "公告链接最长 512 字符")
    private String announcementUrl;

    private LocalDate effectiveStartDate;

    private LocalDate effectiveEndDate;

    private Boolean enabled = true;
}
