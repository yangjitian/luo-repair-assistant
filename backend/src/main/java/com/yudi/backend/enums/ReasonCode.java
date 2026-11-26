package com.yudi.backend.enums;

import lombok.Getter;

/**
 * 保修核验原因码枚举。
 * 包含旧版六级原因码与新版三级漏斗核验原因码。
 */
@Getter
public enum ReasonCode {

    // === 新版三级漏斗引擎原因码 ===
    // 0. 前置逻辑拦截 (信息需核验)
    INFO_CONFLICT("前置事实逻辑冲突（如起算日晚于当前日、早于上市日、无凭二手填发票）"),
    START_DATE_BEFORE_RELEASE("保修起算日期早于机型国内官方发布日期"),
    START_DATE_AFTER_TODAY("保修起算日期晚于当前核验日期"),
    CHANNEL_PROOF_CONFLICT("购买渠道与填写的凭证类型存在逻辑矛盾"),

    // 1. 一级判定：法定免费与特例召回
    RECALL_HIT("命中官方质量召回或通病延保服务计划（直接击穿质保期，免费维修）"),
    STATUTORY_RETURN_7D("符合法定三包 7 日内退货/换货/免费修理政策"),
    STATUTORY_EXCHANGE_15D("符合法定三包 8–15 日内换货/免费修理政策"),
    STATUTORY_IN_WARRANTY("符合法定或厂商优待在保政策（质保期内免费维修）"),
    OFFICIAL_INSPECT_PENDING("故障属性待定，建议送品牌官方授权服务网点检测定责"),
    STATUTORY_EXCLUSION_HUMAN("判定为物理/进液等人为损坏，属于法定免责范畴"),
    UNAUTHORIZED_REPAIR_EXCLUDED("存在未经授权的拆解或第三方维修历史，法定免责"),

    // 2. 二级判定：商业保障理赔
    COMMERCIAL_CLAIM_HIT("命中延保/碎屏保/意外保等商业保障范围，可申请商业理赔"),
    COMMERCIAL_EXPIRED_OR_EXHAUSTED("商业保障已到期或可用理赔次数已耗尽"),

    // 3. 三级判定：自费决策
    RECOMMEND_REPAIR_OFFICIAL("自费维修报价显著低于设备残值，建议官方售后自费维修"),
    RECOMMEND_REPAIR_THIRD_PARTY("官方报价偏高但仍在合理范围，可酌情选择品质第三方维修"),
    RECOMMEND_REPLACE_HIGH_COST("维修报价超过设备残值警戒线（>50%残值），建议直接换新"),
    RECOMMEND_REPLACE_EOL("设备系统已停止大版本支持且机龄较长，建议直接换新"),
    RECOMMEND_RECYCLE_RISK("主板进水维修后存在较高二次故障隐患，建议直接残值回收"),
    PRICE_MISSING_NEED_QUOTE("未命中本地维修报价库，当前不含价格评估，建议现场核价"),

    // === 旧版确定性引擎原因码（全量保留以保障历史记录与旧版兼容性）===
    // L1: 无适用规则 (6码)
    NO_RULE_FOR_BRAND("品牌未建立任何保修政策"),
    NO_RULE_FOR_SPEC("未找到匹配当前型号/地区/渠道的政策"),
    NO_RULE_IN_PERIOD("当前日期处于政策版本空档期"),
    RULE_NO_COVERAGE("命中规则但不覆盖当前申请部件"),
    COMPONENT_NOT_IN_DICT("核验部件不在标准部件字典中"),
    CATEGORY_NOT_COVERED("品类不在支持范围内"),

    // L2: 免责排除 / 不予保修 (2码)
    EXCLUSION_HIT("触发免责排除条款"),
    NOT_TRANSFERABLE("二手转让不享受保修"),

    // L3: 待补信息 (5码)
    MISSING_MODEL("缺少具体型号信息"),
    MISSING_REGION("缺少购买/销售地区"),
    MISSING_CHANNEL("缺少购买渠道"),
    MISSING_CATEGORY_DETAIL("缺少品类细分类型"),
    MISSING_START_DATE("缺少保修起算日期"),

    // L4: 已过保 (1码)
    OUT_OF_WARRANTY("保修期限已届满"),

    // L5: 存疑 / 人工介入 (10码)
    RULE_CONFLICT("同层规则冲突"),
    POLICY_VERSION_AMBIGUOUS("政策版本区间存在歧义"),
    OFFICIAL_MISMATCH("官方核验结果与系统判定不符"),
    OFFICIAL_NOT_FOUND("官方渠道未查到保修信息"),
    TRANSFER_POLICY_UNKNOWN("二手转让政策未明确"),
    REFURBISHED_NOT_MODELED("翻新设备保修规则未建模"),
    EXCLUSION_UNCERTAIN("存在未确认或存疑的免责项"),
    EXTENDED_WARRANTY_ACTIVE("厂商过保但存在有效延保"),
    CHANNEL_PROMISE_ACTIVE("厂商过保但渠道承诺仍在保"),
    USER_PERIOD_UNPROVEN("用户自填期限未有有效依据支持"),

    // 附带提示码 (不改变评级, 6码)
    RULE_STALE_NOTICE("适用规则已超过复核周期"),
    STATUTORY_FLOOR_APPLIED("适用法定三包兜底标准"),
    STATUTORY_ONLY("仅享受法定三包保障"),
    USER_PERIOD_DIFFERS("用户登记期限与标准规则不同"),
    EXTENDED_WARRANTY_NOTE("附带延保保障提示"),
    CHANNEL_PROMISE_NOTE("附带渠道服务承诺提示");

    private final String description;

    ReasonCode(String description) {
        this.description = description;
    }

    public String getCode() {
        return name();
    }
}
