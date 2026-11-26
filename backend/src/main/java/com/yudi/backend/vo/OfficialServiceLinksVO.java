package com.yudi.backend.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户端核验报告「官方服务直达」外链快照 VO。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class OfficialServiceLinksVO {

    private String brand;

    private String brandCn;

    private String warrantyQueryUrl;

    private String serviceCenterUrl;

    private String sparePartPriceUrl;

    private String officialSupportPhone;

    private String recallAnnouncementUrl;
}
