package com.yudi.backend.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 资产状态统计出参。
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssetStatsVO {

    private long total;

    private long normal;

    private long faulty;

    private long inquiring;

    private long sold;

    private long scrapped;
}
