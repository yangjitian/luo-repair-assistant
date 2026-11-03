package com.yudi.backend.service;

import com.yudi.backend.dto.ComponentCreateRequest;
import com.yudi.backend.dto.ComponentUpdateRequest;
import com.yudi.backend.vo.ComponentVO;

import java.util.List;

/**
 * 资产核心部件服务接口。
 */
public interface AssetComponentService {

    /**
     * 查询某档案下的所有部件。
     */
    List<ComponentVO> listComponents(Long assetId, Long userId);

    /**
     * 为档案添加核心部件。
     */
    Long createComponent(Long assetId, ComponentCreateRequest request, Long userId);

    /**
     * 修改部件信息。
     */
    void updateComponent(Long assetId, Long componentId, ComponentUpdateRequest request, Long userId);

    /**
     * 删除指定部件。
     */
    void deleteComponent(Long assetId, Long componentId, Long userId);
}
