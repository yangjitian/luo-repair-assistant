package com.yudi.backend.vo;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminModelImportResultVO {

    private int totalCount;
    private int insertCount;
    private int updateCount;
    private int skippedCount;
    private int errorCount;
    private boolean committed;
    private List<ImportErrorItem> errors;

    @Data
    @Builder
    @NoArgsConstructor
    @AllArgsConstructor
    public static class ImportErrorItem {
        private int index;
        private String modelId;
        private String modelName;
        private String reason;
    }
}
