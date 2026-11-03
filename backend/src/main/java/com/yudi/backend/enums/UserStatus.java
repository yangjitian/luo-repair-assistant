package com.yudi.backend.enums;

/**
 * 账号状态，取值与 {@code sys_user.status} 的 CHECK（ck_sys_user_status）逐字一致。
 *
 * <p>用户不做物理删除，停用即置 {@link #DISABLED}（RULES.md §3.5）。
 */
public enum UserStatus {

    /** 正常 */
    ACTIVE,

    /** 禁用 */
    DISABLED;

    public static UserStatus of(String name) {
        for (UserStatus status : values()) {
            if (status.name().equals(name)) {
                return status;
            }
        }
        return null;
    }
}
