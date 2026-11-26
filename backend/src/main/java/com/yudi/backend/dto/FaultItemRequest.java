package com.yudi.backend.dto;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 多选故障单项核验参数。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FaultItemRequest {

    /** 故障标准编码，如 FAULT_SCREEN_GLASS_BROKEN */
    private String faultCode;

    /** 故障标准名称，如「外屏玻璃碎裂（显示正常）」 */
    @Size(max = 64, message = "故障名称不能超过 64 个字符")
    private String faultName;

    /** 故障分组，如 SCREEN / BATTERY */
    private String faultGroup;

    /** 部件类型，如 PANEL / BATTERY / MAINBOARD */
    private String componentType;

    /** 责任属性：NON_HUMAN / HUMAN_DAMAGE / PENDING / SOFTWARE */
    private String faultAttribution;

    /** 严重度：LOW / MEDIUM / HIGH */
    private String severity;

    /** 自定义故障补充描述（当 faultCode 为 FAULT_CUSTOM_OTHER 时） */
    @Size(max = 200, message = "自定义故障描述最长 200 字符")
    private String customText;
}
