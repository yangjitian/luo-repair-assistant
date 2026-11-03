package com.yudi.backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 发送注册验证码请求。
 *
 * @param userAccount 接收验证码的登录邮箱
 */
public record SendCodeRequest(

        @NotBlank(message = "登录邮箱不能为空")
        @Email(message = "登录邮箱格式不正确")
        @Size(max = 254, message = "登录邮箱不能超过 254 个字符")
        String userAccount) {
}
