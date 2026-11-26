package com.yudi.backend.util;

import cn.hutool.core.lang.Validator;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.entity.OfficialSourceDomain;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.List;

/**
 * 来源链接与域名白名单校验器。
 * 规则：
 * 1. 仅 https 协议；
 * 2. 不含用户信息段（@）；
 * 3. 不是 IP 地址（IPv4 / IPv6）；
 * 4. 主机名等于 official_source_domain 中已启用的 domain，或条目 include_subdomains=true 时以 . + domain 结尾；
 * 5. 白名单为空时一律拒绝。
 */
public final class SourceDomainValidator {

    private SourceDomainValidator() {
    }

    /**
     * 校验 source_url 是否满足发布门槛前置第 1 项
     *
     * @param sourceUrl      来源链接
     * @param enabledDomains 已启用的官方域名白名单列表
     */
    public static void validateSourceUrl(String sourceUrl, List<OfficialSourceDomain> enabledDomains) {
        if (sourceUrl == null || sourceUrl.isBlank()) {
            throw new BusinessException(ErrorCode.ADMIN_RULE_PUBLISH_INVALID, "来源链接（source_url）不能为空");
        }

        URI uri;
        try {
            uri = new URI(sourceUrl);
        } catch (URISyntaxException e) {
            throw new BusinessException(ErrorCode.ADMIN_RULE_PUBLISH_INVALID, "来源链接格式不合法: " + e.getMessage());
        }

        // 1. 仅 https
        if (!"https".equalsIgnoreCase(uri.getScheme())) {
            throw new BusinessException(ErrorCode.ADMIN_RULE_PUBLISH_INVALID, "来源链接必须使用 https 协议（当前: " + uri.getScheme() + "）");
        }

        // 2. 不含用户信息段 (@)
        if (uri.getUserInfo() != null || uri.getRawUserInfo() != null) {
            throw new BusinessException(ErrorCode.ADMIN_RULE_PUBLISH_INVALID, "来源链接不得包含用户信息（@）");
        }

        // 3. 不是 IP 地址
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            throw new BusinessException(ErrorCode.ADMIN_RULE_PUBLISH_INVALID, "来源链接缺少有效主机名");
        }
        if (Validator.isIpv4(host) || Validator.isIpv6(host) || host.matches("^\\d+\\.\\d+\\.\\d+\\.\\d+$") || host.contains(":")) {
            throw new BusinessException(ErrorCode.ADMIN_RULE_PUBLISH_INVALID, "来源链接主机名不能为 IP 地址: " + host);
        }
        if ("localhost".equalsIgnoreCase(host)) {
            throw new BusinessException(ErrorCode.ADMIN_RULE_PUBLISH_INVALID, "来源链接主机名不能为 localhost: " + host);
        }

        // 4. 白名单校验
        if (enabledDomains == null || enabledDomains.isEmpty()) {
            throw new BusinessException(ErrorCode.ADMIN_RULE_PUBLISH_INVALID, "官方域名白名单为空或无启用条目，拒绝发布");
        }

        String hostLower = host.toLowerCase();
        boolean matched = false;
        for (OfficialSourceDomain domainItem : enabledDomains) {
            if (domainItem == null || domainItem.getDomain() == null) {
                continue;
            }
            String domainLower = domainItem.getDomain().trim().toLowerCase();
            if (hostLower.equals(domainLower)) {
                matched = true;
                break;
            }
            if (Boolean.TRUE.equals(domainItem.getIncludeSubdomains()) && hostLower.endsWith("." + domainLower)) {
                matched = true;
                break;
            }
        }

        if (!matched) {
            throw new BusinessException(ErrorCode.ADMIN_RULE_PUBLISH_INVALID, "来源链接域名 [" + host + "] 不在官方域名白名单中或未启用");
        }
    }

    /**
     * 判断给定查询链接是否通过官方域名白名单（供消费者端渠道入口复用）。
     * 规则与 validateSourceUrl 一致，但不抛异常，返回 boolean。
     *
     * @param url            待检查的查询链接
     * @param enabledDomains 已启用的官方域名白名单列表
     * @return true 若通过白名单，否则 false
     */
    public static boolean isAllowedQueryUrl(String url, List<OfficialSourceDomain> enabledDomains) {
        if (url == null || url.isBlank()) {
            return false;
        }
        URI uri;
        try {
            uri = new URI(url);
        } catch (URISyntaxException e) {
            return false;
        }

        // 1. 仅 https
        if (!"https".equalsIgnoreCase(uri.getScheme())) {
            return false;
        }

        // 2. 不含用户信息段 (@)
        if (uri.getUserInfo() != null || uri.getRawUserInfo() != null) {
            return false;
        }

        // 3. 不是 IP 地址 / localhost
        String host = uri.getHost();
        if (host == null || host.isBlank()) {
            return false;
        }
        if (Validator.isIpv4(host) || Validator.isIpv6(host) || host.matches("^\\d+\\.\\d+\\.\\d+\\.\\d+$") || host.contains(":")) {
            return false;
        }
        if ("localhost".equalsIgnoreCase(host)) {
            return false;
        }

        // 4. 白名单校验
        if (enabledDomains == null || enabledDomains.isEmpty()) {
            return false;
        }

        String hostLower = host.toLowerCase();
        for (OfficialSourceDomain domainItem : enabledDomains) {
            if (domainItem == null || domainItem.getDomain() == null) {
                continue;
            }
            String domainLower = domainItem.getDomain().trim().toLowerCase();
            if (hostLower.equals(domainLower)) {
                return true;
            }
            if (Boolean.TRUE.equals(domainItem.getIncludeSubdomains()) && hostLower.endsWith("." + domainLower)) {
                return true;
            }
        }

        return false;
    }

    /**
     * 从 URL 中安全提取主机名（用于展示域名文字）。
     *
     * @param url 待解析的 URL
     * @return 主机名，若解析失败返回 null
     */
    public static String extractHost(String url) {
        if (url == null || url.isBlank()) {
            return null;
        }
        try {
            URI uri = new URI(url);
            return uri.getHost();
        } catch (URISyntaxException e) {
            return null;
        }
    }
}
