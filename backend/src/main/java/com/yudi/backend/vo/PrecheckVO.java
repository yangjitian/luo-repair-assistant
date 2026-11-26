package com.yudi.backend.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;
import java.util.Map;

/**
 * 保修核验预检响应体 VO。
 * <p>
 * 纯只读预检，不判级、不写任何记录、不调用红线；响应体显式不包含 verdictLevel。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PrecheckVO {

    private Long assetId;

    /**
     * 整机通用缺失清单
     */
    private List<String> missingDimensions;

    /**
     * 主缺失维度代码（与 L3 优先级一致）
     */
    private String primaryMissingCode;

    /**
     * 按部件分别返回的缺失清单（整机缺失共用）
     */
    private Map<String, List<String>> componentMissingMap;

    /**
     * 规则说明标注（固定为「根据当前规则」）
     */
    private String notice;
}
