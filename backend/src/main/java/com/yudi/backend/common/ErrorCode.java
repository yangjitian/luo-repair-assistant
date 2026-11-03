package com.yudi.backend.common;


import lombok.Getter;

@Getter
public enum ErrorCode {

    // 通用：400 参数与业务规则
    PARAMETER_ERROR(400, "参数错误"),
    PARAMETER_NULL(400, "参数为空"),
    PARAMETER_INVALID(400, "参数格式不正确"),
    OPERATION_FAILED(400, "操作失败，请稍后重试"),

    // 通用：401 身份
    NOT_LOGIN(401, "未登录"),
    TOKEN_INVALID(401, "登录状态无效，请重新登录"),
    TOKEN_EXPIRED(401, "登录已过期，请重新登录"),

    NO_PERMISSION(403, "无权限操作该资源"),

    NOT_FOUND(404, "资源不存在"),

    //通用：500 服务端
    SYSTEM_ERROR(500, "系统繁忙，请稍后重试"),
    SERVICE_UNAVAILABLE(500, "依赖服务暂不可用，请稍后重试"),

    // 业务：消费品档案
    ASSET_NOT_FOUND(404, "消费品档案不存在"),
    ASSET_STATUS_INVALID(400, "该商品已售出或报废，无法发起保修核验"),
    COMPONENT_NOT_FOUND(404, "部件记录不存在"),
    COMPONENT_DUPLICATE(400, "该商品下已存在同类型的同名部件"),
    EXTENDED_WARRANTY_NOT_FOUND(404, "延保记录不存在"),

    // ==================== 业务：认证 ====================
    /** 注册时登录账号重复；只提示「已注册」，不暴露该账号的其他信息 */
    USER_ACCOUNT_EXISTS(400, "该邮箱已被注册"),
    /** 登录失败统一文案：账号不存在与密码错误必须返回同一句话，避免账号枚举 */
    LOGIN_FAILED(401, "用户名或密码错误"),
    /** 账号存在且口令正确，但已被停用 */
    ACCOUNT_DISABLED(403, "账号已被禁用，请联系管理员"),
    /** 同一邮箱在冷却期内重复请求验证码 */
    EMAIL_CODE_TOO_FREQUENT(400, "验证码发送过于频繁，请稍后再试"),
    /** 验证码错误、已过期或已被使用 */
    EMAIL_CODE_INVALID(400, "验证码不正确或已失效"),
    /** SMTP 投递失败（网络、授权码、被退信等），对外只说失败，细节进日志 */
    EMAIL_SEND_FAILED(500, "验证码邮件发送失败，请稍后重试"),

    // ==================== 业务：凭证托管与四态抽取 ====================

    VOUCHER_NOT_FOUND(404, "凭证记录不存在"),
    VOUCHER_DUPLICATE(400, "该凭证已上传过，请勿重复提交"),
    VOUCHER_FILE_UNSUPPORTED(400, "仅支持 PDF、JPG、PNG 格式的凭证文件"),
    VOUCHER_EXTRACT_FAILED(400, "凭证识别失败，请上传清晰的发票、小票或保修卡"),
    VOUCHER_NOT_CONFIRMED(400, "凭证关键字段尚未人工确认，无法用于保修核验"),

    // ==================== 业务：版本化保修规则库 ====================

    /** 按品牌、品类与购买日期未检索到规则版本 */
    WARRANTY_RULE_NOT_FOUND(404, "适用的保修规则版本不存在"),
    /** 规则版本仍为草稿或已归档，不能用于核验 */
    WARRANTY_RULE_NOT_PUBLISHED(400, "该保修规则尚未发布，无法用于核验"),

    // ==================== 业务：管理员规则与渠道维护 (P3) ====================
    ADMIN_RULE_VERSION_CONFLICT(409, "该规则已被他人修改，请刷新后重试"),
    ADMIN_RULE_ALREADY_PUBLISHED(400, "该版本已发布，如需修改政策请派生新版本"),
    ADMIN_RULE_ALREADY_WITHDRAWN(400, "该版本未处于发布状态"),
    ADMIN_RULE_NOT_DRAFT(400, "只有草稿可以修改或删除"),
    ADMIN_RULE_PUBLISH_INVALID(400, "发布校验未通过"),
    ADMIN_CHANNEL_DUPLICATE(400, "该品牌 + 品类已存在渠道记录"),
    ADMIN_CHANNEL_NOT_FOUND(404, "官方渠道记录不存在"),

    // ==================== 业务：保修核验 ====================

    /** 保修核验快照不存在 */
    VERIFY_SNAPSHOT_NOT_FOUND(404, "保修核验记录不存在"),

    // ==================== 业务：第三方维修商与询价报价 ====================

    /** 维修商家档案不存在 */
    MERCHANT_NOT_FOUND(404, "维修商家不存在"),
    /** 商家未通过资质审核，不能接单报价 */
    MERCHANT_NOT_APPROVED(400, "维修商家未通过资质审核，暂不可接单报价"),
    /** 故障询价单不存在 */
    INQUIRY_NOT_FOUND(404, "故障询价单不存在"),
    /** 询价单已关闭或已完成，不再接受报价 */
    INQUIRY_CLOSED(400, "询价单已关闭，无法继续报价"),
    /** 同一商家对同一询价单重复报价 */
    QUOTE_DUPLICATE(400, "您已提交过该询价单的报价"),
    /** 报价履约状态流转不合法（如跳过收件直接完成） */
    QUOTE_STATUS_INVALID(400, "报价当前状态不允许该履约操作"),

    // ==================== 业务：多方案比选 ====================

    /** 通过硬约束过滤后可用于 TOPSIS 计算的方案不足 */
    DECISION_OPTIONS_INSUFFICIENT(400, "可用于比选的维修方案不足 2 个");

    private final Integer code;

    private final String message;

    ErrorCode(Integer code, String message) {
        this.code = code;
        this.message = message;
    }

}
