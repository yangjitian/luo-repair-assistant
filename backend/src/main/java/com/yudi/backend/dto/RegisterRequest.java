package com.yudi.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * 注册请求。
 *
 * <p>没有单独的「用户名」字段：init.sql 里唯一的登录标识是 {@code sys_user.user_account}，
 * 且 {@code ck_sys_user_account_email} 强制它必须是邮箱格式（RULES.md §6 / 决策 D14），
 * 因此「用户名」就是邮箱账号，这里直接以 {@code userAccount} 暴露。
 * 昵称走 {@code displayName}，可空、非唯一。
 *
 * @param userAccount 登录邮箱，入库前统一转小写
 * @param password    明文口令，只在传输与校验瞬间存在，落库前转 BCrypt；
 *                    规则为 8-64 位且同时含字母与数字（RULES.md §6），与前端注册表单同口径
 * @param displayName 昵称，可空
 * @param code        邮箱验证码，由 /api/v1/auth/email-code 发送，一次性使用
 */
public record RegisterRequest(

        @NotBlank(message = "登录邮箱不能为空")
        @Email(message = "登录邮箱格式不正确")
        @Size(max = 254, message = "登录邮箱不能超过 254 个字符")
        String userAccount,

        @NotBlank(message = "密码不能为空")
        @Pattern(regexp = "^(?=.*[A-Za-z])(?=.*\\d).{8,64}$",
                message = "密码需为 8-64 位，且同时包含字母和数字")
        String password,

        @Size(max = 64, message = "昵称不能超过 64 个字符")
        String displayName,

        @NotBlank(message = "请输入邮箱验证码")
        @Pattern(regexp = "\\d{6}", message = "验证码为 6 位数字")
        String code) {
}
