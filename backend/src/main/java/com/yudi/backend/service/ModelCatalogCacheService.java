package com.yudi.backend.service;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yudi.backend.entity.PhoneModel;
import com.yudi.backend.mapper.PhoneModelMapper;
import com.yudi.backend.util.BrandNormalizeUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 手机机型库归一化检索与热缓存服务。
 * <p>
 * 管理端新增、编辑、导入、上下架、软删除任意机型后立即调用 {@link #refresh()}，
 * 保证用户端机型搜索与决策引擎即时识别最新机型与别名。
 */
@Service
public class ModelCatalogCacheService {

    private final PhoneModelMapper phoneModelMapper;
    private volatile List<PhoneModel> activeModelsCache;

    @Autowired
    public ModelCatalogCacheService(@Autowired(required = false) PhoneModelMapper phoneModelMapper) {
        this.phoneModelMapper = phoneModelMapper;
    }

    public List<PhoneModel> listActiveModels() {
        List<PhoneModel> snap = activeModelsCache;
        if (snap == null) {
            snap = loadActiveModels();
            activeModelsCache = snap;
        }
        return snap;
    }

    public synchronized void refresh() {
        activeModelsCache = loadActiveModels();
    }

    private List<PhoneModel> loadActiveModels() {
        if (phoneModelMapper == null) {
            return Collections.emptyList();
        }
        try {
            List<PhoneModel> list = phoneModelMapper.selectList(
                    new LambdaQueryWrapper<PhoneModel>()
                            .and(w -> w.eq(PhoneModel::getStatus, "ACTIVE").or().isNull(PhoneModel::getStatus))
                            .orderByDesc(PhoneModel::getReleaseDate)
                            .orderByAsc(PhoneModel::getModelId)
            );
            return list != null ? List.copyOf(list) : Collections.emptyList();
        } catch (Exception e) {
            // 兜底：若库尚未执行扩展列迁移脚本则直接读取全表
            List<PhoneModel> list = phoneModelMapper.selectList(null);
            return list != null ? List.copyOf(list) : Collections.emptyList();
        }
    }

    /**
     * 按品牌、系列、关键字检索激活态机型（含全称、modelId、别名大小写与去空格归一化匹配）。
     */
    public List<PhoneModel> searchActiveModels(String brand, String subBrand, String keyword) {
        String canonBrand = StrUtil.isNotBlank(brand) ? BrandNormalizeUtils.toCanonicalBrand(brand) : null;
        String subTarget = StrUtil.isNotBlank(subBrand) ? subBrand.trim().toLowerCase() : null;
        String kw = StrUtil.isNotBlank(keyword) ? keyword.trim().toLowerCase() : null;
        String kwNoSpace = kw != null ? kw.replaceAll("\\s+", "") : null;

        List<PhoneModel> matched = listActiveModels().stream()
                .filter(m -> canonBrand == null || matchesBrand(m, canonBrand))
                .filter(m -> subTarget == null || (m.getSubBrand() != null && m.getSubBrand().trim().toLowerCase().equals(subTarget)))
                .filter(m -> kw == null || matchesKeyword(m, kw, kwNoSpace))
                .toList();

        if (kwNoSpace == null) {
            return matched;
        }

        return matched.stream()
                .sorted(Comparator
                        .comparingInt((PhoneModel m) -> relevanceScore(m, kwNoSpace))
                        .thenComparingInt(m -> m.getModelName() != null ? m.getModelName().length() : 0)
                        .thenComparing((PhoneModel a, PhoneModel b) -> {
                            LocalDate da = a.getReleaseDate() != null ? a.getReleaseDate() : LocalDate.MIN;
                            LocalDate db = b.getReleaseDate() != null ? b.getReleaseDate() : LocalDate.MIN;
                            return db.compareTo(da);
                        }))
                .toList();
    }

    /**
     * 归一化精确查找单款机型（支持 modelId、全称、逗号别名全字匹配及模糊包含匹配）。
     */
    public PhoneModel findNormalized(String brand, String modelExact, String modelId) {
        List<PhoneModel> models = listActiveModels();
        if (models.isEmpty()) {
            return null;
        }
        if (StrUtil.isNotBlank(modelId)) {
            String targetId = modelId.trim();
            for (PhoneModel m : models) {
                if (targetId.equalsIgnoreCase(m.getModelId())) {
                    return m;
                }
            }
        }
        if (StrUtil.isBlank(modelExact)) {
            return null;
        }
        String clean = modelExact.trim().toLowerCase();
        String noSpace = clean.replaceAll("\\s+", "");
        String canonBrand = StrUtil.isNotBlank(brand) ? BrandNormalizeUtils.toCanonicalBrand(brand) : null;

        List<PhoneModel> brandScoped = canonBrand != null
                ? models.stream().filter(m -> matchesBrand(m, canonBrand)).toList()
                : models;

        // 1. 全称或 modelId 精确命中
        for (PhoneModel m : brandScoped) {
            String mName = m.getModelName() != null ? m.getModelName().trim().toLowerCase() : "";
            String mNoSpace = mName.replaceAll("\\s+", "");
            if (clean.equals(mName) || noSpace.equals(mNoSpace) || noSpace.equalsIgnoreCase(m.getModelId())) {
                return m;
            }
        }
        // 2. 别名全字命中
        for (PhoneModel m : brandScoped) {
            if (StrUtil.isNotBlank(m.getAliases())) {
                for (String alias : m.getAliases().split(",")) {
                    String a = alias.trim().toLowerCase();
                    String aNoSpace = a.replaceAll("\\s+", "");
                    if (clean.equals(a) || noSpace.equals(aNoSpace)) {
                        return m;
                    }
                }
            }
        }
        // 3. 若未限品牌或未命中，尝试跨品牌别名精确命中（例如子品牌差异场景）
        if (!brandScoped.equals(models)) {
            for (PhoneModel m : models) {
                String mName = m.getModelName() != null ? m.getModelName().trim().toLowerCase() : "";
                String mNoSpace = mName.replaceAll("\\s+", "");
                if (clean.equals(mName) || noSpace.equals(mNoSpace) || noSpace.equalsIgnoreCase(m.getModelId())) {
                    return m;
                }
                if (StrUtil.isNotBlank(m.getAliases())) {
                    for (String alias : m.getAliases().split(",")) {
                        String aNoSpace = alias.trim().toLowerCase().replaceAll("\\s+", "");
                        if (noSpace.equals(aNoSpace)) {
                            return m;
                        }
                    }
                }
            }
        }
        // 4. 模糊包含匹配（仅在品牌作用域内）
        return brandScoped.stream()
                .filter(m -> matchesKeyword(m, clean, noSpace))
                .sorted(Comparator.comparingInt((PhoneModel m) -> relevanceScore(m, noSpace))
                        .thenComparing((PhoneModel a, PhoneModel b) -> {
                            LocalDate da = a.getReleaseDate() != null ? a.getReleaseDate() : LocalDate.MIN;
                            LocalDate db = b.getReleaseDate() != null ? b.getReleaseDate() : LocalDate.MIN;
                            return db.compareTo(da);
                        }))
                .findFirst()
                .orElse(null);
    }

    private boolean matchesBrand(PhoneModel m, String canonBrand) {
        if (m.getBrand() != null && canonBrand.equalsIgnoreCase(BrandNormalizeUtils.toCanonicalBrand(m.getBrand()))) {
            return true;
        }
        return m.getServiceBrand() != null && canonBrand.equalsIgnoreCase(m.getServiceBrand());
    }

    private boolean matchesKeyword(PhoneModel m, String kw, String kwNoSpace) {
        if (m.getModelName() != null) {
            String n = m.getModelName().toLowerCase();
            if (n.contains(kw) || n.replaceAll("\\s+", "").contains(kwNoSpace)) {
                return true;
            }
        }
        if (m.getModelId() != null && m.getModelId().toLowerCase().contains(kwNoSpace)) {
            return true;
        }
        if (m.getSeries() != null && m.getSeries().toLowerCase().contains(kw)) {
            return true;
        }
        if (m.getAliases() != null) {
            String a = m.getAliases().toLowerCase();
            return a.contains(kw) || a.replaceAll("\\s+", "").contains(kwNoSpace);
        }
        return false;
    }

    private int relevanceScore(PhoneModel m, String kwNoSpace) {
        String modelId = m.getModelId() != null ? m.getModelId().toLowerCase() : "";
        if (modelId.equals(kwNoSpace)) return 0;
        String nameNoSpace = m.getModelName() != null ? m.getModelName().replaceAll("\\s+", "").toLowerCase() : "";
        if (nameNoSpace.equals(kwNoSpace)) return 1;
        if (StrUtil.isNotBlank(m.getAliases())) {
            for (String alias : m.getAliases().split(",")) {
                if (alias.trim().replaceAll("\\s+", "").toLowerCase().equals(kwNoSpace)) {
                    return 2;
                }
            }
        }
        if (nameNoSpace.startsWith(kwNoSpace)) return 3;
        if (modelId.endsWith("_" + kwNoSpace)) return 4;
        return 5;
    }
}
