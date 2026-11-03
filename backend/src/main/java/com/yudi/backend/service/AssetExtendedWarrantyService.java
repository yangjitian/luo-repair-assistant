package com.yudi.backend.service;

import com.yudi.backend.dto.ExtendedWarrantyCreateRequest;
import com.yudi.backend.dto.ExtendedWarrantyUpdateRequest;
import com.yudi.backend.vo.ExtendedWarrantyVO;

import java.util.List;

/**
 * 资产延保记录服务接口。
 */
public interface AssetExtendedWarrantyService {

    /**
     * 查询某档案下的所有延保记录。
     */
    List<ExtendedWarrantyVO> listExtendedWarranties(Long assetId, Long userId);

    /**
     * 为档案添加延保记录。
     */
    Long createExtendedWarranty(Long assetId, ExtendedWarrantyCreateRequest request, Long userId);

    /**
     * 修改延保记录。
     */
    void updateExtendedWarranty(Long assetId, Long warrantyId, ExtendedWarrantyUpdateRequest request, Long userId);

    /**
     * 删除延保记录。
     */
    void deleteExtendedWarranty(Long assetId, Long warrantyId, Long userId);
}
