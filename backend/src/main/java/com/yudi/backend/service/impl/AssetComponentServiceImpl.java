package com.yudi.backend.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.dto.ComponentCreateRequest;
import com.yudi.backend.dto.ComponentUpdateRequest;
import com.yudi.backend.entity.AssetComponent;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.exception.ThrowUtils;
import com.yudi.backend.mapper.AssetComponentMapper;
import com.yudi.backend.service.AssetComponentService;
import com.yudi.backend.service.ConsumerAssetService;
import com.yudi.backend.vo.ComponentVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * 资产核心部件服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AssetComponentServiceImpl implements AssetComponentService {

    private final AssetComponentMapper assetComponentMapper;
    private final ConsumerAssetService consumerAssetService;

    @Override
    public List<ComponentVO> listComponents(Long assetId, Long userId) {
        consumerAssetService.requireOwnedAsset(assetId, userId);
        List<AssetComponent> list = assetComponentMapper.selectList(
                new LambdaQueryWrapper<AssetComponent>()
                        .eq(AssetComponent::getAssetId, assetId)
                        .orderByAsc(AssetComponent::getId)
        );
        return list.stream()
                .map(c -> BeanUtil.copyProperties(c, ComponentVO.class))
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createComponent(Long assetId, ComponentCreateRequest request, Long userId) {
        consumerAssetService.requireOwnedAsset(assetId, userId);
        validateWarranty(request.getWarrantyMonths(), request.getCustomExpiryDate());

        String type = request.getComponentType().trim();
        String name = request.getComponentName().trim();

        // 友好查重：避免数据库唯一约束抛 500
        Long count = assetComponentMapper.selectCount(new LambdaQueryWrapper<AssetComponent>()
                .eq(AssetComponent::getAssetId, assetId)
                .eq(AssetComponent::getComponentType, type)
                .eq(AssetComponent::getComponentName, name));
        if (count != null && count > 0) {
            throw new BusinessException(ErrorCode.COMPONENT_DUPLICATE, "该商品下已存在相同类型的同名部件");
        }

        AssetComponent component = BeanUtil.copyProperties(request, AssetComponent.class);
        component.setAssetId(assetId);
        component.setComponentType(type);
        component.setComponentName(name);
        component.setSpecNote(StrUtil.trimToNull(request.getSpecNote()));

        assetComponentMapper.insert(component);
        return component.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateComponent(Long assetId, Long componentId, ComponentUpdateRequest request, Long userId) {
        consumerAssetService.requireOwnedAsset(assetId, userId);
        AssetComponent component = requireOwnedComponent(assetId, componentId);
        validateWarranty(request.getWarrantyMonths(), request.getCustomExpiryDate());

        String type = request.getComponentType().trim();
        String name = request.getComponentName().trim();

        Long count = assetComponentMapper.selectCount(new LambdaQueryWrapper<AssetComponent>()
                .eq(AssetComponent::getAssetId, assetId)
                .eq(AssetComponent::getComponentType, type)
                .eq(AssetComponent::getComponentName, name)
                .ne(AssetComponent::getId, componentId));
        if (count != null && count > 0) {
            throw new BusinessException(ErrorCode.COMPONENT_DUPLICATE, "该商品下已存在相同类型的同名部件");
        }

        component.setComponentType(type);
        component.setComponentName(name);
        component.setSpecNote(StrUtil.trimToNull(request.getSpecNote()));
        component.setWarrantyMonths(request.getWarrantyMonths());
        component.setCustomExpiryDate(request.getCustomExpiryDate());

        assetComponentMapper.updateById(component);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteComponent(Long assetId, Long componentId, Long userId) {
        consumerAssetService.requireOwnedAsset(assetId, userId);
        AssetComponent component = requireOwnedComponent(assetId, componentId);
        assetComponentMapper.deleteById(component.getId());
    }

    private AssetComponent requireOwnedComponent(Long assetId, Long componentId) {
        ThrowUtils.throwIf(componentId == null, ErrorCode.COMPONENT_NOT_FOUND);
        AssetComponent component = assetComponentMapper.selectById(componentId);
        if (component == null || !component.getAssetId().equals(assetId)) {
            throw new BusinessException(ErrorCode.COMPONENT_NOT_FOUND);
        }
        return component;
    }

    private void validateWarranty(Integer warrantyMonths, LocalDate customExpiryDate) {
        if (warrantyMonths != null && customExpiryDate != null) {
            throw new BusinessException(ErrorCode.PARAMETER_ERROR, "保修月数与指定到期日不能同时填写");
        }
        if (warrantyMonths != null && (warrantyMonths < 1 || warrantyMonths > 600)) {
            throw new BusinessException(ErrorCode.PARAMETER_ERROR, "保修月数必须在 1 至 600 之间");
        }
    }
}
