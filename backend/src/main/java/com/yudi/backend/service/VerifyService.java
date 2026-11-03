package com.yudi.backend.service;

import com.yudi.backend.dto.VerifyEvaluateRequest;
import com.yudi.backend.dto.VerifyRecordQueryRequest;
import com.yudi.backend.vo.ExclusionOptionVO;
import com.yudi.backend.vo.PageVO;
import com.yudi.backend.vo.VerifyRecordDetailVO;
import com.yudi.backend.vo.VerifyRecordVO;
import com.yudi.backend.vo.VerifyResultVO;

import java.util.List;

/**
 * 消费者保修核验业务接口。
 */
public interface VerifyService {

    /**
     * 执行六级保修核验并持久化核验记录（只增不改）。
     *
     * @param req    核验请求
     * @param userId 当前登录用户 ID
     * @return 核验结果 VO
     */
    VerifyResultVO evaluate(VerifyEvaluateRequest req, Long userId);

    /**
     * 根据档案与故障部件查询当前规则定义的事实确认单题目列表。
     *
     * @param assetId        档案 ID
     * @param faultComponent 故障部件（ComponentType）
     * @param userId         当前登录用户 ID
     * @return 题目列表
     */
    List<ExclusionOptionVO> listExclusions(Long assetId, String faultComponent, Long userId);

    /**
     * 分页查询当前用户的保修核验历史记录。
     *
     * @param req    分页查询条件（可选 assetId）
     * @param userId 当前登录用户 ID
     * @return 分页轻量记录列表
     */
    PageVO<VerifyRecordVO> pageRecords(VerifyRecordQueryRequest req, Long userId);

    /**
     * 查询指定核验记录详情（含事实确认答案与完整证据包）。
     *
     * @param id     核验记录 ID
     * @param userId 当前登录用户 ID
     * @return 记录详情 VO
     */
    VerifyRecordDetailVO getRecord(Long id, Long userId);
}
