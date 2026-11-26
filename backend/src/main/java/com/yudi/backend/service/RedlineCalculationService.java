package com.yudi.backend.service;

import com.yudi.backend.dto.RedlineCalculateRequest;
import com.yudi.backend.dto.RedlineCalculationQueryRequest;
import com.yudi.backend.vo.PageVO;
import com.yudi.backend.vo.RedlineCalculationVO;

/**
 * 经济性红线计算服务接口。
 */
public interface RedlineCalculationService {

    /**
     * 执行经济性红线计算并写入 redline_calculation 只增表。
     * 不调用判级引擎，不新增核验记录。
     *
     * @param req    计算请求参数
     * @param userId 当前操作用户 ID
     * @return 红线计算结果与聚合信息
     */
    RedlineCalculationVO calculate(RedlineCalculateRequest req, Long userId);

    /**
     * 分页查询指定核验记录的历史红线计算列表。
     *
     * @param req    分页查询参数
     * @param userId 当前操作用户 ID
     * @return 分页结果
     */
    PageVO<RedlineCalculationVO> pageCalculations(RedlineCalculationQueryRequest req, Long userId);

    /**
     * 获取指定核验记录的最新一次红线计算结果。
     *
     * @param recordId 核验记录 ID
     * @param userId   当前操作用户 ID
     * @return 最新计算结果，若无返回 null
     */
    RedlineCalculationVO getLatestCalculation(Long recordId, Long userId);
}
