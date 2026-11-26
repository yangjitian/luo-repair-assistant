package com.yudi.backend.engine.resale;

import com.yudi.backend.entity.PhoneModel;
import com.yudi.backend.service.DecisionConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Optional;

/**
 * 优先级 1：本地机型库残值提供器。
 * 优先读取 phone_model.resale_value；若无则基于 phone_model.launch_price 按品牌机龄折旧推算。
 */
@Component
public class DatabaseResaleBaselineProvider implements ResaleBaselineProvider {

    private final ResaleValuationEngine engine;
    private final DecisionConfigService decisionConfigService;

    public DatabaseResaleBaselineProvider() {
        this(null);
    }

    @Autowired
    public DatabaseResaleBaselineProvider(@Autowired(required = false) DecisionConfigService decisionConfigService) {
        this.engine = new ResaleValuationEngine();
        this.decisionConfigService = decisionConfigService;
    }

    @Override
    public int getOrder() {
        return 10;
    }

    @Override
    public Optional<ResaleBaselineQuote> resolveBaseline(PhoneModel model, LocalDate ageBaseDate, LocalDate reportDate) {
        if (model == null) {
            return Optional.empty();
        }
        if (model.getResaleValue() != null && model.getResaleValue().compareTo(BigDecimal.ZERO) > 0) {
            return Optional.of(ResaleBaselineQuote.builder()
                    .intactResaleValue(model.getResaleValue().setScale(0, RoundingMode.HALF_UP))
                    .launchPrice(model.getLaunchPrice())
                    .sourceCode("DB_RESALE_DIRECT")
                    .sourceDesc("本地机型库二手市场参考残值")
                    .fromNetwork(false)
                    .build());
        }
        if (model.getLaunchPrice() != null && model.getLaunchPrice().compareTo(BigDecimal.ZERO) > 0) {
            DecisionConfigService.EffectiveSnapshot snap =
                    decisionConfigService != null ? decisionConfigService.getEffectiveSnapshot() : null;
            ResaleBaselineQuote quote = engine.estimateFromLaunchPrice(
                    model.getLaunchPrice(),
                    model.getServiceBrand() != null ? model.getServiceBrand() : model.getBrand(),
                    model.getReleaseDate(),
                    ageBaseDate,
                    reportDate,
                    "DB_LAUNCH_DEPRECIATED",
                    "本地上市指导价按机龄折旧估算",
                    snap
            );
            return Optional.ofNullable(quote);
        }
        return Optional.empty();
    }
}
