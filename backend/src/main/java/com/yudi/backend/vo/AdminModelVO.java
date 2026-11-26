package com.yudi.backend.vo;

import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminModelVO {

    private String modelId;
    private String brand;
    private String serviceBrand;
    private String subBrand;
    private String series;
    private String modelName;
    private LocalDate releaseDate;
    private BigDecimal launchPrice;
    private BigDecimal resaleValue;
    private List<BigDecimal> resaleValueRange;
    private String formFactor;
    private Boolean osSupported;
    private String tier;
    private Boolean verified;
    private String status;
    private List<String> aliases;
    private Integer priceCount;
    private Boolean missingPrice;
    private Boolean missingResale;

    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updatedAt;
}
