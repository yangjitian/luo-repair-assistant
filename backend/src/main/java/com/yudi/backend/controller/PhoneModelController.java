package com.yudi.backend.controller;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yudi.backend.common.BaseResponse;
import com.yudi.backend.engine.resale.ResaleValuationService;
import com.yudi.backend.entity.FaultItemDict;
import com.yudi.backend.entity.PhoneModel;
import com.yudi.backend.entity.PhoneRepairPrice;
import com.yudi.backend.mapper.FaultItemDictMapper;
import com.yudi.backend.mapper.PhoneModelMapper;
import com.yudi.backend.mapper.PhoneRepairPriceMapper;
import com.yudi.backend.service.AdminOpsService;
import com.yudi.backend.service.ModelCatalogCacheService;
import com.yudi.backend.util.TimeUtils;
import com.yudi.backend.vo.PageVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 手机机型档案与维修价目查询控制器。
 */
@Tag(name = "机型与价目字典", description = "6大品牌机型档案、官方备件指导价、标准故障字典查询")
@RestController
@RequestMapping("/api/v1")
public class PhoneModelController {

    private final PhoneModelMapper phoneModelMapper;
    private final PhoneRepairPriceMapper phoneRepairPriceMapper;
    private final FaultItemDictMapper faultItemDictMapper;
    private final ResaleValuationService resaleValuationService;
    private final ModelCatalogCacheService modelCatalogCacheService;
    private final AdminOpsService adminOpsService;

    @Autowired
    public PhoneModelController(
            PhoneModelMapper phoneModelMapper,
            PhoneRepairPriceMapper phoneRepairPriceMapper,
            FaultItemDictMapper faultItemDictMapper,
            @Autowired(required = false) ResaleValuationService resaleValuationService,
            @Autowired(required = false) ModelCatalogCacheService modelCatalogCacheService,
            @Autowired(required = false) AdminOpsService adminOpsService
    ) {
        this.phoneModelMapper = phoneModelMapper;
        this.phoneRepairPriceMapper = phoneRepairPriceMapper;
        this.faultItemDictMapper = faultItemDictMapper;
        this.resaleValuationService = resaleValuationService != null ? resaleValuationService : new ResaleValuationService();
        this.modelCatalogCacheService = modelCatalogCacheService;
        this.adminOpsService = adminOpsService;
    }

    public PhoneModelController(
            PhoneModelMapper phoneModelMapper,
            PhoneRepairPriceMapper phoneRepairPriceMapper,
            FaultItemDictMapper faultItemDictMapper,
            ResaleValuationService resaleValuationService,
            ModelCatalogCacheService modelCatalogCacheService
    ) {
        this(phoneModelMapper, phoneRepairPriceMapper, faultItemDictMapper, resaleValuationService, modelCatalogCacheService, null);
    }

    public PhoneModelController(
            PhoneModelMapper phoneModelMapper,
            PhoneRepairPriceMapper phoneRepairPriceMapper,
            FaultItemDictMapper faultItemDictMapper,
            ResaleValuationService resaleValuationService
    ) {
        this(phoneModelMapper, phoneRepairPriceMapper, faultItemDictMapper, resaleValuationService, null, null);
    }

    public PhoneModelController(
            PhoneModelMapper phoneModelMapper,
            PhoneRepairPriceMapper phoneRepairPriceMapper,
            FaultItemDictMapper faultItemDictMapper
    ) {
        this(phoneModelMapper, phoneRepairPriceMapper, faultItemDictMapper, new ResaleValuationService(), null, null);
    }

    @Operation(summary = "分页查询手机机型列表", description = "支持按品牌、子品牌、机型名称关键字检索激活态机型")
    @GetMapping("/models")
    public BaseResponse<PageVO<PhoneModel>> pageModels(
            @RequestParam(value = "brand", required = false) String brand,
            @RequestParam(value = "subBrand", required = false) String subBrand,
            @RequestParam(value = "keyword", required = false) String keyword,
            @RequestParam(value = "page", defaultValue = "1") long page,
            @RequestParam(value = "size", defaultValue = "20") long size
    ) {
        LocalDate today = TimeUtils.today();
        if (modelCatalogCacheService != null && !modelCatalogCacheService.listActiveModels().isEmpty()) {
            List<PhoneModel> matched = modelCatalogCacheService.searchActiveModels(brand, subBrand, keyword);
            if (matched.isEmpty() && adminOpsService != null && StrUtil.isNotBlank(keyword) && keyword.trim().length() >= 2) {
                adminOpsService.recordUnmatchedHit(brand, keyword.trim());
            }
            long total = matched.size();
            long safePage = Math.max(1, page);
            long safeSize = Math.max(1, size);
            int fromIdx = (int) Math.min((safePage - 1) * safeSize, total);
            int toIdx = (int) Math.min(fromIdx + safeSize, total);
            List<PhoneModel> slice = matched.subList(fromIdx, toIdx).stream().map(src -> {
                PhoneModel copy = new PhoneModel();
                org.springframework.beans.BeanUtils.copyProperties(src, copy);
                resaleValuationService.enrichModelBaseline(copy, today);
                return copy;
            }).toList();
            return BaseResponse.success(new PageVO<>(slice, total, safePage, safeSize));
        }

        LambdaQueryWrapper<PhoneModel> qw = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(brand)) {
            String canonBrand = com.yudi.backend.util.BrandNormalizeUtils.toCanonicalBrand(brand);
            qw.eq(PhoneModel::getBrand, canonBrand);
        }
        if (StrUtil.isNotBlank(subBrand)) {
            qw.eq(PhoneModel::getSubBrand, subBrand.trim());
        }
        if (StrUtil.isNotBlank(keyword)) {
            String kw = keyword.trim().toLowerCase();
            String kwNoSpace = kw.replaceAll("\\s+", "");
            qw.and(w -> w.apply("LOWER(model_name) LIKE {0}", "%" + kw + "%")
                    .or().apply("LOWER(REPLACE(model_name, ' ', '')) LIKE {0}", "%" + kwNoSpace + "%")
                    .or().apply("LOWER(model_id) LIKE {0}", "%" + kwNoSpace + "%")
                    .or().apply("LOWER(series) LIKE {0}", "%" + kw + "%")
                    .or().apply("LOWER(COALESCE(aliases, '')) LIKE {0}", "%" + kw + "%")
                    .or().apply("LOWER(COALESCE(aliases, '')) LIKE {0}", "%" + kwNoSpace + "%")
            );
        }
        qw.orderByDesc(PhoneModel::getReleaseDate).orderByAsc(PhoneModel::getModelId);

