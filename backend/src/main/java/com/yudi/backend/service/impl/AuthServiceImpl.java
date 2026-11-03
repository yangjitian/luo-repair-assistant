package com.yudi.backend.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.common.UserContext;
import com.yudi.backend.config.AppRedisProperties;
import com.yudi.backend.dto.LoginRequest;
import com.yudi.backend.dto.RegisterRequest;
import com.yudi.backend.entity.SysUser;
import com.yudi.backend.enums.UserRole;
import com.yudi.backend.enums.UserStatus;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.exception.ThrowUtils;
import com.yudi.backend.mapper.SysUserMapper;
import com.yudi.backend.service.AuthService;
import com.yudi.backend.service.RegisterCodeService;
import com.yudi.backend.util.AccountUtils;
import com.yudi.backend.util.JwtUtils;
import com.yudi.backend.util.RedisKeyUtils;
import com.yudi.backend.vo.LoginVO;
import com.yudi.backend.vo.UserVO;
import lombok.RequiredArgsConstructor;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 认证服务实现。
 *
 * <p>登录态用「每用户一个键」表达：{@code {prefix}:login:token:{userId}} → 当前令牌。
 * 这样设计的后果是同一账号只保留最后一次登录的令牌——旧令牌因与 Redis 中的值不一致而失效，
 * 属于有意为之（换设备登录即踢掉旧会话），也让登出能立刻让令牌作废，不必等 JWT 自然过期。
 */
@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final SysUserMapper sysUserMapper;

    private final PasswordEncoder passwordEncoder;

    private final JwtUtils jwtUtils;

    private final StringRedisTemplate stringRedisTemplate;

    private final AppRedisProperties appRedisProperties;

    private final RegisterCodeService registerCodeService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserVO register(RegisterRequest request) {
        String userAccount = AccountUtils.normalize(request.userAccount());

        // 先验码再查重：没拿到邮箱所有权的人不该知道这个邮箱是否已注册；验码通过即作废
        registerCodeService.verify(userAccount, request.code());

        Long existing = sysUserMapper.selectCount(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUserAccount, userAccount));
        ThrowUtils.throwIf(existing != null && existing > 0, ErrorCode.USER_ACCOUNT_EXISTS);

        SysUser user = new SysUser();
        user.setUserAccount(userAccount);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        // 角色写死 CONSUMER：请求体里即使带了 role 也不会被读取，管理员只能由初始化 SQL 创建
        user.setRole(UserRole.CONSUMER.name());
        user.setDisplayName(StrUtil.trimToNull(request.displayName()));
        user.setStatus(UserStatus.ACTIVE.name());

        try {
            sysUserMapper.insert(user);
        } catch (DuplicateKeyException e) {
            // 并发注册时 selectCount 会同时通过，最终由 uk_sys_user_account 拦下，翻译成同一个业务错误
            throw new BusinessException(ErrorCode.USER_ACCOUNT_EXISTS);
        }
        return UserVO.from(user);
    }

    @Override
    public LoginVO login(LoginRequest request) {
        String userAccount = AccountUtils.normalize(request.userAccount());
        SysUser user = sysUserMapper.selectOne(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUserAccount, userAccount));

        // 账号不存在与口令错误必须落到同一句话，避免账号枚举；先验口令再判状态，
        // 这样「账号被禁用 + 口令错误」也不会泄露账号确实存在
        ThrowUtils.throwIf(user == null || !passwordEncoder.matches(request.password(), user.getPasswordHash()),
                ErrorCode.LOGIN_FAILED);
        ThrowUtils.throwIf(!UserStatus.ACTIVE.name().equals(user.getStatus()), ErrorCode.ACCOUNT_DISABLED);

        String token = jwtUtils.createToken(user.getId(), user.getRole());
        stringRedisTemplate.opsForValue().set(
                RedisKeyUtils.loginTokenKey(appRedisProperties.keyPrefix(), user.getId()),
                token,
                jwtUtils.tokenTtl());

        return new LoginVO(token, jwtUtils.tokenTtl().toSeconds(), UserVO.from(user));
    }

    @Override
    public void logout() {
        Long userId = UserContext.require().userId();
        stringRedisTemplate.delete(RedisKeyUtils.loginTokenKey(appRedisProperties.keyPrefix(), userId));
    }

    @Override
    public UserVO currentUser() {
        Long userId = UserContext.require().userId();
        SysUser user = sysUserMapper.selectById(userId);
        ThrowUtils.throwIf(user == null, ErrorCode.NOT_FOUND, "用户不存在");
        ThrowUtils.throwIf(!UserStatus.ACTIVE.name().equals(user.getStatus()), ErrorCode.ACCOUNT_DISABLED);
        return UserVO.from(user);
    }
}
