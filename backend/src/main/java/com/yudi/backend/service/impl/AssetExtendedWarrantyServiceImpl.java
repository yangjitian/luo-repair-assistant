package com.yudi.backend.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.dto.ExtendedWarrantyCreateRequest;
import com.yudi.backend.dto.ExtendedWarrantyUpdateRequest;
import com.yudi.backend.entity.AssetExtendedWarranty;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.exception.ThrowUtils;
import com.yudi.backend.mapper.AssetExtendedWarrantyMapper;
import com.yudi.backend.service.AssetExtendedWarrantyService;
import com.yudi.backend.service.ConsumerAssetService;
import com.yudi.backend.vo.ExtendedWarrantyVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 资产延保记录服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AssetExtendedWarrantyServiceImpl implements AssetExtendedWarrantyService {

    private final AssetExtendedWarrantyMapper assetExtendedWarrantyMapper;
    private final ConsumerAssetService consumerAssetService;

    @Override
    public List<ExtendedWarrantyVO> listExtendedWarranties(Long assetId, Long userId) {
        consumerAssetService.requireOwnedAsset(assetId, userId);
        List<AssetExtendedWarranty> list = assetExtendedWarrantyMapper.selectList(
                new LambdaQueryWrapper<AssetExtendedWarranty>()
                        .eq(AssetExtendedWarranty::getAssetId, assetId)
                        .orderByAsc(AssetExtendedWarranty::getId)
        );
        return list.stream()
                .map(w -> BeanUtil.copyProperties(w, ExtendedWarrantyVO.class))
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createExtendedWarranty(Long assetId, ExtendedWarrantyCreateRequest request, Long userId) {
        consumerAssetService.requireOwnedAsset(assetId, userId);
        validateRangeAndAmount(request.getStartDate(), request.getEndDate(), request.getAmount());

        AssetExtendedWarranty warranty = BeanUtil.copyProperties(request, AssetExtendedWarranty.class);
        warranty.setAssetId(assetId);
        warranty.setProvider(request.getProvider().trim());
        warranty.setPolicyNo(StrUtil.trimToNull(request.getPolicyNo()));
        if (StrUtil.isBlank(warranty.getWarrantyType())) {
            warranty.setWarrantyType("EXTENDED");
        }
        if (warranty.getDeductibleAmount() == null) {
            warranty.setDeductibleAmount(BigDecimal.ZERO);
        }
        if (warranty.getClaimLimitCount() == null) {
            warranty.setClaimLimitCount(1);
        }
        if (warranty.getClaimRemainingCount() == null) {
            warranty.setClaimRemainingCount(warranty.getClaimLimitCount());
        }
        if (StrUtil.isBlank(warranty.getCoverageScope())) {
            warranty.setCoverageScope("UNKNOWN");
        }
        warranty.setRemark(StrUtil.trimToNull(request.getRemark()));

        assetExtendedWarrantyMapper.insert(warranty);
        return warranty.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateExtendedWarranty(Long assetId, Long warrantyId, ExtendedWarrantyUpdateRequest request, Long userId) {
        consumerAssetService.requireOwnedAsset(assetId, userId);
        AssetExtendedWarranty warranty = requireOwnedWarranty(assetId, warrantyId);
        validateRangeAndAmount(request.getStartDate(), request.getEndDate(), request.getAmount());

        warranty.setProvider(request.getProvider().trim());
        warranty.setPolicyNo(StrUtil.trimToNull(request.getPolicyNo()));
        if (StrUtil.isNotBlank(request.getWarrantyType())) {
            warranty.setWarrantyType(request.getWarrantyType().trim());
        }
        if (request.getDeductibleAmount() != null) {
            warranty.setDeductibleAmount(request.getDeductibleAmount());
        }
        if (request.getClaimLimitCount() != null) {
            warranty.setClaimLimitCount(request.getClaimLimitCount());
        }
        if (request.getClaimRemainingCount() != null) {
            warranty.setClaimRemainingCount(request.getClaimRemainingCount());
        }
        if (StrUtil.isNotBlank(request.getCoverageScope())) {
            warranty.setCoverageScope(request.getCoverageScope().trim());
        }
        if (request.getCoveredComponents() != null) {
            warranty.setCoveredComponents(request.getCoveredComponents());
        }
        warranty.setStartDate(request.getStartDate());
        warranty.setEndDate(request.getEndDate());
        warranty.setAmount(request.getAmount());
        warranty.setRemark(StrUtil.trimToNull(request.getRemark()));

        assetExtendedWarrantyMapper.updateById(warranty);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteExtendedWarranty(Long assetId, Long warrantyId, Long userId) {
        consumerAssetService.requireOwnedAsset(assetId, userId);
        AssetExtendedWarranty warranty = requireOwnedWarranty(assetId, warrantyId);
        assetExtendedWarrantyMapper.deleteById(warranty.getId());
    }

    private AssetExtendedWarranty requireOwnedWarranty(Long assetId, Long warrantyId) {
        ThrowUtils.throwIf(warrantyId == null, ErrorCode.EXTENDED_WARRANTY_NOT_FOUND);
        AssetExtendedWarranty warranty = assetExtendedWarrantyMapper.selectById(warrantyId);
        if (warranty == null || !warranty.getAssetId().equals(assetId)) {
            throw new BusinessException(ErrorCode.EXTENDED_WARRANTY_NOT_FOUND);
        }
        return warranty;
    }

    private void validateRangeAndAmount(LocalDate startDate, LocalDate endDate, BigDecimal amount) {
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new BusinessException(ErrorCode.PARAMETER_ERROR, "延保到期日不能早于起算日");
        }
        if (amount != null && amount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCode.PARAMETER_ERROR, "延保金额不能为负数");
        }
    }
}
