package com.yudi.backend.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.ArrayList;
import java.util.List;

/**
 * 官方渠道详情出参。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AdminChannelDetailVO extends AdminChannelVO {

    private List<ChannelPriceVO> prices = new ArrayList<>();
}
