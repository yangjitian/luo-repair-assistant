package com.yudi.backend.controller;

import com.yudi.backend.common.BaseResponse;
import com.yudi.backend.service.OfficialChannelService;
import com.yudi.backend.vo.OfficialChannelLookupVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * 消费者侧官方售后渠道查询控制器。
 */
@RestController
@RequestMapping("/api/v1/official-channels")
@RequiredArgsConstructor
public class OfficialChannelController {

    private final OfficialChannelService officialChannelService;

    /**
     * 官方售后渠道与保外参考价查询（登录用户可用）。
     *
     * @param brandName     设备品牌名称
     * @param categoryCode  设备品类编码
     * @param componentType 可选故障部件类型
     * @return 官方渠道基本入口与适用维修价目列表
     */
    @GetMapping("/lookup")
    public BaseResponse<OfficialChannelLookupVO> lookup(
            @RequestParam String brandName,
            @RequestParam String categoryCode,
            @RequestParam(required = false) String componentType
    ) {
        return BaseResponse.success(officialChannelService.lookupChannel(brandName, categoryCode, componentType));
    }
}
