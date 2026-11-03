package com.yudi.backend.enums;

/**
 * 用户角色，取值与 {@code sys_user.role} 的 CHECK（ck_sys_user_role）逐字一致。
 *
 * <p>MVP 只有两种角色：注册接口强制产生 {@link #CONSUMER}，{@link #ADMIN} 只能由初始化 SQL 创建。
 */
public enum UserRole {

    /** 消费者 */
    CONSUMER,

    /** 管理员 */
    ADMIN;

    /**
     * 按枚举名解析，非法值返回 {@code null}，由调用方决定如何应对，避免在解析处抛异常。
     */
    public static UserRole of(String name) {
        for (UserRole role : values()) {
            if (role.name().equals(name)) {
                return role;
            }
        }
        return null;
    }
}
