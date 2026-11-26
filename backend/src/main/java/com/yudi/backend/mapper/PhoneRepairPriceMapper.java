package com.yudi.backend.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.yudi.backend.entity.PhoneRepairPrice;
import org.apache.ibatis.annotations.Mapper;

/**
 * 机型维修价格明细 Mapper。
 */
@Mapper
public interface PhoneRepairPriceMapper extends BaseMapper<PhoneRepairPrice> {
}
