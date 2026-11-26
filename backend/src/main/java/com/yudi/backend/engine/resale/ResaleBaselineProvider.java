package com.yudi.backend.engine.resale;

import com.yudi.backend.entity.PhoneModel;

import java.time.LocalDate;
import java.util.Optional;

/**
 * 机型完好基线残值数据源扩展接口。
 * <p>
 * 按优先级链式装配：
 * 1. 本地机型库（phone_model.resale_value / launch_price 折旧）
 * 2. 内置主流机型上市价折旧兜底
 * 3. 预留扩展位：LLM + 联网实时检索（{@link LlmWebSearchResaleProvider}）
 */
public interface ResaleBaselineProvider {

    /**
     * 获取当前提供器的执行优先级（数值越小优先级越高）。
     */
    int getOrder();

    /**
     * 尝试解析机型的完好基线残值（不考虑物损）。
     *
     * @param model        机型信息（可仅含 brand/modelName 或完整数据库实体）
     * @param ageBaseDate  购机/保修起算日（用于机龄折旧计算，可空时回退 releaseDate）
     * @param reportDate   评估基准日（通常为今天）
     * @return 基线残值报价；若无数据则返回 Optional.empty()
     */
    Optional<ResaleBaselineQuote> resolveBaseline(PhoneModel model, LocalDate ageBaseDate, LocalDate reportDate);
}
