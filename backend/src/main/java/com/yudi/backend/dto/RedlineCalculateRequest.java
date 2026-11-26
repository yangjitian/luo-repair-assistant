package com.yudi.backend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 经济性红线计算请求 DTO。
 */
@Data
public class RedlineCalculateRequest {

    /**
     * 关联的核验记录 ID（优先）
     */
    private Long recordId;

    /**
     * 关联的消费品资产 ID（当前端未显式传递 recordId 时辅助定位最新核验记录）
     */
    private Long assetId;

    /**
     * 所选官方/价目库维修项 ID
     */
    @NotNull(message = "维修服务项 ID 不能为空")
    private Long servicePriceId;

    /**
     * 计算入口来源：DEFAULT / SELF_PAID_CONFIRMED（L6 次要入口）
     */
    private String entrySource;

    /**
     * 乐观锁版本号（可选，用于幂等标识）
     */
    private Integer rowVersion;
}
