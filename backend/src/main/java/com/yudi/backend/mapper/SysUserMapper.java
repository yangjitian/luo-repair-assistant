package com.yudi.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yudi.backend.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

/**
 * sys_user 的 Mapper。
 *
 * <p>全部走 BaseMapper 提供的单表方法，不需要 XML。
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}
