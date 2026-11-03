package com.yudi.backend.controller;

import com.yudi.backend.common.BaseResponse;
import com.yudi.backend.dto.LoginRequest;
import com.yudi.backend.dto.RegisterRequest;
import com.yudi.backend.dto.SendCodeRequest;
import com.yudi.backend.service.AuthService;
import com.yudi.backend.service.RegisterCodeService;
import com.yudi.backend.vo.LoginVO;
import com.yudi.backend.vo.UserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 认证接口。
 *
 * <p>路径前缀取 {@code /api/v1}（RULES.md §7），因此是 {@code /api/v1/auth/**} 而不是 {@code /api/auth/**}。
 * Controller 里只做「收参 → 调 service → 包响应」，不含任何业务判断（RULES.md §7）。
 */
@Tag(name = "认证", description = "注册、登录、登出、当前用户")
@RestController
@RequestMapping("/api/v1/auth")
@RequiredArgsConstructor
public class AuthController {

    private final AuthService authService;

    private final RegisterCodeService registerCodeService;

    @Operation(summary = "发送注册验证码", description = "给未注册邮箱发送 6 位验证码；同一邮箱 60 秒内只能发一次，5 分钟内有效")
    @PostMapping("/email-code")
    public BaseResponse<Void> sendEmailCode(@Valid @RequestBody SendCodeRequest request) {
        registerCodeService.send(request.userAccount());
        return BaseResponse.success();
    }

    @Operation(summary = "注册", description = "只能注册 CONSUMER；需携带邮箱验证码，注册成功不自动登录")
    @PostMapping("/register")
    public BaseResponse<UserVO> register(@Valid @RequestBody RegisterRequest request) {
        return BaseResponse.success(authService.register(request));
    }

    @Operation(summary = "登录", description = "返回 JWT 与用户信息；账号不存在与口令错误返回同一文案")
    @PostMapping("/login")
    public BaseResponse<LoginVO> login(@Valid @RequestBody LoginRequest request) {
        return BaseResponse.success(authService.login(request));
    }

    @Operation(summary = "登出", description = "删除 Redis 登录态，令牌立即失效")
    @PostMapping("/logout")
    public BaseResponse<Void> logout() {
        authService.logout();
        return BaseResponse.success();
    }

    @Operation(summary = "当前登录用户", description = "用于校验令牌链路；手机号已脱敏")
    @GetMapping("/me")
    public BaseResponse<UserVO> me() {
        return BaseResponse.success(authService.currentUser());
    }
}
