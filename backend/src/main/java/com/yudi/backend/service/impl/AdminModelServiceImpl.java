package com.yudi.backend.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.dto.AdminModelImportRequest;
import com.yudi.backend.dto.AdminModelQueryRequest;
import com.yudi.backend.dto.AdminModelSaveRequest;
import com.yudi.backend.dto.AdminPartPriceDTO;
import com.yudi.backend.engine.resale.ResaleValuationService;
import com.yudi.backend.entity.PhoneModel;
import com.yudi.backend.entity.PhoneRepairPrice;
import com.yudi.backend.entity.UnmatchedModelQueue;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.mapper.PhoneModelMapper;
import com.yudi.backend.mapper.PhoneRepairPriceMapper;
import com.yudi.backend.mapper.UnmatchedModelQueueMapper;
import com.yudi.backend.service.AdminBrandService;
import com.yudi.backend.service.AdminModelService;
import com.yudi.backend.service.ModelCatalogCacheService;
import com.yudi.backend.util.BrandNormalizeUtils;
import com.yudi.backend.util.TimeUtils;
import com.yudi.backend.vo.AdminModelDetailVO;
import com.yudi.backend.vo.AdminModelImportResultVO;
import com.yudi.backend.vo.AdminModelVO;
import com.yudi.backend.vo.BrandPolicyVO;
import com.yudi.backend.vo.PageVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Slf4j
@Service
public class AdminModelServiceImpl implements AdminModelService {

    private final PhoneModelMapper phoneModelMapper;
    private final PhoneRepairPriceMapper phoneRepairPriceMapper;
    private final UnmatchedModelQueueMapper unmatchedModelQueueMapper;
    private final AdminBrandService adminBrandService;
    private final ModelCatalogCacheService modelCatalogCacheService;
    private final ResaleValuationService resaleValuationService;

    @Autowired
    public AdminModelServiceImpl(
            PhoneModelMapper phoneModelMapper,
            PhoneRepairPriceMapper phoneRepairPriceMapper,
            @Autowired(required = false) UnmatchedModelQueueMapper unmatchedModelQueueMapper,
            AdminBrandService adminBrandService,
            ModelCatalogCacheService modelCatalogCacheService,
            ResaleValuationService resaleValuationService
    ) {
        this.phoneModelMapper = phoneModelMapper;
        this.phoneRepairPriceMapper = phoneRepairPriceMapper;
        this.unmatchedModelQueueMapper = unmatchedModelQueueMapper;
        this.adminBrandService = adminBrandService;
        this.modelCatalogCacheService = modelCatalogCacheService;
        this.resaleValuationService = resaleValuationService != null ? resaleValuationService : new ResaleValuationService();
    }

