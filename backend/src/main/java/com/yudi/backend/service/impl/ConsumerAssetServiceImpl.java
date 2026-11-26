package com.yudi.backend.service.impl;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.yudi.backend.common.ErrorCode;
import com.yudi.backend.dto.AssetCreateRequest;
import com.yudi.backend.dto.AssetQueryRequest;
import com.yudi.backend.dto.AssetUpdateRequest;
import com.yudi.backend.entity.AssetComponent;
import com.yudi.backend.entity.AssetExtendedWarranty;
import com.yudi.backend.entity.ConsumerAsset;
import com.yudi.backend.entity.SysUser;
import com.yudi.backend.enums.ServiceStatus;
import com.yudi.backend.enums.UserStatus;
import com.yudi.backend.exception.BusinessException;
import com.yudi.backend.exception.ThrowUtils;
import com.yudi.backend.mapper.AssetComponentMapper;
import com.yudi.backend.mapper.AssetExtendedWarrantyMapper;
import com.yudi.backend.mapper.ConsumerAssetMapper;
import com.yudi.backend.mapper.SysUserMapper;
import com.yudi.backend.service.ConsumerAssetService;
import com.yudi.backend.util.TimeUtils;
import com.yudi.backend.vo.AssetDetailVO;
import com.yudi.backend.vo.AssetStatsVO;
import com.yudi.backend.vo.AssetVO;
import com.yudi.backend.vo.ComponentVO;
import com.yudi.backend.vo.ExtendedWarrantyVO;
import com.yudi.backend.vo.PageVO;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 消费品档案服务实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class ConsumerAssetServiceImpl implements ConsumerAssetService {

    private final ConsumerAssetMapper consumerAssetMapper;
    private final SysUserMapper sysUserMapper;
    private final AssetComponentMapper assetComponentMapper;
    private final AssetExtendedWarrantyMapper assetExtendedWarrantyMapper;

    @Override
    public PageVO<AssetVO> pageAssets(AssetQueryRequest request, Long userId) {
        LambdaQueryWrapper<ConsumerAsset> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(ConsumerAsset::getUserId, userId);

        if (StrUtil.isNotBlank(request.getKeyword())) {
            String kw = request.getKeyword().trim();
            wrapper.and(w -> w.like(ConsumerAsset::getBrandName, kw)
                    .or().like(ConsumerAsset::getSeriesName, kw)
                    .or().like(ConsumerAsset::getModelExact, kw));
        }
        if (StrUtil.isNotBlank(request.getCategoryCode())) {
            wrapper.eq(ConsumerAsset::getCategoryCode, request.getCategoryCode().trim());
        }
        if (StrUtil.isNotBlank(request.getServiceStatus())) {
            wrapper.eq(ConsumerAsset::getServiceStatus, request.getServiceStatus().trim());
        }

        Long total = consumerAssetMapper.selectCount(wrapper);
        long page = request.getPage() > 0 ? request.getPage() : 1L;
        long size = request.getSize() > 0 ? request.getSize() : 10L;

        if (total == null || total == 0L) {
            return new PageVO<>(Collections.emptyList(), 0L, page, size);
        }

        wrapper.orderByDesc(ConsumerAsset::getId);
        long offset = (page - 1) * size;
        wrapper.last("LIMIT " + size + " OFFSET " + offset);
        List<ConsumerAsset> records = consumerAssetMapper.selectList(wrapper);

        List<Long> assetIds = records.stream().map(ConsumerAsset::getId).toList();
        Map<Long, Long> componentCountMap = assetComponentMapper.selectList(
                new LambdaQueryWrapper<AssetComponent>().in(AssetComponent::getAssetId, assetIds)
        ).stream().collect(Collectors.groupingBy(AssetComponent::getAssetId, Collectors.counting()));

        List<AssetVO> voList = records.stream().map(asset -> {
            AssetVO vo = BeanUtil.copyProperties(asset, AssetVO.class);
            vo.setComponentCount(componentCountMap.getOrDefault(asset.getId(), 0L).intValue());
            return vo;
        }).toList();

        return new PageVO<>(voList, total, page, size);
    }

    @Override
    public AssetStatsVO getStats(Long userId) {
        long total = countByStatus(userId, null);
        long normal = countByStatus(userId, ServiceStatus.NORMAL.name());
        long faulty = countByStatus(userId, ServiceStatus.FAULTY.name());
        long inquiring = countByStatus(userId, ServiceStatus.INQUIRING.name());
        long sold = countByStatus(userId, ServiceStatus.SOLD.name());
        long scrapped = countByStatus(userId, ServiceStatus.SCRAPPED.name());

        return AssetStatsVO.builder()
                .total(total)
                .normal(normal)
                .faulty(faulty)
                .inquiring(inquiring)
                .sold(sold)
                .scrapped(scrapped)
                .build();
    }

    private long countByStatus(Long userId, String status) {
        LambdaQueryWrapper<ConsumerAsset> wrapper = new LambdaQueryWrapper<ConsumerAsset>()
                .eq(ConsumerAsset::getUserId, userId);
        if (StrUtil.isNotBlank(status)) {
            wrapper.eq(ConsumerAsset::getServiceStatus, status);
        }
        Long count = consumerAssetMapper.selectCount(wrapper);
        return count != null ? count : 0L;
    }

    @Override
    public AssetDetailVO getAssetDetail(Long id, Long userId) {
        ConsumerAsset asset = requireOwnedAsset(id, userId);
        AssetDetailVO detailVO = BeanUtil.copyProperties(asset, AssetDetailVO.class);

        List<AssetComponent> components = assetComponentMapper.selectList(
                new LambdaQueryWrapper<AssetComponent>()
                        .eq(AssetComponent::getAssetId, id)
                        .orderByAsc(AssetComponent::getId)
        );
        List<ComponentVO> componentVOs = components.stream()
                .map(c -> BeanUtil.copyProperties(c, ComponentVO.class))
                .toList();
        detailVO.setComponents(componentVOs);
        detailVO.setComponentCount(componentVOs.size());

        List<AssetExtendedWarranty> warranties = assetExtendedWarrantyMapper.selectList(
                new LambdaQueryWrapper<AssetExtendedWarranty>()
                        .eq(AssetExtendedWarranty::getAssetId, id)
                        .orderByAsc(AssetExtendedWarranty::getId)
        );
        List<ExtendedWarrantyVO> warrantyVOs = warranties.stream()
                .map(w -> BeanUtil.copyProperties(w, ExtendedWarrantyVO.class))
                .toList();
        detailVO.setExtendedWarranties(warrantyVOs);

        return detailVO;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Long createAsset(AssetCreateRequest request, Long userId) {
        SysUser user = sysUserMapper.selectById(userId);
        ThrowUtils.throwIf(user == null || !UserStatus.ACTIVE.name().equals(user.getStatus()), ErrorCode.NOT_LOGIN);

        validateDatesAndAmounts(
                request.getPurchaseDate(),
                request.getReceiveDate(),
                request.getInvoiceDate(),
                request.getActivationDate(),
                request.getPaidAmount(),
                request.getCurrentRefPrice(),
                request.getProofType()
        );

        ConsumerAsset asset = BeanUtil.copyProperties(request, ConsumerAsset.class);
        asset.setUserId(userId);
        if (asset.getUnauthorizedRepair() == null) {
            asset.setUnauthorizedRepair(false);
        }
        if (StrUtil.isBlank(asset.getServiceStatus())) {
            asset.setServiceStatus(ServiceStatus.NORMAL.name());
        }

        consumerAssetMapper.insert(asset);
        return asset.getId();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void updateAsset(Long id, AssetUpdateRequest request, Long userId) {
        ConsumerAsset asset = requireOwnedAsset(id, userId);

        validateDatesAndAmounts(
                request.getPurchaseDate(),
                request.getReceiveDate(),
                request.getInvoiceDate(),
                request.getActivationDate(),
                request.getPaidAmount(),
                request.getCurrentRefPrice(),
                request.getProofType()
        );

        asset.setCategoryCode(request.getCategoryCode().trim());
        asset.setBrandName(request.getBrandName().trim());
        asset.setSubBrand(StrUtil.trimToNull(request.getSubBrand()));
        asset.setModelId(StrUtil.trimToNull(request.getModelId()));
        asset.setSeriesName(StrUtil.trimToNull(request.getSeriesName()));
        asset.setModelExact(StrUtil.trimToNull(request.getModelExact()));
        asset.setSerialNoMask(StrUtil.trimToNull(request.getSerialNoMask()));
        asset.setPurchaseChannel(StrUtil.trimToNull(request.getPurchaseChannel()));
        asset.setPurchaseDate(request.getPurchaseDate());
        asset.setReceiveDate(request.getReceiveDate());
        asset.setInvoiceDate(request.getInvoiceDate());
        asset.setActivationDate(request.getActivationDate());
        if (request.getUnauthorizedRepair() != null) {
            asset.setUnauthorizedRepair(request.getUnauthorizedRepair());
        }
        if (StrUtil.isNotBlank(request.getSalesRegion())) {
            asset.setSalesRegion(request.getSalesRegion().trim());
        }
        if (StrUtil.isNotBlank(request.getProofType())) {
            asset.setProofType(request.getProofType().trim());
        }
        if (StrUtil.isNotBlank(request.getSourceType())) {
            asset.setSourceType(request.getSourceType().trim());
        }
        asset.setProofRef(StrUtil.trimToNull(request.getProofRef()));
        asset.setPaidAmount(request.getPaidAmount());
        asset.setCurrentRefPrice(request.getCurrentRefPrice());
        if (StrUtil.isNotBlank(request.getServiceStatus())) {
            asset.setServiceStatus(request.getServiceStatus().trim());
        }
        asset.setRemark(StrUtil.trimToNull(request.getRemark()));

        consumerAssetMapper.updateById(asset);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteAsset(Long id, Long userId) {
        ConsumerAsset asset = requireOwnedAsset(id, userId);
        consumerAssetMapper.deleteById(asset.getId());
    }

    @Override
    public ConsumerAsset requireOwnedAsset(Long assetId, Long userId) {
        ThrowUtils.throwIf(assetId == null, ErrorCode.ASSET_NOT_FOUND);
        ConsumerAsset asset = consumerAssetMapper.selectById(assetId);
        if (asset == null || !asset.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.ASSET_NOT_FOUND);
        }
        return asset;
    }

    @Override
    public ConsumerAsset requireOwnedAssetIncludingDeleted(Long assetId, Long userId) {
        ThrowUtils.throwIf(assetId == null, ErrorCode.ASSET_NOT_FOUND);
        ConsumerAsset asset = consumerAssetMapper.selectByIdWithDeleted(assetId);
        if (asset == null || !asset.getUserId().equals(userId)) {
            throw new BusinessException(ErrorCode.ASSET_NOT_FOUND);
        }
        return asset;
    }

    private void validateDatesAndAmounts(
            LocalDate purchaseDate,
            LocalDate receiveDate,
            LocalDate invoiceDate,
            LocalDate activationDate,
            BigDecimal paidAmount,
            BigDecimal currentRefPrice,
            String proofType
    ) {
        boolean noProof = "NONE".equalsIgnoreCase(proofType);
        if (!noProof && purchaseDate == null && receiveDate == null && invoiceDate == null && activationDate == null) {
            throw new BusinessException(ErrorCode.PARAMETER_ERROR, "购买 / 签收 / 开票 / 激活日期至少填写一个，或选择无凭证");
        }
        if (purchaseDate != null && receiveDate != null && receiveDate.isBefore(purchaseDate)) {
            throw new BusinessException(ErrorCode.PARAMETER_ERROR, "签收日期不能早于购买日期");
        }
        if (activationDate != null && activationDate.isAfter(TimeUtils.today())) {
            throw new BusinessException(ErrorCode.PARAMETER_ERROR, "设备激活日不能晚于今天");
        }
        if (paidAmount != null && paidAmount.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCode.PARAMETER_ERROR, "实付金额不能为负数");
        }
        if (currentRefPrice != null && currentRefPrice.compareTo(BigDecimal.ZERO) < 0) {
            throw new BusinessException(ErrorCode.PARAMETER_ERROR, "新品参考价不能为负数");
        }
    }
}
