package com.yudi.backend.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminDashboardOverviewVO {

    private long totalVerifyCount;
    private long totalModelCount;
    private long pricedModelCount;
    private long p0ModelCount;
    private long p0PricedCount;
    private BigDecimal p0CoverageRate;
    private long pendingUnmatchedCount;
    private long activeRecallCount;

    private List<TierStat> tierDistribution;
    private List<FaultStat> topFaultComponents;
    private List<UnmatchedQueueVO> topUnmatchedModels;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class TierStat {
        private int tier;
        private String label;
        private long count;
        private BigDecimal ratio;
    }

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FaultStat {
        private String componentType;
        private String label;
        private long count;
    }
}
