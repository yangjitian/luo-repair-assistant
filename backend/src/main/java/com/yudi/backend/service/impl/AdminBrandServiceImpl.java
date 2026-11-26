package com.yudi.backend.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.dto.AdminBrandSaveRequest;
import com.yudi.backend.entity.BrandAlias;
import com.yudi.backend.entity.BrandPolicy;
import com.yudi.backend.entity.BrandServiceChannel;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.mapper.BrandAliasMapper;
import com.yudi.backend.mapper.BrandPolicyMapper;
import com.yudi.backend.mapper.BrandServiceChannelMapper;
import com.yudi.backend.service.AdminBrandService;
import com.yudi.backend.util.BrandNormalizeUtils;
import com.yudi.backend.util.TimeUtils;
import com.yudi.backend.vo.BrandPolicyVO;
import com.yudi.backend.vo.OfficialServiceLinksVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
public class AdminBrandServiceImpl implements AdminBrandService {

    private final BrandPolicyMapper brandPolicyMapper;
    private final BrandServiceChannelMapper brandServiceChannelMapper;
    private final BrandAliasMapper brandAliasMapper;

    private volatile Map<String, BrandPolicyVO> cachedBrandMap;

    @Autowired
    public AdminBrandServiceImpl(
            @Autowired(required = false) BrandPolicyMapper brandPolicyMapper,
            @Autowired(required = false) BrandServiceChannelMapper brandServiceChannelMapper,
            @Autowired(required = false) BrandAliasMapper brandAliasMapper
    ) {
        this.brandPolicyMapper = brandPolicyMapper;
        this.brandServiceChannelMapper = brandServiceChannelMapper;
        this.brandAliasMapper = brandAliasMapper;
    }

