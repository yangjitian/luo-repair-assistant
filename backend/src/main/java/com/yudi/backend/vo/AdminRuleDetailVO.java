package com.yudi.backend.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;

/**
 * 管理员规则详情出参。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AdminRuleDetailVO extends AdminRuleVO {

    private List<String> applicableModels = new ArrayList<>();

    private List<String> applicableChannels = new ArrayList<>();

    private List<String> startDatePriority = new ArrayList<>();

    private String policySnapshotText;

    private List<RuleComponentVO> components = new ArrayList<>();

    private List<RuleExclusionVO> exclusions = new ArrayList<>();
}
