package com.yudi.backend.util;

import cn.hutool.core.util.StrUtil;

import java.util.Locale;

/**
 * 登录账号（邮箱）归一化。
 *
 * <p>DB 强制小写，所以「写入」与「查询」两侧必须用同一套归一规则，
 */
public final class AccountUtils {

    private AccountUtils() {
    }

    public static String normalize(String userAccount) {
        return StrUtil.trim(userAccount).toLowerCase(Locale.ROOT);
    }
}
