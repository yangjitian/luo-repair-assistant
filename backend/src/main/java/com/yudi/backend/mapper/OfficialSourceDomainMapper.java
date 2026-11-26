package com.yudi.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yudi.backend.entity.OfficialSourceDomain;
import org.apache.ibatis.annotations.Mapper;

/**
 * 官方来源域名白名单 Mapper。
 */
@Mapper
public interface OfficialSourceDomainMapper extends BaseMapper<OfficialSourceDomain> {
}
