package com.yudi.backend.engine.resale;

import com.yudi.backend.config.AppResaleProperties;
import com.yudi.backend.engine.funnel.FaultItemParam;
import com.yudi.backend.entity.PhoneModel;
import com.yudi.backend.service.DecisionConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * 独立的机型残值获取与物损动态折算服务。
 * <p>
 * 统一服务于：
 * 1. 机型字典接口（提前下发完好基线残值）
 * 2. 轻量实时残值预估接口（用户勾选/取消物损时即时刷新）
 * 3. 三级漏斗决策引擎（最终判定与报告锁定，保证前后端、实时态与落库态完全同源）
 */
@Service
public class ResaleValuationService {

    private final List<ResaleBaselineProvider> providers;
    private final ResaleValuationEngine valuationEngine;
    private final AppResaleProperties properties;
    private final DecisionConfigService decisionConfigService;

    public ResaleValuationService() {
        this(new AppResaleProperties(), List.of(
                new DatabaseResaleBaselineProvider(),
                new BuiltinHotModelResaleProvider(),
                new LlmWebSearchResaleProvider(new AppResaleProperties(), null)
        ), null);
    }

    public ResaleValuationService(
            AppResaleProperties properties,
            List<ResaleBaselineProvider> providers
    ) {
        this(properties, providers, null);
    }

    @Autowired
    public ResaleValuationService(
            AppResaleProperties properties,
            List<ResaleBaselineProvider> providers,
            @Autowired(required = false) DecisionConfigService decisionConfigService
    ) {
        this.properties = properties != null ? properties : new AppResaleProperties();
        this.decisionConfigService = decisionConfigService;
        this.valuationEngine = new ResaleValuationEngine(this.properties);
        this.providers = providers != null
                ? providers.stream().sorted(Comparator.comparingInt(ResaleBaselineProvider::getOrder)).toList()
                : List.of(new DatabaseResaleBaselineProvider(decisionConfigService), new BuiltinHotModelResaleProvider(decisionConfigService));
    }

    /**
     * 解析机型的完好基线残值报价。
     */
    public ResaleBaselineQuote resolveBaseline(PhoneModel model, LocalDate ageBaseDate, LocalDate reportDate) {
        if (model == null) {
            return null;
        }
        LocalDate effectiveReport = reportDate != null ? reportDate : LocalDate.now();
        for (ResaleBaselineProvider provider : providers) {
            Optional<ResaleBaselineQuote> opt = provider.resolveBaseline(model, ageBaseDate, effectiveReport);
            if (opt.isPresent() && opt.get().getIntactResaleValue() != null
                    && opt.get().getIntactResaleValue().compareTo(BigDecimal.ZERO) > 0) {
                return opt.get();
            }
        }
        return null;
    }

    /**
     * 完整评估机型当前残值（含物损动态折减与动态权重配置）。
     */
    public ResaleAssessment assess(
            PhoneModel model,
            LocalDate ageBaseDate,
            LocalDate reportDate,
            List<FaultItemParam> faultItems
    ) {
        ResaleBaselineQuote baseline = resolveBaseline(model, ageBaseDate, reportDate);
        DecisionConfigService.EffectiveSnapshot snap =
                decisionConfigService != null ? decisionConfigService.getEffectiveSnapshot() : null;
        return valuationEngine.assessDamage(model, baseline, faultItems, snap);
    }

    /**
     * 结合预估官方自费维修价与动态阈值配置评估换新推荐。
     */
    public ReplaceEvaluation evaluateReplacement(
            ResaleAssessment assessment,
            BigDecimal estimatedOfficialRepairFee,
            boolean hasTier3SelfPaidFault,
            Boolean osSupported
    ) {
        DecisionConfigService.EffectiveSnapshot snap =
                decisionConfigService != null ? decisionConfigService.getEffectiveSnapshot() : null;
        return valuationEngine.evaluateReplacement(assessment, estimatedOfficialRepairFee, hasTier3SelfPaidFault, osSupported, snap);
    }

    /**
     * 为机型列表/详情接口补充基线上市价与完好残值（仅内存填充出参，不改动数据库行）。
     */
    public void enrichModelBaseline(PhoneModel model, LocalDate reportDate) {
        if (model == null) {
            return;
        }
        ResaleBaselineQuote quote = resolveBaseline(model, model.getReleaseDate(), reportDate);
        if (quote != null) {
            if (model.getResaleValue() == null || model.getResaleValue().compareTo(BigDecimal.ZERO) <= 0) {
                model.setResaleValue(quote.getIntactResaleValue());
            }
            if ((model.getLaunchPrice() == null || model.getLaunchPrice().compareTo(BigDecimal.ZERO) <= 0)
                    && quote.getLaunchPrice() != null) {
                model.setLaunchPrice(quote.getLaunchPrice());
            }
        }
    }

    public AppResaleProperties getProperties() {
        return properties;
    }
}
