package com.yudi.backend.engine.resale;

import com.yudi.backend.config.AppResaleProperties;
import com.yudi.backend.entity.PhoneModel;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.Optional;

/**
 * 优先级 3（预留扩展位）：LLM + 联网实时残值检索提供器。
 * <p>
 * 当前 {@code app.resale.llm-enabled=false} 且未装配外部客户端时静默返回 empty，
 * 由上层自动回退为「暂无残值数据（后续支持智能估价）」优雅降级。
 */
@Slf4j
@Component
public class LlmWebSearchResaleProvider implements ResaleBaselineProvider {

    private final AppResaleProperties properties;
    private final LlmWebSearchClient llmWebSearchClient;

    @Autowired
    public LlmWebSearchResaleProvider(
            AppResaleProperties properties,
            @Autowired(required = false) LlmWebSearchClient llmWebSearchClient
    ) {
        this.properties = properties != null ? properties : new AppResaleProperties();
        this.llmWebSearchClient = llmWebSearchClient;
    }

    @Override
    public int getOrder() {
        return 30;
    }

    @Override
    public Optional<ResaleBaselineQuote> resolveBaseline(PhoneModel model, LocalDate ageBaseDate, LocalDate reportDate) {
        if (!properties.isLlmEnabled() || llmWebSearchClient == null || model == null) {
            return Optional.empty();
        }
        try {
            return llmWebSearchClient.searchIntactResale(model, reportDate)
                    .map(q -> {
                        q.setFromNetwork(true);
                        if (q.getSourceCode() == null) {
                            q.setSourceCode("LLM_WEB_SEARCH");
                        }
                        if (q.getSourceDesc() == null) {
                            q.setSourceDesc("联网检索与智能提取参考残值");
                        }
                        return q;
                    });
        } catch (Exception e) {
            log.warn("LLM 联网残值检索失败，静默降级: modelId={}, reason={}", model.getModelId(), e.getMessage());
            return Optional.empty();
        }
    }
}
