package com.yudi.backend.service;

import com.yudi.backend.dto.OfficialCheckCreateRequest;
import com.yudi.backend.dto.OfficialCheckQueryRequest;
import com.yudi.backend.engine.ruletree.OfficialBackfill;
import com.yudi.backend.entity.ConsumerAsset;
import com.yudi.backend.enums.ComponentType;
import com.yudi.backend.vo.OfficialCheckRecordVO;
import com.yudi.backend.vo.PageVO;

import java.time.LocalDate;

/**
 * 官方核验回填服务接口。
 */
public interface OfficialCheckService {

    /**
     * 新增一条官方核验回填（只增不改不删，无 UPDATE / DELETE 端点）。
     *
     * @param req    回填入参
     * @param userId 当前登录用户 ID
     * @return 新增记录 ID
     */
    Long create(OfficialCheckCreateRequest req, Long userId);

    /**
     * 分页查询官方核验回填记录。
     *
     * @param req    查询参数（包含 assetId 与可选 scopeComponent）
     * @param userId 当前登录用户 ID
     * @return 分页结果
     */
    PageVO<OfficialCheckRecordVO> page(OfficialCheckQueryRequest req, Long userId);

    /**
     * 查询单条官方核验回填记录详情。
     *
     * @param id     记录 ID
     * @param userId 当前登录用户 ID（他人记录返回 404）
     * @return 详情出参
     */
    OfficialCheckRecordVO getById(Long id, Long userId);

    /**
     * 为核验引擎装配指定资产与部件的最优有效回填记录（供 VerifyService.evaluate 调用）。
     *
     * @param asset          资产实体
     * @param faultComponent 核验部件
     * @param reportDate     申报基准日（input.reportDate()）
     * @return OfficialBackfill 对象，若无记录或字典外部件返回 null
     */
    OfficialBackfill findLatestBackfill(ConsumerAsset asset, ComponentType faultComponent, LocalDate reportDate);
}
