package com.yudi.backend.service;

import com.yudi.backend.dto.LoginRequest;
import com.yudi.backend.dto.RegisterRequest;
import com.yudi.backend.vo.LoginVO;
import com.yudi.backend.vo.UserVO;

/**
 * 认证服务：注册、登录、登出、查询当前用户。
 */
public interface AuthService {

    /**
     * 注册消费者账号。角色强制 CONSUMER，注册成功不自动登录。
     */
    UserVO register(RegisterRequest request);

    /**
     * 校验账号口令，签发令牌并写入 Redis 登录态。
     */
    LoginVO login(LoginRequest request);

    /**
     * 退出登录：删除当前用户的 Redis 登录态，令牌随即失效。
     */
    void logout();

    /**
     * 查询当前登录用户的最新信息。
     */
    UserVO currentUser();
}
