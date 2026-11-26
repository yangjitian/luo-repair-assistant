package com.yudi.backend.service.impl;

import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.dto.AdminRecallSaveRequest;
import com.yudi.backend.entity.ModelRecallProgram;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.mapper.ModelRecallProgramMapper;
import com.yudi.backend.service.AdminRecallService;
import com.yudi.backend.util.BrandNormalizeUtils;
import com.yudi.backend.util.TimeUtils;
import com.yudi.backend.vo.RecallProgramVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;

@Service
@RequiredArgsConstructor
public class AdminRecallServiceImpl implements AdminRecallService {

    private final ModelRecallProgramMapper modelRecallProgramMapper;

    @Override
    public List<RecallProgramVO> listRecalls(String brand, String faultComponent, Boolean enabled, String keyword) {
        LambdaQueryWrapper<ModelRecallProgram> qw = new LambdaQueryWrapper<>();
        if (StrUtil.isNotBlank(brand)) {
            qw.eq(ModelRecallProgram::getBrand, BrandNormalizeUtils.toCanonicalBrand(brand));
        }
        if (StrUtil.isNotBlank(faultComponent)) {
            qw.eq(ModelRecallProgram::getFaultComponent, faultComponent.trim().toUpperCase());
        }
        if (enabled != null) {
            qw.eq(ModelRecallProgram::getEnabled, enabled);
        }
        qw.orderByDesc(ModelRecallProgram::getUpdatedAt).orderByDesc(ModelRecallProgram::getId);

        List<ModelRecallProgram> list = modelRecallProgramMapper.selectList(qw);
        if (list == null) {
            return Collections.emptyList();
        }
        String kw = StrUtil.isNotBlank(keyword) ? keyword.trim().toLowerCase() : null;
        return list.stream()
                .map(this::toVO)
                .filter(vo -> {
                    if (kw == null) return true;
                    boolean matchName = vo.getProgramName() != null && vo.getProgramName().toLowerCase().contains(kw);
                    boolean matchModels = vo.getApplicableModels() != null && vo.getApplicableModels().stream().anyMatch(m -> m.toLowerCase().contains(kw));
                    boolean matchKw = vo.getSymptomKeywords() != null && vo.getSymptomKeywords().stream().anyMatch(k -> k.toLowerCase().contains(kw));
                    return matchName || matchModels || matchKw;
                })
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createRecall(AdminRecallSaveRequest req, Long operatorId) {
        validateRecall(req);
        ModelRecallProgram entity = new ModelRecallProgram();
        applyFields(entity, req, operatorId);
        entity.setCreatedAt(TimeUtils.now());
        modelRecallProgramMapper.insert(entity);
        return entity.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateRecall(Long id, AdminRecallSaveRequest req, Long operatorId) {
        ModelRecallProgram entity = modelRecallProgramMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "召回计划不存在");
        }
        validateRecall(req);
        applyFields(entity, req, operatorId);
        modelRecallProgramMapper.updateById(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void toggleEnabled(Long id, boolean enabled, Long operatorId) {
        ModelRecallProgram entity = modelRecallProgramMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "召回计划不存在");
        }
        entity.setEnabled(enabled);
        entity.setUpdatedBy(operatorId);
        entity.setUpdatedAt(TimeUtils.now());
        modelRecallProgramMapper.updateById(entity);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteRecall(Long id, Long operatorId) {
        ModelRecallProgram entity = modelRecallProgramMapper.selectById(id);
        if (entity == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "召回计划不存在");
        }
        modelRecallProgramMapper.deleteById(id);
    }

    private void validateRecall(AdminRecallSaveRequest req) {
        if (req == null) {
            throw new BusinessException(ErrorCode.PARAMETER_NULL);
        }
        AdminBrandServiceImpl.validateOptionalHttpUrl(req.getAnnouncementUrl(), "官方公告链接");
        if (req.getEffectiveStartDate() != null && req.getEffectiveEndDate() != null
                && req.getEffectiveEndDate().isBefore(req.getEffectiveStartDate())) {
            throw new BusinessException(ErrorCode.PARAMETER_INVALID, "截止日期不能早于生效起始日");
        }
    }

