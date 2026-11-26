package com.yudi.backend.service;

import com.yudi.backend.dto.UserQuoteCreateRequest;
import com.yudi.backend.dto.UserQuoteQueryRequest;
import com.yudi.backend.vo.PageVO;
import com.yudi.backend.vo.UserQuoteVO;

/**
 * 用户自填报价服务接口。
 */
public interface UserQuoteService {

    /**
     * 登记用户自填报价（只增不改不删）。
     *
     * @param req    报价创建请求
     * @param userId 当前用户 ID
     * @return 新增报价记录 ID
     */
    Long createQuote(UserQuoteCreateRequest req, Long userId);

    /**
     * 分页查询指定核验记录的用户报价列表。
     *
     * @param req    查询参数
     * @param userId 当前用户 ID
     * @return 分页结果
     */
    PageVO<UserQuoteVO> pageQuotes(UserQuoteQueryRequest req, Long userId);
}
