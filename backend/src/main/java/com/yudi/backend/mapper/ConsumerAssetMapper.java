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
     * 包含已逻辑删除记录的根据主键查询（绕过 MyBatis-Plus @TableLogic，显式枚举列名）。
     */
    @Select("SELECT id, user_id, category_code, brand_name, series_name, model_exact, serial_no_mask, " +
            "purchase_channel, purchase_date, receive_date, invoice_date, paid_amount, current_ref_price, " +
            "service_status, sales_region, activation_date, proof_type, proof_ref, source_type, remark, " +
            "sub_brand, model_id, unauthorized_repair, " +
            "is_deleted, created_at, updated_at " +
            "FROM consumer_asset WHERE id = #{id}")
    ConsumerAsset selectByIdWithDeleted(@Param("id") Long id);
}
