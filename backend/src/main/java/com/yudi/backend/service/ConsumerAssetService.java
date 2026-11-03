package com.yudi.backend.service;

import com.yudi.backend.dto.AssetCreateRequest;
import com.yudi.backend.dto.AssetQueryRequest;
import com.yudi.backend.dto.AssetUpdateRequest;
import com.yudi.backend.entity.ConsumerAsset;
import com.yudi.backend.vo.AssetDetailVO;
import com.yudi.backend.vo.AssetStatsVO;
import com.yudi.backend.vo.AssetVO;
import com.yudi.backend.vo.PageVO;

/**
 * 消费品档案服务接口。
 */
public interface ConsumerAssetService {

    /**
     * 分页查询当前用户的档案列表。
     */
    PageVO<AssetVO> pageAssets(AssetQueryRequest request, Long userId);

    /**
     * 统计当前用户各服务状态的档案数量。
     */
    AssetStatsVO getStats(Long userId);

    /**
     * 查询档案详情（含核心部件与延保列表）。
     */
    AssetDetailVO getAssetDetail(Long id, Long userId);

    /**
     * 新建档案。
     */
    Long createAsset(AssetCreateRequest request, Long userId);

    /**
     * 编辑更新档案。
     */
    void updateAsset(Long id, AssetUpdateRequest request, Long userId);

    /**
     * 逻辑删除档案。
     */
    void deleteAsset(Long id, Long userId);

    /**
     * 校验档案存在且归属于当前用户（未逻辑删除）。
     */
    ConsumerAsset requireOwnedAsset(Long assetId, Long userId);

    /**
     * 校验档案存在且归属于当前用户（含已逻辑删除档案，用于历史核验记录回溯）。
     */
    ConsumerAsset requireOwnedAssetIncludingDeleted(Long assetId, Long userId);
}