    @Override
    public List<BrandPolicyVO> listAllBrands(String keyword, String status) {
        if (brandPolicyMapper == null) {
            return Collections.emptyList();
        }
        LambdaQueryWrapper<BrandPolicy> qw = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(status) && !"ALL".equalsIgnoreCase(status)) {
            qw.eq(BrandPolicy::getStatus, status.trim().toUpperCase());
        }
        qw.orderByAsc(BrandPolicy::getId);
        List<BrandPolicy> rows = brandPolicyMapper.selectList(qw);
        if (rows == null) {
            return Collections.emptyList();
        }
        String kw = StrUtil.isNotBlank(keyword) ? keyword.trim().toLowerCase() : null;
        return rows.stream()
                .map(this::toVO)
                .filter(vo -> {
                    if (kw == null) return true;
                    boolean matchBrand = vo.getBrand() != null && vo.getBrand().toLowerCase().contains(kw);
                    boolean matchCn = vo.getBrandCn() != null && vo.getBrandCn().toLowerCase().contains(kw);
                    boolean matchSub = vo.getSubBrands() != null && vo.getSubBrands().stream().anyMatch(s -> s.toLowerCase().contains(kw));
                    return matchBrand || matchCn || matchSub;
                })
                .toList();
    }

    @Override
    public BrandPolicyVO getBrandDetail(Long id) {
        if (id == null || brandPolicyMapper == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "品牌政策不存在");
        }
        BrandPolicy row = brandPolicyMapper.selectById(id);
        if (row == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "品牌政策不存在");
        }
        return toVO(row);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createBrand(AdminBrandSaveRequest req, Long operatorId) {
        validateRequest(req);
        String canonicalBrand = normalizeBrandKey(req.getBrand());
        BrandPolicy dup = brandPolicyMapper.selectOne(
                new LambdaQueryWrapper<BrandPolicy>().eq(BrandPolicy::getBrand, canonicalBrand)
        );
        if (dup != null) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "品牌标识已存在: " + canonicalBrand);
        }

        BrandPolicy entity = new BrandPolicy();
        entity.setBrand(canonicalBrand);
        applySaveFields(entity, req, operatorId);
        brandPolicyMapper.insert(entity);

        syncLegacyTables(entity);
        evictCache();
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateBrand(Long id, AdminBrandSaveRequest req, Long operatorId) {
        validateRequest(req);
        BrandPolicy entity = brandPolicyMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "品牌政策不存在");
        }
        String nextBrand = normalizeBrandKey(req.getBrand());
        if (!nextBrand.equals(entity.getBrand())) {
            BrandPolicy dup = brandPolicyMapper.selectOne(
                    new LambdaQueryWrapper<BrandPolicy>().eq(BrandPolicy::getBrand, nextBrand)
            );
            if (dup != null && !dup.getId().equals(id)) {
                throw new BusinessException(ErrorCode.PARAMETER_INVALID, "品牌标识已被占用: " + nextBrand);
            }
            entity.setBrand(nextBrand);
        }
        applySaveFields(entity, req, operatorId);
        brandPolicyMapper.updateById(entity);

        syncLegacyTables(entity);
        evictCache();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleStatus(Long id, String status, Long operatorId) {
        BrandPolicy entity = brandPolicyMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "品牌政策不存在");
        }
        String normStatus = StrUtil.isNotBlank(status) ? status.trim().toUpperCase() : "ACTIVE";
        if (!"ACTIVE".equals(normStatus) && !"DISABLED".equals(normStatus)) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "状态必须为 ACTIVE 或 DISABLED");
        }
        entity.setStatus(normStatus);
        entity.setUpdatedBy(operatorId);
        entity.setUpdatedAt(TimeUtils.now());
        brandPolicyMapper.updateById(entity);
        evictCache();
    }

    @Override
    public List<BrandPolicyVO> listActivePublicBrands() {
        return getCachedMap().values().stream()
                .filter(v -> "ACTIVE".equalsIgnoreCase(v.getStatus()))
                .toList();
    }

    @Override
    public OfficialServiceLinksVO resolveOfficialLinks(String brand, String serviceBrand) {
        BrandPolicyVO policy = resolvePolicyByBrand(StrUtil.isNotBlank(serviceBrand) ? serviceBrand : brand);
        if (policy == null && StrUtil.isNotBlank(brand) && StrUtil.isNotBlank(serviceBrand)) {
            policy = resolvePolicyByBrand(brand);
        }
        if (policy != null) {
            return OfficialServiceLinksVO.builder()
                    .brand(policy.getBrand())
                    .brandCn(policy.getBrandCn())
                    .warrantyQueryUrl(trimOrNull(policy.getWarrantyQueryUrl()))
                    .serviceCenterUrl(trimOrNull(policy.getServiceCenterUrl()))
                    .sparePartPriceUrl(trimOrNull(policy.getSparePartPriceUrl()))
                    .officialSupportPhone(trimOrNull(policy.getOfficialSupportPhone()))
                    .build();
        }
        // 兼容兜底：若 brand_policy 暂未迁移，回退读取 brand_service_channel
        if (brandServiceChannelMapper != null && StrUtil.isNotBlank(brand)) {
            String canon = BrandNormalizeUtils.toCanonicalBrand(brand);
            List<BrandServiceChannel> channels = brandServiceChannelMapper.selectList(
                    new LambdaQueryWrapper<BrandServiceChannel>().eq(BrandServiceChannel::getCategoryCode, "PHONE")
            );
            if (channels != null) {
                for (BrandServiceChannel c : channels) {
                    if (canon.equalsIgnoreCase(BrandNormalizeUtils.toCanonicalBrand(c.getBrandName()))) {
                        return OfficialServiceLinksVO.builder()
                                .brand(canon)
                                .brandCn(c.getBrandName())
                                .warrantyQueryUrl(trimOrNull(c.getWarrantyQueryUrl()))
                                .serviceCenterUrl(trimOrNull(c.getServiceMapUrl()))
                                .sparePartPriceUrl(trimOrNull(c.getOnlineRepairUrl()))
                                .officialSupportPhone(trimOrNull(c.getOfficialHotline()))
                                .build();
                    }
                }
            }
        }
        return null;
    }

    @Override
    public BrandPolicyVO resolvePolicyByBrand(String brand) {
        if (StrUtil.isBlank(brand)) {
            return null;
        }
        Map<String, BrandPolicyVO> map = getCachedMap();
        String key = BrandNormalizeUtils.toCanonicalBrand(brand);
        if (map.containsKey(key)) {
            return map.get(key);
        }
        String rawLower = brand.trim().toLowerCase().replaceAll("\\s+", "");
        if (map.containsKey(rawLower)) {
            return map.get(rawLower);
        }
        for (BrandPolicyVO vo : map.values()) {
            if (vo.getSubBrands() != null) {
                for (String sub : vo.getSubBrands()) {
                    if (sub != null && sub.trim().toLowerCase().replaceAll("\\s+", "").equals(rawLower)) {
                        return vo;
                    }
                }
            }
        }
        return null;
    }

    @Override
    public boolean existsBrand(String brand) {
        if (StrUtil.isBlank(brand)) {
            return false;
        }
        BrandPolicyVO found = resolvePolicyByBrand(brand);
        if (found != null) {
            return true;
        }
        String canon = BrandNormalizeUtils.toCanonicalBrand(brand);
        return List.of("apple", "huawei", "xiaomi", "oppo", "vivo", "honor").contains(canon);
    }

    public void evictCache() {
        cachedBrandMap = null;
    }

    private Map<String, BrandPolicyVO> getCachedMap() {
        Map<String, BrandPolicyVO> snap = cachedBrandMap;
        if (snap != null) {
            return snap;
        }
        Map<String, BrandPolicyVO> loaded = new LinkedHashMap<>();
        if (brandPolicyMapper != null) {
            try {
                List<BrandPolicy> rows = brandPolicyMapper.selectList(
                        new LambdaQueryWrapper<BrandPolicy>().orderByAsc(BrandPolicy::getId)
                );
                if (rows != null) {
                    for (BrandPolicy row : rows) {
                        loaded.put(row.getBrand().toLowerCase(), toVO(row));
                    }
                }
            } catch (Exception e) {
                log.warn("加载 brand_policy 表失败，回退旧渠道表兜底: {}", e.getMessage());
            }
        }
        cachedBrandMap = loaded;
        return loaded;
    }

    private void validateRequest(AdminBrandSaveRequest req) {
        validateOptionalHttpUrl(req.getWarrantyQueryUrl(), "官方保修查询链接");
        validateOptionalHttpUrl(req.getServiceCenterUrl(), "官方服务网点链接");
        validateOptionalHttpUrl(req.getSparePartPriceUrl(), "官方备件报价链接");
        if (req.getLaborFeeByPart() != null) {
            for (Map.Entry<String, Object> entry : req.getLaborFeeByPart().entrySet()) {
                if (entry.getValue() == null) continue;
                try {
                    double v = Double.parseDouble(entry.getValue().toString());
                    if (v < 0) {
                        throw new BusinessException(ErrorCode.PARAMETER_INVALID, "人工费不能为负数");
                    }
                } catch (NumberFormatException e) {
                    throw new BusinessException(ErrorCode.PARAMETER_INVALID, "人工费必须为数字: " + entry.getKey());
                }
            }
        }
    }

    public static void validateOptionalHttpUrl(String url, String fieldName) {
        if (StrUtil.isBlank(url)) {
            return;
        }
        String trimmed = url.trim();
        String lower = trimmed.toLowerCase();
        if (!lower.startsWith("http://") && !lower.startsWith("https://")) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, fieldName + " 必须以 http:// 或 https:// 开头");
        }
        try {
            URI uri = URI.create(trimmed);
            if (StrUtil.isBlank(uri.getHost())) {
                throw new BusinessException(ErrorCode.PARAMETER_INVALID, fieldName + " 缺少合法域名");
            }
        } catch (BusinessException e) {
            throw e;
        } catch (Exception e) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, fieldName + " URL 格式不合法");
        }
    }

    private String normalizeBrandKey(String raw) {
        return raw.trim().toLowerCase().replaceAll("\\s+", "");
    }

    private void applySaveFields(BrandPolicy entity, AdminBrandSaveRequest req, Long operatorId) {
        entity.setBrandCn(req.getBrandCn().trim());
        entity.setSubBrands(req.getSubBrands() != null ? req.getSubBrands().stream().filter(StrUtil::isNotBlank).map(String::trim).distinct().toList() : Collections.emptyList());
        entity.setBaseWarrantyDays(req.getBaseWarrantyDays() != null ? req.getBaseWarrantyDays() : 365);
        entity.setWarrantyStartRule(StrUtil.blankToDefault(req.getWarrantyStartRule(), "INVOICE_FIRST"));
        entity.setAllowNoInvoice(req.getAllowNoInvoice() != null ? req.getAllowNoInvoice() : Boolean.TRUE);
        entity.setNoInvoiceRule(StrUtil.blankToDefault(req.getNoInvoiceRule(), "MANUFACTURE_DATE_PLUS_90_DAYS"));
        entity.setLaborIncluded(Boolean.TRUE.equals(req.getLaborIncluded()));
        entity.setLaborFeeByPart(req.getLaborFeeByPart() != null ? new LinkedHashMap<>(req.getLaborFeeByPart()) : defaultLaborFeeMap(entity.getLaborIncluded()));
        entity.setCareServiceRules(req.getCareServiceRules() != null ? new LinkedHashMap<>(req.getCareServiceRules()) : Collections.emptyMap());
        entity.setWarrantyQueryUrl(trimOrNull(req.getWarrantyQueryUrl()));
        entity.setServiceCenterUrl(trimOrNull(req.getServiceCenterUrl()));
        entity.setSparePartPriceUrl(trimOrNull(req.getSparePartPriceUrl()));
        entity.setOfficialSupportPhone(trimOrNull(req.getOfficialSupportPhone()));
        String status = StrUtil.isNotBlank(req.getStatus()) ? req.getStatus().trim().toUpperCase() : "ACTIVE";
        entity.setStatus("DISABLED".equals(status) ? "DISABLED" : "ACTIVE");
        entity.setUpdatedBy(operatorId);
        entity.setUpdatedAt(TimeUtils.now());
    }

    private Map<String, Object> defaultLaborFeeMap(boolean included) {
        int val = included ? 0 : 50;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("screen", val);
        m.put("battery", val);
        m.put("back_glass", val);
        m.put("motherboard", val);
        return m;
    }

    private void syncLegacyTables(BrandPolicy policy) {
        // 1. 同步到 brand_service_channel（保证消费者端官方渠道 lookup 实时更新）
        if (brandServiceChannelMapper != null) {
            try {
                List<BrandServiceChannel> channels = brandServiceChannelMapper.selectList(
                        new LambdaQueryWrapper<BrandServiceChannel>().eq(BrandServiceChannel::getCategoryCode, "PHONE")
                );
                BrandServiceChannel matched = channels != null ? channels.stream()
                        .filter(c -> policy.getBrand().equalsIgnoreCase(BrandNormalizeUtils.toCanonicalBrand(c.getBrandName())))
                        .findFirst().orElse(null) : null;
                if (matched == null) {
                    BrandServiceChannel c = new BrandServiceChannel();
                    c.setBrandName(policy.getBrandCn());
                    c.setCategoryCode("PHONE");
                    c.setOfficialHotline(policy.getOfficialSupportPhone());
                    c.setWarrantyQueryUrl(policy.getWarrantyQueryUrl());
                    c.setServiceMapUrl(policy.getServiceCenterUrl());
                    c.setOnlineRepairUrl(policy.getSparePartPriceUrl());
                    c.setRemark("由管理端品牌政策同步");
                    c.setVerifiedOn(TimeUtils.today());
                    brandServiceChannelMapper.insert(c);
                } else {
                    matched.setOfficialHotline(policy.getOfficialSupportPhone());
                    matched.setWarrantyQueryUrl(policy.getWarrantyQueryUrl());
                    matched.setServiceMapUrl(policy.getServiceCenterUrl());
                    matched.setOnlineRepairUrl(policy.getSparePartPriceUrl());
                    matched.setVerifiedOn(TimeUtils.today());
                    brandServiceChannelMapper.updateById(matched);
                }
            } catch (Exception e) {
                log.warn("同步 brand_service_channel 失败（不影响主流程）: {}", e.getMessage());
            }
        }
        // 2. 同步子品牌别名到 brand_alias
        if (brandAliasMapper != null) {
            upsertAlias(policy.getBrand(), policy.getBrand());
            upsertAlias(policy.getBrand(), policy.getBrandCn());
            if (policy.getSubBrands() != null) {
                for (String sub : policy.getSubBrands()) {
                    upsertAlias(policy.getBrand(), sub);
                }
            }
        }
    }

    private void upsertAlias(String canonical, String rawAlias) {
        if (StrUtil.isBlank(rawAlias)) return;
        String norm = BrandNormalizeUtils.normalize(rawAlias);
        if (StrUtil.isBlank(norm)) return;
        try {
            BrandAlias exist = brandAliasMapper.selectOne(
                    new LambdaQueryWrapper<BrandAlias>().eq(BrandAlias::getAliasNorm, norm)
            );
            if (exist == null) {
                BrandAlias a = new BrandAlias();
                a.setCanonicalName(canonical);
                a.setAliasNorm(norm);
                a.setEnabled(true);
                brandAliasMapper.insert(a);
            }
        } catch (Exception ignored) {
        }
    }

    private String trimOrNull(String s) {
        return StrUtil.isBlank(s) ? null : s.trim();
    }

    private BrandPolicyVO toVO(BrandPolicy row) {
        return BrandPolicyVO.builder()
                .id(row.getId())
                .brand(row.getBrand())
                .brandCn(row.getBrandCn())
                .subBrands(row.getSubBrands() != null ? row.getSubBrands() : Collections.emptyList())
                .baseWarrantyDays(row.getBaseWarrantyDays())
                .warrantyStartRule(row.getWarrantyStartRule())
                .allowNoInvoice(row.getAllowNoInvoice())
                .noInvoiceRule(row.getNoInvoiceRule())
                .laborIncluded(row.getLaborIncluded())
                .laborFeeByPart(row.getLaborFeeByPart() != null ? row.getLaborFeeByPart() : Collections.emptyMap())
                .careServiceRules(row.getCareServiceRules() != null ? row.getCareServiceRules() : Collections.emptyMap())
                .warrantyQueryUrl(row.getWarrantyQueryUrl())
                .serviceCenterUrl(row.getServiceCenterUrl())
                .sparePartPriceUrl(row.getSparePartPriceUrl())
                .officialSupportPhone(row.getOfficialSupportPhone())
                .status(row.getStatus())
                .updatedBy(row.getUpdatedBy())
                .createdAt(row.getCreatedAt())
                .updatedAt(row.getUpdatedAt())
                .build();
    }
}
