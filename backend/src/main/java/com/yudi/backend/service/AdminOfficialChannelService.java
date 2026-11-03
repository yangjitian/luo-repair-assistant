package com.yudi.backend.service;

import com.yudi.backend.dto.AdminChannelQueryRequest;
import com.yudi.backend.dto.AdminChannelSaveRequest;
import com.yudi.backend.vo.AdminChannelDetailVO;
import com.yudi.backend.vo.AdminChannelVO;
import com.yudi.backend.vo.PageVO;

/**
 * 官方渠道及保外价目管理服务接口。
 */
public interface AdminOfficialChannelService {

    /**
     * 分页查询官方渠道列表。
     */
    PageVO<AdminChannelVO> pageChannels(AdminChannelQueryRequest req);

    /**
     * 查询渠道详情（含保外价目列表）。
     */
    AdminChannelDetailVO getChannelDetail(Long id);

    /**
     * 新建渠道与价目。
     */
    Long createChannel(AdminChannelSaveRequest req, Long userId);

    /**
     * 编辑渠道与全量替换价目。
     */
    void updateChannel(Long id, AdminChannelSaveRequest req, Long userId);

    /**
     * 物理删除渠道（同事务先删价目）。
     */
    void deleteChannel(Long id, Long userId);
}
