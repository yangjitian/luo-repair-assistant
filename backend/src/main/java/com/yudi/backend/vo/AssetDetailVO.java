package com.yudi.backend.vo;

import lombok.Data;
import lombok.EqualsAndHashCode;

import java.util.List;

/**
 * 资产档案详情出参（包含部件与延保列表）。
 */
@Data
@EqualsAndHashCode(callSuper = true)
public class AssetDetailVO extends AssetVO {

    /** 核心部件列表 */
    private List<ComponentVO> components;

    /** 延保记录列表 */
    private List<ExtendedWarrantyVO> extendedWarranties;
}
