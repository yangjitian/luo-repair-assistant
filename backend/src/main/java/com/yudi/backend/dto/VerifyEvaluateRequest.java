package com.yudi.backend.dto;

import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/**
 * 保修核验执行请求体。
 * 支持单项故障（旧版兼容）与多故障清单（新版漏斗流程）。
 */
@Data
public class VerifyEvaluateRequest {

    /**
     * 档案 ID（可选。若不传，则基于 brandName/modelExact/proofType 等 6 类事实直接进行核验并自动留存资产）
     */
    private Long assetId;

    /**
     * 品牌名称（如 Apple / 苹果 / Xiaomi / 小米 / 华为 / 荣耀 / vivo / OPPO 等）
     */
    private String brandName;

    /**
     * 子品牌归属（如 Redmi / iQOO / 一加 / realme 等）
     */
    private String subBrand;

    /**
     * 商业型号名称或用户任意输入（如 iPhone 16 Pro / 16p / Xiaomi 14 等）
     */
    private String modelExact;

    /**
     * 标准机型唯一标识（可选，如 apple_iphone16pro）
     */
    private String modelId;

    /**
     * 购买渠道：OFFICIAL（国行正规渠道）/ PARALLEL（非国行水货）/ SECOND_HAND（无凭证二手）
     */
    private String purchaseChannel;

    /**
     * 凭据类型：INVOICE（发票）/ RECEIPT（签收凭证）/ ACTIVATION（激活记录）/ PURCHASE（购买记录）
     */
    private String proofType;

    /**
     * 保修起算日（年月日）
     */
    private LocalDate startDate;

    /**
     * 附加保障类型：NONE（无，默认）/ OFFICIAL_EXTENDED（官方延保）/ ACCIDENTAL_SCREEN（碎屏险）
     */
    private String warrantyType;

    /**
     * 附加保障有效期截止日（可选）
     */
    private LocalDate warrantyEndDate;

    /**
     * 附加保障自付免赔额（元，可选）
     */
    private java.math.BigDecimal deductibleAmount;

    /**
     * 单故障部件编码（旧版兼容，若 faultItems 非空可不传）。
     */
    @Pattern(
            regexp = "^[A-Z0-9_]{1,32}$",
            message = "故障部件格式不合法"
    )
    private String faultComponent;

    @Size(max = 64, message = "故障部件名称最长 64 字符")
    private String faultComponentName;

    @Size(max = 2000, message = "故障描述最长 2000 字符")
    private String faultDesc;

    /**
     * 新版多选故障项列表（优先使用）。
     */
    private List<FaultItemRequest> faultItems;

    /**
     * 是否私拆或第三方维修（可选覆盖档案字段，不传以档案为准）。
     */
    private Boolean unauthorizedRepair;

    /**
     * 故障申报日（可选，为空时服务端默认为今天，不可晚于今天，不得早于最早购买类日期）。
     */
    private LocalDate reportDate;

    /**
     * 事实确认单四值答案：键为 exclusion_code，值为 TRUE / FALSE / UNKNOWN / UNANSWERED。
     */
    private Map<String, String> factAnswers;

    /**
     * 官方保外参考维修项 ID（可选）。
     */
    private Long servicePriceId;

    /**
     * 是否持久化保存核验记录（默认 true 兼容旧接口；为 false 时仅实时计算不落库保存，供用户调整选项时即时预览）。
     */
    private Boolean saveRecord = true;
}