    @Override
    public PageVO<AdminModelVO> pageModels(AdminModelQueryRequest req) {
        AdminModelQueryRequest query = req != null ? req : new AdminModelQueryRequest();
        List<PhoneModel> all = phoneModelMapper.selectList(
                new LambdaQueryWrapper<PhoneModel>()
                        .orderByDesc(PhoneModel::getUpdatedAt)
                        .orderByDesc(PhoneModel::getReleaseDate)
        );
        if (all == null) {
            all = Collections.emptyList();
        }

        // 批量聚合每个机型的有效报价数量，避免 N+1 查询
        Map<String, Integer> pricedCounts = buildValidPriceCountMap();
        LocalDate today = TimeUtils.today();

        String brandFilter = StrUtil.isNotBlank(query.getBrand()) ? BrandNormalizeUtils.toCanonicalBrand(query.getBrand()) : null;
        String seriesFilter = StrUtil.isNotBlank(query.getSeries()) ? query.getSeries().trim().toLowerCase() : null;
        String kwFilter = StrUtil.isNotBlank(query.getKeyword()) ? query.getKeyword().trim().toLowerCase() : null;
        String kwNoSpace = kwFilter != null ? kwFilter.replaceAll("\\s+", "") : null;
        String tierFilter = StrUtil.isNotBlank(query.getTier()) && !"ALL".equalsIgnoreCase(query.getTier()) ? query.getTier().trim().toUpperCase() : null;
        String statusFilter = StrUtil.isNotBlank(query.getStatus()) && !"ALL".equalsIgnoreCase(query.getStatus()) ? query.getStatus().trim().toUpperCase() : null;
        String gapType = StrUtil.isNotBlank(query.getGapType()) ? query.getGapType().trim().toUpperCase() : "ALL";

        List<AdminModelVO> filtered = new ArrayList<>();
        for (PhoneModel m : all) {
            if (brandFilter != null) {
                String mb = BrandNormalizeUtils.toCanonicalBrand(m.getBrand());
                String msb = m.getServiceBrand() != null ? m.getServiceBrand().toLowerCase() : "";
                if (!brandFilter.equalsIgnoreCase(mb) && !brandFilter.equalsIgnoreCase(msb)) {
                    continue;
                }
            }
            if (seriesFilter != null && (m.getSeries() == null || !m.getSeries().toLowerCase().contains(seriesFilter))) {
                continue;
            }
            if (tierFilter != null && !tierFilter.equalsIgnoreCase(StrUtil.blankToDefault(m.getTier(), "P1"))) {
                continue;
            }
            if (statusFilter != null && !statusFilter.equalsIgnoreCase(StrUtil.blankToDefault(m.getStatus(), "ACTIVE"))) {
                continue;
            }
            if (kwFilter != null && !matchesKeyword(m, kwFilter, kwNoSpace)) {
                continue;
            }

            int pCount = pricedCounts.getOrDefault(m.getModelId(), 0);
            boolean missingPrice = pCount <= 0;
            boolean missingResale = resaleValuationService.resolveBaseline(m, m.getReleaseDate(), today) == null
                    && (m.getResaleValueRange() == null || m.getResaleValueRange().isEmpty());
            boolean unverified = !Boolean.TRUE.equals(m.getVerified());

            boolean gapOk = switch (gapType) {
                case "MISSING_PRICE" -> missingPrice;
                case "MISSING_RESALE" -> missingResale;
                case "UNVERIFIED" -> unverified;
                case "ANY_GAP" -> missingPrice || missingResale || unverified;
                default -> true;
            };
            if (!gapOk) {
                continue;
            }

            filtered.add(toAdminModelVO(m, pCount, missingPrice, missingResale));
        }

        long total = filtered.size();
        long page = Math.max(1, query.getPage());
        long size = Math.max(1, query.getSize());
        int fromIdx = (int) Math.min((page - 1) * size, total);
        int toIdx = (int) Math.min(fromIdx + size, total);
        List<AdminModelVO> pageRecords = filtered.subList(fromIdx, toIdx);
        return new PageVO<>(pageRecords, total, page, size);
    }

