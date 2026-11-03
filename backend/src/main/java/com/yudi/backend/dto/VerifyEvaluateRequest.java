package com.yudi.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.util.Map;

/**
 * 保修核验执行请求体。
 */
@Data
public class VerifyEvaluateRequest {

    @NotNull(message = "档案 ID 不能为空")
    private Long assetId;

    @NotBlank(message = "故障部件不能为空")
    @Pattern(
            regexp = "^(WHOLE|MAINBOARD|PANEL|BATTERY|ADAPTER|CHARGING_CASE|EARBUD_UNIT)$",
            message = "故障部件取值不合法"
    )
    private String faultComponent;

    @Size(max = 64, message = "故障部件名称最长 64 字符")
    private String faultComponentName;

    @Size(max = 2000, message = "故障描述最长 2000 字符")
    private String faultDesc;

    @NotNull(message = "故障申报日不能为空")
    private LocalDate reportDate;

    /**
     * 事实确认单三值答案：键为 exclusion_code，值为 TRUE / FALSE / UNKNOWN。
     * Service 层进行键格式与值范围校验。
     */
    private Map<String, String> factAnswers;

    /**
     * 官方保外参考维修项 ID（可选）。
     * 当且仅当核验结论为第 4 级时计算经济性红线，随核验记录持久化写入 next_action.redline。
     */
    private Long servicePriceId;
}
