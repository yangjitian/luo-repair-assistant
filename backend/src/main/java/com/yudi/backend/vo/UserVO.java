package com.yudi.backend.vo;

import cn.hutool.core.util.DesensitizedUtil;
import com.yudi.backend.entity.SysUser;

/**
 * 用户信息出参。
 *
 * <p>手机号在服务端完成脱敏，避免明文出网。
 *
 * @param id          用户 id
 * @param userAccount 登录邮箱
 * @param displayName 昵称，可空
 * @param phone       脱敏后的手机号，未填时为空串
 * @param role        角色
 * @param status      账号状态
 */
public record UserVO(
        Long id,
        String userAccount,
        String displayName,
        String phone,
        String role,
        String status) {

    public static UserVO from(SysUser user) {
        return new UserVO(
                user.getId(),
                user.getUserAccount(),
                user.getDisplayName(),
                DesensitizedUtil.mobilePhone(user.getPhone()),
                user.getRole(),
                user.getStatus());
    }
}
