package com.yudi.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yudi.backend.entity.RedlineCalculation;
import org.apache.ibatis.annotations.Mapper;

/**
 * 经济性红线计算只增表 Mapper。
 * 仅追加不更新不删除，不提供自定义 UPDATE / DELETE 方法。
 */
@Mapper
public interface RedlineCalculationMapper extends BaseMapper<RedlineCalculation> {
}
