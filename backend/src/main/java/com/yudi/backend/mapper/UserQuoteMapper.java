package com.yudi.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yudi.backend.entity.UserQuote;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户自填报价 Mapper。
 */
@Mapper
public interface UserQuoteMapper extends BaseMapper<UserQuote> {
}