    private void applyFields(ModelRecallProgram entity, AdminRecallSaveRequest req, Long operatorId) {
        List<String> models = req.getApplicableModels() != null
                ? req.getApplicableModels().stream().filter(StrUtil::isNotBlank).map(String::trim).distinct().toList()
                : Collections.emptyList();
        List<String> keywords = req.getSymptomKeywords() != null
                ? req.getSymptomKeywords().stream().filter(StrUtil::isNotBlank).map(String::trim).distinct().toList()
                : Collections.emptyList();

        entity.setBrand(BrandNormalizeUtils.toCanonicalBrand(req.getBrand()));
        entity.setProgramName(req.getProgramName().trim());
        entity.setApplicableModels(models);
        // 同步填充兼容字段，保证历史字段与新数组双口径一致
        entity.setModelId(models.size() == 1 && models.get(0).contains("_") ? models.get(0) : null);
        entity.setModelPattern(!models.isEmpty() ? String.join("|", models) : "*");
        entity.setFaultComponent(req.getFaultComponent().trim().toUpperCase());
        entity.setSymptomKeywords(keywords);
        entity.setFaultPattern(!keywords.isEmpty() ? String.join("|", keywords) : "");
        entity.setFreeUntilDays(req.getFreeUntilDays());
        entity.setClaimCondition(StrUtil.isBlank(req.getClaimCondition()) ? null : req.getClaimCondition().trim());
        entity.setSourceUrl(StrUtil.isBlank(req.getAnnouncementUrl()) ? null : req.getAnnouncementUrl().trim());
        entity.setEffectiveStartDate(req.getEffectiveStartDate());
        entity.setEffectiveEndDate(req.getEffectiveEndDate());
        entity.setEnabled(req.getEnabled() != null ? req.getEnabled() : Boolean.TRUE);
        entity.setUpdatedBy(operatorId);
        entity.setUpdatedAt(TimeUtils.now());
    }

    private RecallProgramVO toVO(ModelRecallProgram p) {
        List<String> models = p.getApplicableModels() != null && !p.getApplicableModels().isEmpty()
                ? p.getApplicableModels()
                : (StrUtil.isNotBlank(p.getModelId()) ? List.of(p.getModelId())
                : (StrUtil.isNotBlank(p.getModelPattern()) ? Arrays.stream(p.getModelPattern().split("\\|")).filter(StrUtil::isNotBlank).toList() : Collections.emptyList()));

        List<String> keywords = p.getSymptomKeywords() != null && !p.getSymptomKeywords().isEmpty()
                ? p.getSymptomKeywords()
                : (StrUtil.isNotBlank(p.getFaultPattern()) ? Arrays.stream(p.getFaultPattern().split("\\|")).filter(StrUtil::isNotBlank).toList() : Collections.emptyList());

        return RecallProgramVO.builder()
                .id(p.getId())
                .programName(p.getProgramName())
                .brand(p.getBrand())
                .modelId(p.getModelId())
                .modelPattern(p.getModelPattern())
                .applicableModels(models)
                .faultComponent(p.getFaultComponent())
                .faultPattern(p.getFaultPattern())
                .symptomKeywords(keywords)
                .freeUntilDays(p.getFreeUntilDays())
                .claimCondition(p.getClaimCondition())
                .announcementUrl(p.getSourceUrl())
                .effectiveStartDate(p.getEffectiveStartDate())
                .effectiveEndDate(p.getEffectiveEndDate())
                .enabled(p.getEnabled())
                .updatedBy(p.getUpdatedBy())
                .updatedAt(p.getUpdatedAt())
                .build();
    }
}
