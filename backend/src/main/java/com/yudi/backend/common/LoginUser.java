package com.yudi.backend.common;

/**
 * 当前请求的登录身份。
 *
 * <p>只保存令牌里已有的最小信息，不放 {@code SysUser} 实体：拦截器每次请求都查一次库不划算，
 * 而且后续业务一律按 userId 再查，能保证读到的是最新数据。
 *
 * @param userId 用户 id
 * @param role   角色，取值见 {@link com.yudi.backend.enums.UserRole}
 */
public record LoginUser(Long userId, String role) {
}
