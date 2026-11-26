package com.yudi.backend.service;

import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.config.AppResaleProperties;
import com.yudi.backend.dto.AdminBrandSaveRequest;
import com.yudi.backend.dto.AdminModelSaveRequest;
import com.yudi.backend.dto.AdminPartPriceDTO;
import com.yudi.backend.engine.funnel.FaultItemDisposition;
import com.yudi.backend.engine.funnel.FaultItemParam;
import com.yudi.backend.engine.funnel.FunnelDecisionEngine;
import com.yudi.backend.engine.funnel.FunnelInput;
import com.yudi.backend.engine.funnel.FunnelResult;
import com.yudi.backend.engine.resale.ResaleValuationService;
import com.yudi.backend.entity.BrandPolicy;
import com.yudi.backend.entity.DecisionConfig;
import com.yudi.backend.entity.ModelRecallProgram;
import com.yudi.backend.entity.PhoneModel;
import com.yudi.backend.entity.PhoneRepairPrice;
import com.yudi.backend.entity.UnmatchedModelQueue;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.mapper.BrandAliasMapper;
import com.yudi.backend.mapper.BrandPolicyMapper;
import com.yudi.backend.mapper.BrandServiceChannelMapper;
import com.yudi.backend.mapper.DecisionConfigMapper;
import com.yudi.backend.mapper.PhoneModelMapper;
import com.yudi.backend.mapper.PhoneRepairPriceMapper;
import com.yudi.backend.mapper.UnmatchedModelQueueMapper;
import com.yudi.backend.service.impl.AdminBrandServiceImpl;
import com.yudi.backend.service.impl.AdminModelServiceImpl;
import com.yudi.backend.vo.OfficialServiceLinksVO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AdminCoreServiceTest {

    @Mock
    private BrandPolicyMapper brandPolicyMapper;
    @Mock
    private BrandServiceChannelMapper brandServiceChannelMapper;
    @Mock
    private BrandAliasMapper brandAliasMapper;
    @Mock
    private PhoneModelMapper phoneModelMapper;
    @Mock
    private PhoneRepairPriceMapper phoneRepairPriceMapper;
    @Mock
    private UnmatchedModelQueueMapper unmatchedModelQueueMapper;
    @Mock
    private AdminBrandService adminBrandService;
    @Mock
    private ModelCatalogCacheService modelCatalogCacheService;
    @Mock
    private DecisionConfigMapper decisionConfigMapper;

    @Test
    @DisplayName("品牌政策: 拒绝非 http/https 官方通道链接")
    void testBrandRejectsNonHttpUrl() {
        AdminBrandServiceImpl service = new AdminBrandServiceImpl(
                brandPolicyMapper, brandServiceChannelMapper, brandAliasMapper
        );
        AdminBrandSaveRequest req = new AdminBrandSaveRequest();
        req.setBrand("Samsung");
        req.setBrandCn("三星");
        req.setWarrantyQueryUrl("javascript:alert(1)");

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createBrand(req, 2L));
        assertEquals(ErrorCode.PARAMETER_INVALID.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("品牌政策: 新增品牌并立即解析官方服务链接")
    void testBrandCreateAndResolveLinks() {
        AdminBrandServiceImpl service = new AdminBrandServiceImpl(
                brandPolicyMapper, brandServiceChannelMapper, brandAliasMapper
        );
        when(brandPolicyMapper.selectOne(any())).thenReturn(null);
        when(brandPolicyMapper.insert(any(BrandPolicy.class))).thenAnswer(inv -> {
            BrandPolicy p = inv.getArgument(0);
            p.setId(9L);
            return 1;
        });

        AdminBrandSaveRequest req = new AdminBrandSaveRequest();
        req.setBrand("Samsung");
        req.setBrandCn("三星");
        req.setSubBrands(List.of("Galaxy"));
        req.setWarrantyQueryUrl("https://www.samsung.com/cn/support/warranty/");
        req.setServiceCenterUrl("https://www.samsung.com/cn/support/service-center/");
        req.setOfficialSupportPhone("400-810-5858");

        Long id = service.createBrand(req, 2L);
        assertEquals(9L, id);

        BrandPolicy saved = new BrandPolicy();
        saved.setId(9L);
        saved.setBrand("Samsung");
        saved.setBrandCn("三星");
        saved.setSubBrands(List.of("Galaxy"));
        saved.setWarrantyQueryUrl("https://www.samsung.com/cn/support/warranty/");
        saved.setServiceCenterUrl("https://www.samsung.com/cn/support/service-center/");
        saved.setOfficialSupportPhone("400-810-5858");
        saved.setStatus("ACTIVE");
        when(brandPolicyMapper.selectList(any())).thenReturn(List.of(saved));

        OfficialServiceLinksVO links = service.resolveOfficialLinks("samsung", null);
        assertNotNull(links);
        assertEquals("https://www.samsung.com/cn/support/warranty/", links.getWarrantyQueryUrl());
        assertEquals("400-810-5858", links.getOfficialSupportPhone());
    }

    @Test
    @DisplayName("机型库: 优惠价大于或等于官方正价时拒绝保存")
    void testModelRejectsInvalidPromoPrice() {
        AdminModelServiceImpl service = new AdminModelServiceImpl(
                phoneModelMapper,
                phoneRepairPriceMapper,
                unmatchedModelQueueMapper,
                adminBrandService,
                modelCatalogCacheService,
                new ResaleValuationService()
        );
        when(adminBrandService.existsBrand("Samsung")).thenReturn(true);

        AdminModelSaveRequest req = new AdminModelSaveRequest();
        req.setBrand("Samsung");
        req.setModelName("Galaxy S25 Ultra");
        req.setPrices(List.of(AdminPartPriceDTO.builder()
                .partKey("screen")
                .officialPrice(BigDecimal.valueOf(1800))
                .promoPrice(BigDecimal.valueOf(1800))
                .pricingMode("STANDARD")
                .build()));

        BusinessException ex = assertThrows(BusinessException.class, () -> service.createModel(req, 2L));
        assertEquals(ErrorCode.PARAMETER_INVALID.getCode(), ex.getCode());
    }

    @Test
    @DisplayName("机型库: 新增联动闭环未命中队列，软删除刷新缓存")
    void testModelCreateLinksQueueAndSoftDeleteRefreshesCache() {
        AdminModelServiceImpl service = new AdminModelServiceImpl(
                phoneModelMapper,
                phoneRepairPriceMapper,
                unmatchedModelQueueMapper,
                adminBrandService,
                modelCatalogCacheService,
                new ResaleValuationService()
        );
        when(adminBrandService.existsBrand("Samsung")).thenReturn(true);
        when(phoneModelMapper.selectById("samsung_galaxys25ultra")).thenReturn(null);

        UnmatchedModelQueue q = new UnmatchedModelQueue();
        q.setId(33L);
        q.setRawModel("Galaxy S25 Ultra");
        q.setStatus("PENDING");
        when(unmatchedModelQueueMapper.selectById(33L)).thenReturn(q);
        when(unmatchedModelQueueMapper.selectList(any())).thenReturn(List.of());

        AdminModelSaveRequest req = new AdminModelSaveRequest();
        req.setBrand("Samsung");
        req.setSeries("Galaxy S");
        req.setModelName("Galaxy S25 Ultra");
        req.setLaunchPrice(BigDecimal.valueOf(9699));
        req.setResaleValue(BigDecimal.valueOf(5800));
        req.setUnmatchedQueueId(33L);
        req.setPrices(List.of(AdminPartPriceDTO.builder()
                .partKey("screen")
                .officialPrice(BigDecimal.valueOf(2100))
                .promoPrice(BigDecimal.valueOf(1699))
                .pricingMode("STANDARD")
                .build()));

        String modelId = service.createModel(req, 2L);
        assertEquals("samsung_galaxys25ultra", modelId);
        verify(unmatchedModelQueueMapper).updateById(any(UnmatchedModelQueue.class));
        verify(modelCatalogCacheService, atLeastOnce()).refresh();

        PhoneModel existing = new PhoneModel();
        existing.setModelId(modelId);
        existing.setStatus("ACTIVE");
        when(phoneModelMapper.selectById(modelId)).thenReturn(existing);

        service.softDeleteModel(modelId, 2L);
        verify(phoneModelMapper).deleteById(modelId);
        verify(modelCatalogCacheService, atLeastOnce()).refresh();
    }

    @Test
    @DisplayName("决策配置: 拒绝非法阈值反转并校验实时刷新")
    void testDecisionConfigValidationAndEvict() {
        DecisionConfigService configService = new DecisionConfigService(decisionConfigMapper, new AppResaleProperties());

        BusinessException badRange = assertThrows(BusinessException.class, () ->
                configService.updateConfig(
                        DecisionConfigService.KEY_REPLACEMENT_THRESHOLDS,
                        Map.of("strong_recommend_ratio", 1.2, "consider_ratio", 0.35),
                        2L
                )
        );
        assertEquals(ErrorCode.PARAMETER_INVALID.getCode(), badRange.getCode());

        BusinessException reversed = assertThrows(BusinessException.class, () ->
                configService.updateConfig(
                        DecisionConfigService.KEY_REPLACEMENT_THRESHOLDS,
                        Map.of("strong_recommend_ratio", 0.4, "consider_ratio", 0.55),
                        2L
                )
        );
        assertEquals(ErrorCode.PARAMETER_INVALID.getCode(), reversed.getCode());

        DecisionConfig row = new DecisionConfig();
        row.setConfigKey(DecisionConfigService.KEY_REPLACEMENT_THRESHOLDS);
        row.setConfigValue(Map.of("strong_recommend_ratio", 0.6, "consider_ratio", 0.4, "exceed_damaged_resale", true));
        when(decisionConfigMapper.selectOne(any())).thenReturn(row);
        when(decisionConfigMapper.selectList(any())).thenReturn(List.of(row));

        configService.updateConfig(
                DecisionConfigService.KEY_REPLACEMENT_THRESHOLDS,
                Map.of("strong_recommend_ratio", 0.6, "consider_ratio", 0.4, "exceed_damaged_resale", true),
                2L
        );
        assertEquals(new BigDecimal("0.6"), configService.getEffectiveSnapshot().getStrongRecommendRatio());
    }

    @Test
    @DisplayName("三级漏斗: 召回计划校验 applicableModels、symptomKeywords 与 freeUntilDays")
    void testFunnelDynamicRecallProgramMatching() {
        FunnelDecisionEngine engine = new FunnelDecisionEngine();

        ModelRecallProgram greenLine = new ModelRecallProgram();
        greenLine.setId(88L);
        greenLine.setBrand("oppo");
        greenLine.setProgramName("Find X5 绿线四年延保");
        greenLine.setApplicableModels(List.of("Find X5", "Find X5 Pro"));
        greenLine.setFaultComponent("PANEL");
        greenLine.setSymptomKeywords(List.of("绿线", "垂直竖线"));
        greenLine.setFreeUntilDays(1460);
        greenLine.setSourceUrl("https://support.oppo.com/cn/recall/findx5");
        greenLine.setEnabled(true);

        PhoneRepairPrice screenPrice = new PhoneRepairPrice();
        screenPrice.setModelId("oppo_findx5");
        screenPrice.setPartCategory("屏幕");
        screenPrice.setPartDetail("屏幕总成");
        screenPrice.setPriceCny(BigDecimal.valueOf(1390));
        screenPrice.setLaborFee(BigDecimal.ZERO);

        LocalDate report = LocalDate.of(2026, 6, 1);

        // 1) 在 1460 天延保内 + 症状命中“绿线” -> 一级免费召回
        FunnelInput hitInput = FunnelInput.builder()
                .brand("oppo")
                .modelId("oppo_findx5")
                .modelName("Find X5")
                .salesRegion("CN_MAINLAND")
                .purchaseChannel("OFFICIAL")
                .isMainland(true)
                .invoiceDate(LocalDate.of(2023, 6, 1))
                .reportDate(report)
                .faultItems(List.of(FaultItemParam.builder()
                        .faultCode("SCREEN_LINE")
                        .faultName("屏幕绿线故障")
                        .componentType("PANEL")
                        .faultAttribution("NON_HUMAN")
                        .build()))
                .build();

        FunnelResult hitResult = engine.evaluate(hitInput, List.of(screenPrice), List.of(greenLine));
        assertEquals(1, hitResult.getVerdictLevel());
        FaultItemDisposition hitDisp = hitResult.getItemDispositions().get(0);
        assertEquals("RECALL_FREE", hitDisp.getVerdictAction());
        assertEquals("https://support.oppo.com/cn/recall/findx5", hitDisp.getRecallAnnouncementUrl());

        // 2) 超过 1460 天延保 -> 落入三级自费报价
        FunnelInput expiredInput = FunnelInput.builder()
                .brand("oppo")
                .modelId("oppo_findx5")
                .modelName("Find X5")
                .salesRegion("CN_MAINLAND")
                .purchaseChannel("OFFICIAL")
                .isMainland(true)
                .invoiceDate(LocalDate.of(2022, 1, 1))
                .reportDate(report)
                .faultItems(List.of(FaultItemParam.builder()
                        .faultCode("SCREEN_LINE")
                        .faultName("屏幕绿线故障")
                        .componentType("PANEL")
                        .faultAttribution("NON_HUMAN")
                        .build()))
                .build();

        FunnelResult expiredResult = engine.evaluate(expiredInput, List.of(screenPrice), List.of(greenLine));
        assertEquals(3, expiredResult.getVerdictLevel());
        assertEquals(0, BigDecimal.valueOf(1390).compareTo(expiredResult.getEstimatedOfficialRepairFee()));
    }
}
