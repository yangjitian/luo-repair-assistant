package com.yudi.backend.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.dto.AdminRuleQueryRequest;
import com.yudi.backend.dto.AdminRuleSaveRequest;
import com.yudi.backend.dto.RuleComponentSaveDTO;
import com.yudi.backend.dto.RuleExclusionSaveDTO;
import com.yudi.backend.entity.WarrantyRule;
import com.yudi.backend.entity.WarrantyRuleComponent;
import com.yudi.backend.entity.WarrantyRuleExclusion;
import com.yudi.backend.enums.AuthorityLevel;
import com.yudi.backend.enums.ComponentType;
import com.yudi.backend.enums.FulfillmentMode;
import com.yudi.backend.enums.PurchaseChannel;
import com.yudi.backend.enums.StartDateSource;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.exception.ThrowUtils;
import com.yudi.backend.mapper.WarrantyRuleComponentMapper;
import com.yudi.backend.mapper.WarrantyRuleExclusionMapper;
import com.yudi.backend.mapper.WarrantyRuleMapper;
import com.yudi.backend.service.AdminWarrantyRuleService;
import com.yudi.backend.vo.AdminRuleDetailVO;
import com.yudi.backend.vo.AdminRuleVO;
import com.yudi.backend.vo.PageVO;
import com.yudi.backend.vo.RuleComponentVO;
import com.yudi.backend.vo.RuleExclusionVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 管理员保修规则服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminWarrantyRuleServiceImpl implements AdminWarrantyRuleService {

    private final WarrantyRuleMapper warrantyRuleMapper;
    private final WarrantyRuleComponentMapper warrantyRuleComponentMapper;
    private final WarrantyRuleExclusionMapper warrantyRuleExclusionMapper;

    @Override
    public PageVO<AdminRuleVO> pageRules(AdminRuleQueryRequest req) {
        LambdaQueryWrapper<WarrantyRule> wrapper = new LambdaQueryWrapper<>();

        if (StrUtil.isNotBlank(req.getKeyword())) {
            String kw = req.getKeyword().trim();
            wrapper.and(w -> w.like(WarrantyRule::getRuleCode, kw)
                    .or().like(WarrantyRule::getBrandName, kw));
        }
        if (StrUtil.isNotBlank(req.getCategoryCode())) {
            wrapper.eq(WarrantyRule::getCategoryCode, req.getCategoryCode().trim());
        }
        if (req.getAuthorityLevel() != null) {
            wrapper.eq(WarrantyRule::getAuthorityLevel, req.getAuthorityLevel());
        }
        if (StrUtil.isNotBlank(req.getRuleCode())) {
            wrapper.eq(WarrantyRule::getRuleCode, req.getRuleCode().trim());
        }
        if (req.getPublished() != null) {
            wrapper.eq(WarrantyRule::getIsPublished, req.getPublished());
        }

        Long total = warrantyRuleMapper.selectCount(wrapper);
        long page = req.getPage() != null && req.getPage() > 0 ? req.getPage() : 1L;
        long size = req.getSize() != null && req.getSize() > 0 ? Math.min(req.getSize(), 50) : 10L;

        if (total == null || total == 0L) {
            return new PageVO<>(Collections.emptyList(), 0L, page, size);
        }

        // 默认按 brand_name, category_code, rule_code, version_no 排序
        wrapper.orderByAsc(WarrantyRule::getBrandName)
                .orderByAsc(WarrantyRule::getCategoryCode)
                .orderByAsc(WarrantyRule::getRuleCode)
                .orderByDesc(WarrantyRule::getVersionNo);

        long offset = (page - 1) * size;
        wrapper.last("LIMIT " + size + " OFFSET " + offset);
        List<WarrantyRule> records = warrantyRuleMapper.selectList(wrapper);

        // 计算 legacy：检查同 rule_code 是否有生效日更晚的后继版本
        Set<String> ruleCodes = records.stream().map(WarrantyRule::getRuleCode).collect(Collectors.toSet());
        List<WarrantyRule> allVersionRules = ruleCodes.isEmpty()
                ? Collections.emptyList()
                : warrantyRuleMapper.selectList(new LambdaQueryWrapper<WarrantyRule>()
                .in(WarrantyRule::getRuleCode, ruleCodes)
                .select(WarrantyRule::getId, WarrantyRule::getRuleCode, WarrantyRule::getVersionNo,
                        WarrantyRule::getEffectiveStartDate, WarrantyRule::getEffectiveEndDate, WarrantyRule::getIsPublished));

        Map<String, List<WarrantyRule>> groupMap = allVersionRules.stream()
                .collect(Collectors.groupingBy(WarrantyRule::getRuleCode));

        List<AdminRuleVO> voList = records.stream().map(r -> {
            AdminRuleVO vo = BeanUtil.copyProperties(r, AdminRuleVO.class);
            List<WarrantyRule> versions = groupMap.getOrDefault(r.getRuleCode(), Collections.emptyList());
            // 如果存在更高版本且已设置生效起始日，则当前版本为 legacy
            boolean hasSuccessor = versions.stream().anyMatch(v -> v.getVersionNo() > r.getVersionNo()
                    && (v.getIsPublished() || v.getEffectiveEndDate() != null));
            vo.setLegacy(hasSuccessor);
            return vo;
        }).toList();

        return new PageVO<>(voList, total, page, size);
    }

    @Override
    public AdminRuleDetailVO getRuleDetail(Long id) {
        WarrantyRule rule = requireRule(id);
        AdminRuleDetailVO detailVO = BeanUtil.copyProperties(rule, AdminRuleDetailVO.class);

        // 查子表：部件保修月数
        List<WarrantyRuleComponent> components = warrantyRuleComponentMapper.selectList(
                new LambdaQueryWrapper<WarrantyRuleComponent>()
                        .eq(WarrantyRuleComponent::getRuleId, id)
                        .orderByAsc(WarrantyRuleComponent::getId)
        );
        List<RuleComponentVO> componentVOs = components.stream()
                .map(c -> new RuleComponentVO(c.getComponentType(), c.getWarrantyMonths()))
                .toList();
        detailVO.setComponents(componentVOs);

        // 查子表：免责排除项
        List<WarrantyRuleExclusion> exclusions = warrantyRuleExclusionMapper.selectList(
                new LambdaQueryWrapper<WarrantyRuleExclusion>()
                        .eq(WarrantyRuleExclusion::getRuleId, id)
                        .orderByAsc(WarrantyRuleExclusion::getId)
        );
        List<RuleExclusionVO> exclusionVOs = exclusions.stream()
                .map(e -> new RuleExclusionVO(e.getExclusionCode(), e.getExclusionLabel()))
                .toList();
        detailVO.setExclusions(exclusionVOs);

        return detailVO;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createDraft(AdminRuleSaveRequest req, Long userId) {
        validateRuleRequest(req);

        String ruleCode = req.getRuleCode().trim();

        // 计算新版本号：同 rule_code 最大 version_no + 1，从 1 开始
        List<WarrantyRule> existingList = warrantyRuleMapper.selectList(
                new LambdaQueryWrapper<WarrantyRule>()
                        .eq(WarrantyRule::getRuleCode, ruleCode)
                        .orderByDesc(WarrantyRule::getVersionNo)
                        .last("LIMIT 1")
        );
        int versionNo = existingList.isEmpty() ? 1 : existingList.getFirst().getVersionNo() + 1;

        WarrantyRule rule = BeanUtil.copyProperties(req, WarrantyRule.class);
        rule.setRuleCode(ruleCode);
        rule.setVersionNo(versionNo);
        rule.setApplicableModels(sanitizeList(req.getApplicableModels()));
        rule.setApplicableChannels(sanitizeList(req.getApplicableChannels()));
        rule.setStartDatePriority(sanitizeList(req.getStartDatePriority()));
        rule.setIsPublished(false);
        rule.setPublishedAt(null);
        rule.setRowVersion(0);

        warrantyRuleMapper.insert(rule);
        saveComponentsAndExclusions(rule.getId(), req.getComponents(), req.getExclusions());

        log.info("管理员 {} 创建保修规则草稿 {}#v{}", userId, rule.getRuleCode(), rule.getVersionNo());
        return rule.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateDraft(Long id, AdminRuleSaveRequest req, Long userId) {
        WarrantyRule existing = requireRule(id);

        if (existing.getIsPublished()) {
            throw new BusinessException(ErrorCode.ADMIN_RULE_ALREADY_PUBLISHED);
        }
        if (existing.getPublishedAt() != null) {
            throw new BusinessException(ErrorCode.ADMIN_RULE_NOT_DRAFT, "只有从未发布过的草稿可以修改");
        }

        // 乐观锁版本校验
        if (req.getRowVersion() == null || !req.getRowVersion().equals(existing.getRowVersion())) {
            throw new BusinessException(ErrorCode.ADMIN_RULE_VERSION_CONFLICT);
        }

        validateRuleRequest(req);

        existing.setBrandName(req.getBrandName().trim());
        existing.setCategoryCode(req.getCategoryCode().trim());
        existing.setApplicableModels(sanitizeList(req.getApplicableModels()));
        existing.setApplicableChannels(sanitizeList(req.getApplicableChannels()));
        existing.setAuthorityLevel(req.getAuthorityLevel());
        existing.setEffectiveStartDate(req.getEffectiveStartDate());
        existing.setEffectiveEndDate(req.getEffectiveEndDate());
        existing.setStartDatePriority(sanitizeList(req.getStartDatePriority()));
        existing.setFulfillmentMode(req.getFulfillmentMode());
        existing.setSourceUrl(StrUtil.trimToNull(req.getSourceUrl()));
        existing.setPolicySnapshotText(StrUtil.trimToNull(req.getPolicySnapshotText()));

        int rows = warrantyRuleMapper.updateById(existing);
        if (rows == 0) {
            throw new BusinessException(ErrorCode.ADMIN_RULE_VERSION_CONFLICT);
        }

        // 全量覆盖子表
        warrantyRuleComponentMapper.delete(new LambdaQueryWrapper<WarrantyRuleComponent>()
                .eq(WarrantyRuleComponent::getRuleId, id));
        warrantyRuleExclusionMapper.delete(new LambdaQueryWrapper<WarrantyRuleExclusion>()
                .eq(WarrantyRuleExclusion::getRuleId, id));

        saveComponentsAndExclusions(id, req.getComponents(), req.getExclusions());
        log.info("管理员 {} 更新规则草稿 {}#v{}", userId, existing.getRuleCode(), existing.getVersionNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void publishRule(Long id, Integer rowVersion, Long userId) {
        WarrantyRule rule = requireRule(id);

        if (rule.getIsPublished()) {
            throw new BusinessException(ErrorCode.ADMIN_RULE_ALREADY_PUBLISHED, "该版本已发布");
        }
        if (rowVersion == null || !rowVersion.equals(rule.getRowVersion())) {
            throw new BusinessException(ErrorCode.ADMIN_RULE_VERSION_CONFLICT);
        }

        // 发布三项前置校验
        executePublishChecks(rule);

        rule.setIsPublished(true);
        rule.setPublishedAt(LocalDateTime.now());

        int rows = warrantyRuleMapper.updateById(rule);
        if (rows == 0) {
            throw new BusinessException(ErrorCode.ADMIN_RULE_VERSION_CONFLICT);
        }

        log.info("管理员 {} 发布规则版本 {}#v{}", userId, rule.getRuleCode(), rule.getVersionNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void withdrawRule(Long id, Integer rowVersion, Long userId) {
        WarrantyRule rule = requireRule(id);

        if (!rule.getIsPublished()) {
            throw new BusinessException(ErrorCode.ADMIN_RULE_ALREADY_WITHDRAWN);
        }
        if (rowVersion == null || !rowVersion.equals(rule.getRowVersion())) {
            throw new BusinessException(ErrorCode.ADMIN_RULE_VERSION_CONFLICT);
        }

        // 撤回：is_published 置 false，published_at 保留原值
        rule.setIsPublished(false);

        int rows = warrantyRuleMapper.updateById(rule);
        if (rows == 0) {
            throw new BusinessException(ErrorCode.ADMIN_RULE_VERSION_CONFLICT);
        }

        log.info("管理员 {} 撤回规则版本 {}#v{}", userId, rule.getRuleCode(), rule.getVersionNo());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long deriveNewVersion(Long id, Integer rowVersion, Long userId) {
        WarrantyRule sourceRule = requireRule(id);

        if (!sourceRule.getIsPublished() || sourceRule.getPublishedAt() == null) {
            throw new BusinessException(ErrorCode.OPERATION_FAILED, "只有已发布的版本才能派生新版本");
        }
        if (rowVersion == null || !rowVersion.equals(sourceRule.getRowVersion())) {
            throw new BusinessException(ErrorCode.ADMIN_RULE_VERSION_CONFLICT);
        }

        // 新版本起始日：默认取明天或今天晚于源起始日的日期
        LocalDate newStartDate = LocalDate.now().isAfter(sourceRule.getEffectiveStartDate())
                ? LocalDate.now().plusDays(1)
                : sourceRule.getEffectiveStartDate().plusDays(1);

        // 先收口源版本：若源版本 effective_end_date 为空，收口为新版本生效起始日 - 1 天
        if (sourceRule.getEffectiveEndDate() == null) {
            sourceRule.setEffectiveEndDate(newStartDate.minusDays(1));
            int rows = warrantyRuleMapper.updateById(sourceRule);
            if (rows == 0) {
                throw new BusinessException(ErrorCode.ADMIN_RULE_VERSION_CONFLICT);
            }
        }

        // 查同 rule_code 最新最大版本号
        List<WarrantyRule> existingList = warrantyRuleMapper.selectList(
                new LambdaQueryWrapper<WarrantyRule>()
                        .eq(WarrantyRule::getRuleCode, sourceRule.getRuleCode())
                        .orderByDesc(WarrantyRule::getVersionNo)
                        .last("LIMIT 1")
        );
        int nextVersionNo = existingList.isEmpty() ? sourceRule.getVersionNo() + 1 : existingList.getFirst().getVersionNo() + 1;

        // 派生新草稿主表
        WarrantyRule newRule = new WarrantyRule();
        newRule.setRuleCode(sourceRule.getRuleCode());
        newRule.setVersionNo(nextVersionNo);
        newRule.setBrandName(sourceRule.getBrandName());
        newRule.setCategoryCode(sourceRule.getCategoryCode());
        newRule.setApplicableModels(sourceRule.getApplicableModels() != null ? new ArrayList<>(sourceRule.getApplicableModels()) : new ArrayList<>());
        newRule.setApplicableChannels(sourceRule.getApplicableChannels() != null ? new ArrayList<>(sourceRule.getApplicableChannels()) : new ArrayList<>());
        newRule.setAuthorityLevel(sourceRule.getAuthorityLevel());
        newRule.setEffectiveStartDate(newStartDate);
        newRule.setEffectiveEndDate(null);
        newRule.setStartDatePriority(sourceRule.getStartDatePriority() != null ? new ArrayList<>(sourceRule.getStartDatePriority()) : new ArrayList<>());
        newRule.setFulfillmentMode(sourceRule.getFulfillmentMode());
        newRule.setSourceUrl(sourceRule.getSourceUrl());
        newRule.setPolicySnapshotText(sourceRule.getPolicySnapshotText());
        newRule.setIsPublished(false);
        newRule.setPublishedAt(null);
        newRule.setRowVersion(0);

        warrantyRuleMapper.insert(newRule);

        // 复制两张子表
        List<WarrantyRuleComponent> components = warrantyRuleComponentMapper.selectList(
                new LambdaQueryWrapper<WarrantyRuleComponent>().eq(WarrantyRuleComponent::getRuleId, id));
        for (WarrantyRuleComponent c : components) {
            WarrantyRuleComponent nc = new WarrantyRuleComponent();
            nc.setRuleId(newRule.getId());
            nc.setComponentType(c.getComponentType());
            nc.setWarrantyMonths(c.getWarrantyMonths());
            warrantyRuleComponentMapper.insert(nc);
        }

        List<WarrantyRuleExclusion> exclusions = warrantyRuleExclusionMapper.selectList(
                new LambdaQueryWrapper<WarrantyRuleExclusion>().eq(WarrantyRuleExclusion::getRuleId, id));
        for (WarrantyRuleExclusion e : exclusions) {
            WarrantyRuleExclusion ne = new WarrantyRuleExclusion();
            ne.setRuleId(newRule.getId());
            ne.setExclusionCode(e.getExclusionCode());
            ne.setExclusionLabel(e.getExclusionLabel());
            warrantyRuleExclusionMapper.insert(ne);
        }

        log.info("管理员 {} 由规则 {}#v{} 派生新版本草稿 {}#v{}",
                userId, sourceRule.getRuleCode(), sourceRule.getVersionNo(), newRule.getRuleCode(), newRule.getVersionNo());
        return newRule.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteDraft(Long id, Long userId) {
        WarrantyRule rule = requireRule(id);

        // 仅从未发布过的草稿可删（published_at IS NULL）
        if (rule.getPublishedAt() != null) {
            throw new BusinessException(ErrorCode.ADMIN_RULE_NOT_DRAFT, "只有从未发布过的草稿可以删除");
        }

        // 同一事务内先删两张子表再删主表
        warrantyRuleComponentMapper.delete(new LambdaQueryWrapper<WarrantyRuleComponent>()
                .eq(WarrantyRuleComponent::getRuleId, id));
        warrantyRuleExclusionMapper.delete(new LambdaQueryWrapper<WarrantyRuleExclusion>()
                .eq(WarrantyRuleExclusion::getRuleId, id));
        warrantyRuleMapper.deleteById(id);

        log.info("管理员 {} 物理删除规则草稿 {}#v{}", userId, rule.getRuleCode(), rule.getVersionNo());
    }

    private WarrantyRule requireRule(Long id) {
        ThrowUtils.throwIf(id == null, ErrorCode.WARRANTY_RULE_NOT_FOUND);
        WarrantyRule rule = warrantyRuleMapper.selectById(id);
        if (rule == null) {
            throw new BusinessException(ErrorCode.WARRANTY_RULE_NOT_FOUND);
        }
        return rule;
    }

    private void validateRuleRequest(AdminRuleSaveRequest req) {
        if (!AuthorityLevel.isValid(req.getAuthorityLevel())) {
            throw new BusinessException(ErrorCode.PARAMETER_ERROR, "权威等级必须在 1 至 4 之间");
        }
        if (req.getEffectiveEndDate() != null && req.getEffectiveEndDate().isBefore(req.getEffectiveStartDate())) {
            throw new BusinessException(ErrorCode.PARAMETER_ERROR, "政策失效日期不能早于生效起始日期");
        }
        if (req.getFulfillmentMode() != null && !isValidFulfillmentMode(req.getFulfillmentMode())) {
            throw new BusinessException(ErrorCode.PARAMETER_ERROR, "履约方式不合法");
        }

        // 渠道合法性
        if (req.getApplicableChannels() != null) {
            for (String ch : req.getApplicableChannels()) {
                if (StrUtil.isNotBlank(ch) && !isValidPurchaseChannel(ch.trim())) {
                    throw new BusinessException(ErrorCode.PARAMETER_ERROR, "适用渠道包含非法取值: " + ch);
                }
            }
        }

        // 起算日优先级：非空、合法、去重
        List<String> priority = sanitizeList(req.getStartDatePriority());
        if (priority.isEmpty()) {
            throw new BusinessException(ErrorCode.PARAMETER_ERROR, "至少选择一个起算日优先级");
        }
        Set<String> prioritySet = new HashSet<>();
        for (String p : priority) {
            if (!isValidStartDateSource(p)) {
                throw new BusinessException(ErrorCode.PARAMETER_ERROR, "起算日优先级包含非法类型: " + p);
            }
            if (!prioritySet.add(p)) {
                throw new BusinessException(ErrorCode.PARAMETER_ERROR, "起算日优先级不能重复: " + p);
            }
        }

        // 部件类型去重与合法性
        if (req.getComponents() != null) {
            Set<String> compTypes = new HashSet<>();
            for (RuleComponentSaveDTO c : req.getComponents()) {
                if (!isValidComponentType(c.getComponentType())) {
                    throw new BusinessException(ErrorCode.PARAMETER_ERROR, "部件类型不合法: " + c.getComponentType());
                }
                if (!compTypes.add(c.getComponentType())) {
                    throw new BusinessException(ErrorCode.PARAMETER_ERROR, "部件类型不能重复: " + c.getComponentType());
                }
            }
        }

        // 排除条件编码去重与格式
        if (req.getExclusions() != null) {
            Set<String> exclusionCodes = new HashSet<>();
            for (RuleExclusionSaveDTO e : req.getExclusions()) {
                String code = e.getExclusionCode().trim();
                if (!exclusionCodes.add(code)) {
                    throw new BusinessException(ErrorCode.PARAMETER_ERROR, "排除条件编码不能重复: " + code);
                }
            }
        }
    }

    /**
     * 校验发布三项规则（RULES.md §5.5）。
     */
    private void executePublishChecks(WarrantyRule rule) {
        // 1. source_url 非空且以 http:// 或 https:// 开头
        if (StrUtil.isBlank(rule.getSourceUrl())
                || (!rule.getSourceUrl().startsWith("http://") && !rule.getSourceUrl().startsWith("https://"))) {
            throw new BusinessException(ErrorCode.ADMIN_RULE_PUBLISH_INVALID, "政策来源链接缺失或格式不合法，必须以 http:// 或 https:// 开头");
        }

        // 2. 同 rule_code：若存在上一版本，上一版本 effective_end_date 必须非空（已收口），且本版 effective_start_date 严格晚于上一版 effective_start_date
        List<WarrantyRule> earlierVersions = warrantyRuleMapper.selectList(
                new LambdaQueryWrapper<WarrantyRule>()
                        .eq(WarrantyRule::getRuleCode, rule.getRuleCode())
                        .lt(WarrantyRule::getVersionNo, rule.getVersionNo())
                        .orderByDesc(WarrantyRule::getVersionNo)
        );
        if (!earlierVersions.isEmpty()) {
            WarrantyRule prevRule = earlierVersions.getFirst();
            if (prevRule.getEffectiveEndDate() == null) {
                throw new BusinessException(ErrorCode.ADMIN_RULE_PUBLISH_INVALID,
                        "上一版本(" + prevRule.getRuleCode() + "#v" + prevRule.getVersionNo() + ")生效区间尚未收口");
            }
            if (!rule.getEffectiveStartDate().isAfter(prevRule.getEffectiveStartDate())) {
                throw new BusinessException(ErrorCode.ADMIN_RULE_PUBLISH_INVALID,
                        "本版本生效起始日必须晚于上一版本(" + prevRule.getRuleCode() + "#v" + prevRule.getVersionNo() + ")生效起始日");
            }
        }

        // 3. 同 brand_name + category_code + authority_level 的其它已发布规则，生效区间不得重叠
        List<WarrantyRule> otherPublished = warrantyRuleMapper.selectList(
                new LambdaQueryWrapper<WarrantyRule>()
                        .eq(WarrantyRule::getBrandName, rule.getBrandName())
                        .eq(WarrantyRule::getCategoryCode, rule.getCategoryCode())
                        .eq(WarrantyRule::getAuthorityLevel, rule.getAuthorityLevel())
                        .eq(WarrantyRule::getIsPublished, true)
                        .ne(WarrantyRule::getId, rule.getId())
        );

        LocalDate startA = rule.getEffectiveStartDate();
        LocalDate endA = rule.getEffectiveEndDate() != null ? rule.getEffectiveEndDate() : LocalDate.MAX;

        for (WarrantyRule other : otherPublished) {
            LocalDate startB = other.getEffectiveStartDate();
            LocalDate endB = other.getEffectiveEndDate() != null ? other.getEffectiveEndDate() : LocalDate.MAX;

            // 区间重叠判断：NOT (endA < startB OR endB < startA)
            if (!endA.isBefore(startB) && !endB.isBefore(startA)) {
                String otherEndDesc = other.getEffectiveEndDate() != null ? other.getEffectiveEndDate().toString() : "长期有效";
                throw new BusinessException(ErrorCode.ADMIN_RULE_PUBLISH_INVALID,
                        "与已发布规则 " + other.getRuleCode() + "#v" + other.getVersionNo()
                                + " 生效区间 [" + other.getEffectiveStartDate() + " ~ " + otherEndDesc + "] 存在重叠");
            }
        }
    }

    private void saveComponentsAndExclusions(Long ruleId, List<RuleComponentSaveDTO> components, List<RuleExclusionSaveDTO> exclusions) {
        if (components != null) {
            for (RuleComponentSaveDTO c : components) {
                WarrantyRuleComponent comp = new WarrantyRuleComponent();
                comp.setRuleId(ruleId);
                comp.setComponentType(c.getComponentType().trim());
                comp.setWarrantyMonths(c.getWarrantyMonths());
                warrantyRuleComponentMapper.insert(comp);
            }
        }
        if (exclusions != null) {
            for (RuleExclusionSaveDTO e : exclusions) {
                WarrantyRuleExclusion exc = new WarrantyRuleExclusion();
                exc.setRuleId(ruleId);
                exc.setExclusionCode(e.getExclusionCode().trim());
                exc.setExclusionLabel(e.getExclusionLabel().trim());
                warrantyRuleExclusionMapper.insert(exc);
            }
        }
    }

    private List<String> sanitizeList(List<String> input) {
        if (input == null) return new ArrayList<>();
        return input.stream()
                .filter(StrUtil::isNotBlank)
                .map(String::trim)
                .distinct()
                .collect(Collectors.toList());
    }

    private boolean isValidComponentType(String type) {
        try {
            ComponentType.valueOf(type);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isValidPurchaseChannel(String channel) {
        try {
            PurchaseChannel.valueOf(channel);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isValidFulfillmentMode(String mode) {
        try {
            FulfillmentMode.valueOf(mode);
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    private boolean isValidStartDateSource(String src) {
        try {
            StartDateSource.valueOf(src);
            return true;
        } catch (Exception e) {
            return false;
        }
    }
}
