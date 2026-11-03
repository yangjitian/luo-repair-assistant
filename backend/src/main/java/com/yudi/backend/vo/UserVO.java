package com.yudi.backend.vo;

import cn.hutool.core.util.DesensitizedUtil;
import com.yudi.backend.entity.SysUser;

/**
 * 用户信息出参。禁止直接把 {@code SysUser} 返回前端（RULES.md §7）。
 *
 * <p>手机号在这里完成脱敏：库里存真实值（决策 D15），响应体永远只有 {@code 138****8000}。
 * 脱敏必须发生在服务端，交给前端做等于明文出网。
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
