package com.yudi.backend.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.engine.ruletree.ComponentMonths;
import com.yudi.backend.engine.ruletree.ExclusionDef;
import com.yudi.backend.engine.ruletree.RuleSnapshot;
import com.yudi.backend.entity.WarrantyRule;
import com.yudi.backend.entity.WarrantyRuleComponent;
import com.yudi.backend.entity.WarrantyRuleExclusion;
import com.yudi.backend.enums.ComponentType;
import com.yudi.backend.enums.PeriodUnit;
import com.yudi.backend.enums.StartDateSource;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.mapper.WarrantyRuleComponentMapper;
import com.yudi.backend.mapper.WarrantyRuleExclusionMapper;
import com.yudi.backend.mapper.WarrantyRuleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 候选保修规则装配器（单点维护，供核验与事实确认单题目共用）。
 * <p>
 * 查询策略：
 * 1. 主表按已发布 + 品类编码查询；品牌归一化由引擎统一完成，避免两套口径；
 * 2. 子表通过 rule_id IN (...) 一次批量拉取并在内存分组，杜绝 N+1 查询；
 * 3. 候选为空直接返回空列表，避免生成无效的空 IN 条件 SQL；
 * 4. 枚举转换失败抛 SYSTEM_ERROR 并记录日志，不静默吞掉数据异常。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class RuleCandidateLoader {

    private final WarrantyRuleMapper warrantyRuleMapper;
    private final WarrantyRuleComponentMapper warrantyRuleComponentMapper;
    private final WarrantyRuleExclusionMapper warrantyRuleExclusionMapper;

    public List<RuleSnapshot> loadCandidates(String categoryCode) {
        if (categoryCode == null || categoryCode.isBlank()) {
            return Collections.emptyList();
        }

        List<WarrantyRule> rules = warrantyRuleMapper.selectList(
                new LambdaQueryWrapper<WarrantyRule>()
                        .eq(WarrantyRule::getIsPublished, true)
                        .eq(WarrantyRule::getCategoryCode, categoryCode.trim())
        );

        if (rules == null || rules.isEmpty()) {
            return Collections.emptyList();
        }

        List<Long> ruleIds = rules.stream().map(WarrantyRule::getId).toList();

        List<WarrantyRuleComponent> allComponents = warrantyRuleComponentMapper.selectList(
                new LambdaQueryWrapper<WarrantyRuleComponent>()
                        .in(WarrantyRuleComponent::getRuleId, ruleIds)
        );
        Map<Long, List<WarrantyRuleComponent>> compByRule = allComponents.stream()
                .collect(Collectors.groupingBy(WarrantyRuleComponent::getRuleId));

        List<WarrantyRuleExclusion> allExclusions = warrantyRuleExclusionMapper.selectList(
                new LambdaQueryWrapper<WarrantyRuleExclusion>()
                        .in(WarrantyRuleExclusion::getRuleId, ruleIds)
        );
        Map<Long, List<WarrantyRuleExclusion>> exclByRule = allExclusions.stream()
                .collect(Collectors.groupingBy(WarrantyRuleExclusion::getRuleId));

        List<RuleSnapshot> snapshots = new ArrayList<>();
        for (WarrantyRule rule : rules) {
            List<StartDateSource> priorities = new ArrayList<>();
            if (rule.getStartDatePriority() != null) {
                for (String pStr : rule.getStartDatePriority()) {
                    try {
                        priorities.add(StartDateSource.valueOf(pStr));
                    } catch (IllegalArgumentException e) {
                        log.error("规则库数据异常: ruleId={} 包含未知的 startDatePriority='{}'", rule.getId(), pStr);
                        throw new BusinessException(ErrorCode.SYSTEM_ERROR, "规则库配置数据异常");
                    }
                }
            }

            List<ComponentMonths> componentMonthsList = new ArrayList<>();
            List<WarrantyRuleComponent> ruleComps = compByRule.getOrDefault(rule.getId(), Collections.emptyList());
            for (WarrantyRuleComponent rc : ruleComps) {
                try {
                    ComponentType ct = ComponentType.valueOf(rc.getComponentType());
                    PeriodUnit pu = PeriodUnit.MONTH;
                    if (rc.getPeriodUnit() != null) {
                        try {
                            pu = PeriodUnit.valueOf(rc.getPeriodUnit());
                        } catch (Exception ignored) {
                        }
                    }
                    componentMonthsList.add(new ComponentMonths(ct, rc.getWarrantyMonths(), pu, rc.getStartDateHint()));
                } catch (IllegalArgumentException e) {
                    log.error("规则库数据异常: ruleId={} 包含未知的 componentType='{}'", rule.getId(), rc.getComponentType());
                    throw new BusinessException(ErrorCode.SYSTEM_ERROR, "规则库配置数据异常");
                }
            }

            List<ExclusionDef> exclusionDefList = new ArrayList<>();
            List<WarrantyRuleExclusion> ruleExcls = exclByRule.getOrDefault(rule.getId(), Collections.emptyList());
            for (WarrantyRuleExclusion re : ruleExcls) {
                exclusionDefList.add(new ExclusionDef(re.getExclusionCode(), re.getExclusionLabel()));
            }

            snapshots.add(new RuleSnapshot(
                    rule.getId(),
                    rule.getRuleCode(),
                    rule.getVersionNo(),
                    rule.getBrandName(),
                    rule.getCategoryCode(),
                    rule.getApplicableModels(),
                    rule.getApplicableChannels(),
                    rule.getAuthorityLevel(),
                    rule.getEffectiveStartDate(),
                    rule.getEffectiveEndDate(),
                    priorities,
                    componentMonthsList,
                    exclusionDefList,
                    rule.getSourceUrl(),
                    rule.getFulfillmentMode(),
                    rule.getApplicableRegions(),
                    rule.getVerifiedOn(),
                    rule.getTransferable(),
                    null
            ));
        }

        return snapshots;
    }
}
