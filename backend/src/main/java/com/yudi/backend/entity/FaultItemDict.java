package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 标准故障条目字典实体，对应 fault_item_dict 表。
 */
@Data
@TableName("fault_item_dict")
public class FaultItemDict {

    /** 故障编码，如 FAULT_SCREEN_GLASS_BROKEN */
    @TableId
    private String faultCode;

    /** 故障分组：SCREEN / BATTERY / MAINBOARD / CAMERA_AUDIO / CONNECTIVITY / BODY / SENSOR / SOFTWARE / OTHER */
    private String faultGroup;

    /** 故障标准名称 */
    private String faultName;

    /** 默认责任属性：NON_HUMAN 性能/非人为 / HUMAN_DAMAGE 人为 / PENDING 待判 / SOFTWARE 软件 */
    private String defaultAttribution;

    /** 映射物理部件：PANEL, BATTERY, MAINBOARD, CAMERA, SPEAKER, CHARGING_PORT, BACK_COVER, HOUSING, SENSOR, WHOLE */
    private String mappedComponent;

    /** 严重度等级：LOW 轻微 / MEDIUM 中度 / HIGH 严重 */
    private String defaultSeverity;

    /** 是否启用 */
    private Boolean enabled;

    /** 排序顺序 */
    private Integer sortOrder;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