        Page<PhoneModel> pageParam = new Page<>(page, size);
        Page<PhoneModel> result = phoneModelMapper.selectPage(pageParam, qw);
        if (StrUtil.isNotBlank(keyword) && result.getRecords() != null && !result.getRecords().isEmpty()) {
            String target = keyword.trim().toLowerCase().replaceAll("\\s+", "");
            result.getRecords().sort((a, b) -> {
                int scoreA = calculateRelevanceScore(a, target);
                int scoreB = calculateRelevanceScore(b, target);
                if (scoreA != scoreB) {
                    return Integer.compare(scoreA, scoreB);
                }
                int lenA = a.getModelName() != null ? a.getModelName().length() : 0;
                int lenB = b.getModelName() != null ? b.getModelName().length() : 0;
                if (lenA != lenB) {
                    return Integer.compare(lenA, lenB);
                }
                LocalDate da = a.getReleaseDate() != null ? a.getReleaseDate() : LocalDate.MIN;
                LocalDate db = b.getReleaseDate() != null ? b.getReleaseDate() : LocalDate.MIN;
                return db.compareTo(da);
            });
        }
        if (result.getRecords() != null) {
            result.getRecords().forEach(m -> resaleValuationService.enrichModelBaseline(m, today));
        }
        long total = result.getTotal() > 0 ? result.getTotal() : (result.getRecords() != null ? result.getRecords().size() : 0);
        return BaseResponse.success(new PageVO<>(result.getRecords(), total, page, size));
    }

    private int calculateRelevanceScore(PhoneModel m, String kwNoSpace) {
        if (m == null) return 99;
        String modelId = m.getModelId() != null ? m.getModelId().toLowerCase() : "";
        if (modelId.equalsIgnoreCase(kwNoSpace)) {
            return 0;
        }
        String modelNameNoSpace = m.getModelName() != null ? m.getModelName().replaceAll("\\s+", "").toLowerCase() : "";
        if (modelNameNoSpace.equalsIgnoreCase(kwNoSpace)) {
            return 1;
        }
        if (StrUtil.isNotBlank(m.getAliases())) {
            for (String alias : m.getAliases().split(",")) {
                String a = alias.trim().replaceAll("\\s+", "").toLowerCase();
                if (a.equalsIgnoreCase(kwNoSpace)) {
                    return 2;
                }
            }
        }
        if (modelNameNoSpace.startsWith(kwNoSpace)) {
            return 3;
        }
        if (modelId.endsWith("_" + kwNoSpace)) {
            return 4;
        }
        return 5;
    }

    @Operation(summary = "获取指定机型档案详情")
    @GetMapping("/models/{modelId}")
    public BaseResponse<PhoneModel> getModelDetail(@PathVariable("modelId") String modelId) {
        PhoneModel model = phoneModelMapper.selectById(modelId);
        resaleValuationService.enrichModelBaseline(model, TimeUtils.today());
        return BaseResponse.success(model);
    }

    @Operation(summary = "查询机型官方备件与活动报价明细")
    @GetMapping("/models/{modelId}/prices")
    public BaseResponse<List<PhoneRepairPrice>> getModelRepairPrices(@PathVariable("modelId") String modelId) {
        List<PhoneRepairPrice> list = phoneRepairPriceMapper.selectList(
                new LambdaQueryWrapper<PhoneRepairPrice>()
                        .eq(PhoneRepairPrice::getModelId, modelId)
                        .orderByAsc(PhoneRepairPrice::getPartCategory)
                        .orderByAsc(PhoneRepairPrice::getPriceCny)
        );
        return BaseResponse.success(list);
    }

    @Operation(summary = "获取标准故障条目全集字典", description = "获取 8 组 49 项标准故障条目、默认责任属性与映射部件")
    @GetMapping("/faults/dict")
    public BaseResponse<List<FaultItemDict>> listFaultDictionary() {
        List<FaultItemDict> list = faultItemDictMapper.selectList(
                new LambdaQueryWrapper<FaultItemDict>()
                        .eq(FaultItemDict::getEnabled, true)
                        .orderByAsc(FaultItemDict::getSortOrder)
        );
        return BaseResponse.success(list);
    }
}
