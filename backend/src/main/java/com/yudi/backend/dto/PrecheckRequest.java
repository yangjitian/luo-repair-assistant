package com.yudi.backend.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 保修核验预检请求体。
 */
@Data
public class PrecheckRequest {

    @NotNull(message = "档案 ID 不能为空")
    private Long assetId;

    /**
     * 故障部件（可选；若指定则包含该部件针对性检查，为空则针对整机或全部部件）
     */
    private String faultComponent;
}
