package com.yudi.backend.service;

import com.yudi.backend.dto.AdminAuditLogQueryRequest;
import com.yudi.backend.vo.AdminAuditLogVO;
import com.yudi.backend.vo.AdminDashboardOverviewVO;
import com.yudi.backend.vo.PageVO;
import com.yudi.backend.vo.UnmatchedQueueVO;

public interface AdminOpsService {

    AdminDashboardOverviewVO getDashboardOverview();

    PageVO<UnmatchedQueueVO> pageUnmatchedQueue(String status, long page, long size);

    void ignoreUnmatchedModel(Long id, Long operatorId);

    PageVO<AdminAuditLogVO> pageAuditLogs(AdminAuditLogQueryRequest request);

    AdminAuditLogVO getAuditLogDetail(Long id);

    /**
     * 安全记录用户端未命中机型（异常吞掉，绝不影响消费者端主链路）。
     */
    void recordUnmatchedHit(String rawBrand, String rawModel);
}
