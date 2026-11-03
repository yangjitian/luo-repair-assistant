package com.yudi.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yudi.backend.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;

/**
 * sys_user 的 Mapper。
 *
 * <p>本阶段没有复杂查询，全部走 BaseMapper 提供的单表方法，因此不需要 XML。
 * 后续一旦出现联表或多表统计查询，再在 {@code resources/mapper} 下补 XML（RULES.md §3.3 禁止 SELECT *）。
 */
@Mapper
public interface SysUserMapper extends BaseMapper<SysUser> {
}
