package com.yudi.backend.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 官方渠道列表出参。
 */
@Data
public class AdminChannelVO {

    private Long id;

    private String brandName;

    private String categoryCode;

    private String officialHotline;

    private String warrantyQueryUrl;

    private String serviceMapUrl;

    private String onlineRepairUrl;

    private String mailRepairGuide;

    private String remark;

    private Integer priceCount;

    private LocalDateTime updatedAt;
}
