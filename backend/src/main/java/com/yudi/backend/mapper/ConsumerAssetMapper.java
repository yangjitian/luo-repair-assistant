package com.yudi.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yudi.backend.entity.ConsumerAsset;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * consumer_asset 的 Mapper。
 */
@Mapper
public interface ConsumerAssetMapper extends BaseMapper<ConsumerAsset> {

    /**
     * 包含已逻辑删除记录的根据主键查询（绕过 MyBatis-Plus @TableLogic）。
     */
    @Select("SELECT * FROM consumer_asset WHERE id = #{id}")
    ConsumerAsset selectByIdWithDeleted(@Param("id") Long id);
}
