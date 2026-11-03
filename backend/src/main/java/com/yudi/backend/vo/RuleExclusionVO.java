package com.yudi.backend.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 规则免责排除条件出参。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RuleExclusionVO {

    private String exclusionCode;

    private String exclusionLabel;
}
