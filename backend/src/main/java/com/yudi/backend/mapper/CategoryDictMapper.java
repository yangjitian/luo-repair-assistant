package com.yudi.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yudi.backend.entity.CategoryDict;
import org.apache.ibatis.annotations.Mapper;

/**
 * 品类两级字典 Mapper。
 */
@Mapper
public interface CategoryDictMapper extends BaseMapper<CategoryDict> {
}
