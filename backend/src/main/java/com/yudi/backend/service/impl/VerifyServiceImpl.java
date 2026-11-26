package com.yudi.backend.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.config.AppLogicProperties;
import com.yudi.backend.config.AppRedlineProperties;
import com.yudi.backend.dto.AssetCreateRequest;
import com.yudi.backend.dto.AssetUpdateRequest;
import com.yudi.backend.dto.FaultItemRequest;
import com.yudi.backend.dto.PrecheckRequest;
import com.yudi.backend.dto.ResaleEstimateRequest;
import com.yudi.backend.dto.VerifyEvaluateRequest;
import com.yudi.backend.dto.VerifyRecordQueryRequest;
import com.yudi.backend.engine.funnel.FaultItemDisposition;
import com.yudi.backend.engine.funnel.FaultItemParam;
import com.yudi.backend.engine.funnel.FunnelDecisionEngine;
import com.yudi.backend.engine.funnel.FunnelInput;
import com.yudi.backend.engine.funnel.FunnelResult;
import com.yudi.backend.engine.funnel.WarrantyParam;
import com.yudi.backend.engine.resale.ReplaceEvaluation;
import com.yudi.backend.engine.resale.ResaleAssessment;
import com.yudi.backend.engine.resale.ResaleValuationService;
import com.yudi.backend.engine.ruletree.BrandNormalizer;
import com.yudi.backend.engine.ruletree.ComponentOverride;
import com.yudi.backend.engine.ruletree.ExclusionDef;
import com.yudi.backend.engine.ruletree.ExtendedWarrantyItem;
import com.yudi.backend.engine.ruletree.FactAnswer;
import com.yudi.backend.engine.ruletree.LogicParams;
import com.yudi.backend.engine.ruletree.OfficialBackfill;
import com.yudi.backend.engine.ruletree.RuleResolution;
import com.yudi.backend.engine.ruletree.RuleSnapshot;
import com.yudi.backend.engine.ruletree.RuleTreeEngine;
import com.yudi.backend.engine.ruletree.RuleTreeInput;
import com.yudi.backend.engine.ruletree.RuleTreeResult;
import com.yudi.backend.engine.ruletree.RuleWinner;
import com.yudi.backend.entity.AssetComponent;
import com.yudi.backend.entity.AssetExtendedWarranty;
import com.yudi.backend.entity.BrandAlias;
import com.yudi.backend.entity.CategoryDict;
import com.yudi.backend.entity.ConsumerAsset;
import com.yudi.backend.entity.ModelRecallProgram;
import com.yudi.backend.entity.PhoneModel;
import com.yudi.backend.entity.PhoneRepairPrice;
import com.yudi.backend.entity.RedlineCalculation;
import com.yudi.backend.entity.UserQuote;
import com.yudi.backend.entity.VerifyRecordFaultItem;
import com.yudi.backend.entity.WarrantyRule;
import com.yudi.backend.entity.WarrantyVerifyRecord;
import com.yudi.backend.enums.ComponentType;
import com.yudi.backend.util.BrandNormalizeUtils;

import java.math.BigDecimal;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.mapper.AssetComponentMapper;
import com.yudi.backend.mapper.AssetExtendedWarrantyMapper;
import com.yudi.backend.mapper.BrandAliasMapper;
import com.yudi.backend.mapper.BrandServiceChannelMapper;
import com.yudi.backend.mapper.BrandServicePriceMapper;
import com.yudi.backend.mapper.CategoryDictMapper;
import com.yudi.backend.mapper.FaultItemDictMapper;
import com.yudi.backend.mapper.ModelRecallProgramMapper;
import com.yudi.backend.mapper.PhoneModelMapper;
import com.yudi.backend.mapper.PhoneRepairPriceMapper;
import com.yudi.backend.mapper.RedlineCalculationMapper;
import com.yudi.backend.mapper.UserQuoteMapper;
import com.yudi.backend.mapper.VerifyRecordFaultItemMapper;
import com.yudi.backend.mapper.WarrantyRuleMapper;
import com.yudi.backend.mapper.WarrantyVerifyRecordMapper;
import com.yudi.backend.service.AdminBrandService;
import com.yudi.backend.service.AdminOpsService;
import com.yudi.backend.service.ConsumerAssetService;
import com.yudi.backend.service.ModelCatalogCacheService;
import com.yudi.backend.service.OfficialCheckService;
import com.yudi.backend.service.VerifyService;
import com.yudi.backend.util.InputFingerprintUtils;
import com.yudi.backend.util.TimeUtils;
import com.yudi.backend.exception.ThrowUtils;
import com.yudi.backend.vo.ExclusionOptionVO;
import com.yudi.backend.vo.FaultItemDispositionVO;
import com.yudi.backend.vo.OfficialServiceLinksVO;
import com.yudi.backend.vo.PageVO;
import com.yudi.backend.vo.PrecheckVO;
import com.yudi.backend.vo.ResaleAssessmentVO;
import com.yudi.backend.vo.ResaleDeductionItemVO;
import com.yudi.backend.vo.VerifyRecordDetailVO;
import com.yudi.backend.vo.VerifyRecordExportVO;
import com.yudi.backend.vo.VerifyRecordVO;
import com.yudi.backend.vo.VerifyResultVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * 消费者保修核验业务实现类。
 */
@Slf4j
@Service
public class VerifyServiceImpl implements VerifyService {

    private static final Pattern FACT_KEY_PATTERN = Pattern.compile("^[A-Z0-9_]{1,32}$");

    private final ConsumerAssetService consumerAssetService;
    private final AssetComponentMapper assetComponentMapper;
    private final AssetExtendedWarrantyMapper assetExtendedWarrantyMapper;
    private final WarrantyVerifyRecordMapper warrantyVerifyRecordMapper;
    private final RuleCandidateLoader ruleCandidateLoader;
    private final AppLogicProperties appLogicProperties;
    private final BrandAliasMapper brandAliasMapper;
    private final CategoryDictMapper categoryDictMapper;
    private final OfficialCheckService officialCheckService;
    private final WarrantyRuleMapper warrantyRuleMapper;
    private final RedlineCalculationMapper redlineCalculationMapper;
    private final UserQuoteMapper userQuoteMapper;
    private final PhoneModelMapper phoneModelMapper;
    private final PhoneRepairPriceMapper phoneRepairPriceMapper;
    private final ModelRecallProgramMapper modelRecallProgramMapper;
    private final VerifyRecordFaultItemMapper verifyRecordFaultItemMapper;
    private final ResaleValuationService resaleValuationService;
    private final ModelCatalogCacheService modelCatalogCacheService;
    private final AdminBrandService adminBrandService;
    private final AdminOpsService adminOpsService;

    // 引擎保持无状态纯函数调用，不注入 Spring 基础设施
    private final RuleTreeEngine ruleTreeEngine = new RuleTreeEngine();
    private final FunnelDecisionEngine funnelDecisionEngine;

    @Autowired
    public VerifyServiceImpl(
            ConsumerAssetService consumerAssetService,
            AssetComponentMapper assetComponentMapper,
            AssetExtendedWarrantyMapper assetExtendedWarrantyMapper,
            WarrantyVerifyRecordMapper warrantyVerifyRecordMapper,
            RuleCandidateLoader ruleCandidateLoader,
            AppLogicProperties appLogicProperties,
            BrandAliasMapper brandAliasMapper,
            CategoryDictMapper categoryDictMapper,
            @Autowired(required = false) OfficialCheckService officialCheckService,
            @Autowired(required = false) WarrantyRuleMapper warrantyRuleMapper,
            @Autowired(required = false) RedlineCalculationMapper redlineCalculationMapper,
            @Autowired(required = false) UserQuoteMapper userQuoteMapper,
            @Autowired(required = false) PhoneModelMapper phoneModelMapper,
            @Autowired(required = false) PhoneRepairPriceMapper phoneRepairPriceMapper,
            @Autowired(required = false) ModelRecallProgramMapper modelRecallProgramMapper,
            @Autowired(required = false) VerifyRecordFaultItemMapper verifyRecordFaultItemMapper,
            @Autowired(required = false) ResaleValuationService resaleValuationService,
            @Autowired(required = false) ModelCatalogCacheService modelCatalogCacheService,
            @Autowired(required = false) AdminBrandService adminBrandService,
            @Autowired(required = false) AdminOpsService adminOpsService
    ) {
        this.consumerAssetService = consumerAssetService;
        this.assetComponentMapper = assetComponentMapper;
        this.assetExtendedWarrantyMapper = assetExtendedWarrantyMapper;
        this.warrantyVerifyRecordMapper = warrantyVerifyRecordMapper;
        this.ruleCandidateLoader = ruleCandidateLoader;
        this.appLogicProperties = appLogicProperties != null ? appLogicProperties : new AppLogicProperties();
        this.brandAliasMapper = brandAliasMapper;
        this.categoryDictMapper = categoryDictMapper;
        this.officialCheckService = officialCheckService;
        this.warrantyRuleMapper = warrantyRuleMapper;
        this.redlineCalculationMapper = redlineCalculationMapper;
        this.userQuoteMapper = userQuoteMapper;
        this.phoneModelMapper = phoneModelMapper;
        this.phoneRepairPriceMapper = phoneRepairPriceMapper;
        this.modelRecallProgramMapper = modelRecallProgramMapper;
        this.verifyRecordFaultItemMapper = verifyRecordFaultItemMapper;
        this.resaleValuationService = resaleValuationService != null ? resaleValuationService : new ResaleValuationService();
        this.modelCatalogCacheService = modelCatalogCacheService;
        this.adminBrandService = adminBrandService;
        this.adminOpsService = adminOpsService;
        this.funnelDecisionEngine = new FunnelDecisionEngine(this.resaleValuationService);
    }

    public VerifyServiceImpl(
            ConsumerAssetService consumerAssetService,
            AssetComponentMapper assetComponentMapper,
            AssetExtendedWarrantyMapper assetExtendedWarrantyMapper,
            WarrantyVerifyRecordMapper warrantyVerifyRecordMapper,
            RuleCandidateLoader ruleCandidateLoader,
            BrandServiceChannelMapper channelMapper,
            BrandServicePriceMapper priceMapper,
            AppRedlineProperties appRedlineProperties,
            AppLogicProperties appLogicProperties,
            BrandAliasMapper brandAliasMapper,
            CategoryDictMapper categoryDictMapper,
            OfficialCheckService officialCheckService,
            WarrantyRuleMapper warrantyRuleMapper,
            RedlineCalculationMapper redlineCalculationMapper,
            UserQuoteMapper userQuoteMapper,
            PhoneModelMapper phoneModelMapper,
            PhoneRepairPriceMapper phoneRepairPriceMapper,
            ModelRecallProgramMapper modelRecallProgramMapper,
            FaultItemDictMapper faultItemDictMapper,
            VerifyRecordFaultItemMapper verifyRecordFaultItemMapper,
            ResaleValuationService resaleValuationService
    ) {
        this(consumerAssetService, assetComponentMapper, assetExtendedWarrantyMapper,
                warrantyVerifyRecordMapper, ruleCandidateLoader,
                appLogicProperties, brandAliasMapper, categoryDictMapper,
                officialCheckService, warrantyRuleMapper, redlineCalculationMapper, userQuoteMapper,
                phoneModelMapper, phoneRepairPriceMapper, modelRecallProgramMapper,
                verifyRecordFaultItemMapper, resaleValuationService, null, null, null);
    }

    public VerifyServiceImpl(
            ConsumerAssetService consumerAssetService,
            AssetComponentMapper assetComponentMapper,
            AssetExtendedWarrantyMapper assetExtendedWarrantyMapper,
            WarrantyVerifyRecordMapper warrantyVerifyRecordMapper,
            RuleCandidateLoader ruleCandidateLoader,
            BrandServiceChannelMapper channelMapper,
            BrandServicePriceMapper priceMapper,
            AppRedlineProperties appRedlineProperties,
            AppLogicProperties appLogicProperties,
            BrandAliasMapper brandAliasMapper,
            CategoryDictMapper categoryDictMapper,
            OfficialCheckService officialCheckService,
            WarrantyRuleMapper warrantyRuleMapper,
            RedlineCalculationMapper redlineCalculationMapper,
            UserQuoteMapper userQuoteMapper,
            PhoneModelMapper phoneModelMapper,
            PhoneRepairPriceMapper phoneRepairPriceMapper,
            ModelRecallProgramMapper modelRecallProgramMapper,
            FaultItemDictMapper faultItemDictMapper,
            VerifyRecordFaultItemMapper verifyRecordFaultItemMapper
    ) {
        this(consumerAssetService, assetComponentMapper, assetExtendedWarrantyMapper,
                warrantyVerifyRecordMapper, ruleCandidateLoader, channelMapper, priceMapper,
                appRedlineProperties, appLogicProperties, brandAliasMapper, categoryDictMapper,
                officialCheckService, warrantyRuleMapper, redlineCalculationMapper, userQuoteMapper,
                phoneModelMapper, phoneRepairPriceMapper, modelRecallProgramMapper,
                faultItemDictMapper, verifyRecordFaultItemMapper, null);
    }

    public VerifyServiceImpl(
            ConsumerAssetService consumerAssetService,
            AssetComponentMapper assetComponentMapper,
            AssetExtendedWarrantyMapper assetExtendedWarrantyMapper,
            WarrantyVerifyRecordMapper warrantyVerifyRecordMapper,
            RuleCandidateLoader ruleCandidateLoader,
            BrandServiceChannelMapper channelMapper,
            BrandServicePriceMapper priceMapper,
            AppRedlineProperties appRedlineProperties,
            AppLogicProperties appLogicProperties,
            BrandAliasMapper brandAliasMapper,
            CategoryDictMapper categoryDictMapper,
            OfficialCheckService officialCheckService,
            WarrantyRuleMapper warrantyRuleMapper,
            RedlineCalculationMapper redlineCalculationMapper,
            UserQuoteMapper userQuoteMapper
    ) {
        this(consumerAssetService, assetComponentMapper, assetExtendedWarrantyMapper,
                warrantyVerifyRecordMapper, ruleCandidateLoader, channelMapper, priceMapper,
                appRedlineProperties, appLogicProperties, brandAliasMapper, categoryDictMapper,
                officialCheckService, warrantyRuleMapper, redlineCalculationMapper, userQuoteMapper,
                null, null, null, null, null);
    }

