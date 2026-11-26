package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.FieldStrategy;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yudi.backend.handler.JsonbObjectTypeHandler;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Map;

/**
 * 官方渠道保修核实记录实体（官方回填）。
 */
@Data
@TableName(value = "official_check_record", autoResultMap = true)
public class OfficialCheckRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long assetId;

    private Long userId;

    /** 核实来源：OFFICIAL_QUERY_PAGE / OFFICIAL_SERVICE_CALL / RECEIPT */
    private String checkSource;

    /** 核实结果状态：COVERED / EXPIRED / NOT_FOUND / OTHER */
    private String resultStatus;

    /** 核实范围部件：WHOLE / MAINBOARD 等 ComponentType */
    private String scopeComponent;

    /** 官方到期日（可选，可清空） */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private LocalDate officialExpiryDate;

    /** 用户核对日期 */
    private LocalDate checkedOn;

    /** 备注说明（可清空） */
    @TableField(updateStrategy = FieldStrategy.ALWAYS)
    private String note;

    /** 关键字段快照 JSONB */
    @TableField(value = "basis_snapshot", typeHandler = JsonbObjectTypeHandler.class)
    private Map<String, Object> basisSnapshot;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
