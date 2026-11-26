package com.yudi.backend.vo;

import com.yudi.backend.dto.AdminPartPriceDTO;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AdminModelDetailVO {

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
    private String sourceUrl;
    private List<String> aliases;
    private List<AdminPartPriceDTO> prices;
}
