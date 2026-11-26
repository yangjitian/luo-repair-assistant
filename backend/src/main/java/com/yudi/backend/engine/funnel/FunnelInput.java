package com.yudi.backend.engine.funnel;

import lombok.Builder;
import lombok.Data;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/**
 * 新三级漏斗核验引擎输入参数。
 */
@Data
@Builder
public class FunnelInput {

    /** 设备品牌（归一化为小写，如 vivo、oppo、apple、xiaomi、honor、huawei） */
    private String brand;

    /** 子品牌，如 iQOO、OnePlus、realme、Redmi、荣耀、华为 */
    private String subBrand;

    /** 关联机型编码，如 vivo_iqoo13 */
    private String modelId;

    /** 机型展示名称，如 iQOO 13 */
    private String modelName;

    /** 机型国内正式发布日 */
    private LocalDate releaseDate;

    /** 上市指导价（元） */
    private BigDecimal launchPrice;

    /** 二手市场参考残值（元） */
    private BigDecimal resaleValue;

    /** 系统是否仍在官方支持期（大版本更新支持） */
    private Boolean osSupported;

    /** 是否折叠屏 */
    private Boolean isFoldable;

    /** 购买渠道：OFFICIAL, AUTH_STORE, THIRD_PARTY, OVERSEAS, SECOND_HAND */
    private String purchaseChannel;

    /** 销售地区：CN_MAINLAND, CN_HK, OVERSEAS 等 */
    private String salesRegion;

    /** 是否为国行正规渠道 */
    private boolean isMainland;

    /** 凭证类型：INVOICE, RECEIVE, ACTIVATION, PURCHASE, NONE */
    private String proofType;

    /** 购买日期 */
    private LocalDate purchaseDate;

    /** 签收日期 */
    private LocalDate receiveDate;

    /** 开票日期 */
    private LocalDate invoiceDate;

    /** 激活日期 */
    private LocalDate activationDate;

    /** 维修史：是否私拆或第三方维修（TRUE 表示有私拆） */
    private boolean unauthorizedRepair;

    /** 故障申报日（通常为今天） */
    private LocalDate reportDate;

    /** 待核验的多选故障项列表 */
    private List<FaultItemParam> faultItems;

    /** 用户挂载的附加商业保障列表 */
    private List<WarrantyParam> warranties;
}
