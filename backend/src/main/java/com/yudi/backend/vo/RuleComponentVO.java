package com.yudi.backend.vo;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 规则核心部件出参。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RuleComponentVO {

    private String componentType;

    private Integer warrantyMonths;
}
