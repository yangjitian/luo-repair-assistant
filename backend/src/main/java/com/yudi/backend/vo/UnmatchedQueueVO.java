package com.yudi.backend.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UnmatchedQueueVO {

    private Long id;
    private String rawBrand;
    private String rawModel;
    private String normalizedKey;
    private Integer hitCount;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime lastQueriedAt;

    private String status;
    private String linkedModelId;
}
