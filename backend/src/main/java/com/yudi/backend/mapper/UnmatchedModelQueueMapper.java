package com.yudi.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yudi.backend.entity.UnmatchedModelQueue;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface UnmatchedModelQueueMapper extends BaseMapper<UnmatchedModelQueue> {

    /**
     * 原子 UPSERT 未命中机型队列（仅首次新建或距上次查询超 10 秒时计数 +1，防止同一操作防抖/提交双倍记数）。
     */
    @Insert("""
            INSERT INTO unmatched_model_queue (
                raw_brand, raw_model, normalized_key, hit_count, last_queried_at, status, created_at, updated_at
            ) VALUES (
                #{rawBrand}, #{rawModel}, #{normalizedKey}, 1,
                (now() AT TIME ZONE 'Asia/Shanghai'), 'PENDING',
                (now() AT TIME ZONE 'Asia/Shanghai'), (now() AT TIME ZONE 'Asia/Shanghai')
            )
            ON CONFLICT (normalized_key) DO UPDATE SET
                raw_brand = COALESCE(NULLIF(EXCLUDED.raw_brand, ''), unmatched_model_queue.raw_brand),
                raw_model = EXCLUDED.raw_model,
                hit_count = CASE
                    WHEN unmatched_model_queue.last_queried_at < ((now() AT TIME ZONE 'Asia/Shanghai') - INTERVAL '10 seconds')
                    THEN unmatched_model_queue.hit_count + 1
                    ELSE unmatched_model_queue.hit_count
                END,
                last_queried_at = (now() AT TIME ZONE 'Asia/Shanghai'),
                status = CASE
                    WHEN unmatched_model_queue.status = 'IGNORED' THEN 'PENDING'
                    ELSE unmatched_model_queue.status
                END,
                updated_at = (now() AT TIME ZONE 'Asia/Shanghai')
            """)
    int upsertHit(@Param("rawBrand") String rawBrand,
                  @Param("rawModel") String rawModel,
                  @Param("normalizedKey") String normalizedKey);
}
