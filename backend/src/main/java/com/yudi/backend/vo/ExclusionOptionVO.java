package com.yudi.backend.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 事实确认单排除条件题目 VO。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ExclusionOptionVO {

    private String code;

    private String label;

    private String description;

    public ExclusionOptionVO(String code, String label) {
        this(code, label, null);
    }
}
