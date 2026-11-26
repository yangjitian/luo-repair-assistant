package com.yudi.backend.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 官方来源域名白名单实体。
 */
@Data
@TableName("official_source_domain")
public class OfficialSourceDomain {

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 域名（唯一，小写，无协议与路径），如 apple.com */
    private String domain;

    /** 所有者名称，如「苹果官方」 */
    private String ownerName;

    /** 所有者类型：BRAND_OFFICIAL / GOVERNMENT / OFFICIAL_RETAILER */
    private String ownerType;

    /** 是否包含子域名匹配（默认 false） */
    private Boolean includeSubdomains;

    /** 是否启用 */
    private Boolean enabled;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createdAt;

    @TableField(fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updatedAt;
}