    public VerifyServiceImpl(
            ConsumerAssetService consumerAssetService,
            AssetComponentMapper assetComponentMapper,
            AssetExtendedWarrantyMapper assetExtendedWarrantyMapper,
            WarrantyVerifyRecordMapper warrantyVerifyRecordMapper,
            RuleCandidateLoader ruleCandidateLoader,
            BrandServiceChannelMapper channelMapper,
            BrandServicePriceMapper priceMapper,
            AppRedlineProperties appRedlineProperties,
            AppLogicProperties appLogicProperties,
            BrandAliasMapper brandAliasMapper,
            CategoryDictMapper categoryDictMapper
    ) {
        this(consumerAssetService, assetComponentMapper, assetExtendedWarrantyMapper,
                warrantyVerifyRecordMapper, ruleCandidateLoader, channelMapper, priceMapper,
                appRedlineProperties, appLogicProperties, brandAliasMapper, categoryDictMapper,
                null, null, null, null, null, null, null, null, null);
    }

    /**
     * 8 参数兼容构造（供历史单元测试夹具使用）。
     */
    public VerifyServiceImpl(
            ConsumerAssetService consumerAssetService,
            AssetComponentMapper assetComponentMapper,
            AssetExtendedWarrantyMapper assetExtendedWarrantyMapper,
            WarrantyVerifyRecordMapper warrantyVerifyRecordMapper,
            RuleCandidateLoader ruleCandidateLoader,
            BrandServiceChannelMapper channelMapper,
            BrandServicePriceMapper priceMapper,
            AppRedlineProperties appRedlineProperties
    ) {
        this(
                consumerAssetService,
                assetComponentMapper,
                assetExtendedWarrantyMapper,
                warrantyVerifyRecordMapper,
                ruleCandidateLoader,
                channelMapper,
                priceMapper,
                appRedlineProperties,
                new AppLogicProperties(),
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null,
                null
        );
    }

    @Override
    public ResaleAssessmentVO estimateResale(ResaleEstimateRequest req) {
        ThrowUtils.throwIf(req == null, ErrorCode.PARAMETER_NULL);
        LocalDate reportDate = req.getReportDate() != null ? req.getReportDate() : TimeUtils.today();
        PhoneModel pm = findPhoneModelNormalized(req.getBrandName(), req.getModelExact(), req.getModelId());
        if (pm == null) {
            pm = new PhoneModel();
            pm.setModelId(req.getModelId());
            pm.setBrand(BrandNormalizeUtils.toCanonicalBrand(req.getBrandName()));
            pm.setModelName(req.getModelExact());
        }
        List<FaultItemParam> faultParams = new ArrayList<>();
        if (req.getFaultItems() != null) {
            for (FaultItemRequest itemReq : req.getFaultItems()) {
                if (itemReq == null) continue;
                faultParams.add(FaultItemParam.builder()
                        .faultCode(itemReq.getFaultCode())
                        .faultName(itemReq.getFaultName())
                        .faultGroup(itemReq.getFaultGroup())
                        .componentType(itemReq.getComponentType())
                        .faultAttribution(itemReq.getFaultAttribution())
                        .severity(itemReq.getSeverity())
                        .customText(itemReq.getCustomText())
                        .build());
            }
        }
        ResaleAssessment assessment = resaleValuationService.assess(pm, req.getStartDate(), reportDate, faultParams);
        return toResaleAssessmentVO(assessment);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public VerifyResultVO evaluate(VerifyEvaluateRequest req, Long userId) {
        ThrowUtils.throwIf(req == null, ErrorCode.PARAMETER_NULL);
        ThrowUtils.throwIf(userId == null, ErrorCode.NOT_LOGIN);

        boolean shouldSave = !Boolean.FALSE.equals(req.getSaveRecord());
        ConsumerAsset asset;

        // 1. 档案归属校验（若未传 assetId，则依据 6 类事实创建留档）
        if (req.getAssetId() == null) {
            ThrowUtils.throwIf(StrUtil.isBlank(req.getBrandName()), ErrorCode.PARAMETER_INVALID, "设备品牌不能为空");
            ThrowUtils.throwIf(StrUtil.isBlank(req.getModelExact()) && StrUtil.isBlank(req.getModelId()), ErrorCode.PARAMETER_INVALID, "设备型号不能为空");
            ThrowUtils.throwIf(StrUtil.isBlank(req.getProofType()), ErrorCode.PARAMETER_INVALID, "凭据类型不能为空");
            ThrowUtils.throwIf(req.getStartDate() == null, ErrorCode.PARAMETER_INVALID, "保修起算日不能为空");
            ThrowUtils.throwIf(StrUtil.isBlank(req.getPurchaseChannel()), ErrorCode.PARAMETER_INVALID, "购买渠道不能为空");
            ThrowUtils.throwIf(req.getFaultItems() == null || req.getFaultItems().isEmpty(), ErrorCode.PARAMETER_INVALID, "请至少选择或输入一项故障");

            PhoneModel pm = findPhoneModelNormalized(req.getBrandName(), req.getModelExact(), req.getModelId());
            AssetCreateRequest createReq = new AssetCreateRequest();
            createReq.setCategoryCode("PHONE");
            createReq.setBrandName(pm != null ? pm.getBrand() : BrandNormalizeUtils.toCanonicalBrand(req.getBrandName()));
            createReq.setSubBrand(pm != null ? pm.getSubBrand() : req.getSubBrand());
            createReq.setModelId(pm != null ? pm.getModelId() : req.getModelId());
            createReq.setModelExact(pm != null ? pm.getModelName() : (req.getModelExact() != null ? req.getModelExact().trim() : ""));
            createReq.setSeriesName(pm != null ? pm.getSeries() : null);
            String dbChannel = req.getPurchaseChannel().trim();
            if ("PARALLEL".equalsIgnoreCase(dbChannel)) {
                dbChannel = "OVERSEAS";
                createReq.setSalesRegion("OVERSEAS");
            } else {
                createReq.setSalesRegion("CN_MAINLAND");
            }
            createReq.setPurchaseChannel(dbChannel);

            LocalDate sDate = req.getStartDate();
            String dbProofType = "INVOICE";
            if ("INVOICE".equalsIgnoreCase(req.getProofType())) {
                createReq.setInvoiceDate(sDate);
                createReq.setPurchaseDate(sDate);
                dbProofType = "INVOICE";
            } else if ("RECEIPT".equalsIgnoreCase(req.getProofType()) || "ORDER".equalsIgnoreCase(req.getProofType())) {
                createReq.setReceiveDate(sDate);
                createReq.setPurchaseDate(sDate);
                dbProofType = "ORDER";
            } else if ("ACTIVATION".equalsIgnoreCase(req.getProofType()) || "WARRANTY_CARD".equalsIgnoreCase(req.getProofType())) {
                createReq.setActivationDate(sDate);
                createReq.setPurchaseDate(sDate);
                dbProofType = "WARRANTY_CARD";
            } else if ("NONE".equalsIgnoreCase(req.getProofType())) {
                dbProofType = "NONE";
            } else {
                createReq.setPurchaseDate(sDate);
                dbProofType = "ORDER";
            }
            createReq.setProofType(dbProofType);
            if ("SECOND_HAND".equalsIgnoreCase(dbChannel)) {
                createReq.setSourceType("SECOND_HAND");
            } else {
                createReq.setSourceType("NEW");
            }
            createReq.setUnauthorizedRepair(Boolean.TRUE.equals(req.getUnauthorizedRepair()));

            if (shouldSave) {
                Long newAssetId = consumerAssetService.createAsset(createReq, userId);
                if (StrUtil.isNotBlank(req.getWarrantyType()) && !"NONE".equalsIgnoreCase(req.getWarrantyType())) {
                    AssetExtendedWarranty ext = new AssetExtendedWarranty();
                    ext.setAssetId(newAssetId);
                    ext.setProvider(pm != null ? pm.getBrand() : req.getBrandName());
                    String wType = "ACCIDENTAL_SCREEN".equalsIgnoreCase(req.getWarrantyType()) ? "SCREEN" : "EXTENDED";
                    ext.setWarrantyType(wType);
                    boolean isScreen = "SCREEN".equalsIgnoreCase(wType);
                    ext.setCoverageScope(isScreen ? "COMPONENTS" : "WHOLE");
                    ext.setCoveredComponents(isScreen ? List.of("PANEL") : List.of("WHOLE"));
                    ext.setStartDate(sDate);
                    ext.setEndDate(req.getWarrantyEndDate() != null ? req.getWarrantyEndDate() : sDate.plusYears(1));
                    ext.setDeductibleAmount(req.getDeductibleAmount() != null
                            ? req.getDeductibleAmount()
                            : (isScreen ? new BigDecimal("188.00") : BigDecimal.ZERO));
                    ext.setClaimRemainingCount(1);
                    ext.setClaimLimitCount(1);
                    assetExtendedWarrantyMapper.insert(ext);
                }
                req.setAssetId(newAssetId);
                asset = consumerAssetService.requireOwnedAsset(newAssetId, userId);
            } else {
                asset = new ConsumerAsset();
                asset.setId(0L);
                asset.setUserId(userId);
                asset.setCategoryCode("PHONE");
                asset.setBrandName(createReq.getBrandName());
                asset.setSubBrand(createReq.getSubBrand());
                asset.setModelId(createReq.getModelId());
                asset.setSeriesName(createReq.getSeriesName());
                asset.setModelExact(createReq.getModelExact());
                asset.setSalesRegion(createReq.getSalesRegion());
                asset.setPurchaseChannel(createReq.getPurchaseChannel());
                asset.setProofType(createReq.getProofType());
                asset.setInvoiceDate(createReq.getInvoiceDate());
                asset.setReceiveDate(createReq.getReceiveDate());
                asset.setActivationDate(createReq.getActivationDate());
                asset.setPurchaseDate(createReq.getPurchaseDate());
                asset.setSourceType(createReq.getSourceType());
                asset.setUnauthorizedRepair(createReq.getUnauthorizedRepair());
                asset.setServiceStatus("IN_SERVICE");
            }
        } else {
            asset = consumerAssetService.requireOwnedAsset(req.getAssetId(), userId);
        }

        // 1.1 若请求中传入了新的起算日、凭据或渠道，同步更新档案最新事实
        if (req.getStartDate() != null || StrUtil.isNotBlank(req.getProofType()) || StrUtil.isNotBlank(req.getPurchaseChannel()) || req.getUnauthorizedRepair() != null) {
            String rawProof = StrUtil.isNotBlank(req.getProofType()) ? req.getProofType().trim() : (asset.getProofType() != null ? asset.getProofType() : "INVOICE");
            String dbChannel = StrUtil.isNotBlank(req.getPurchaseChannel()) ? req.getPurchaseChannel().trim() : (asset.getPurchaseChannel() != null ? asset.getPurchaseChannel() : "OFFICIAL");
            String salesRegion = asset.getSalesRegion();
            if ("PARALLEL".equalsIgnoreCase(dbChannel)) {
                dbChannel = "OVERSEAS";
                salesRegion = "OVERSEAS";
            } else if ("OFFICIAL".equalsIgnoreCase(dbChannel)) {
                salesRegion = "CN_MAINLAND";
            }

            LocalDate sDate = req.getStartDate() != null ? req.getStartDate() : (
                    asset.getInvoiceDate() != null ? asset.getInvoiceDate() :
                    (asset.getReceiveDate() != null ? asset.getReceiveDate() :
                    (asset.getActivationDate() != null ? asset.getActivationDate() : asset.getPurchaseDate()))
            );

            LocalDate invDate = null;
            LocalDate recDate = null;
            LocalDate actDate = null;
            LocalDate purDate = sDate;
            String dbProofType = "ORDER";
            if ("INVOICE".equalsIgnoreCase(rawProof)) {
                invDate = sDate;
                dbProofType = "INVOICE";
            } else if ("RECEIPT".equalsIgnoreCase(rawProof) || "RECEIVE".equalsIgnoreCase(rawProof) || "ORDER".equalsIgnoreCase(rawProof)) {
                recDate = sDate;
                dbProofType = "ORDER";
            } else if ("ACTIVATION".equalsIgnoreCase(rawProof) || "WARRANTY_CARD".equalsIgnoreCase(rawProof)) {
                actDate = sDate;
                dbProofType = "WARRANTY_CARD";
            } else if ("NONE".equalsIgnoreCase(rawProof)) {
                dbProofType = "NONE";
            } else {
                purDate = sDate;
                dbProofType = "ORDER";
            }

            AssetUpdateRequest updateReq = new AssetUpdateRequest();
            updateReq.setCategoryCode(asset.getCategoryCode());
            PhoneModel currentPm = findPhoneModelNormalized(
                    StrUtil.isNotBlank(req.getBrandName()) ? req.getBrandName() : asset.getBrandName(),
                    StrUtil.isNotBlank(req.getModelExact()) ? req.getModelExact() : asset.getModelExact(),
                    StrUtil.isNotBlank(req.getModelId()) ? req.getModelId() : asset.getModelId()
            );
            if (currentPm != null) {
                updateReq.setBrandName(currentPm.getBrand());
                updateReq.setSubBrand(currentPm.getSubBrand());
                updateReq.setModelId(currentPm.getModelId());
                updateReq.setSeriesName(currentPm.getSeries());
                updateReq.setModelExact(currentPm.getModelName());
            } else {
                updateReq.setBrandName(asset.getBrandName());
                updateReq.setSubBrand(asset.getSubBrand());
                updateReq.setModelId(asset.getModelId());
                updateReq.setSeriesName(asset.getSeriesName());
                updateReq.setModelExact(asset.getModelExact());
            }
            updateReq.setSerialNoMask(asset.getSerialNoMask());
            updateReq.setPaidAmount(asset.getPaidAmount());
            updateReq.setCurrentRefPrice(asset.getCurrentRefPrice());
            updateReq.setSourceType(asset.getSourceType());
            updateReq.setSalesRegion(salesRegion);
            updateReq.setPurchaseChannel(dbChannel);
            updateReq.setProofType(dbProofType);
            updateReq.setInvoiceDate(invDate);
            updateReq.setReceiveDate(recDate);
            updateReq.setActivationDate(actDate);
            updateReq.setPurchaseDate(purDate);
            updateReq.setUnauthorizedRepair(req.getUnauthorizedRepair() != null ? req.getUnauthorizedRepair() : Boolean.TRUE.equals(asset.getUnauthorizedRepair()));
            updateReq.setServiceStatus(asset.getServiceStatus());
            updateReq.setRemark(asset.getRemark());

            if (shouldSave && asset.getId() != null && asset.getId() > 0) {
                consumerAssetService.updateAsset(asset.getId(), updateReq, userId);
                asset = consumerAssetService.requireOwnedAsset(asset.getId(), userId);
            } else {
                if (currentPm != null) {
                    asset.setBrandName(currentPm.getBrand());
                    asset.setSubBrand(currentPm.getSubBrand());
                    asset.setModelId(currentPm.getModelId());
                    asset.setSeriesName(currentPm.getSeries());
                    asset.setModelExact(currentPm.getModelName());
                }
                asset.setSalesRegion(salesRegion);
                asset.setPurchaseChannel(dbChannel);
                asset.setProofType(dbProofType);
                asset.setInvoiceDate(invDate);
                asset.setReceiveDate(recDate);
                asset.setActivationDate(actDate);
                asset.setPurchaseDate(purDate);
                if (req.getUnauthorizedRepair() != null) {
                    asset.setUnauthorizedRepair(req.getUnauthorizedRepair());
                }
            }
        }

        // 2. 档案服务状态检查（已售出/已报废不得发起核验）
        if ("SOLD".equalsIgnoreCase(asset.getServiceStatus()) || "SCRAPPED".equalsIgnoreCase(asset.getServiceStatus())) {
            throw new BusinessException(ErrorCode.ASSET_STATUS_INVALID);
        }

        // 3. 申报日检查：可为空取服务端今天，不可晚于今天，不得早于档案已填最早购买类日期
        LocalDate today = TimeUtils.today();
        LocalDate reportDate = req.getReportDate() != null ? req.getReportDate() : today;
        req.setReportDate(reportDate);

        if (reportDate.isAfter(today)) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "申报日不能晚于今天");
        }

