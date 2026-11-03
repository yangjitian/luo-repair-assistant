package com.yudi.backend.service;

/**
 * 注册邮箱验证码：发送与校验。
 */
public interface RegisterCodeService {

    /**
     * 给指定邮箱发一封带验证码的邮件。
     *
     * @param userAccount 登录邮箱（大小写不敏感）
     */
    void send(String userAccount);

    /**
     * 校验验证码；通过后立即作废，保证一次性。
     *
     * @param userAccount 登录邮箱
     * @param code        用户提交的验证码
     */
    void verify(String userAccount, String code);
}
