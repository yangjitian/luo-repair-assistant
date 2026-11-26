package com.yudi.backend.engine.resale;

import com.yudi.backend.entity.PhoneModel;

import java.time.LocalDate;
import java.util.Optional;

/**
 * 预留扩展接口：后续接入「LLM + 联网检索」动态获取冷门或新发机型的二手残值基线。
 * <p>
 * 接入方式：实现该接口并注册为 Spring Bean，同时在配置文件中开启 {@code app.resale.llm-enabled=true}，
 * {@link LlmWebSearchResaleProvider} 即可自动调用并将结果标记为来源 {@code LLM_WEB_SEARCH}。
 */
public interface LlmWebSearchClient {

    /**
     * 通过联网搜索 + 大模型结构化提取机型的完好参考残值或上市发售价。
     *
     * @param model      机型实体
     * @param reportDate 评估基准日
     * @return 提取到的残值基线；检索失败或未命中时返回 empty，由上层静默降级
     */
    Optional<ResaleBaselineQuote> searchIntactResale(PhoneModel model, LocalDate reportDate);
}