        LocalDate earliestPurchaseDate = Stream.of(asset.getPurchaseDate(), asset.getReceiveDate(), asset.getInvoiceDate(), asset.getActivationDate())
                .filter(Objects::nonNull)
                .min(LocalDate::compareTo)
                .orElse(null);
        if (earliestPurchaseDate != null && reportDate.isBefore(earliestPurchaseDate)) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "申报日不能早于档案中已填写的购买/签收/开票日期");
        }

        // 4. 判断是否路由至新版三级漏斗决策引擎 (V2_FUNNEL)
        if (isFunnelApplicable(asset, req)) {
            return evaluateWithFunnel(req, asset, userId, reportDate);
        }

        // 5. 否则执行确定性六级规则树引擎 (V1 兼容)
        return evaluateWithRuleTree(req, asset, userId, reportDate);
    }

    private boolean isFunnelApplicable(ConsumerAsset asset, VerifyEvaluateRequest req) {
        if (phoneModelMapper == null) {
            return false;
        }
        if (req != null && req.getFaultItems() != null && !req.getFaultItems().isEmpty()) {
            return true;
        }
        if (asset.getModelId() != null) {
            return true;
        }
        String brand = asset.getBrandName();
        if (brand == null) {
            return false;
        }
        if (adminBrandService != null && adminBrandService.existsBrand(brand)) {
            return true;
        }
        String lower = brand.trim().toLowerCase();
        return lower.contains("vivo") || lower.contains("iqoo")
                || lower.contains("oppo") || lower.contains("oneplus") || lower.contains("一加") || lower.contains("realme") || lower.contains("真我")
                || lower.contains("apple") || lower.contains("苹果") || lower.contains("iphone")
                || lower.contains("xiaomi") || lower.contains("小米") || lower.contains("redmi") || lower.contains("红米")
                || lower.contains("honor") || lower.contains("荣耀")
                || lower.contains("huawei") || lower.contains("华为");
    }

    /**
     * 归一化检索匹配机型库档案（优先命中热缓存，支持大小写无关、空格无关、别名简称命中）。
     */
    public PhoneModel findPhoneModelNormalized(String brand, String modelExact, String modelId) {
        if (modelCatalogCacheService != null && !modelCatalogCacheService.listActiveModels().isEmpty()) {
            return modelCatalogCacheService.findNormalized(brand, modelExact, modelId);
        }
        if (phoneModelMapper == null) {
            return null;
        }
        if (StrUtil.isNotBlank(modelId)) {
            PhoneModel m = phoneModelMapper.selectById(modelId.trim());
            if (m != null) {
                return m;
            }
        }
        if (StrUtil.isBlank(modelExact)) {
            return null;
        }
        String clean = modelExact.trim().toLowerCase();
        String noSpace = clean.replaceAll("\\s+", "");
        String canonBrand = BrandNormalizeUtils.toCanonicalBrand(brand);

        // 1. 尝试全称精确匹配 (忽略大小写与空格)
        LambdaQueryWrapper<PhoneModel> qw1 = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(canonBrand)) {
            qw1.eq(PhoneModel::getBrand, canonBrand);
        }
        qw1.apply("(LOWER(model_name) = {0} OR LOWER(REPLACE(model_name, ' ', '')) = {1} OR LOWER(model_id) = {1})", clean, noSpace);
        qw1.last("LIMIT 1");
        PhoneModel exactMatch = phoneModelMapper.selectOne(qw1);
        if (exactMatch != null) {
            return exactMatch;
        }

        // 2. 尝试别名精确匹配 (逗号分隔全字匹配)
        LambdaQueryWrapper<PhoneModel> qw2 = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(canonBrand)) {
            qw2.eq(PhoneModel::getBrand, canonBrand);
        }
        qw2.apply("',' || LOWER(COALESCE(aliases, '')) || ',' LIKE {0} OR ',' || LOWER(COALESCE(aliases, '')) || ',' LIKE {1}",
                "%," + clean + ",%", "%," + noSpace + ",%");
        qw2.last("LIMIT 1");
        PhoneModel aliasMatch = phoneModelMapper.selectOne(qw2);
        if (aliasMatch != null) {
            return aliasMatch;
        }

        // 3. 尝试模糊包含匹配 (model_name 或 aliases)
        LambdaQueryWrapper<PhoneModel> qw3 = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(canonBrand)) {
            qw3.eq(PhoneModel::getBrand, canonBrand);
        }
        qw3.apply("(LOWER(model_name) LIKE {0} OR LOWER(REPLACE(model_name, ' ', '')) LIKE {1} OR LOWER(COALESCE(aliases, '')) LIKE {1})",
                "%" + clean + "%", "%" + noSpace + "%");
        qw3.orderByDesc(PhoneModel::getReleaseDate);
        qw3.last("LIMIT 1");
        return phoneModelMapper.selectOne(qw3);
    }

    private VerifyResultVO evaluateWithFunnel(VerifyEvaluateRequest req, ConsumerAsset asset, Long userId, LocalDate reportDate) {
        // 1. 尝试归一化匹配机型库（优先使用请求传入的最新机型与品牌，支持任意大小写、空格、简称别名）
        String reqBrand = StrUtil.isNotBlank(req.getBrandName()) ? req.getBrandName() : asset.getBrandName();
        String reqModelExact = StrUtil.isNotBlank(req.getModelExact()) ? req.getModelExact() : asset.getModelExact();
        String reqModelId = StrUtil.isNotBlank(req.getModelId()) ? req.getModelId() : asset.getModelId();
        PhoneModel phoneModel = findPhoneModelNormalized(reqBrand, reqModelExact, reqModelId);
        if (phoneModel != null) {
            asset.setModelId(phoneModel.getModelId());
            asset.setBrandName(phoneModel.getBrand());
            asset.setSubBrand(phoneModel.getSubBrand());
            asset.setModelExact(phoneModel.getModelName());
        } else if (adminOpsService != null && StrUtil.isNotBlank(reqModelExact)) {
            adminOpsService.recordUnmatchedHit(reqBrand, reqModelExact);
        }

        // 2. 匹配备件维修价目列表
        List<PhoneRepairPrice> repairPrices = Collections.emptyList();
        if (phoneModel != null && phoneRepairPriceMapper != null) {
            repairPrices = phoneRepairPriceMapper.selectList(
                    new LambdaQueryWrapper<PhoneRepairPrice>()
                            .eq(PhoneRepairPrice::getModelId, phoneModel.getModelId())
            );
        }

        // 3. 获取官方特例召回列表
        List<ModelRecallProgram> recallList = Collections.emptyList();
        if (modelRecallProgramMapper != null) {
            recallList = modelRecallProgramMapper.selectList(
                    new LambdaQueryWrapper<ModelRecallProgram>()
                            .eq(ModelRecallProgram::getEnabled, true)
            );
        }

        // 4. 用户挂载的附加保障列表（若请求明确指定了 warrantyType，则以当前请求为准）
        List<WarrantyParam> warrantyParams = new ArrayList<>();
        if (StrUtil.isNotBlank(req.getWarrantyType())) {
            if (!"NONE".equalsIgnoreCase(req.getWarrantyType())) {
                String wType = "ACCIDENTAL_SCREEN".equalsIgnoreCase(req.getWarrantyType()) ? "SCREEN" : "EXTENDED";
                boolean isScreen = "SCREEN".equalsIgnoreCase(wType);
                LocalDate sDate = asset.getInvoiceDate() != null ? asset.getInvoiceDate() : (
                        asset.getReceiveDate() != null ? asset.getReceiveDate() :
                        (asset.getActivationDate() != null ? asset.getActivationDate() : asset.getPurchaseDate())
                );
                LocalDate eDate = req.getWarrantyEndDate() != null ? req.getWarrantyEndDate() : (sDate != null ? sDate.plusYears(1) : TimeUtils.today().plusYears(1));
                BigDecimal deductible = req.getDeductibleAmount() != null ? req.getDeductibleAmount() : (isScreen ? new BigDecimal("188.00") : BigDecimal.ZERO);
                warrantyParams.add(WarrantyParam.builder()
                        .provider(asset.getBrandName())
                        .warrantyType(wType)
                        .startDate(sDate)
                        .endDate(eDate)
                        .deductibleAmount(deductible)
                        .claimRemainingCount(1)
                        .coverageScope(isScreen ? "COMPONENTS" : "WHOLE")
                        .coveredComponents(isScreen ? List.of("PANEL") : List.of("WHOLE"))
                        .build());
            }
        } else if (asset.getId() != null && asset.getId() > 0) {
            List<AssetExtendedWarranty> extList = assetExtendedWarrantyMapper.selectList(
                    new LambdaQueryWrapper<AssetExtendedWarranty>()
                            .eq(AssetExtendedWarranty::getAssetId, asset.getId())
            );
            if (extList != null) {
                for (AssetExtendedWarranty w : extList) {
                    warrantyParams.add(WarrantyParam.builder()
                            .id(w.getId())
                            .provider(w.getProvider())
                            .warrantyType(w.getWarrantyType())
                            .startDate(w.getStartDate())
                            .endDate(w.getEndDate())
                            .deductibleAmount(w.getDeductibleAmount())
                            .claimRemainingCount(w.getClaimRemainingCount())
                            .coverageScope(w.getCoverageScope())
                            .coveredComponents(w.getCoveredComponents())
                            .build());
                }
            }
        }

        // 5. 待核验故障项列表组装
        List<FaultItemParam> faultParams = new ArrayList<>();
        if (req.getFaultItems() != null && !req.getFaultItems().isEmpty()) {
            for (FaultItemRequest itemReq : req.getFaultItems()) {
                faultParams.add(FaultItemParam.builder()
                        .faultCode(itemReq.getFaultCode())
                        .faultName(itemReq.getFaultName())
                        .faultGroup(itemReq.getFaultGroup())
                        .componentType(itemReq.getComponentType())
                        .faultAttribution(itemReq.getFaultAttribution())
                        .severity(itemReq.getSeverity())
                        .customText(itemReq.getCustomText())
                        .build());
            }
        } else {
            String comp = StrUtil.blankToDefault(req.getFaultComponent(), "WHOLE");
            String compName = StrUtil.blankToDefault(req.getFaultComponentName(), comp);
            String group = resolveFaultGroup(comp);
            faultParams.add(FaultItemParam.builder()
                    .faultCode("FAULT_" + comp)
                    .faultName(compName)
                    .faultGroup(group)
                    .componentType(comp)
                    .faultAttribution("PENDING")
                    .severity("MEDIUM")
                    .customText(req.getFaultDesc())
                    .build());
        }

        // 6. 确定品牌标准归一化代码
        String normBrand = normalizeBrand(phoneModel != null ? phoneModel.getBrand() : asset.getBrandName());

        boolean unauthorized = req.getUnauthorizedRepair() != null
                ? req.getUnauthorizedRepair()
                : Boolean.TRUE.equals(asset.getUnauthorizedRepair());
        boolean isMainland = asset.getSalesRegion() == null
                || "CN_MAINLAND".equalsIgnoreCase(asset.getSalesRegion())
                || "MAINLAND".equalsIgnoreCase(asset.getSalesRegion());

        FunnelInput funnelInput = FunnelInput.builder()
                .brand(normBrand)
                .subBrand(phoneModel != null ? phoneModel.getSubBrand() : asset.getSubBrand())
                .modelId(phoneModel != null ? phoneModel.getModelId() : asset.getModelId())
                .modelName(phoneModel != null ? phoneModel.getModelName() : asset.getModelExact())
                .releaseDate(phoneModel != null ? phoneModel.getReleaseDate() : null)
                .launchPrice(phoneModel != null ? phoneModel.getLaunchPrice() : null)
                .resaleValue(phoneModel != null ? phoneModel.getResaleValue() : null)
                .osSupported(phoneModel != null ? phoneModel.getOsSupported() : Boolean.TRUE)
                .isFoldable(phoneModel != null ? phoneModel.getIsFoldable() : Boolean.FALSE)
                .purchaseChannel(asset.getPurchaseChannel())
                .salesRegion(asset.getSalesRegion())
                .isMainland(isMainland)
                .proofType(asset.getProofType())
                .purchaseDate(asset.getPurchaseDate())
                .receiveDate(asset.getReceiveDate())
                .invoiceDate(asset.getInvoiceDate())
                .activationDate(asset.getActivationDate())
                .unauthorizedRepair(unauthorized)
                .reportDate(reportDate)
                .faultItems(faultParams)
                .warranties(warrantyParams)
                .build();

        // 7. 执行三级漏斗决策引擎
        FunnelResult funnelResult = funnelDecisionEngine.evaluate(funnelInput, repairPrices, recallList);
        String serviceBrand = phoneModel != null && StrUtil.isNotBlank(phoneModel.getServiceBrand())
                ? phoneModel.getServiceBrand()
                : normBrand;
        OfficialServiceLinksVO officialLinks = resolveOfficialLinks(normBrand, serviceBrand, funnelResult.getRecallAnnouncementUrl());
        if (officialLinks != null && funnelResult.getEvidencePackage() != null) {
            funnelResult.getEvidencePackage().put("officialServiceLinks", toOfficialLinksMap(officialLinks));
        }

        // 8. 输入指纹计算与防连点/复用判定
        String faultSignature;
        if (faultParams != null && !faultParams.isEmpty()) {
            faultSignature = faultParams.stream()
                    .map(f -> f.getFaultCode() + ":" + f.getComponentType() + ":" + f.getFaultAttribution() + ":" + f.getSeverity() + ":" + StrUtil.blankToDefault(f.getCustomText(), ""))
                    .sorted()
                    .collect(java.util.stream.Collectors.joining(";"));
        } else {
            faultSignature = StrUtil.blankToDefault(req.getFaultComponent(), "WHOLE");
        }
        if (Boolean.TRUE.equals(unauthorized)) {
            faultSignature += "|UNAUTHORIZED";
        }
        if (StrUtil.isNotBlank(req.getWarrantyType()) && !"NONE".equalsIgnoreCase(req.getWarrantyType())) {
            faultSignature += "|WARRANTY:" + req.getWarrantyType() + ":" + req.getWarrantyEndDate() + ":" + req.getDeductibleAmount();
        }

        InputFingerprintUtils.FingerprintPayload fpPayload = new InputFingerprintUtils.FingerprintPayload(
                normBrand,
                asset.getCategoryCode(),
                asset.getModelExact(),
                asset.getSalesRegion(),
                asset.getPurchaseChannel(),
                asset.getPurchaseDate(),
                asset.getReceiveDate(),
                asset.getInvoiceDate(),
                asset.getActivationDate(),
                asset.getSourceType(),
                faultSignature,
                req.getFactAnswers(),
                "V2_FUNNEL",
                2,
                null,
                reportDate
        );
        String fingerprint = InputFingerprintUtils.calculateFingerprint(fpPayload);

        boolean shouldSave = !Boolean.FALSE.equals(req.getSaveRecord());

        if (shouldSave) {
            int debounceSeconds = appLogicProperties.getDebounceSeconds();
            java.time.LocalDateTime debounceThreshold = TimeUtils.now().minusSeconds(debounceSeconds);

            LambdaQueryWrapper<WarrantyVerifyRecord> debounceWrapper = new LambdaQueryWrapper<WarrantyVerifyRecord>()
                    .eq(WarrantyVerifyRecord::getUserId, userId)
                    .eq(WarrantyVerifyRecord::getInputFingerprint, fingerprint)
                    .ge(WarrantyVerifyRecord::getCreatedAt, debounceThreshold)
                    .orderByDesc(WarrantyVerifyRecord::getCreatedAt)
                    .orderByDesc(WarrantyVerifyRecord::getId)
                    .last("LIMIT 1");

            WarrantyVerifyRecord existingRecord = warrantyVerifyRecordMapper.selectOne(debounceWrapper);
            if (existingRecord != null) {
                log.info("V2漏斗命中防连点复用: userId={}, fingerprint={}, existingRecordId={}", userId, fingerprint, existingRecord.getId());
                Map<String, Object> reusedNextAction = existingRecord.getNextAction() != null
                        ? new LinkedHashMap<>(existingRecord.getNextAction())
                        : new LinkedHashMap<>();
                reusedNextAction.put("reused", true);
                reusedNextAction.put("sourceRecordId", existingRecord.getId());

                VerifyResultVO vo = new VerifyResultVO();
                vo.setRecordId(existingRecord.getId());
                vo.setAssetId(existingRecord.getAssetId());
                vo.setDecisionFunnelVersion(existingRecord.getDecisionFunnelVersion());
                vo.setOverallVerdict(existingRecord.getOverallVerdict());
                vo.setOverallAdvice(existingRecord.getOverallAdvice());
                vo.setCoreReason(existingRecord.getCoreReason());
                vo.setDataSourceGrade(existingRecord.getDataSourceGrade());
                vo.setVerdictLevel(existingRecord.getVerdictLevel());
                vo.setVerdictStatus(existingRecord.getVerdictStatus());
                vo.setRuleCode(existingRecord.getRuleCode());
                vo.setRuleVersionNo(existingRecord.getRuleVersionNo());
                vo.setPrimaryReasonCode(existingRecord.getPrimaryReasonCode());
                vo.setReasonCodes(existingRecord.getPrimaryReasonCode() != null ? List.of(existingRecord.getPrimaryReasonCode()) : Collections.emptyList());
                vo.setEvidenceGrade(existingRecord.getDataSourceGrade());
                vo.setCalcStartDate(existingRecord.getCalcStartDate());
                vo.setCalcExpDate(existingRecord.getCalcExpDate());
                vo.setAppliedWarrantyMonths(existingRecord.getAppliedWarrantyMonths());
                vo.setWarrantySource(existingRecord.getWarrantySource());
                vo.setReportDate(existingRecord.getReportDate());
                vo.setAssetBrandSnapshot(existingRecord.getAssetBrandSnapshot());
                vo.setAssetModelSnapshot(existingRecord.getAssetModelSnapshot());
                vo.setEvidencePackage(existingRecord.getEvidencePackage());
                vo.setNextAction(reusedNextAction);
                vo.setCreatedAt(existingRecord.getCreatedAt());
                applyResaleFromEvidence(vo, existingRecord.getEvidencePackage());
                vo.setOfficialServiceLinks(resolveLinksForRecord(existingRecord.getAssetBrandSnapshot(), existingRecord.getEvidencePackage()));

                if (verifyRecordFaultItemMapper != null) {
                    List<VerifyRecordFaultItem> items = verifyRecordFaultItemMapper.selectList(
                            new LambdaQueryWrapper<VerifyRecordFaultItem>()
                                    .eq(VerifyRecordFaultItem::getRecordId, existingRecord.getId())
                                    .orderByAsc(VerifyRecordFaultItem::getSortOrder)
                    );
                    if (items != null) {
                        vo.setFaultDispositions(items.stream().map(it -> FaultItemDispositionVO.builder()
                                .faultCode(it.getFaultCode())
                                .faultName(it.getFaultName())
                                .faultGroup(it.getFaultGroup())
                                .componentType(it.getComponentType())
                                .faultAttribution(it.getFaultAttribution())
                                .severity(it.getSeverity())
                                .hitTier(it.getHitTier())
                                .verdictAction(it.getVerdictAction())
                                .actionName(resolveActionName(it.getVerdictAction()))
                                .actionDesc(it.getReasonSummary())
                                .officialPartPrice(it.getOfficialPartPrice())
                                .officialLaborFee(it.getOfficialLaborFee())
                                .officialTotalFee(it.getOfficialTotalFee())
                                .thirdPartyEstFee(it.getThirdPartyEstFee())
                                .insuranceDeductible(it.getInsuranceDeductible())
                                .finalRefFee(it.getFinalRefFee())
                                .reasonSummary(it.getReasonSummary())
                                .sortOrder(it.getSortOrder())
                                .build()
                        ).toList());
                    }
                }
                return vo;
            }
        }

        // 9. 组装实体并持久化
        WarrantyVerifyRecord record = new WarrantyVerifyRecord();
        record.setAssetId(asset.getId());
        record.setUserId(userId);
        record.setAssetBrandSnapshot(asset.getBrandName());
        record.setAssetModelSnapshot(asset.getModelExact());
        record.setFaultComponent(faultParams.get(0).getComponentType());
        record.setFaultComponentName(faultParams.get(0).getFaultName());
        record.setFaultDesc(req.getFaultDesc());
        record.setReportDate(reportDate);
        record.setInputFingerprint(fingerprint);
        record.setSourceRecordId(null);
        record.setFactAnswers(req.getFactAnswers() != null ? req.getFactAnswers() : Collections.emptyMap());
        record.setFactAnswerMeta(Collections.emptyMap());
        record.setPrimaryReasonCode(funnelResult.getPrimaryReasonCode());
        record.setMatchedRuleId(null);
        record.setMatchedRuleIds(Collections.emptyList());
        record.setRuleCode("V2_FUNNEL_" + normBrand.toUpperCase());
        record.setRuleVersionNo(2);
        record.setCalcStartDate(funnelResult.getCalcStartDate());
        record.setCalcExpDate(funnelResult.getCalcExpDate());
        record.setAppliedWarrantyMonths(funnelResult.getAppliedWarrantyMonths());
        // 数据库 ck_verify_record_warranty 限制 warranty_source 仅允许 'RULE', 'USER' 或 NULL
        record.setWarrantySource(funnelResult.getAppliedWarrantyMonths() != null ? "RULE" : null);
        record.setVerdictLevel(funnelResult.getVerdictLevel());
        record.setVerdictStatus(funnelResult.getVerdictStatus());
        record.setEvidencePackage(funnelResult.getEvidencePackage());
        record.setNextAction(funnelResult.getNextAction());

        record.setDecisionFunnelVersion("V2_FUNNEL");
        record.setOverallVerdict(funnelResult.getOverallVerdict());
        record.setOverallAdvice(funnelResult.getOverallAdvice());
        record.setCoreReason(funnelResult.getCoreReason());
        record.setDataSourceGrade(funnelResult.getDataSourceGrade());
        record.setUnauthorizedRepairSnapshot(unauthorized);

        Long savedRecordId = null;
        if (shouldSave) {
            validatePreInsert(record);
            warrantyVerifyRecordMapper.insert(record);
            savedRecordId = record.getId();
        }

        // 10. 持久化故障明细项（若 shouldSave 则持久化）
        List<FaultItemDispositionVO> dispVOs = new ArrayList<>();
        if (funnelResult.getItemDispositions() != null) {
            for (FaultItemDisposition d : funnelResult.getItemDispositions()) {
                if (shouldSave && verifyRecordFaultItemMapper != null && savedRecordId != null) {
                    VerifyRecordFaultItem itemEntity = new VerifyRecordFaultItem();
                    itemEntity.setRecordId(savedRecordId);
                    itemEntity.setFaultCode(d.getFaultCode());
                    itemEntity.setFaultName(d.getFaultName());
                    itemEntity.setFaultGroup(d.getFaultGroup());
                    itemEntity.setComponentType(d.getComponentType());
                    itemEntity.setFaultAttribution(d.getFaultAttribution());
                    itemEntity.setSeverity(d.getSeverity());
                    itemEntity.setHitTier(d.getHitTier());
                    itemEntity.setVerdictAction(d.getVerdictAction());
                    itemEntity.setOfficialPartPrice(d.getOfficialPartPrice());
                    itemEntity.setOfficialLaborFee(d.getOfficialLaborFee());
                    itemEntity.setOfficialTotalFee(d.getOfficialTotalFee());
                    itemEntity.setThirdPartyEstFee(d.getThirdPartyEstFee());
                    itemEntity.setInsuranceDeductible(d.getInsuranceDeductible());
                    itemEntity.setFinalRefFee(d.getFinalRefFee());
                    itemEntity.setReasonSummary(d.getReasonSummary());
                    itemEntity.setSortOrder(d.getSortOrder());
                    verifyRecordFaultItemMapper.insert(itemEntity);
                }

                FaultItemDispositionVO dvo = FaultItemDispositionVO.builder()
                        .faultCode(d.getFaultCode())
                        .faultName(d.getFaultName())
                        .faultGroup(d.getFaultGroup())
                        .componentType(d.getComponentType())
                        .faultAttribution(d.getFaultAttribution())
                        .severity(d.getSeverity())
                        .hitTier(d.getHitTier())
                        .verdictAction(d.getVerdictAction())
                        .actionName(d.getActionName())
                        .actionDesc(d.getActionDesc())
                        .officialPartPrice(d.getOfficialPartPrice())
                        .officialLaborFee(d.getOfficialLaborFee())
                        .officialTotalFee(d.getOfficialTotalFee())
                        .thirdPartyEstFee(d.getThirdPartyEstFee())
                        .insuranceDeductible(d.getInsuranceDeductible())
                        .finalRefFee(d.getFinalRefFee())
                        .reasonSummary(d.getReasonSummary())
                        .sortOrder(d.getSortOrder())
                        .build();
                dispVOs.add(dvo);
            }
        }

        log.info("完成新版三级漏斗保修核验: shouldSave={}, recordId={}, assetId={}, overallVerdict={}, verdictLevel={}, coreReason={}",
                shouldSave, savedRecordId, asset.getId(), record.getOverallVerdict(), record.getVerdictLevel(), record.getCoreReason());

        // 11. 组装出参 VO
        VerifyResultVO vo = new VerifyResultVO();
        vo.setRecordId(savedRecordId);
        vo.setAssetId(asset.getId() != null && asset.getId() > 0 ? asset.getId() : null);
        vo.setDecisionFunnelVersion(record.getDecisionFunnelVersion());
        vo.setOverallVerdict(record.getOverallVerdict());
        vo.setOverallAdvice(record.getOverallAdvice());
        vo.setCoreReason(record.getCoreReason());
        vo.setDataSourceGrade(record.getDataSourceGrade());
        vo.setFaultDispositions(dispVOs);
        vo.setVerdictLevel(record.getVerdictLevel());
        vo.setVerdictStatus(record.getVerdictStatus());
        vo.setRuleCode(record.getRuleCode());
        vo.setRuleVersionNo(record.getRuleVersionNo());
        vo.setMatchedRuleId(null);
        vo.setMatchedRuleIds(Collections.emptyList());
        vo.setPrimaryReasonCode(record.getPrimaryReasonCode());
        vo.setReasonCodes(record.getPrimaryReasonCode() != null ? List.of(record.getPrimaryReasonCode()) : Collections.emptyList());
        vo.setEvidenceGrade(record.getDataSourceGrade());
        vo.setCalcStartDate(record.getCalcStartDate());
        vo.setCalcExpDate(record.getCalcExpDate());
        vo.setAppliedWarrantyMonths(record.getAppliedWarrantyMonths());
        vo.setWarrantySource(record.getWarrantySource());
        vo.setReportDate(record.getReportDate());
        vo.setAssetBrandSnapshot(record.getAssetBrandSnapshot());
        vo.setAssetModelSnapshot(record.getAssetModelSnapshot());
        vo.setEvidencePackage(record.getEvidencePackage());
        vo.setNextAction(record.getNextAction());
        vo.setCreatedAt(record.getCreatedAt());
        applyFunnelResaleFields(vo, funnelResult);
        vo.setOfficialServiceLinks(officialLinks);

        return vo;
    }

    private String resolveFaultGroup(String comp) {
        if (comp == null) return "OTHER";
        return switch (comp.toUpperCase()) {
            case "PANEL" -> "SCREEN";
            case "BATTERY" -> "BATTERY";
            case "MAINBOARD" -> "MAINBOARD";
            case "CAMERA", "SPEAKER" -> "CAMERA_AUDIO";
            case "CHARGING_PORT" -> "CONNECTIVITY";
            case "BACK_COVER", "HOUSING" -> "BODY";
            case "SENSOR" -> "SENSOR";
            default -> "OTHER";
        };
    }

    private String resolveActionName(String verdictAction) {
        if (verdictAction == null) return "综合评定";
        return switch (verdictAction) {
            case "RECALL_FREE" -> "官方免费召回维修";
            case "RETURN" -> "法定三包 7 日退换修";
            case "REPLACE" -> "法定三包 8–15 日换修";
            case "FREE_REPAIR" -> "在保官方免费维修";
            case "OFFICIAL_INSPECT" -> "送官方检测定责";
            case "COMMERCIAL_CLAIM" -> "商业保障理赔";
            case "OFFICIAL_PAID" -> "官方自费维修";
            case "THIRD_PARTY" -> "第三方认证维修";
            case "RECOMMEND_REPLACE" -> "建议直接换新";
            case "RECOMMEND_RECYCLE" -> "建议残值回收";
            case "NEED_OFFLINE_QUOTE" -> "需现场核价（当前不含价格评估）";
            case "INFO_CONFLICT" -> "事实逻辑冲突拦截";
            default -> verdictAction;
        };
    }

    private String normalizeBrand(String brand) {
        if (brand == null) return "other";
        String canon = BrandNormalizeUtils.toCanonicalBrand(brand);
        return StrUtil.isNotBlank(canon) ? canon : "other";
    }

    private VerifyResultVO evaluateWithRuleTree(VerifyEvaluateRequest req, ConsumerAsset asset, Long userId, LocalDate reportDate) {
        // 4. 故障部件与事实确认单校验
        ComponentType faultComponent = null;
        if (req.getFaultComponent() != null) {
            try {
                faultComponent = ComponentType.valueOf(req.getFaultComponent());
            } catch (IllegalArgumentException e) {
                // 字典外部件不抛 400，置为 null 交由引擎短路判 L1 COMPONENT_NOT_IN_DICT
                faultComponent = null;
            }
        }

        Map<String, FactAnswer> engineFactAnswers = new LinkedHashMap<>();
        if (req.getFactAnswers() != null) {
            for (Map.Entry<String, String> entry : req.getFactAnswers().entrySet()) {
                String key = entry.getKey();
                String val = entry.getValue();
                if (key == null || !FACT_KEY_PATTERN.matcher(key).matches()) {
                    throw new BusinessException(ErrorCode.PARAMETER_INVALID, "事实确认项编码格式不正确: " + key);
                }
                if (val == null || (!val.equals("TRUE") && !val.equals("FALSE") && !val.equals("UNKNOWN") && !val.equals("UNANSWERED"))) {
                    throw new BusinessException(ErrorCode.PARAMETER_INVALID, "事实确认项答案必须为 TRUE / FALSE / UNKNOWN / UNANSWERED: " + key);
                }
                engineFactAnswers.put(key, FactAnswer.valueOf(val));
            }
        }

        // 5. 组装输入（通过集中方法 buildEngineInput，保证口径严格一致）
        // 仅 evaluate 装配真实 officialBackfill；precheck 与 listExclusions 保持 null
        OfficialBackfill officialBackfill = null;
        if (officialCheckService != null) {
            officialBackfill = officialCheckService.findLatestBackfill(asset, faultComponent, reportDate);
        }
        RuleTreeInput input = buildEngineInput(asset, faultComponent, reportDate, engineFactAnswers, req.getFaultComponent(), officialBackfill);

        // 6. 执行确定性六级判定引擎
        RuleTreeResult result = ruleTreeEngine.evaluate(input);

        // 7. 组装 next_action 引导结构
        Map<String, Object> nextAction = new LinkedHashMap<>();
        nextAction.put("type", "OFFICIAL_LINK");
        nextAction.put("hint", result.nextAction() != null ? result.nextAction().hint() : null);
        if (input.hasExtendedWarranty()) {
            Long extCount = assetExtendedWarrantyMapper.selectCount(
                    new LambdaQueryWrapper<AssetExtendedWarranty>().eq(AssetExtendedWarranty::getAssetId, asset.getId())
            );
            Map<String, Object> extInfo = new LinkedHashMap<>();
            extInfo.put("present", true);
            extInfo.put("count", extCount != null ? extCount : 1L);
            nextAction.put("extendedWarranty", extInfo);
        }

        // next_action.redline 仅作历史兼容字段保留，解耦至独立计算接口与只增表
        // 7.2 输入指纹计算与防连点/复用判定
        InputFingerprintUtils.FingerprintPayload fpPayload = new InputFingerprintUtils.FingerprintPayload(
                input.brandNorm(),
                asset.getCategoryCode(),
                asset.getModelExact(),
                asset.getSalesRegion(),
                asset.getPurchaseChannel(),
                asset.getPurchaseDate(),
                asset.getReceiveDate(),
                asset.getInvoiceDate(),
                asset.getActivationDate(),
                asset.getSourceType(),
                req.getFaultComponent(),
                req.getFactAnswers(),
                result.ruleCode(),
                result.ruleVersionNo(),
                input.officialBackfill() != null ? input.officialBackfill().recordId() : null,
                reportDate
        );
        String fingerprint = InputFingerprintUtils.calculateFingerprint(fpPayload);

        int debounceSeconds = appLogicProperties.getDebounceSeconds();
        java.time.LocalDateTime debounceThreshold = TimeUtils.now().minusSeconds(debounceSeconds);

        LambdaQueryWrapper<WarrantyVerifyRecord> debounceWrapper = new LambdaQueryWrapper<WarrantyVerifyRecord>()
                .eq(WarrantyVerifyRecord::getUserId, userId)
                .eq(WarrantyVerifyRecord::getInputFingerprint, fingerprint)
                .ge(WarrantyVerifyRecord::getCreatedAt, debounceThreshold)
                .orderByDesc(WarrantyVerifyRecord::getCreatedAt)
                .orderByDesc(WarrantyVerifyRecord::getId)
                .last("LIMIT 1");

        WarrantyVerifyRecord existingRecord = warrantyVerifyRecordMapper.selectOne(debounceWrapper);
        if (existingRecord != null) {
            log.info("命中 10 秒防连点复用: userId={}, fingerprint={}, existingRecordId={}", userId, fingerprint, existingRecord.getId());
            Map<String, Object> reusedNextAction = existingRecord.getNextAction() != null
                    ? new LinkedHashMap<>(existingRecord.getNextAction())
                    : new LinkedHashMap<>();
            reusedNextAction.put("reused", true);
            reusedNextAction.put("sourceRecordId", existingRecord.getId());

            VerifyResultVO vo = new VerifyResultVO();
            vo.setRecordId(existingRecord.getId());
            vo.setAssetId(existingRecord.getAssetId());
            vo.setVerdictLevel(existingRecord.getVerdictLevel());
            vo.setVerdictStatus(existingRecord.getVerdictStatus());
            vo.setRuleCode(existingRecord.getRuleCode());
            vo.setRuleVersionNo(existingRecord.getRuleVersionNo());
            vo.setMatchedRuleId(existingRecord.getMatchedRuleId());
            vo.setMatchedRuleIds(existingRecord.getMatchedRuleIds());
            vo.setPrimaryReasonCode(existingRecord.getPrimaryReasonCode());
            vo.setReasonCodes(result.reasonCodes());
            vo.setEvidenceGrade(result.evidenceGrade());
            vo.setCalcStartDate(existingRecord.getCalcStartDate());
            vo.setCalcExpDate(existingRecord.getCalcExpDate());
            vo.setAppliedWarrantyMonths(existingRecord.getAppliedWarrantyMonths());
            vo.setWarrantySource(existingRecord.getWarrantySource());
            vo.setReportDate(existingRecord.getReportDate());
            vo.setAssetBrandSnapshot(existingRecord.getAssetBrandSnapshot());
            vo.setAssetModelSnapshot(existingRecord.getAssetModelSnapshot());
            vo.setEvidencePackage(existingRecord.getEvidencePackage());
            vo.setNextAction(reusedNextAction);
            vo.setCreatedAt(existingRecord.getCreatedAt());
            return vo;
        }

        // 8. 组装实体与写入前置断言
        WarrantyVerifyRecord record = new WarrantyVerifyRecord();
        record.setAssetId(asset.getId());
        record.setUserId(userId);
        record.setAssetBrandSnapshot(asset.getBrandName());
        record.setAssetModelSnapshot(asset.getModelExact());
        record.setFaultComponent(req.getFaultComponent());
        record.setFaultComponentName(req.getFaultComponentName());
        record.setFaultDesc(req.getFaultDesc());
        record.setReportDate(reportDate);
        record.setInputFingerprint(fingerprint);
        record.setSourceRecordId(null);
        record.setFactAnswers(req.getFactAnswers() != null ? req.getFactAnswers() : Collections.emptyMap());
        record.setFactAnswerMeta(Collections.emptyMap()); // D5
        record.setPrimaryReasonCode(result.primaryReasonCode()); // §3.6 / P2
        record.setMatchedRuleId(result.matchedRuleId());

        // 计算 matched_rule_ids
        List<String> matchedIds = extractMatchedRuleIds(result);
        record.setMatchedRuleIds(matchedIds);

        record.setRuleCode(result.ruleCode());
        record.setRuleVersionNo(result.ruleVersionNo());
        record.setCalcStartDate(result.calcStartDate());
        record.setCalcExpDate(result.calcExpDate());
        record.setAppliedWarrantyMonths(result.appliedWarrantyMonths());
        record.setWarrantySource(result.warrantySource() != null ? result.warrantySource().name() : null);
        record.setVerdictLevel(result.verdictLevel());
        record.setVerdictStatus(result.verdictStatus().name());
        record.setEvidencePackage(result.evidencePackage());
        nextAction.put("reused", false);
        record.setNextAction(nextAction);

        validatePreInsert(record);

        // 9. 持久化至 warranty_verify_record（只增不改）
        warrantyVerifyRecordMapper.insert(record);

        log.info("完成保修核验: recordId={}, assetId={}, verdictLevel={}, primaryReasonCode={}, ruleCode#versionNo={}#{}",
                record.getId(), asset.getId(), record.getVerdictLevel(), record.getPrimaryReasonCode(), record.getRuleCode(), record.getRuleVersionNo());

        // 10. 组装出参 VO
        VerifyResultVO vo = new VerifyResultVO();
        vo.setRecordId(record.getId());
        vo.setAssetId(asset.getId());
        vo.setVerdictLevel(record.getVerdictLevel());
        vo.setVerdictStatus(record.getVerdictStatus());
        vo.setRuleCode(record.getRuleCode());
        vo.setRuleVersionNo(record.getRuleVersionNo());
        vo.setMatchedRuleId(record.getMatchedRuleId());
        vo.setMatchedRuleIds(record.getMatchedRuleIds());
        vo.setPrimaryReasonCode(record.getPrimaryReasonCode());
        vo.setReasonCodes(result.reasonCodes());
        vo.setEvidenceGrade(result.evidenceGrade());
        vo.setCalcStartDate(record.getCalcStartDate());
        vo.setCalcExpDate(record.getCalcExpDate());
        vo.setAppliedWarrantyMonths(record.getAppliedWarrantyMonths());
        vo.setWarrantySource(record.getWarrantySource());
        vo.setReportDate(record.getReportDate());
        vo.setAssetBrandSnapshot(record.getAssetBrandSnapshot());
        vo.setAssetModelSnapshot(record.getAssetModelSnapshot());
        vo.setEvidencePackage(record.getEvidencePackage());
        vo.setNextAction(record.getNextAction());
        vo.setCreatedAt(record.getCreatedAt());

        return vo;
    }

    @Override
    public PrecheckVO precheck(PrecheckRequest req, Long userId) {
        ThrowUtils.throwIf(req == null, ErrorCode.PARAMETER_NULL);
        ThrowUtils.throwIf(req.getAssetId() == null, ErrorCode.PARAMETER_NULL);
        ThrowUtils.throwIf(userId == null, ErrorCode.NOT_LOGIN);

        ConsumerAsset asset = consumerAssetService.requireOwnedAsset(req.getAssetId(), userId);

        if ("SOLD".equalsIgnoreCase(asset.getServiceStatus()) || "SCRAPPED".equalsIgnoreCase(asset.getServiceStatus())) {
            throw new BusinessException(ErrorCode.ASSET_STATUS_INVALID);
        }

        ComponentType compType = null;
        if (StrUtil.isNotBlank(req.getFaultComponent())) {
            try {
                compType = ComponentType.valueOf(req.getFaultComponent().trim());
            } catch (Exception ignored) {
            }
        }

        RuleTreeInput input = buildEngineInput(asset, compType, TimeUtils.today(), Collections.emptyMap(), req.getFaultComponent());
        List<String> missingDims = ruleTreeEngine.precheck(input);

        String primaryMissing = missingDims.isEmpty() ? null : missingDims.get(0);
        Map<String, List<String>> compMap = new LinkedHashMap<>();
        if (StrUtil.isNotBlank(req.getFaultComponent())) {
            compMap.put(req.getFaultComponent().trim(), missingDims);
        } else {
            compMap.put("WHOLE", missingDims);
        }

        return new PrecheckVO(
                asset.getId(),
                missingDims,
                primaryMissing,
                compMap,
                "根据当前规则"
        );
    }

    @Override
    public List<ExclusionOptionVO> listExclusions(Long assetId, String faultComponent, Long userId) {
        ThrowUtils.throwIf(assetId == null, ErrorCode.PARAMETER_NULL);
        ThrowUtils.throwIf(userId == null, ErrorCode.NOT_LOGIN);
        if (StrUtil.isBlank(faultComponent)) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "故障部件不能为空");
        }

        ComponentType componentType;
        try {
            componentType = ComponentType.valueOf(faultComponent.trim());
        } catch (IllegalArgumentException e) {
            // 非枚举部件直接返回空列表
            return Collections.emptyList();
        }

        ConsumerAsset asset = consumerAssetService.requireOwnedAsset(assetId, userId);

        if ("SOLD".equalsIgnoreCase(asset.getServiceStatus()) || "SCRAPPED".equalsIgnoreCase(asset.getServiceStatus())) {
            throw new BusinessException(ErrorCode.ASSET_STATUS_INVALID);
        }

        RuleTreeInput input = buildEngineInput(asset, componentType, TimeUtils.today(), Collections.emptyMap(), faultComponent);
        RuleResolution resolution = ruleTreeEngine.resolveRule(input);

        if (resolution.hasConflict()) {
            log.info("查询事实确认题目时发现同级规则冲突: assetId={}, faultComponent={}, conflicts={}",
                    assetId, faultComponent, resolution.conflicts());
            return Collections.emptyList();
        }

        // 题目 = 基础层（1/2）胜者集合引用的类别并集，附加层（3）不贡献题目
        List<RuleWinner> baseWinners = resolution.winners().stream()
                .filter(w -> w.authorityLevel() == 1 || w.authorityLevel() == 2)
                .toList();

        if (baseWinners.isEmpty() && resolution.matchedRule() == null) {
            log.info("查询事实确认题目时未匹配到基础层规则: assetId={}, faultComponent={}", assetId, faultComponent);
            return Collections.emptyList();
        }

        Map<String, ExclusionDef> unionMap = new LinkedHashMap<>();
        for (RuleWinner w : baseWinners) {
            if (w.rule() != null && w.rule().exclusions() != null) {
                for (ExclusionDef def : w.rule().exclusions()) {
                    unionMap.put(def.exclusionCode(), def);
                }
            }
        }
        if (unionMap.isEmpty() && resolution.matchedRule() != null && resolution.matchedRule().exclusions() != null) {
            for (ExclusionDef def : resolution.matchedRule().exclusions()) {
                unionMap.put(def.exclusionCode(), def);
            }
        }

        return unionMap.values().stream()
                .map(e -> new ExclusionOptionVO(e.exclusionCode(), e.exclusionLabel(), null))
                .toList();
    }

    @Override
    public PageVO<VerifyRecordVO> pageRecords(VerifyRecordQueryRequest req, Long userId) {
        ThrowUtils.throwIf(userId == null, ErrorCode.NOT_LOGIN);
        VerifyRecordQueryRequest queryReq = req != null ? req : new VerifyRecordQueryRequest();

        if (queryReq.getAssetId() != null) {
            consumerAssetService.requireOwnedAssetIncludingDeleted(queryReq.getAssetId(), userId);
        }

        LambdaQueryWrapper<WarrantyVerifyRecord> qw = new LambdaQueryWrapper<WarrantyVerifyRecord>()
                .eq(WarrantyVerifyRecord::getUserId, userId);
        if (queryReq.getAssetId() != null) {
            qw.eq(WarrantyVerifyRecord::getAssetId, queryReq.getAssetId());
        }
        Long total = warrantyVerifyRecordMapper.selectCount(qw);
        long pageNum = queryReq.getPage() != null && queryReq.getPage() >= 1 ? queryReq.getPage() : 1L;
        long pageSize = queryReq.getSize() != null && queryReq.getSize() >= 1 && queryReq.getSize() <= 50 ? queryReq.getSize() : 10L;

        if (total == null || total == 0L) {
            return new PageVO<>(Collections.emptyList(), 0L, pageNum, pageSize);
        }

        qw.orderByDesc(WarrantyVerifyRecord::getCreatedAt)
                .orderByDesc(WarrantyVerifyRecord::getId);

        Page<WarrantyVerifyRecord> pageParam = new Page<>(pageNum, pageSize);
        Page<WarrantyVerifyRecord> pageResult = warrantyVerifyRecordMapper.selectPage(pageParam, qw);

        List<VerifyRecordVO> vos = pageResult.getRecords().stream().map(r -> {
            VerifyRecordVO vo = new VerifyRecordVO();
            vo.setId(r.getId());
            vo.setAssetId(r.getAssetId());
            vo.setAssetBrandSnapshot(r.getAssetBrandSnapshot());
            vo.setAssetModelSnapshot(r.getAssetModelSnapshot());
            vo.setDecisionFunnelVersion(r.getDecisionFunnelVersion());
            vo.setOverallVerdict(r.getOverallVerdict());
            vo.setOverallAdvice(r.getOverallAdvice());
            vo.setFaultComponent(r.getFaultComponent());
            vo.setFaultComponentName(r.getFaultComponentName());
            vo.setReportDate(r.getReportDate());
            vo.setVerdictLevel(r.getVerdictLevel());
            vo.setVerdictStatus(r.getVerdictStatus());
            vo.setPrimaryReasonCode(r.getPrimaryReasonCode());
            vo.setRuleCode(r.getRuleCode());
            vo.setRuleVersionNo(r.getRuleVersionNo());
            vo.setMatchedRuleIds(r.getMatchedRuleIds());
            vo.setCalcStartDate(r.getCalcStartDate());
            vo.setCalcExpDate(r.getCalcExpDate());
            vo.setInputFingerprint(r.getInputFingerprint());
            vo.setCreatedAt(r.getCreatedAt());
            return vo;
        }).toList();

        return new PageVO<>(vos, total, pageNum, pageSize);
    }

    @Override
    public VerifyRecordDetailVO getRecord(Long id, Long userId) {
        ThrowUtils.throwIf(id == null, ErrorCode.PARAMETER_NULL);
        ThrowUtils.throwIf(userId == null, ErrorCode.NOT_LOGIN);

        WarrantyVerifyRecord record = warrantyVerifyRecordMapper.selectById(id);
        if (record == null || !record.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.VERIFY_SNAPSHOT_NOT_FOUND);
        }

        VerifyRecordDetailVO vo = new VerifyRecordDetailVO();
        BeanUtil.copyProperties(record, vo);

        if (verifyRecordFaultItemMapper != null) {
            List<VerifyRecordFaultItem> items = verifyRecordFaultItemMapper.selectList(
                    new LambdaQueryWrapper<VerifyRecordFaultItem>()
                            .eq(VerifyRecordFaultItem::getRecordId, id)
                            .orderByAsc(VerifyRecordFaultItem::getSortOrder)
            );
            if (items != null && !items.isEmpty()) {
                vo.setFaultDispositions(items.stream().map(it -> FaultItemDispositionVO.builder()
                        .faultCode(it.getFaultCode())
                        .faultName(it.getFaultName())
                        .faultGroup(it.getFaultGroup())
                        .componentType(it.getComponentType())
                        .faultAttribution(it.getFaultAttribution())
                        .severity(it.getSeverity())
                        .hitTier(it.getHitTier())
                        .verdictAction(it.getVerdictAction())
                        .actionName(resolveActionName(it.getVerdictAction()))
                        .actionDesc(it.getReasonSummary())
                        .officialPartPrice(it.getOfficialPartPrice())
                        .officialLaborFee(it.getOfficialLaborFee())
                        .officialTotalFee(it.getOfficialTotalFee())
                        .thirdPartyEstFee(it.getThirdPartyEstFee())
                        .insuranceDeductible(it.getInsuranceDeductible())
                        .finalRefFee(it.getFinalRefFee())
                        .reasonSummary(it.getReasonSummary())
                        .sortOrder(it.getSortOrder())
                        .build()
                ).toList());
            }
        }
        applyResaleFromEvidence(vo, record.getEvidencePackage());
        vo.setOfficialServiceLinks(resolveLinksForRecord(record.getAssetBrandSnapshot(), record.getEvidencePackage()));

        return vo;
    }

    @Override
    public VerifyRecordExportVO getRecordExport(Long id, Long userId) {
        ThrowUtils.throwIf(id == null, ErrorCode.PARAMETER_NULL);
        ThrowUtils.throwIf(userId == null, ErrorCode.NOT_LOGIN);

        WarrantyVerifyRecord record = warrantyVerifyRecordMapper.selectById(id);
        if (record == null || !record.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.VERIFY_SNAPSHOT_NOT_FOUND);
        }

        ConsumerAsset asset = null;
        try {
            asset = consumerAssetService.requireOwnedAssetIncludingDeleted(record.getAssetId(), userId);
        } catch (Exception e) {
            log.warn("导出核验记录时档案不存在或异常: assetId={}", record.getAssetId());
        }

        VerifyRecordExportVO vo = new VerifyRecordExportVO();
        vo.setRecordId(record.getId());
        vo.setDecisionFunnelVersion(record.getDecisionFunnelVersion());
        vo.setOverallVerdict(record.getOverallVerdict());
        vo.setOverallAdvice(record.getOverallAdvice());
        vo.setCoreReason(record.getCoreReason());
        vo.setBrandName(record.getAssetBrandSnapshot() != null ? record.getAssetBrandSnapshot() : (asset != null ? asset.getBrandName() : "—"));
        vo.setCategoryCode(asset != null ? asset.getCategoryCode() : "—");
        vo.setModelExact(record.getAssetModelSnapshot() != null ? record.getAssetModelSnapshot() : (asset != null ? asset.getModelExact() : null));
        vo.setSalesRegion(asset != null ? asset.getSalesRegion() : null);
        vo.setSourceType(asset != null ? asset.getSourceType() : null);
        vo.setPurchaseDate(asset != null ? asset.getPurchaseDate() : null);
        vo.setReceiveDate(asset != null ? asset.getReceiveDate() : null);
        vo.setInvoiceDate(asset != null ? asset.getInvoiceDate() : null);
        vo.setActivationDate(asset != null ? asset.getActivationDate() : null);
        vo.setReportDate(record.getReportDate());
        vo.setVerdictLevel(record.getVerdictLevel());
        vo.setVerdictStatus(record.getVerdictStatus());
        vo.setPrimaryReasonCode(record.getPrimaryReasonCode());
        vo.setCalcStartDate(record.getCalcStartDate());
        vo.setCalcExpDate(record.getCalcExpDate());
        vo.setAppliedWarrantyMonths(record.getAppliedWarrantyMonths());
        vo.setWarrantySource(record.getWarrantySource());
        vo.setFaultComponent(record.getFaultComponent());
        vo.setFaultComponentName(record.getFaultComponentName());
        vo.setRuleCode(record.getRuleCode());
        vo.setRuleVersionNo(record.getRuleVersionNo());
        vo.setMatchedRuleIds(record.getMatchedRuleIds());
        vo.setFactAnswers(record.getFactAnswers() != null ? record.getFactAnswers() : Collections.emptyMap());
        vo.setCreatedAt(record.getCreatedAt());

        // 从 evidencePackage 提取只读快照
        Map<String, Object> ep = record.getEvidencePackage();
        if (ep != null) {
            Object reasonsObj = ep.get("reasonCodes");
            if (reasonsObj instanceof List<?> rList) {
                vo.setReasonCodes(rList.stream().map(Object::toString).toList());
            }
            if (vo.getReasonCodes() == null || vo.getReasonCodes().isEmpty()) {
                if (record.getPrimaryReasonCode() != null) {
                    vo.setReasonCodes(List.of(record.getPrimaryReasonCode()));
                } else {
                    vo.setReasonCodes(Collections.emptyList());
                }
            }

            Object obObj = ep.get("officialBackfill");
            if (obObj instanceof Map<?, ?> obMap) {
                Map<String, Object> safeOb = new LinkedHashMap<>();
                List<String> allowedKeys = List.of(
                        "recordId", "checkSource", "resultStatus", "coverageScope",
                        "officialExpiryDate", "checkedOn", "systemExpiryDate", "diffDays",
                        "comparison", "isValid", "invalidReason", "participated",
                        "downgradeLifted", "recheckSuggested"
                );
                for (String k : allowedKeys) {
                    if (obMap.containsKey(k)) {
                        safeOb.put(k, obMap.get(k));
                    }
                }
                vo.setOfficialBackfill(safeOb);
            }

            Object rsObj = ep.get("ruleSelection");
            if (rsObj instanceof Map<?, ?> rsMap) {
                Object hitObj = rsMap.get("hit");
                if (hitObj instanceof Map<?, ?> hitMap) {
                    Object authLevel = hitMap.get("authorityLevel");
                    if (authLevel instanceof Number num) vo.setAuthorityLevel(num.intValue());

                    // 提取 sourceUrl 与 verifiedOn
                    Object srcUrl = hitMap.get("sourceUrl");
                    if (srcUrl != null) {
                        String urlStr = srcUrl.toString();
                        vo.setOfficialDomain(extractHostDomain(urlStr));
                    }
                    Object vOn = hitMap.get("verifiedOn");
                    if (vOn != null) {
                        vo.setVerifiedDate(vOn.toString());
                    }
                }
            }
        } else {
            vo.setReasonCodes(record.getPrimaryReasonCode() != null ? List.of(record.getPrimaryReasonCode()) : Collections.emptyList());
        }

        // 查询命中规则版本，回填 clauseRef，并输出结构化提示码
        if (warrantyRuleMapper != null && record.getRuleCode() != null && record.getRuleVersionNo() != null) {
            WarrantyRule matchedRuleEntity = warrantyRuleMapper.selectOne(
                    new LambdaQueryWrapper<WarrantyRule>()
                            .eq(WarrantyRule::getRuleCode, record.getRuleCode())
                            .eq(WarrantyRule::getVersionNo, record.getRuleVersionNo())
                            .last("LIMIT 1")
            );
            if (matchedRuleEntity != null) {
                if (matchedRuleEntity.getClauseRef() != null) {
                    vo.setClauseNo(matchedRuleEntity.getClauseRef());
                }
                if (matchedRuleEntity.getWithdrawReasonType() != null || (matchedRuleEntity.getIsPublished() != null && !matchedRuleEntity.getIsPublished())) {
                    vo.setRevokedNoticeCode("RULE_WITHDRAWN");
                } else if ("CORRECTION".equals(matchedRuleEntity.getChangeType())) {
                    if (record.getCreatedAt() != null && matchedRuleEntity.getPublishedAt() != null && matchedRuleEntity.getPublishedAt().isAfter(record.getCreatedAt())) {
                        vo.setRevokedNoticeCode("RULE_CORRECTED");
                    }
                } else {
                    Long correctionCount = warrantyRuleMapper.selectCount(
                            new LambdaQueryWrapper<WarrantyRule>()
                                    .eq(WarrantyRule::getRuleCode, record.getRuleCode())
                                    .gt(WarrantyRule::getVersionNo, record.getRuleVersionNo())
                                    .eq(WarrantyRule::getChangeType, "CORRECTION")
                                    .eq(WarrantyRule::getIsPublished, true)
                    );
                    if (correctionCount != null && correctionCount > 0) {
                        vo.setRevokedNoticeCode("RULE_CORRECTED");
                    }
                }
            }
        }

        // 优先从经济性红线只增表与用户报价查询结构化数据
        boolean redlineFound = false;
        if (redlineCalculationMapper != null) {
            List<RedlineCalculation> rlList = redlineCalculationMapper.selectList(
                    new LambdaQueryWrapper<RedlineCalculation>()
                            .eq(RedlineCalculation::getRecordId, record.getId())
                            .orderByDesc(RedlineCalculation::getId)
                            .last("LIMIT 1")
            );
            if (!rlList.isEmpty()) {
                redlineFound = true;
                vo.setHasActiveRedline(true);
                RedlineCalculation latest = rlList.get(0);
                vo.setRedlineRepairPrice(latest.getReferencePrice());
                vo.setRedlineNewPrice(latest.getNewPrice());
                vo.setRedlineRatio(latest.getRatio());
                vo.setRedlineRelation(latest.getRelation());
                vo.setRedlineSourceType("OFFICIAL");
            }
        }
        if (!redlineFound && userQuoteMapper != null) {
            List<UserQuote> uqList = userQuoteMapper.selectList(
                    new LambdaQueryWrapper<UserQuote>()
                            .eq(UserQuote::getRecordId, record.getId())
                            .orderByDesc(UserQuote::getId)
                            .last("LIMIT 1")
            );
            if (!uqList.isEmpty()) {
                redlineFound = true;
                vo.setHasActiveRedline(true);
                UserQuote uq = uqList.get(0);
                vo.setRedlineRepairPrice(uq.getAmount());
                vo.setRedlineSourceType("THIRD_PARTY");
            }
        }
        // 历史兼容：若只增表无数据但 nextAction 包含旧 redline 快照
        if (!redlineFound) {
            Map<String, Object> nextAction = record.getNextAction();
            if (nextAction != null && nextAction.containsKey("redline")) {
                vo.setHasActiveRedline(true);
                Object rl = nextAction.get("redline");
                if (rl instanceof Map<?, ?> rlMap) {
                    Object rp = rlMap.get("repairPrice");
                    if (rp instanceof Number num) vo.setRedlineRepairPrice(java.math.BigDecimal.valueOf(num.doubleValue()));
                    Object np = rlMap.get("newPrice");
                    if (np instanceof Number num) vo.setRedlineNewPrice(java.math.BigDecimal.valueOf(num.doubleValue()));
                    Object ratio = rlMap.get("ratio");
                    if (ratio instanceof Number num) vo.setRedlineRatio(java.math.BigDecimal.valueOf(num.doubleValue()));
                    Object rel = rlMap.get("relation");
                    if (rel != null) vo.setRedlineRelation(rel.toString());
                    vo.setRedlineSourceType("OFFICIAL");
                }
            } else {
                vo.setHasActiveRedline(false);
            }
        }

        return vo;
    }

    private void validatePreInsert(WarrantyVerifyRecord record) {
        if ("V2_FUNNEL".equals(record.getDecisionFunnelVersion())) {
            int level = record.getVerdictLevel();
            if (level < 0 || level > 3) {
                log.error("V2漏斗写入核验记录前置断言失败: verdictLevel={}", level);
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "核验结论状态异常");
            }
            if (record.getCalcExpDate() != null && record.getCalcStartDate() != null) {
                if (record.getCalcExpDate().isBefore(record.getCalcStartDate())) {
                    log.error("写入核验记录前置断言失败: calcExpDate={} 早于 calcStartDate={}", record.getCalcExpDate(), record.getCalcStartDate());
                    throw new BusinessException(ErrorCode.SYSTEM_ERROR, "核验起止日异常");
                }
            }
            return;
        }

        int level = record.getVerdictLevel();
        String status = record.getVerdictStatus();

        boolean levelStatusValid = (level == 1 && "MANUAL_VERIFY".equals(status))
                || (level == 2 && "PRELIM_INELIGIBLE".equals(status))
                || (level == 3 && "INSUFFICIENT_INFO".equals(status))
                || (level == 4 && "PRELIM_INELIGIBLE".equals(status))
                || (level == 5 && "MANUAL_VERIFY".equals(status))
                || (level == 6 && "PRELIM_ELIGIBLE".equals(status));
        if (!levelStatusValid) {
            log.error("写入核验记录前置断言失败: verdictLevel={} 与 verdictStatus={} 配对不合法", level, status);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "核验结论状态异常");
        }

        String source = record.getWarrantySource();
        Integer months = record.getAppliedWarrantyMonths();
        if (source == null) {
            if (months != null) {
                log.error("写入核验记录前置断言失败: warrantySource 为空但 appliedWarrantyMonths={}", months);
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "核验期限数据异常");
            }
        } else if ("RULE".equals(source)) {
            if (months == null || months < 0 || months > 600) {
                log.error("写入核验记录前置断言失败: warrantySource=RULE 但 appliedWarrantyMonths={}", months);
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "核验期限数据异常");
            }
        } else if ("USER".equals(source)) {
            if (months != null && (months < 1 || months > 600)) {
                log.error("写入核验记录前置断言失败: warrantySource=USER 但 appliedWarrantyMonths={}", months);
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "核验期限数据异常");
            }
        } else {
            log.error("写入核验记录前置断言失败: 非法的 warrantySource='{}'", source);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "核验期限数据异常");
        }

        if (record.getCalcExpDate() != null && record.getCalcStartDate() != null) {
            if (record.getCalcExpDate().isBefore(record.getCalcStartDate())) {
                log.error("写入核验记录前置断言失败: calcExpDate={} 早于 calcStartDate={}", record.getCalcExpDate(), record.getCalcStartDate());
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "核验起止日异常");
            }
        }
    }

    @SuppressWarnings("unchecked")
    private List<String> extractMatchedRuleIds(RuleTreeResult result) {
        if (result.evidencePackage() != null && result.evidencePackage().containsKey("winners")) {
            Object winnersObj = result.evidencePackage().get("winners");
            if (winnersObj instanceof List<?> list) {
                List<String> ids = new ArrayList<>();
                for (Object item : list) {
                    if (item instanceof Map<?, ?> m) {
                        Object ruleCode = m.get("ruleCode");
                        if (ruleCode != null) {
                            ids.add(ruleCode.toString());
                        }
                    }
                }
                if (!ids.isEmpty()) {
                    return ids.stream().distinct().toList();
                }
            }
        }
        if (result.matchedRuleId() != null) {
            return List.of(String.valueOf(result.matchedRuleId()));
        }
        return Collections.emptyList();
    }

    /**
     * 集中装配引擎输入 Record，保证各入口口径严格一致（默认 officialBackfill 为 null）。
     */
    private RuleTreeInput buildEngineInput(
            ConsumerAsset asset,
            ComponentType faultComponent,
            LocalDate reportDate,
            Map<String, FactAnswer> factAnswers,
            String rawFaultComponent) {
        return buildEngineInput(asset, faultComponent, reportDate, factAnswers, rawFaultComponent, null);
    }

    /**
     * 集中装配引擎输入 Record，支持传入官方回填插槽（仅 evaluate 入口传入真实值）。
     */
    private RuleTreeInput buildEngineInput(
            ConsumerAsset asset,
            ComponentType faultComponent,
            LocalDate reportDate,
            Map<String, FactAnswer> factAnswers,
            String rawFaultComponent,
            OfficialBackfill officialBackfill) {
        List<RuleSnapshot> candidateRules = ruleCandidateLoader.loadCandidates(asset.getCategoryCode());

        List<AssetComponent> assetComponents = assetComponentMapper.selectList(
                new LambdaQueryWrapper<AssetComponent>().eq(AssetComponent::getAssetId, asset.getId())
        );
        List<ComponentOverride> componentOverrides = assetComponents.stream().map(c -> {
            try {
                return new ComponentOverride(ComponentType.valueOf(c.getComponentType()), c.getWarrantyMonths(), c.getCustomExpiryDate());
            } catch (Exception e) {
                return null;
            }
        }).filter(Objects::nonNull).toList();

        List<AssetExtendedWarranty> extWarranties = assetExtendedWarrantyMapper.selectList(
                new LambdaQueryWrapper<AssetExtendedWarranty>().eq(AssetExtendedWarranty::getAssetId, asset.getId())
        );
        Long extCount = null;
        try {
            extCount = assetExtendedWarrantyMapper.selectCount(
                    new LambdaQueryWrapper<AssetExtendedWarranty>().eq(AssetExtendedWarranty::getAssetId, asset.getId())
            );
        } catch (Exception ignored) {
        }
        boolean hasExt = (extWarranties != null && !extWarranties.isEmpty()) || (extCount != null && extCount > 0);

        List<ExtendedWarrantyItem> extItems = extWarranties != null ? extWarranties.stream().map(w -> new ExtendedWarrantyItem(
                w.getId(),
                w.getCoverageScope(),
                w.getCoveredComponents(),
                w.getEndDate(),
                null,
                "ACTIVE"
        )).toList() : Collections.emptyList();

        // 品牌规范名解析 (查库 BrandAliasMapper)
        String normKey = BrandNormalizer.normalize(asset.getBrandName());
        String brandNorm = normKey;
        if (brandAliasMapper != null && StrUtil.isNotBlank(normKey)) {
            try {
                BrandAlias alias = brandAliasMapper.selectOne(
                        new LambdaQueryWrapper<BrandAlias>()
                                .eq(BrandAlias::getAliasNorm, normKey)
                                .eq(BrandAlias::getEnabled, true)
                );
                if (alias != null && StrUtil.isNotBlank(alias.getCanonicalName())) {
                    brandNorm = BrandNormalizer.normalize(alias.getCanonicalName());
                }
            } catch (Exception e) {
                log.warn("查询品牌别名异常: normKey={}", normKey, e);
            }
        }

        // 品类两级解析 (查库 CategoryDictMapper)
        String parentCode = null;
        boolean hasChildren = false;
        if (categoryDictMapper != null && StrUtil.isNotBlank(asset.getCategoryCode())) {
            try {
                CategoryDict cat = categoryDictMapper.selectOne(
                        new LambdaQueryWrapper<CategoryDict>()
                                .eq(CategoryDict::getCode, asset.getCategoryCode().trim())
                );
                if (cat != null) {
                    parentCode = cat.getParentCode();
                }
                Long childCount = categoryDictMapper.selectCount(
                        new LambdaQueryWrapper<CategoryDict>()
                                .eq(CategoryDict::getParentCode, asset.getCategoryCode().trim())
                );
                hasChildren = childCount != null && childCount > 0;
            } catch (Exception e) {
                log.warn("查询品类两级字典异常: categoryCode={}", asset.getCategoryCode(), e);
            }
        }

        // 判级参数 (从 AppLogicProperties 单一配置来源读取)
        LogicParams logicParams = appLogicProperties != null
                ? new LogicParams(
                        appLogicProperties.getExcerptMaxChars(),
                        appLogicProperties.getReviewCycleDays(),
                        appLogicProperties.getExclusionSoftLimit(),
                        appLogicProperties.getDayUnitMax(),
                        appLogicProperties.getDateToleranceDays(),
                        appLogicProperties.getBackfillValidDays(),
                        appLogicProperties.getDebounceSeconds(),
                        appLogicProperties.getExclusionPrefillValidDays()
                )
                : LogicParams.defaultParams();

        return new RuleTreeInput(
                asset.getBrandName(),
                asset.getCategoryCode(),
                asset.getModelExact(),
                asset.getPurchaseChannel(),
                asset.getPurchaseDate(),
                asset.getReceiveDate(),
                asset.getInvoiceDate(),
                faultComponent,
                reportDate,
                factAnswers,
                componentOverrides,
                candidateRules,
                hasExt,
                asset.getActivationDate(),
                asset.getSalesRegion(),
                asset.getSourceType(),
                brandNorm,
                parentCode,
                hasChildren,
                asset.getProofType(),
                officialBackfill,
                extItems,
                logicParams,
                rawFaultComponent != null ? rawFaultComponent : (faultComponent != null ? faultComponent.name() : null)
        );
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRecord(Long id, Long userId) {
        ThrowUtils.throwIf(id == null, ErrorCode.PARAMETER_NULL);
        ThrowUtils.throwIf(userId == null, ErrorCode.NOT_LOGIN);

        WarrantyVerifyRecord record = warrantyVerifyRecordMapper.selectById(id);
        if (record == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "核验记录不存在");
        }
        if (!userId.equals(record.getUserId())) {
            throw new BusinessException(ErrorCode.NO_PERMISSION, "无权删除他人的核验记录");
        }

        // 1. 级联删除故障子项明细
        if (verifyRecordFaultItemMapper != null) {
            verifyRecordFaultItemMapper.delete(
                    new LambdaQueryWrapper<VerifyRecordFaultItem>().eq(VerifyRecordFaultItem::getRecordId, id)
            );
        }
        // 2. 级联删除关联的红线计算与报价（如有）
        if (redlineCalculationMapper != null) {
            redlineCalculationMapper.delete(
                    new LambdaQueryWrapper<RedlineCalculation>().eq(RedlineCalculation::getRecordId, id)
            );
        }
        if (userQuoteMapper != null) {
            userQuoteMapper.delete(
                    new LambdaQueryWrapper<UserQuote>().eq(UserQuote::getRecordId, id)
            );
        }
        // 3. 删除核验记录本体
        warrantyVerifyRecordMapper.deleteById(id);
        log.info("用户成功删除保修核验记录: recordId={}, userId={}", id, userId);
    }

    private String extractHostDomain(String urlStr) {
        if (StrUtil.isBlank(urlStr)) {
            return null;
        }
        try {
            String target = urlStr.trim();
            if (!target.contains("://")) {
                target = "https://" + target;
            }
            java.net.URI uri = java.net.URI.create(target);
            String host = uri.getHost();
            return host != null ? host : urlStr;
        } catch (Exception e) {
            return urlStr;
        }
    }

    private void applyFunnelResaleFields(VerifyResultVO vo, FunnelResult funnelResult) {
        if (vo == null || funnelResult == null) {
            return;
        }
        vo.setEstimatedOfficialRepairFee(funnelResult.getEstimatedOfficialRepairFee());
        if (funnelResult.getResaleAssessment() != null) {
            vo.setResaleAssessment(toResaleAssessmentVO(funnelResult.getResaleAssessment()));
        }
        ReplaceEvaluation rep = funnelResult.getReplaceEvaluation();
        if (rep != null) {
            vo.setRepairToIntactRatio(rep.getRepairToIntactRatio());
            vo.setRepairToCurrentRatio(rep.getRepairToCurrentRatio());
            vo.setReplaceRecommendation(rep.getRecommendationLevel());
            vo.setReplaceReason(rep.getReason());
            vo.setReplaceConsiderRatio(rep.getConsiderRatioThreshold());
            vo.setReplaceRecommendRatio(rep.getRecommendRatioThreshold());
        }
    }

    private void applyResaleFromEvidence(VerifyResultVO vo, Map<String, Object> ep) {
        if (vo == null || ep == null) {
            return;
        }
        vo.setEstimatedOfficialRepairFee(toBigDecimal(ep.get("estimatedOfficialRepairFee")));
        Object resaleObj = ep.get("resaleAssessment");
        if (resaleObj instanceof Map<?, ?> resaleMap) {
            vo.setResaleAssessment(parseResaleAssessmentFromMap(resaleMap));
        }
        Object replaceObj = ep.get("replaceEvaluation");
        if (replaceObj instanceof Map<?, ?> repMap) {
            vo.setRepairToIntactRatio(toBigDecimal(repMap.get("repairToIntactRatio")));
            vo.setRepairToCurrentRatio(toBigDecimal(repMap.get("repairToCurrentRatio")));
            vo.setReplaceRecommendation(repMap.get("recommendationLevel") != null ? repMap.get("recommendationLevel").toString() : "NONE");
            vo.setReplaceReason(repMap.get("reason") != null ? repMap.get("reason").toString() : null);
            vo.setReplaceConsiderRatio(toBigDecimal(repMap.get("considerRatioThreshold")));
            vo.setReplaceRecommendRatio(toBigDecimal(repMap.get("recommendRatioThreshold")));
        }
    }

    private void applyResaleFromEvidence(VerifyRecordDetailVO vo, Map<String, Object> ep) {
        if (vo == null || ep == null) {
            return;
        }
        vo.setEstimatedOfficialRepairFee(toBigDecimal(ep.get("estimatedOfficialRepairFee")));
        Object resaleObj = ep.get("resaleAssessment");
        if (resaleObj instanceof Map<?, ?> resaleMap) {
            vo.setResaleAssessment(parseResaleAssessmentFromMap(resaleMap));
        }
        Object replaceObj = ep.get("replaceEvaluation");
        if (replaceObj instanceof Map<?, ?> repMap) {
            vo.setRepairToIntactRatio(toBigDecimal(repMap.get("repairToIntactRatio")));
            vo.setRepairToCurrentRatio(toBigDecimal(repMap.get("repairToCurrentRatio")));
            vo.setReplaceRecommendation(repMap.get("recommendationLevel") != null ? repMap.get("recommendationLevel").toString() : "NONE");
            vo.setReplaceReason(repMap.get("reason") != null ? repMap.get("reason").toString() : null);
            vo.setReplaceConsiderRatio(toBigDecimal(repMap.get("considerRatioThreshold")));
            vo.setReplaceRecommendRatio(toBigDecimal(repMap.get("recommendRatioThreshold")));
        }
    }

    private ResaleAssessmentVO toResaleAssessmentVO(ResaleAssessment r) {
        if (r == null) {
            return null;
        }
        List<ResaleDeductionItemVO> items = r.getDeductionItems() != null
                ? r.getDeductionItems().stream()
                .map(d -> ResaleDeductionItemVO.builder()
                        .componentType(d.getComponentType())
                        .componentLabel(d.getComponentLabel())
                        .faultName(d.getFaultName())
                        .deductionRatio(d.getDeductionRatio())
                        .deductionAmount(d.getDeductionAmount())
                        .reason(d.getReason())
                        .build())
                .toList()
                : Collections.emptyList();
        return ResaleAssessmentVO.builder()
                .modelId(r.getModelId())
                .modelName(r.getModelName())
                .resaleAvailable(r.isResaleAvailable())
                .intactResaleValue(r.getIntactResaleValue())
                .currentResaleValue(r.getCurrentResaleValue())
                .damageDeductionAmount(r.getDamageDeductionAmount())
                .damageDeductionRatio(r.getDamageDeductionRatio())
                .resaleFloorApplied(r.isResaleFloorApplied())
                .resaleFloorValue(r.getResaleFloorValue())
                .launchPrice(r.getLaunchPrice())
                .ageYears(r.getAgeYears())
                .ageDepreciationFactor(r.getAgeDepreciationFactor())
                .resaleSource(r.getResaleSource())
                .resaleSourceDesc(r.getResaleSourceDesc())
                .fromNetwork(r.isFromNetwork())
                .deductionItems(items)
                .build();
    }

    private ResaleAssessmentVO parseResaleAssessmentFromMap(Map<?, ?> map) {
        List<ResaleDeductionItemVO> items = new ArrayList<>();
        Object itemsObj = map.get("deductionItems");
        if (itemsObj instanceof List<?> rawList) {
            for (Object entry : rawList) {
                if (entry instanceof Map<?, ?> im) {
                    items.add(ResaleDeductionItemVO.builder()
                            .componentType(im.get("componentType") != null ? im.get("componentType").toString() : null)
                            .componentLabel(im.get("componentLabel") != null ? im.get("componentLabel").toString() : null)
                            .faultName(im.get("faultName") != null ? im.get("faultName").toString() : null)
                            .deductionRatio(toBigDecimal(im.get("deductionRatio")))
                            .deductionAmount(toBigDecimal(im.get("deductionAmount")))
                            .reason(im.get("reason") != null ? im.get("reason").toString() : null)
                            .build());
                }
            }
        }
        return ResaleAssessmentVO.builder()
                .modelId(map.get("modelId") != null ? map.get("modelId").toString() : null)
                .modelName(map.get("modelName") != null ? map.get("modelName").toString() : null)
                .resaleAvailable(toBoolean(map.get("resaleAvailable")))
                .intactResaleValue(toBigDecimal(map.get("intactResaleValue")))
                .currentResaleValue(toBigDecimal(map.get("currentResaleValue")))
                .damageDeductionAmount(toBigDecimal(map.get("damageDeductionAmount")))
                .damageDeductionRatio(toBigDecimal(map.get("damageDeductionRatio")))
                .resaleFloorApplied(toBoolean(map.get("resaleFloorApplied")))
                .resaleFloorValue(toBigDecimal(map.get("resaleFloorValue")))
                .launchPrice(toBigDecimal(map.get("launchPrice")))
                .ageYears(toBigDecimal(map.get("ageYears")))
                .ageDepreciationFactor(toBigDecimal(map.get("ageDepreciationFactor")))
                .resaleSource(map.get("resaleSource") != null ? map.get("resaleSource").toString() : null)
                .resaleSourceDesc(map.get("resaleSourceDesc") != null ? map.get("resaleSourceDesc").toString() : null)
                .fromNetwork(toBoolean(map.get("fromNetwork")))
                .deductionItems(items)
                .build();
    }

    private BigDecimal toBigDecimal(Object val) {
        if (val == null) return null;
        if (val instanceof BigDecimal bd) return bd;
        if (val instanceof Number num) return BigDecimal.valueOf(num.doubleValue());
        try {
            return new BigDecimal(val.toString().trim());
        } catch (Exception e) {
            return null;
        }
    }

    private boolean toBoolean(Object val) {
        if (val instanceof Boolean b) return b;
        return val != null && Boolean.parseBoolean(val.toString());
    }

    private OfficialServiceLinksVO resolveOfficialLinks(String brand, String serviceBrand, String recallUrl) {
        OfficialServiceLinksVO vo = null;
        if (adminBrandService != null) {
            vo = adminBrandService.resolveOfficialLinks(brand, serviceBrand);
        }
        if (vo == null && StrUtil.isNotBlank(recallUrl)) {
            vo = OfficialServiceLinksVO.builder()
                    .brand(brand)
                    .recallAnnouncementUrl(recallUrl)
                    .build();
        } else if (vo != null && StrUtil.isNotBlank(recallUrl)) {
            vo.setRecallAnnouncementUrl(recallUrl);
        }
        return vo;
    }

    private OfficialServiceLinksVO resolveLinksForRecord(String brandSnapshot, Map<String, Object> ep) {
        String recallUrl = ep != null && ep.get("recallAnnouncementUrl") != null
                ? ep.get("recallAnnouncementUrl").toString()
                : null;
        // 优先动态查询品牌最新官方通道（管理端修改实时生效），不存在再读取快照
        OfficialServiceLinksVO live = resolveOfficialLinks(brandSnapshot, brandSnapshot, recallUrl);
        if (live != null) {
            return live;
        }
        if (ep != null && ep.get("officialServiceLinks") instanceof Map<?, ?> m) {
            return OfficialServiceLinksVO.builder()
                    .brand(m.get("brand") != null ? m.get("brand").toString() : brandSnapshot)
                    .brandCn(m.get("brandCn") != null ? m.get("brandCn").toString() : null)
                    .warrantyQueryUrl(m.get("warrantyQueryUrl") != null ? m.get("warrantyQueryUrl").toString() : null)
                    .serviceCenterUrl(m.get("serviceCenterUrl") != null ? m.get("serviceCenterUrl").toString() : null)
                    .sparePartPriceUrl(m.get("sparePartPriceUrl") != null ? m.get("sparePartPriceUrl").toString() : null)
                    .officialSupportPhone(m.get("officialSupportPhone") != null ? m.get("officialSupportPhone").toString() : null)
                    .recallAnnouncementUrl(recallUrl)
                    .build();
        }
        return null;
    }

    private Map<String, Object> toOfficialLinksMap(OfficialServiceLinksVO links) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("brand", links.getBrand());
        m.put("brandCn", links.getBrandCn());
        m.put("warrantyQueryUrl", links.getWarrantyQueryUrl());
        m.put("serviceCenterUrl", links.getServiceCenterUrl());
        m.put("sparePartPriceUrl", links.getSparePartPriceUrl());
        m.put("officialSupportPhone", links.getOfficialSupportPhone());
        m.put("recallAnnouncementUrl", links.getRecallAnnouncementUrl());
        return m;
    }
}
