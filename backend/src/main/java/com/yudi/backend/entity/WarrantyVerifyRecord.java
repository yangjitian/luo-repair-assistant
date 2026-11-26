package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.yudi.backend.handler.JsonbListTypeHandler;
import com.yudi.backend.handler.JsonbMapTypeHandler;
import com.yudi.backend.handler.JsonbObjectTypeHandler;
import lombok.Data;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

/**
 * 保修核验记录实体（只增不改不删，不设乐观锁版本）。
 */
@Data
@TableName(value = "warranty_verify_record", autoResultMap = true)
public class WarrantyVerifyRecord {

    @TableId(type = IdType.AUTO)
    private Long id;

    private Long assetId;

    private Long userId;

    private String assetBrandSnapshot;

    private String assetModelSnapshot;

    /** 判定引擎版本：V1_LEGACY 旧六级 / V2_FUNNEL 新三级漏斗短路引擎 */
    private String decisionFunnelVersion;

    /** 整机综合判定结论（如 STATUTORY_FREE / COMMERCIAL_CLAIM / RECOMMEND_REPAIR / RECOMMEND_REPLACE / INFO_CONFLICT） */
    private String overallVerdict;

    /** 整机综合行动建议（如“优先走免费召回修屏幕，电池自费官方换新”） */
    private String overallAdvice;

    /** 一句话核心理由 */
    private String coreReason;

    /** 数据来源与置信度标注：LOCAL_RULE / NETWORK_REF / FALLBACK_RULE */
    private String dataSourceGrade;

    /** 私拆维修史快照 */
    private Boolean unauthorizedRepairSnapshot;

    /** 单故障部件编码（单故障模式或主故障，多故障模式下可为空或标为 MULTI） */
    private String faultComponent;

    private String faultComponentName;

    private String faultDesc;

    /** 多故障核验明细快照 JSONB 数组 */
    @TableField(value = "fault_items_detail", typeHandler = JsonbListTypeHandler.class)
    private List<Object> faultItemsDetail;

    private String primaryReasonCode;

    private String inputFingerprint;

    private Long sourceRecordId;

    private LocalDate reportDate;

    @TableField(value = "fact_answers", typeHandler = JsonbMapTypeHandler.class)
    private Map<String, String> factAnswers;

    @TableField(value = "fact_answer_meta", typeHandler = JsonbObjectTypeHandler.class)
    private Map<String, Object> factAnswerMeta;

    private Long matchedRuleId;

    @TableField(value = "matched_rule_ids", typeHandler = JsonbListTypeHandler.class)
    private List<String> matchedRuleIds;

    private String ruleCode;

    private Integer ruleVersionNo;

    private LocalDate calcStartDate;

    private LocalDate calcExpDate;

    private Integer appliedWarrantyMonths;

    private String warrantySource;

    private Integer verdictLevel;

    private String verdictStatus;

    @TableField(value = "evidence_package", typeHandler = JsonbObjectTypeHandler.class)
    private Map<String, Object> evidencePackage;

    @TableField(value = "next_action", typeHandler = JsonbObjectTypeHandler.class)
    private Map<String, Object> nextAction;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