    @Override
    public AdminModelDetailVO getModelDetail(String modelId) {
        if (StrUtil.isBlank(modelId)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "机型不存在");
        }
        PhoneModel m = phoneModelMapper.selectById(modelId.trim());
        if (m == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "机型不存在: " + modelId);
        }
        List<PhoneRepairPrice> priceEntities = phoneRepairPriceMapper.selectList(
                new LambdaQueryWrapper<PhoneRepairPrice>()
                        .eq(PhoneRepairPrice::getModelId, m.getModelId())
                        .orderByAsc(PhoneRepairPrice::getId)
        );
        return toDetailVO(m, priceEntities);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public String createModel(AdminModelSaveRequest req, Long operatorId) {
        validateModelRequest(req, true);
        String resolvedId = resolveModelIdForCreate(req);
        PhoneModel existing = phoneModelMapper.selectById(resolvedId);
        if (existing != null) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "机型编码已存在: " + resolvedId);
        }

        PhoneModel model = new PhoneModel();
        model.setModelId(resolvedId);
        applyModelFields(model, req, operatorId);
        model.setCreatedAt(TimeUtils.now());
        phoneModelMapper.insert(model);

        saveModelPrices(resolvedId, req.getPrices(), operatorId);
        linkUnmatchedQueue(model, req.getUnmatchedQueueId(), operatorId);
        refreshCatalogCache();
        return resolvedId;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateModel(String modelId, AdminModelSaveRequest req, Long operatorId) {
        if (StrUtil.isBlank(modelId)) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "机型编码不能为空");
        }
        PhoneModel model = phoneModelMapper.selectById(modelId.trim());
        if (model == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "机型不存在: " + modelId);
        }
        validateModelRequest(req, false);
        applyModelFields(model, req, operatorId);
        phoneModelMapper.updateById(model);

        if (req.getPrices() != null) {
            phoneRepairPriceMapper.delete(
                    new LambdaQueryWrapper<PhoneRepairPrice>().eq(PhoneRepairPrice::getModelId, model.getModelId())
            );
            saveModelPrices(model.getModelId(), req.getPrices(), operatorId);
        }
        linkUnmatchedQueue(model, req.getUnmatchedQueueId(), operatorId);
        refreshCatalogCache();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleStatus(String modelId, String status, Long operatorId) {
        PhoneModel model = phoneModelMapper.selectById(modelId);
        if (model == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "机型不存在");
        }
        String norm = StrUtil.isNotBlank(status) ? status.trim().toUpperCase() : "ACTIVE";
        if (!"ACTIVE".equals(norm) && !"INACTIVE".equals(norm)) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "状态仅支持 ACTIVE 或 INACTIVE");
        }
        model.setStatus(norm);
        model.setUpdatedBy(operatorId);
        model.setUpdatedAt(TimeUtils.now());
        phoneModelMapper.updateById(model);
        refreshCatalogCache();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void softDeleteModel(String modelId, Long operatorId) {
        PhoneModel model = phoneModelMapper.selectById(modelId);
        if (model == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "机型不存在");
        }
        model.setStatus("INACTIVE");
        model.setUpdatedBy(operatorId);
        model.setUpdatedAt(TimeUtils.now());
        phoneModelMapper.updateById(model);
        // 触发 @TableLogic 软删除（is_deleted=1），避免历史核验记录断裂
        phoneModelMapper.deleteById(modelId);
        refreshCatalogCache();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminModelImportResultVO importModels(AdminModelImportRequest req, Long operatorId) {
        if (req == null || req.getItems() == null || req.getItems().isEmpty()) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "导入数据不能为空");
        }
        String mode = StrUtil.isNotBlank(req.getMode()) ? req.getMode().trim().toUpperCase() : "UPSERT";
        List<AdminModelImportResultVO.ImportErrorItem> errors = new ArrayList<>();
        int insertCount = 0;
        int updateCount = 0;
        int skippedCount = 0;

        for (int i = 0; i < req.getItems().size(); i++) {
            AdminModelSaveRequest item = req.getItems().get(i);
            String candidateId = resolveModelIdForCreate(item);
            try {
                validateModelRequest(item, false);
                PhoneModel existing = phoneModelMapper.selectById(candidateId);
                if (existing != null) {
                    if ("INSERT_ONLY".equals(mode)) {
                        skippedCount++;
                    } else {
                        updateCount++;
                    }
                } else {
                    insertCount++;
                }
            } catch (BusinessException ex) {
                errors.add(AdminModelImportResultVO.ImportErrorItem.builder()
                        .index(i)
                        .modelId(candidateId)
                        .modelName(item != null ? item.getModelName() : null)
                        .reason(ex.getMessage())
                        .build());
            }
        }

        if (req.isDryRun()) {
            return AdminModelImportResultVO.builder()
                    .totalCount(req.getItems().size())
                    .insertCount(insertCount)
                    .updateCount(updateCount)
                    .skippedCount(skippedCount)
                    .errorCount(errors.size())
                    .committed(false)
                    .errors(errors)
                    .build();
        }

        if (!errors.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID,
                    "导入校验未通过（共 " + errors.size() + " 条错误），首条错误：" + errors.get(0).getReason());
        }

        for (AdminModelSaveRequest item : req.getItems()) {
            String id = resolveModelIdForCreate(item);
            PhoneModel existing = phoneModelMapper.selectById(id);
            if (existing != null) {
                if (!"INSERT_ONLY".equals(mode)) {
                    item.setModelId(id);
                    updateModel(id, item, operatorId);
                }
            } else {
                item.setModelId(id);
                createModel(item, operatorId);
            }
        }

        return AdminModelImportResultVO.builder()
                .totalCount(req.getItems().size())
                .insertCount(insertCount)
                .updateCount(updateCount)
                .skippedCount(skippedCount)
                .errorCount(0)
                .committed(true)
                .errors(Collections.emptyList())
                .build();
    }

    @Override
    public List<AdminModelDetailVO> exportModels(AdminModelQueryRequest req) {
        AdminModelQueryRequest allReq = req != null ? req : new AdminModelQueryRequest();
        allReq.setPage(1);
        allReq.setSize(500);
        PageVO<AdminModelVO> page = pageModels(allReq);
        if (page.getRecords() == null || page.getRecords().isEmpty()) {
            return Collections.emptyList();
        }
        List<String> ids = page.getRecords().stream().map(AdminModelVO::getModelId).toList();
        List<PhoneRepairPrice> allPrices = phoneRepairPriceMapper.selectList(
                new LambdaQueryWrapper<PhoneRepairPrice>().in(PhoneRepairPrice::getModelId, ids)
        );
        Map<String, List<PhoneRepairPrice>> priceMap = new HashMap<>();
        if (allPrices != null) {
            for (PhoneRepairPrice p : allPrices) {
                priceMap.computeIfAbsent(p.getModelId(), k -> new ArrayList<>()).add(p);
            }
        }
        List<PhoneModel> modelRows = phoneModelMapper.selectList(
                new LambdaQueryWrapper<PhoneModel>().in(PhoneModel::getModelId, ids)
        );
        Map<String, PhoneModel> modelById = new HashMap<>();
        if (modelRows != null) {
            modelRows.forEach(m -> modelById.put(m.getModelId(), m));
        }

        List<AdminModelDetailVO> exported = new ArrayList<>();
        for (String id : ids) {
            PhoneModel m = modelById.get(id);
            if (m != null) {
                exported.add(toDetailVO(m, priceMap.getOrDefault(id, Collections.emptyList())));
            }
        }
        return exported;
    }

    private void validateModelRequest(AdminModelSaveRequest req, boolean isCreate) {
        if (req == null) {
            throw new BusinessException(ErrorCode.PARAMETER_NULL, "请求体不能为空");
        }
        if (StrUtil.isBlank(req.getBrand()) || StrUtil.isBlank(req.getModelName())) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "品牌与标准型号名称不能为空");
        }
        String serviceBrand = StrUtil.isNotBlank(req.getServiceBrand()) ? req.getServiceBrand().trim() : req.getBrand().trim();
        if (adminBrandService != null && !adminBrandService.existsBrand(serviceBrand)) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "服务主体品牌尚未在品牌政策库注册: " + serviceBrand);
        }
        AdminBrandServiceImpl.validateOptionalHttpUrl(req.getSourceUrl(), "机型来源链接");

        if (req.getLaunchPrice() != null && req.getLaunchPrice().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "首发指导价不能为负数");
        }
        if (req.getResaleValue() != null && req.getResaleValue().compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "二手参考残值不能为负数");
        }
        if (req.getResaleValueRange() != null && req.getResaleValueRange().size() == 2) {
            BigDecimal min = req.getResaleValueRange().get(0);
            BigDecimal max = req.getResaleValueRange().get(1);
            if (min != null && max != null && min.compareTo(max) > 0) {
                throw new BusinessException(ErrorCode.PARAMETER_INVALID, "残值区间下限不能大于上限");
            }
        }
        if (req.getPrices() != null) {
            for (AdminPartPriceDTO p : req.getPrices()) {
                if (p == null) continue;
                if (p.getOfficialPrice() != null && p.getOfficialPrice().compareTo(BigDecimal.ZERO) < 0) {
                    throw new BusinessException(ErrorCode.PARAMETER_INVALID, "官方维修报价不能为负数");
                }
                if (p.getPromoPrice() != null) {
                    if (p.getPromoPrice().compareTo(BigDecimal.ZERO) < 0) {
                        throw new BusinessException(ErrorCode.PARAMETER_INVALID, "优惠价不能为负数");
                    }
                    if (p.getOfficialPrice() == null || p.getPromoPrice().compareTo(p.getOfficialPrice()) >= 0) {
                        throw new BusinessException(ErrorCode.PARAMETER_INVALID,
                                "优惠价必须严格小于官方正价（部件：" + p.getPartKey() + "）");
                    }
                }
                if (p.getLaborFee() != null && p.getLaborFee().compareTo(BigDecimal.ZERO) < 0) {
                    throw new BusinessException(ErrorCode.PARAMETER_INVALID, "人工费不能为负数");
                }
            }
        }
    }

    private String resolveModelIdForCreate(AdminModelSaveRequest req) {
        if (req == null) return "unknown_model";
        if (StrUtil.isNotBlank(req.getModelId())) {
            return req.getModelId().trim().toLowerCase().replaceAll("\\s+", "_");
        }
        String brandKey = BrandNormalizeUtils.toCanonicalBrand(req.getBrand());
        String modelSlug = req.getModelName() != null
                ? req.getModelName().trim().toLowerCase().replaceAll("[^a-z0-9\\u4e00-\\u9fa5]+", "")
                : "model";
        return brandKey + "_" + modelSlug;
    }

    private void applyModelFields(PhoneModel model, AdminModelSaveRequest req, Long operatorId) {
        String rawBrand = BrandNormalizeUtils.toCanonicalBrand(req.getBrand());
        String serviceBrand = StrUtil.isNotBlank(req.getServiceBrand())
                ? BrandNormalizeUtils.toCanonicalBrand(req.getServiceBrand())
                : rawBrand;
        BrandPolicyVO policy = adminBrandService != null ? adminBrandService.resolvePolicyByBrand(serviceBrand) : null;

        model.setBrand(rawBrand);
        model.setServiceBrand(serviceBrand);
        model.setSubBrand(StrUtil.isNotBlank(req.getSubBrand())
                ? req.getSubBrand().trim()
                : (policy != null ? policy.getBrandCn() : rawBrand));
        model.setSeries(StrUtil.isBlank(req.getSeries()) ? null : req.getSeries().trim());
        model.setModelName(req.getModelName().trim());
        model.setReleaseDate(req.getReleaseDate());
        model.setLaunchPrice(req.getLaunchPrice());

        List<BigDecimal> range = req.getResaleValueRange();
        BigDecimal resaleVal = req.getResaleValue();
        if (resaleVal == null && range != null && range.size() == 2 && range.get(0) != null && range.get(1) != null) {
            resaleVal = range.get(0).add(range.get(1)).divide(BigDecimal.valueOf(2), 0, RoundingMode.HALF_UP);
        }
        if ((range == null || range.isEmpty()) && resaleVal != null && resaleVal.compareTo(BigDecimal.ZERO) > 0) {
            range = List.of(
                    resaleVal.multiply(new BigDecimal("0.90")).setScale(0, RoundingMode.HALF_UP),
                    resaleVal.multiply(new BigDecimal("1.10")).setScale(0, RoundingMode.HALF_UP)
            );
        }
        model.setResaleValue(resaleVal);
        model.setResaleValueRange(range != null ? range : Collections.emptyList());

        String ff = "foldable".equalsIgnoreCase(req.getFormFactor()) ? "foldable" : "bar";
        model.setFormFactor(ff);
        model.setIsFoldable("foldable".equals(ff));
        model.setOsSupported(req.getOsSupported() != null ? req.getOsSupported() : Boolean.TRUE);
        String tier = StrUtil.isNotBlank(req.getTier()) ? req.getTier().trim().toUpperCase() : "P1";
        model.setTier(List.of("P0", "P1", "P2").contains(tier) ? tier : "P1");
        model.setVerified(req.getVerified() != null ? req.getVerified() : Boolean.TRUE);
        String status = "INACTIVE".equalsIgnoreCase(req.getStatus()) ? "INACTIVE" : "ACTIVE";
        model.setStatus(status);
        model.setSourceUrl(StrUtil.isBlank(req.getSourceUrl()) ? null : req.getSourceUrl().trim());
        model.setQueriedDate(TimeUtils.today());

        Set<String> aliasSet = new LinkedHashSet<>();
        aliasSet.add(model.getModelName().toLowerCase());
        aliasSet.add(model.getModelName().toLowerCase().replaceAll("\\s+", ""));
        if (req.getAliases() != null) {
            for (String a : req.getAliases()) {
                if (StrUtil.isNotBlank(a)) {
                    aliasSet.add(a.trim().toLowerCase());
                }
            }
        }
        model.setAliases(String.join(",", aliasSet));
        model.setIsDeleted(0);
        model.setUpdatedBy(operatorId);
        model.setUpdatedAt(TimeUtils.now());
    }

    private void saveModelPrices(String modelId, List<AdminPartPriceDTO> prices, Long operatorId) {
        if (prices == null || prices.isEmpty()) {
            return;
        }
        for (AdminPartPriceDTO dto : prices) {
            if (dto == null) continue;
            // 未填写任何金额且状态为未知时仍可记录官方未列出，避免传 0 冒充未知
            PhoneRepairPrice entity = new PhoneRepairPrice();
            entity.setModelId(modelId);
            String key = dto.getPartKey().trim().toLowerCase();
            entity.setPartKey(key);
            entity.setPartCategory(StrUtil.isNotBlank(dto.getPartCategory()) ? dto.getPartCategory().trim() : mapKeyToCategory(key));
            entity.setPartDetail(StrUtil.isNotBlank(dto.getPartDetail()) ? dto.getPartDetail().trim() : mapKeyToDefaultDetail(key, dto.getVariantLabel()));
            entity.setPriceCny(dto.getOfficialPrice());
            entity.setPromoPrice(dto.getPromoPrice());
            entity.setPromoCondition(StrUtil.isBlank(dto.getPromoCondition()) ? null : dto.getPromoCondition().trim());
            entity.setVariantLabel(StrUtil.isBlank(dto.getVariantLabel()) ? null : dto.getVariantLabel().trim());
            String mode = StrUtil.isNotBlank(dto.getPricingMode()) ? dto.getPricingMode().trim().toUpperCase() : "STANDARD";
            entity.setPricingMode(List.of("STANDARD", "BY_VARIANT", "OTHER_DAMAGE").contains(mode) ? mode : "STANDARD");
            entity.setLaborFee(dto.getLaborFee() != null ? dto.getLaborFee() : BigDecimal.ZERO);
            entity.setPriceType(dto.getPromoPrice() != null ? "活动价" : "官方保外");
            entity.setPriceNote(StrUtil.isBlank(dto.getPriceNote()) ? null : dto.getPriceNote().trim());
            entity.setSourceType("官方");
            entity.setQueriedDate(TimeUtils.today());
            entity.setStatus(dto.getOfficialPrice() != null
                    ? StrUtil.blankToDefault(dto.getStatus(), "已核实")
                    : StrUtil.blankToDefault(dto.getStatus(), "官方未列出"));
            entity.setUpdatedBy(operatorId);
            phoneRepairPriceMapper.insert(entity);
        }
    }

    private void linkUnmatchedQueue(PhoneModel savedModel, Long unmatchedQueueId, Long operatorId) {
        if (unmatchedModelQueueMapper == null) {
            return;
        }
        try {
            if (unmatchedQueueId != null) {
                UnmatchedModelQueue item = unmatchedModelQueueMapper.selectById(unmatchedQueueId);
                if (item != null) {
                    item.setStatus("ADDED");
                    item.setLinkedModelId(savedModel.getModelId());
                    item.setUpdatedBy(operatorId);
                    item.setUpdatedAt(TimeUtils.now());
                    unmatchedModelQueueMapper.updateById(item);
                }
            }
            // 自动关联归一化匹配到的 PENDING 队列项
            List<UnmatchedModelQueue> pending = unmatchedModelQueueMapper.selectList(
                    new LambdaQueryWrapper<UnmatchedModelQueue>().eq(UnmatchedModelQueue::getStatus, "PENDING")
            );
            if (pending != null) {
                Set<String> matchTokens = new LinkedHashSet<>();
                if (savedModel.getModelName() != null) {
                    matchTokens.add(savedModel.getModelName().trim().toLowerCase().replaceAll("\\s+", ""));
                }
                if (savedModel.getAliases() != null) {
                    for (String a : savedModel.getAliases().split(",")) {
                        if (StrUtil.isNotBlank(a)) {
                            matchTokens.add(a.trim().toLowerCase().replaceAll("\\s+", ""));
                        }
                    }
                }
                for (UnmatchedModelQueue q : pending) {
                    String qModelNorm = q.getRawModel() != null ? q.getRawModel().trim().toLowerCase().replaceAll("\\s+", "") : "";
                    if (matchTokens.contains(qModelNorm)) {
                        q.setStatus("ADDED");
                        q.setLinkedModelId(savedModel.getModelId());
                        q.setUpdatedBy(operatorId);
                        q.setUpdatedAt(TimeUtils.now());
                        unmatchedModelQueueMapper.updateById(q);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("自动更新未命中机型队列失败（不影响建档）: {}", e.getMessage());
        }
    }

    private void refreshCatalogCache() {
        if (modelCatalogCacheService != null) {
            modelCatalogCacheService.refresh();
        }
    }

    private Map<String, Integer> buildValidPriceCountMap() {
        Map<String, Integer> map = new HashMap<>();
        List<PhoneRepairPrice> all = phoneRepairPriceMapper.selectList(
                new LambdaQueryWrapper<PhoneRepairPrice>()
                        .select(PhoneRepairPrice::getModelId, PhoneRepairPrice::getPriceCny)
                        .isNotNull(PhoneRepairPrice::getPriceCny)
        );
        if (all != null) {
            for (PhoneRepairPrice p : all) {
                if (p.getModelId() != null) {
                    map.merge(p.getModelId(), 1, Integer::sum);
                }
            }
        }
        return map;
    }

    private boolean matchesKeyword(PhoneModel m, String kw, String kwNoSpace) {
        if (m.getModelName() != null && (m.getModelName().toLowerCase().contains(kw)
                || m.getModelName().toLowerCase().replaceAll("\\s+", "").contains(kwNoSpace))) {
            return true;
        }
        if (m.getModelId() != null && m.getModelId().toLowerCase().contains(kwNoSpace)) {
            return true;
        }
        if (m.getSeries() != null && m.getSeries().toLowerCase().contains(kw)) {
            return true;
        }
        return m.getAliases() != null && (m.getAliases().toLowerCase().contains(kw)
                || m.getAliases().toLowerCase().replaceAll("\\s+", "").contains(kwNoSpace));
    }

    private AdminModelVO toAdminModelVO(PhoneModel m, int priceCount, boolean missingPrice, boolean missingResale) {
        return AdminModelVO.builder()
                .modelId(m.getModelId())
                .brand(m.getBrand())
                .serviceBrand(StrUtil.blankToDefault(m.getServiceBrand(), m.getBrand()))
                .subBrand(m.getSubBrand())
                .series(m.getSeries())
                .modelName(m.getModelName())
                .releaseDate(m.getReleaseDate())
                .launchPrice(m.getLaunchPrice())
                .resaleValue(m.getResaleValue())
                .resaleValueRange(m.getResaleValueRange())
                .formFactor(StrUtil.blankToDefault(m.getFormFactor(), Boolean.TRUE.equals(m.getIsFoldable()) ? "foldable" : "bar"))
                .osSupported(m.getOsSupported())
                .tier(StrUtil.blankToDefault(m.getTier(), "P1"))
                .verified(m.getVerified() != null ? m.getVerified() : Boolean.TRUE)
                .status(StrUtil.blankToDefault(m.getStatus(), "ACTIVE"))
                .aliases(parseAliases(m.getAliases()))
                .priceCount(priceCount)
                .missingPrice(missingPrice)
                .missingResale(missingResale)
                .updatedAt(m.getUpdatedAt())
                .build();
    }

    private AdminModelDetailVO toDetailVO(PhoneModel m, List<PhoneRepairPrice> prices) {
        List<AdminPartPriceDTO> priceDTOs = prices != null
                ? prices.stream().map(p -> AdminPartPriceDTO.builder()
                        .id(p.getId())
                        .partKey(StrUtil.blankToDefault(p.getPartKey(), inferPartKeyFromCategory(p.getPartCategory())))
                        .partCategory(p.getPartCategory())
                        .partDetail(p.getPartDetail())
                        .officialPrice(p.getPriceCny())
                        .promoPrice(p.getPromoPrice())
                        .promoCondition(p.getPromoCondition())
                        .variantLabel(p.getVariantLabel())
                        .pricingMode(StrUtil.blankToDefault(p.getPricingMode(), "STANDARD"))
                        .laborFee(p.getLaborFee())
                        .priceNote(p.getPriceNote())
                        .status(p.getStatus())
                        .build()).toList()
                : Collections.emptyList();

        return AdminModelDetailVO.builder()
                .modelId(m.getModelId())
                .brand(m.getBrand())
                .serviceBrand(StrUtil.blankToDefault(m.getServiceBrand(), m.getBrand()))
                .subBrand(m.getSubBrand())
                .series(m.getSeries())
                .modelName(m.getModelName())
                .releaseDate(m.getReleaseDate())
                .launchPrice(m.getLaunchPrice())
                .resaleValue(m.getResaleValue())
                .resaleValueRange(m.getResaleValueRange())
                .formFactor(StrUtil.blankToDefault(m.getFormFactor(), Boolean.TRUE.equals(m.getIsFoldable()) ? "foldable" : "bar"))
                .osSupported(m.getOsSupported())
                .tier(StrUtil.blankToDefault(m.getTier(), "P1"))
                .verified(m.getVerified() != null ? m.getVerified() : Boolean.TRUE)
                .status(StrUtil.blankToDefault(m.getStatus(), "ACTIVE"))
                .sourceUrl(m.getSourceUrl())
                .aliases(parseAliases(m.getAliases()))
                .prices(priceDTOs)
                .build();
    }

    private List<String> parseAliases(String raw) {
        if (StrUtil.isBlank(raw)) {
            return Collections.emptyList();
        }
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(StrUtil::isNotBlank)
                .distinct()
                .toList();
    }

    private String mapKeyToCategory(String key) {
        return switch (key) {
            case "screen" -> "屏幕";
            case "battery" -> "电池";
            case "back_glass" -> "后盖";
            case "motherboard" -> "主板";
            case "camera" -> "摄像头";
            case "speaker" -> "扬声器";
            case "charging_port" -> "充电口";
            default -> "整机/其他";
        };
    }

    private String mapKeyToDefaultDetail(String key, String variantLabel) {
        return switch (key) {
            case "screen" -> "屏幕总成";
            case "battery" -> "电池更换";
            case "back_glass" -> "后盖组件";
            case "motherboard" -> StrUtil.isNotBlank(variantLabel) ? "主板总成（" + variantLabel + "）" : "主板总成";
            case "camera" -> "后置摄像头模组";
            case "speaker" -> "扬声器/听筒";
            case "charging_port" -> "充电口/尾插";
            default -> "其他损坏整机维修";
        };
    }

    private String inferPartKeyFromCategory(String cat) {
        if (cat == null) return "other_damage";
        if (cat.contains("屏幕")) return "screen";
        if (cat.contains("电池")) return "battery";
        if (cat.contains("后盖") || cat.contains("后壳") || cat.contains("背玻")) return "back_glass";
        if (cat.contains("主板")) return "motherboard";
        if (cat.contains("摄") || cat.contains("相机")) return "camera";
        if (cat.contains("扬声器") || cat.contains("听筒")) return "speaker";
        if (cat.contains("充电") || cat.contains("尾插")) return "charging_port";
        return "other_damage";
    }
}
