package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 品牌官方售后服务渠道字典实体。
 */
@Data
@TableName("brand_service_channel")
public class BrandServiceChannel {

    @TableId(type = IdType.AUTO)
    private Long id;

    private String brandName;

    private String categoryCode;

    private String officialHotline;

    private String warrantyQueryUrl;

    private String serviceMapUrl;

    private String onlineRepairUrl;

    private String mailRepairGuide;

    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
