package com.yudi.backend.service.impl;

import cn.hutool.core.util.RandomUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.config.AppRedisProperties;
import com.yudi.backend.config.RegisterCodeProperties;
import com.yudi.backend.entity.SysUser;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.exception.ThrowUtils;
import com.yudi.backend.mapper.SysUserMapper;
import com.yudi.backend.service.RegisterCodeService;
import com.yudi.backend.util.AccountUtils;
import com.yudi.backend.util.RedisKeyUtils;
import jakarta.mail.internet.MimeMessage;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;

/**
 * 注册验证码实现。
 *
 * <p>两个 Redis 键各司其职：
 * <ul>
 *     <li>{@code {prefix}:register:code:{邮箱}} → 验证码本身，TTL 即有效期；</li>
 *     <li>{@code {prefix}:register:code:limit:{邮箱}} → 冷却标记，存在即拒绝重发。</li>
 * </ul>
 * 验证码只在服务端生成与核对，邮件正文里也不回显账号信息，避免被转发后泄露更多。
 *
 * <p>发送失败时必须把两个键都删掉：否则用户既收不到信、又因为冷却标记而五分钟内不能重试。
 */
@Service
@RequiredArgsConstructor
public class RegisterCodeServiceImpl implements RegisterCodeService {

    private static final Logger log = LoggerFactory.getLogger(RegisterCodeServiceImpl.class);

    private static final String MAIL_SUBJECT = "【保修决策助手】注册验证码";

    private final SysUserMapper sysUserMapper;

    private final StringRedisTemplate stringRedisTemplate;

    private final AppRedisProperties appRedisProperties;

    private final RegisterCodeProperties registerCodeProperties;

    private final JavaMailSender mailSender;

    /** 发件人：优先 app.mail.from，未配置时退回 SMTP 登录账号 */
    @Value("${app.mail.from:${spring.mail.username}}")
    private String fromAddress;

    @Override
    public void send(String userAccount) {
        String account = AccountUtils.normalize(userAccount);

        Long existing = sysUserMapper.selectCount(
                Wrappers.<SysUser>lambdaQuery().eq(SysUser::getUserAccount, account));
        // 已注册的邮箱不必再发码；与注册接口的重复提示保持一致，不额外暴露信息
        ThrowUtils.throwIf(existing != null && existing > 0, ErrorCode.USER_ACCOUNT_EXISTS);

        String prefix = appRedisProperties.keyPrefix();
        String limitKey = RedisKeyUtils.registerCodeLimitKey(prefix, account);
        Boolean acquired = stringRedisTemplate.opsForValue()
                .setIfAbsent(limitKey, "1", registerCodeProperties.resendInterval());
        ThrowUtils.throwIf(!Boolean.TRUE.equals(acquired), ErrorCode.EMAIL_CODE_TOO_FREQUENT);

        String code = RandomUtil.randomNumbers(registerCodeProperties.length());
        String codeKey = RedisKeyUtils.registerCodeKey(prefix, account);
        stringRedisTemplate.opsForValue().set(codeKey, code, registerCodeProperties.ttl());

        try {
            deliver(account, code, registerCodeProperties.ttl().toMinutes());
        } catch (Exception e) {
            stringRedisTemplate.delete(codeKey);
            stringRedisTemplate.delete(limitKey);
            // 授权码错误、被退信、网络不通都落到这里；对外只说失败，细节只进日志
            log.error("注册验证码邮件发送失败：to={}", account, e);
            throw new BusinessException(ErrorCode.EMAIL_SEND_FAILED, ErrorCode.EMAIL_SEND_FAILED.getMessage(), e);
        }
    }

    @Override
    public void verify(String userAccount, String code) {
        String account = AccountUtils.normalize(userAccount);
        String codeKey = RedisKeyUtils.registerCodeKey(appRedisProperties.keyPrefix(), account);
        String cached = stringRedisTemplate.opsForValue().get(codeKey);
        ThrowUtils.throwIf(StrUtil.isBlank(cached) || !cached.equals(StrUtil.trim(code)),
                ErrorCode.EMAIL_CODE_INVALID);
        // 一次性：验证通过立刻删掉，重放同一个码会走「已失效」
        stringRedisTemplate.delete(codeKey);
    }

    private void deliver(String to, String code, long validMinutes) throws Exception {
        MimeMessage message = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(message, false, StandardCharsets.UTF_8.name());
        helper.setFrom(fromAddress);
        helper.setTo(to);
        helper.setSubject(MAIL_SUBJECT);
        helper.setText(buildText(code, validMinutes), false);
        mailSender.send(message);
    }

    private static String buildText(String code, long validMinutes) {
        return """
                您好，

                您正在注册「保修决策助手」，本次验证码为：

                    %s

                验证码 %d 分钟内有效，且只能使用一次。请勿转告他人。
                如果这不是您本人的操作，忽略本邮件即可，您的邮箱不会被注册。

                —— 个人消费品保修识别与维修决策系统
                """.formatted(code, validMinutes);
    }
}
