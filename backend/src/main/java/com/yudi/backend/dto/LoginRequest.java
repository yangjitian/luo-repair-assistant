package com.yudi.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 登录请求。
 *
 * <p>这里刻意不加 {@code @Email}：登录失败必须统一返回「用户名或密码错误」，
 * 若在参数校验阶段就因格式问题返回「邮箱格式不正确」，等于告诉对方「这个账号不可能是邮箱」，
 * 属于另一条账号枚举侧信道。格式不合法的输入走到查询自然查不到人，同样落到统一文案。
 *
 * @param userAccount 登录邮箱（大小写不敏感）
 * @param password    明文口令
 */
public record LoginRequest(

        @NotBlank(message = "登录邮箱不能为空")
        @Size(max = 254, message = "登录邮箱不能超过 254 个字符")
        String userAccount,

        @NotBlank(message = "密码不能为空")
        @Size(max = 64, message = "密码长度不能超过 64 个字符")
        String password) {
}
