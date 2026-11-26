package com.yudi.backend.engine.funnel;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 单项故障输入参数。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FaultItemParam {

    /** 标准故障编码，如 FAULT_SCREEN_GLASS_BROKEN */
    private String faultCode;

    /** 故障名称，如「外屏玻璃碎裂（显示正常）」 */
    private String faultName;

    /** 故障分组：SCREEN / BATTERY / MAINBOARD / CAMERA_AUDIO / CONNECTIVITY / BODY / SENSOR / SOFTWARE / OTHER */
    private String faultGroup;

    /** 物理部件类型：PANEL, BATTERY, MAINBOARD, CAMERA, SPEAKER, CHARGING_PORT, BACK_COVER, HOUSING, SENSOR, WHOLE */
    private String componentType;

    /** 责任属性：NON_HUMAN 性能/非人为 / HUMAN_DAMAGE 人为 / PENDING 待判 / SOFTWARE 软件 */
    private String faultAttribution;

    /** 严重度：LOW / MEDIUM / HIGH */
    private String severity;

    /** 用户自定义文字描述（当自定义故障时传入） */
    private String customText;
}
