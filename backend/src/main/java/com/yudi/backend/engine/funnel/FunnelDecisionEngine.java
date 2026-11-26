package com.yudi.backend.engine.funnel;

import cn.hutool.core.util.StrUtil;
import com.yudi.backend.engine.resale.ReplaceEvaluation;
import com.yudi.backend.engine.resale.ResaleAssessment;
import com.yudi.backend.engine.resale.ResaleDeductionItem;
import com.yudi.backend.engine.resale.ResaleValuationEngine;
import com.yudi.backend.engine.resale.ResaleValuationService;
import com.yudi.backend.entity.ModelRecallProgram;
import com.yudi.backend.entity.PhoneModel;
import com.yudi.backend.entity.PhoneRepairPrice;
import lombok.extern.slf4j.Slf4j;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * 手机维修核验三级漏斗短路决策引擎（纯逻辑纯函数层）。
 * <p>
 * 严密遵循《最新手机维修核验流程》：
 * 1. 前置逻辑冲突拦截（起算日晚于当前、早于发布日、无凭二手填发票）
 * 2. 一级判定：官方特例召回优先 -> 常规法定三包（7天退换/8-15天换修/在保免费修/送检定责）
 * 3. 二级判定：商业保障理赔（延保/碎屏险/意外保有效期、部件覆盖、剩余次数与自付额）
 * 4. 三级判定：自费决策（官方价+人工 vs 第三方预估 vs 设备二手残值多因子折旧比价）
 * 5. 汇总聚合：逐项处置清单 + 整机总建议 + 一句话核心理由 + 来源置信度
 */
@Slf4j
public class FunnelDecisionEngine {

    private final ResaleValuationService resaleValuationService;

    public FunnelDecisionEngine() {
        this(new ResaleValuationService());
    }

    public FunnelDecisionEngine(ResaleValuationService resaleValuationService) {
        this.resaleValuationService = resaleValuationService != null ? resaleValuationService : new ResaleValuationService();
    }

    /**
     * 执行三级漏斗核验评定。
     *
     * @param input        输入事实
     * @param repairPrices 候选机型备件维修价目列表
     * @param recallList   候选官方特例召回计划列表
     * @return 最终综合核验结果
     */
    public FunnelResult evaluate(FunnelInput input, List<PhoneRepairPrice> repairPrices, List<ModelRecallProgram> recallList) {
        if (input == null) {
            throw new IllegalArgumentException("FunnelInput 不能为空");
        }

        LocalDate reportDate = input.getReportDate() != null ? input.getReportDate() : LocalDate.now();

        // --------------------------------------------------------------------
        // 1. 确定保修起算日（按优先级：发票 -> 签收 -> 激活 -> 购买 -> 均无估算）
        // --------------------------------------------------------------------
        LocalDate calcStartDate = null;
        String warrantySource = "RULE";

        if (input.getInvoiceDate() != null) {
            calcStartDate = input.getInvoiceDate();
            warrantySource = "INVOICE";
        } else if (input.getReceiveDate() != null) {
            calcStartDate = input.getReceiveDate();
            warrantySource = "RECEIVE";
        } else if (input.getActivationDate() != null) {
            calcStartDate = input.getActivationDate();
            warrantySource = "ACTIVATION";
        } else if (input.getPurchaseDate() != null) {
            calcStartDate = input.getPurchaseDate();
            warrantySource = "PURCHASE";
        } else {
            // 均无凭证：若有机型发布日，按国家三包第九条第三款（出厂日后第90日）估算
            if (input.getReleaseDate() != null) {
                calcStartDate = input.getReleaseDate().plusDays(90);
                warrantySource = "ESTIMATED_FROM_RELEASE";
            } else {
                calcStartDate = reportDate.minusYears(1);
                warrantySource = "DEFAULT";
            }
        }

        // 基础质保期：手机主机国标默认 12 个月
        int appliedMonths = 12;
        LocalDate calcExpDate = calcStartDate.plusMonths(appliedMonths);

        // --------------------------------------------------------------------
        // 1.5 统一计算机型基线残值与物损动态折减（无论是否触发后续流程均有同源基线）
        // --------------------------------------------------------------------
        List<FaultItemParam> faultItems = input.getFaultItems();
        if (faultItems == null || faultItems.isEmpty()) {
            faultItems = List.of(FaultItemParam.builder()
                    .faultCode("FAULT_WHOLE_UNKNOWN")
                    .faultName("整机性能故障")
                    .faultGroup("OTHER")
                    .componentType("WHOLE")
                    .faultAttribution("PENDING")
                    .severity("MEDIUM")
                    .build());
        }

        PhoneModel modelSnapshot = buildModelSnapshot(input);
        ResaleAssessment resaleAssessment = resaleValuationService.assess(modelSnapshot, calcStartDate, reportDate, faultItems);

        // --------------------------------------------------------------------
        // 2. 前置逻辑冲突校验拦截（冲突则直接击穿拦截，输出「信息需核验」）
        // --------------------------------------------------------------------
        String conflictReason = checkLogicalConflict(input, calcStartDate, reportDate);
        if (conflictReason != null) {
            log.info("核验触发前置逻辑冲突拦截: conflictReason={}", conflictReason);
            return buildConflictResult(input, calcStartDate, calcExpDate, appliedMonths, warrantySource, conflictReason, resaleAssessment);
        }

        // --------------------------------------------------------------------
        // 3. 逐项故障遍历三级漏斗（命中即短路）
        // --------------------------------------------------------------------
        List<FaultItemDisposition> dispositions = new ArrayList<>();
        int sortOrder = 1;
        for (FaultItemParam fault : faultItems) {
            FaultItemDisposition itemDisp = evaluateSingleFault(input, fault, calcStartDate, calcExpDate, reportDate, repairPrices, recallList, resaleAssessment, sortOrder++);
            if (itemDisp.getFaultGroup() == null) {
                itemDisp.setFaultGroup(fault.getFaultGroup());
            }
            dispositions.add(itemDisp);
        }

        // --------------------------------------------------------------------
        // 4. 汇总聚合：整机综合结论、行动总建议、残值对比与一句话理由
        // --------------------------------------------------------------------
        return aggregateDispositions(input, calcStartDate, calcExpDate, appliedMonths, warrantySource, dispositions, repairPrices, resaleAssessment);
    }

    /**
     * 前置事实冲突拦截逻辑。
     */
    private String checkLogicalConflict(FunnelInput input, LocalDate calcStartDate, LocalDate reportDate) {
        if (calcStartDate != null && (calcStartDate.isAfter(reportDate) || calcStartDate.isAfter(LocalDate.now()))) {
            return "保修起算日期（" + calcStartDate + "）晚于当前核验日期（" + reportDate + "），事实存在时间倒流矛盾，不能选择未来日期";
        }
        if (input.getReleaseDate() != null && calcStartDate != null && calcStartDate.isBefore(input.getReleaseDate())) {
            return "购机/起算日期（" + calcStartDate + "）早于该机型国内官方发布日（" + input.getReleaseDate() + "），信息需核验";
        }
        if ("SECOND_HAND".equalsIgnoreCase(input.getPurchaseChannel()) && "INVOICE".equalsIgnoreCase(input.getProofType())) {
            return "购买渠道选择“无凭证二手”，却填写了“官方发票”，存在凭据与渠道冲突，信息需核验";
        }
        return null;
    }

    private PhoneModel buildModelSnapshot(FunnelInput input) {
        PhoneModel pm = new PhoneModel();
        pm.setModelId(input.getModelId());
        pm.setBrand(input.getBrand());
        pm.setSubBrand(input.getSubBrand());
        pm.setModelName(input.getModelName());
        pm.setReleaseDate(input.getReleaseDate());
        pm.setLaunchPrice(input.getLaunchPrice());
        pm.setResaleValue(input.getResaleValue());
        pm.setOsSupported(input.getOsSupported());
        pm.setIsFoldable(input.getIsFoldable());
        return pm;
    }

    /**
     * 冲突拦截专属响应构建。
     */
    private FunnelResult buildConflictResult(FunnelInput input, LocalDate calcStartDate, LocalDate calcExpDate, int appliedMonths, String warrantySource, String reason, ResaleAssessment resaleAssessment) {
        List<FaultItemDisposition> list = new ArrayList<>();
        if (input.getFaultItems() != null) {
            int idx = 1;
            for (FaultItemParam f : input.getFaultItems()) {
                list.add(FaultItemDisposition.builder()
                        .faultCode(f.getFaultCode())
                        .faultName(f.getFaultName())
                        .faultGroup(f.getFaultGroup())
                        .componentType(f.getComponentType())
                        .faultAttribution(f.getFaultAttribution())
                        .severity(f.getSeverity())
                        .hitTier(0)
                        .verdictAction("INFO_CONFLICT")
                        .actionName("事实逻辑冲突拦截")
                        .actionDesc("信息需核验")
                        .officialTotalFee(BigDecimal.ZERO)
                        .finalRefFee(BigDecimal.ZERO)
                        .reasonSummary(reason)
                        .sortOrder(idx++)
                        .build());
            }
        }
        Map<String, Object> nextAction = new LinkedHashMap<>();
        nextAction.put("type", "VERIFY_INFO");
        nextAction.put("hint", "请重新确认购机发票日期或机型型号后再提交");

        ReplaceEvaluation noReplace = resaleValuationService.evaluateReplacement(resaleAssessment, BigDecimal.ZERO, false, input.getOsSupported());
        Map<String, Object> evidencePackage = new LinkedHashMap<>();
        evidencePackage.put("conflict", reason);
        evidencePackage.put("resaleAssessment", toResaleEvidenceMap(resaleAssessment));
        evidencePackage.put("replaceEvaluation", toReplaceEvidenceMap(noReplace));

        return FunnelResult.builder()
                .decisionFunnelVersion("V2_FUNNEL")
                .overallVerdict("INFO_CONFLICT")
                .overallAdvice("录入信息存在事实逻辑冲突，请核实凭证类型与购机起算日期")
                .coreReason(reason)
                .dataSourceGrade("LOCAL_RULE")
                .calcStartDate(calcStartDate)
                .calcExpDate(calcExpDate)
                .appliedWarrantyMonths(appliedMonths)
                .warrantySource(warrantySource)
                .verdictLevel(0)
                .verdictStatus("INFO_CONFLICT")
                .primaryReasonCode("INFO_CONFLICT")
                .itemDispositions(list)
                .estimatedOfficialRepairFee(BigDecimal.ZERO)
                .resaleAssessment(resaleAssessment)
                .replaceEvaluation(noReplace)
                .evidencePackage(evidencePackage)
                .nextAction(nextAction)
                .build();
    }

    /**
     * 单项故障三级漏斗独立判定（命中即终止）。
     */
    private FaultItemDisposition evaluateSingleFault(
            FunnelInput input,
            FaultItemParam fault,
            LocalDate calcStartDate,
            LocalDate calcExpDate,
            LocalDate reportDate,
            List<PhoneRepairPrice> repairPrices,
            List<ModelRecallProgram> recallList,
            ResaleAssessment resaleAssessment,
            int sortOrder
    ) {
        String comp = StrUtil.blankToDefault(fault.getComponentType(), "WHOLE");
        String attr = StrUtil.blankToDefault(fault.getFaultAttribution(), "PENDING");
        String sev = StrUtil.blankToDefault(fault.getSeverity(), "MEDIUM");

        // ====================================================================
        // 第一级判定：法定免费与特例召回（Hit Tier 1）
        // ====================================================================

        // 1.1 特例召回优先
        ModelRecallProgram recallHit = findMatchedRecall(input, fault, calcStartDate, reportDate, recallList);
        if (recallHit != null) {
            return FaultItemDisposition.builder()
                    .faultCode(fault.getFaultCode())
                    .faultName(fault.getFaultName())
                    .componentType(comp)
                    .faultAttribution(attr)
                    .severity(sev)
                    .hitTier(1)
                    .verdictAction("RECALL_FREE")
                    .actionName("官方免费召回维修")
                    .actionDesc("官方免费召回维修")
                    .officialPartPrice(BigDecimal.ZERO)
                    .officialLaborFee(BigDecimal.ZERO)
                    .officialTotalFee(BigDecimal.ZERO)
                    .thirdPartyEstFee(BigDecimal.ZERO)
                    .insuranceDeductible(BigDecimal.ZERO)
                    .finalRefFee(BigDecimal.ZERO)
                    .reasonSummary("命中官方服务计划「" + recallHit.getProgramName() + "」，无视保修期限制享官方免费检修")
                    .sortOrder(sortOrder)
                    .recallAnnouncementUrl(recallHit.getSourceUrl())
                    .build();
        }

        // 1.2 常规三包准入校验
        boolean isUnderWarranty = calcExpDate != null && !reportDate.isAfter(calcExpDate);
        boolean isStatutoryEligible = input.isMainland() && !input.isUnauthorizedRepair() && isUnderWarranty;

        if (isStatutoryEligible) {
            if ("NON_HUMAN".equalsIgnoreCase(attr)) {
                long days = ChronoUnit.DAYS.between(calcStartDate, reportDate);
                if (days >= 0 && days <= 7) {
                    return FaultItemDisposition.builder()
                            .faultCode(fault.getFaultCode())
                            .faultName(fault.getFaultName())
                            .componentType(comp)
                            .faultAttribution(attr)
                            .severity(sev)
                            .hitTier(1)
                            .verdictAction("RETURN")
                            .actionName("法定三包 7 日退换修")
                            .actionDesc("法定三包 7 日退换修")
                            .officialTotalFee(BigDecimal.ZERO)
                            .finalRefFee(BigDecimal.ZERO)
                            .reasonSummary("购机 7 日内发生非人为性能故障，依法享有退货/换机/免费修理权利（退货按日0.5%计折旧）")
                            .sortOrder(sortOrder)
                            .build();
                } else if (days > 7 && days <= 15) {
                    return FaultItemDisposition.builder()
                            .faultCode(fault.getFaultCode())
                            .faultName(fault.getFaultName())
                            .componentType(comp)
                            .faultAttribution(attr)
                            .severity(sev)
                            .hitTier(1)
                            .verdictAction("REPLACE")
                            .actionName("法定三包 8–15 日换修")
                            .actionDesc("法定三包 8–15 日换修")
                            .officialTotalFee(BigDecimal.ZERO)
                            .finalRefFee(BigDecimal.ZERO)
                            .reasonSummary("购机 8–15 日内发生非人为性能故障，依法享有免费换机或免费维修权利")
                            .sortOrder(sortOrder)
                            .build();
                } else {
                    return FaultItemDisposition.builder()
                            .faultCode(fault.getFaultCode())
                            .faultName(fault.getFaultName())
                            .componentType(comp)
                            .faultAttribution(attr)
                            .severity(sev)
                            .hitTier(1)
                            .verdictAction("FREE_REPAIR")
                            .actionName("在保官方免费维修")
                            .actionDesc("在保官方免费维修")
                            .officialTotalFee(BigDecimal.ZERO)
                            .finalRefFee(BigDecimal.ZERO)
                            .reasonSummary("设备在法定或官方保修期内，非人为性能故障，由官方授权服务网点提供免费保修服务")
                            .sortOrder(sortOrder)
                            .build();
                }
            } else if ("PENDING".equalsIgnoreCase(attr)) {
                return FaultItemDisposition.builder()
                        .faultCode(fault.getFaultCode())
                        .faultName(fault.getFaultName())
                        .componentType(comp)
                        .faultAttribution(attr)
                        .severity(sev)
                        .hitTier(1)
                        .verdictAction("OFFICIAL_INSPECT")
                        .actionName("送官方检测定责")
                        .actionDesc("送官方检测定责")
                        .officialTotalFee(BigDecimal.ZERO)
                        .finalRefFee(BigDecimal.ZERO)
                        .reasonSummary("设备符合在保与无私拆条件，故障责任待定，建议送官方授权服务中心进行专业定责")
                        .sortOrder(sortOrder)
                        .build();
            }
            // 人为损坏 (HUMAN_DAMAGE) 法定免责，穿透进入二级
        }

        // ====================================================================
        // 第二级判定：商业保障理赔（Hit Tier 2）
        // ====================================================================
        WarrantyParam matchedWarranty = findMatchedWarranty(input.getWarranties(), comp, reportDate);
        if (matchedWarranty != null) {
            BigDecimal deductible = matchedWarranty.getDeductibleAmount() != null
                    ? matchedWarranty.getDeductibleAmount()
                    : BigDecimal.ZERO;
            String wType = StrUtil.blankToDefault(matchedWarranty.getWarrantyType(), "附加保障");
            return FaultItemDisposition.builder()
                    .faultCode(fault.getFaultCode())
                    .faultName(fault.getFaultName())
                    .componentType(comp)
                    .faultAttribution(attr)
                    .severity(sev)
                    .hitTier(2)
                    .verdictAction("COMMERCIAL_CLAIM")
                    .actionName("商业保障理赔")
                    .actionDesc("走商业保障理赔")
                    .insuranceDeductible(deductible)
                    .finalRefFee(deductible)
                    .reasonSummary("命中「" + matchedWarranty.getProvider() + "」(" + wType + ")，理赔期内剩余次数有效，自付服务费约 ¥" + deductible)
                    .sortOrder(sortOrder)
                    .build();
        }

        // ====================================================================
        // 第三级判定：自费决策与比价（Hit Tier 3）
        // ====================================================================
        String unauthPrefix = input.isUnauthorizedRepair() ? "设备存在私拆或非官方维修史，已脱离官方免费保修；" : "";
        PhoneRepairPrice bestPrice = pickBestPrice(repairPrices, comp, fault);
        BigDecimal resaleVal = resaleAssessment != null && resaleAssessment.isResaleAvailable()
                ? resaleAssessment.getIntactResaleValue()
                : null;
        BigDecimal currentResaleVal = resaleAssessment != null && resaleAssessment.isResaleAvailable()
                ? resaleAssessment.getCurrentResaleValue()
                : null;

        if (bestPrice != null && bestPrice.getPriceCny() != null) {
            BigDecimal partPrice = bestPrice.getPriceCny();
            BigDecimal laborFee = bestPrice.getLaborFee() != null ? bestPrice.getLaborFee() : BigDecimal.ZERO;
            BigDecimal officialTotal = partPrice.add(laborFee);

            // 第三方预估（约官方配件价 50% + 30 元手工费）
            BigDecimal thirdParty = partPrice.multiply(new BigDecimal("0.50")).add(new BigDecimal("30.00")).setScale(0, RoundingMode.HALF_UP);

            // 性价比对比：以官方预估总价 vs 完好残值红线及当前物损残值为准
            if (resaleVal != null && resaleVal.compareTo(BigDecimal.ZERO) > 0) {
                BigDecimal recommendRatio = resaleValuationService.getProperties().getReplaceRecommendRatio();
                BigDecimal kThreshold = resaleVal.multiply(recommendRatio != null ? recommendRatio : new BigDecimal("0.50"));
                boolean exceedsThreshold = officialTotal.compareTo(kThreshold) >= 0
                        || (currentResaleVal != null && officialTotal.compareTo(currentResaleVal) > 0);
                if (!exceedsThreshold) {
                    if (officialTotal.compareTo(new BigDecimal("400.00")) <= 0 || "活动价".equals(bestPrice.getPriceType())) {
                        return FaultItemDisposition.builder()
                                .faultCode(fault.getFaultCode())
                                .faultName(fault.getFaultName())
                                .componentType(comp)
                                .faultAttribution(attr)
                                .severity(sev)
                                .hitTier(3)
                                .verdictAction("OFFICIAL_PAID")
                                .actionName("建议官方售后自费维修")
                                .actionDesc("建议官方售后自费维修")
                                .officialPartPrice(partPrice)
                                .officialLaborFee(laborFee)
                                .officialTotalFee(officialTotal)
                                .thirdPartyEstFee(thirdParty)
                                .finalRefFee(officialTotal)
                                .reasonSummary(unauthPrefix + "官方" + bestPrice.getPartDetail() + "总价约 ¥" + officialTotal + "，低于换新警戒线（¥" + kThreshold.setScale(0, RoundingMode.HALF_UP) + "），官方原装保障更优")
                                .sortOrder(sortOrder)
                                .build();
                    } else {
                        return FaultItemDisposition.builder()
                                .faultCode(fault.getFaultCode())
                                .faultName(fault.getFaultName())
                                .componentType(comp)
                                .faultAttribution(attr)
                                .severity(sev)
                                .hitTier(3)
                                .verdictAction("THIRD_PARTY")
                                .actionName("建议高品质第三方维修")
                                .actionDesc("建议高品质第三方维修")
                                .officialPartPrice(partPrice)
                                .officialLaborFee(laborFee)
                                .officialTotalFee(officialTotal)
                                .thirdPartyEstFee(thirdParty)
                                .finalRefFee(thirdParty)
                                .reasonSummary(unauthPrefix + "官方报价约 ¥" + officialTotal + "，第三方维修预估约 ¥" + thirdParty + "，未击穿残值红线，可对比选择维修")
                                .sortOrder(sortOrder)
                                .build();
                    }
                } else {
                    // 超过残值警戒线或当前折损残值
                    if ("MAINBOARD".equalsIgnoreCase(comp) && ("HUMAN_DAMAGE".equalsIgnoreCase(attr) || fault.getFaultName().contains("进液") || fault.getFaultName().contains("进水"))) {
                        return FaultItemDisposition.builder()
                                .faultCode(fault.getFaultCode())
                                .faultName(fault.getFaultName())
                                .componentType(comp)
                                .faultAttribution(attr)
                                .severity(sev)
                                .hitTier(3)
                                .verdictAction("RECOMMEND_RECYCLE")
                                .actionName("建议残值回收")
                                .actionDesc("建议残值回收")
                                .officialPartPrice(partPrice)
                                .officialLaborFee(laborFee)
                                .officialTotalFee(officialTotal)
                                .thirdPartyEstFee(thirdParty)
                                .finalRefFee(BigDecimal.ZERO)
                                .reasonSummary("主板受损严重，官方报价约 ¥" + officialTotal + " 已超出折损残值或换新红线，进水主板修后极易产生二次暗病，建议残值回收")
                                .sortOrder(sortOrder)
                                .build();
                    } else {
                        return FaultItemDisposition.builder()
                                .faultCode(fault.getFaultCode())
                                .faultName(fault.getFaultName())
                                .componentType(comp)
                                .faultAttribution(attr)
                                .severity(sev)
                                .hitTier(3)
                                .verdictAction("RECOMMEND_REPLACE")
                                .actionName("建议直接换新")
                                .actionDesc("建议直接换新")
                                .officialPartPrice(partPrice)
                                .officialLaborFee(laborFee)
                                .officialTotalFee(officialTotal)
                                .thirdPartyEstFee(thirdParty)
                                .finalRefFee(BigDecimal.ZERO)
                                .reasonSummary("官方维修报价约 ¥" + officialTotal + "，已达完好残值红线（¥" + kThreshold.setScale(0, RoundingMode.HALF_UP) + "）或高于当前折损残值（¥" + (currentResaleVal != null ? currentResaleVal : resaleVal) + "），修不如换")
                                .sortOrder(sortOrder)
                                .build();
                    }
                }
            } else {
                // 无精确残值，按停更与机龄修正
                if (Boolean.FALSE.equals(input.getOsSupported())) {
                    return FaultItemDisposition.builder()
                            .faultCode(fault.getFaultCode())
                            .faultName(fault.getFaultName())
                            .componentType(comp)
                            .faultAttribution(attr)
                            .severity(sev)
                            .hitTier(3)
                            .verdictAction("RECOMMEND_REPLACE")
                            .actionName("倾向直接换新")
                            .actionDesc("倾向直接换新")
                            .officialPartPrice(partPrice)
                            .officialLaborFee(laborFee)
                            .officialTotalFee(officialTotal)
                            .thirdPartyEstFee(thirdParty)
                            .finalRefFee(officialTotal)
                            .reasonSummary("官方报价约 ¥" + officialTotal + "，但该机型系统大版本已停更且机龄偏大，综合建议淘汰换新")
                            .sortOrder(sortOrder)
                            .build();
                } else {
                    return FaultItemDisposition.builder()
                            .faultCode(fault.getFaultCode())
                            .faultName(fault.getFaultName())
                            .componentType(comp)
                            .faultAttribution(attr)
                            .severity(sev)
                            .hitTier(3)
                            .verdictAction("OFFICIAL_PAID")
                            .actionName("官方自费维修")
                            .actionDesc("官方自费维修")
                            .officialPartPrice(partPrice)
                            .officialLaborFee(laborFee)
                            .officialTotalFee(officialTotal)
                            .thirdPartyEstFee(thirdParty)
                            .finalRefFee(officialTotal)
                            .reasonSummary("官方参考指导价 ¥" + officialTotal + "（" + bestPrice.getPartDetail() + " 含备件与工时），建议送官方授权服务站维修")
                            .sortOrder(sortOrder)
                            .build();
                }
            }
        }

        // 无报价数据降级分支
        if (Boolean.FALSE.equals(input.getOsSupported())) {
            return FaultItemDisposition.builder()
                    .faultCode(fault.getFaultCode())
                    .faultName(fault.getFaultName())
                    .componentType(comp)
                    .faultAttribution(attr)
                    .severity(sev)
                    .hitTier(3)
                    .verdictAction("RECOMMEND_REPLACE")
                    .actionName("建议换新（当前不含价格评估）")
                    .actionDesc("建议换新（当前不含价格评估）")
                    .finalRefFee(BigDecimal.ZERO)
                    .reasonSummary("本地未命中报价数据（当前不含价格评估），但该机型系统已停止更新且出保，倾向直接换新机")
                    .sortOrder(sortOrder)
                    .build();
        }

        return FaultItemDisposition.builder()
                .faultCode(fault.getFaultCode())
                .faultName(fault.getFaultName())
                .componentType(comp)
                .faultAttribution(attr)
                .severity(sev)
                .hitTier(3)
                .verdictAction("NEED_OFFLINE_QUOTE")
                .actionName("需现场核价（当前不含价格评估）")
                .actionDesc("需现场核价（当前不含价格评估）")
                .finalRefFee(BigDecimal.ZERO)
                .reasonSummary("当前本地未收录此机型该部件官方备件报价（当前不含价格评估），根据通用三包与机龄规则提供处置倾向，建议前往品牌授权网点现场核价")
                .sortOrder(sortOrder)
                .build();
    }

    /**
     * 匹配官方特例召回计划（兼容旧 modelId/modelPattern/faultPattern 与新版 applicableModels/symptomKeywords/freeUntilDays）。
     */
    private ModelRecallProgram findMatchedRecall(
            FunnelInput input,
            FaultItemParam fault,
            LocalDate calcStartDate,
            LocalDate reportDate,
            List<ModelRecallProgram> recallList
    ) {
        if (recallList == null || recallList.isEmpty() || input.getBrand() == null) {
            return null;
        }
        String brand = input.getBrand().toLowerCase();
        String subBrand = StrUtil.blankToDefault(input.getSubBrand(), "").toLowerCase();
        String modelId = StrUtil.blankToDefault(input.getModelId(), "");
        String modelName = StrUtil.blankToDefault(input.getModelName(), "");
        String modelNoSpace = modelName.toLowerCase().replaceAll("\\s+", "");
        String faultText = (StrUtil.blankToDefault(fault.getFaultName(), "") + " " + StrUtil.blankToDefault(fault.getCustomText(), "")).toLowerCase();

        for (ModelRecallProgram p : recallList) {
            if (!Boolean.TRUE.equals(p.getEnabled())) {
                continue;
            }
            if (p.getBrand() == null || (!brand.equalsIgnoreCase(p.getBrand()) && !subBrand.equalsIgnoreCase(p.getBrand()))) {
                continue;
            }
            if (p.getEffectiveStartDate() != null && reportDate.isBefore(p.getEffectiveStartDate())) {
                continue;
            }
            if (p.getEffectiveEndDate() != null && reportDate.isAfter(p.getEffectiveEndDate())) {
                continue;
            }
            if (p.getFreeUntilDays() != null && calcStartDate != null) {
                long daysUsed = ChronoUnit.DAYS.between(calcStartDate, reportDate);
                if (daysUsed > p.getFreeUntilDays()) {
                    continue;
                }
            }

            // 机型匹配：优先 applicableModels JSON 数组，兼容 modelId / modelPattern
            boolean modelMatched = false;
            List<String> applicableModels = p.getApplicableModels();
            if (applicableModels != null && !applicableModels.isEmpty()) {
                for (String target : applicableModels) {
                    if (StrUtil.isBlank(target)) continue;
                    String cleanTarget = target.trim().toLowerCase();
                    String targetNoSpace = cleanTarget.replaceAll("\\s+", "");
                    if ("*".equals(cleanTarget)
                            || (!modelId.isEmpty() && modelId.equalsIgnoreCase(cleanTarget))
                            || (!modelNoSpace.isEmpty() && (modelNoSpace.equals(targetNoSpace) || modelNoSpace.contains(targetNoSpace)))) {
                        modelMatched = true;
                        break;
                    }
                }
            } else if (StrUtil.isNotBlank(p.getModelId()) && p.getModelId().equalsIgnoreCase(modelId)) {
                modelMatched = true;
            } else if (StrUtil.isNotBlank(p.getModelPattern())) {
                String pat = p.getModelPattern().trim();
                if ("*".equals(pat) || modelName.toLowerCase().contains(pat.toLowerCase())) {
                    modelMatched = true;
                }
            }
            if (!modelMatched) {
                continue;
            }

            // 部件与故障关键词匹配
            boolean compMatched = p.getFaultComponent() != null
                    && (p.getFaultComponent().equalsIgnoreCase(fault.getComponentType()) || "WHOLE".equalsIgnoreCase(p.getFaultComponent()));

            List<String> keywords = new ArrayList<>();
            if (p.getSymptomKeywords() != null) {
                for (String k : p.getSymptomKeywords()) {
                    if (StrUtil.isNotBlank(k)) keywords.add(k.trim().toLowerCase());
                }
            }
            if (keywords.isEmpty() && StrUtil.isNotBlank(p.getFaultPattern())) {
                for (String token : p.getFaultPattern().split("\\|")) {
                    if (StrUtil.isNotBlank(token)) keywords.add(token.trim().toLowerCase());
                }
            }

            boolean textMatched = keywords.stream().anyMatch(faultText::contains);
            if (keywords.isEmpty()) {
                if (compMatched) {
                    return p;
                }
            } else if ((compMatched && textMatched) || ("WHOLE".equalsIgnoreCase(p.getFaultComponent()) && textMatched)) {
                return p;
            }
        }
        return null;
    }

    /**
     * 匹配有效的附加商业保障。
     */
    private WarrantyParam findMatchedWarranty(List<WarrantyParam> warranties, String comp, LocalDate reportDate) {
        if (warranties == null || warranties.isEmpty()) {
            return null;
        }
        for (WarrantyParam w : warranties) {
            if (w.getEndDate() != null && reportDate.isAfter(w.getEndDate())) {
                continue;
            }
            if (w.getClaimRemainingCount() != null && w.getClaimRemainingCount() <= 0) {
                continue;
            }
            if ("WHOLE".equalsIgnoreCase(w.getCoverageScope())) {
                return w;
            }
            if (w.getCoveredComponents() != null && w.getCoveredComponents().contains(comp)) {
                return w;
            }
            // 险种模糊匹配部件
            if ("SCREEN".equalsIgnoreCase(w.getWarrantyType()) && "PANEL".equalsIgnoreCase(comp)) {
                return w;
            }
            if ("CARE".equalsIgnoreCase(w.getWarrantyType())) {
                return w;
            }
        }
        return null;
    }

    /**
     * 挑选最适宜的官方报价记录（综合考虑故障细分、严重程度与官方指导价优先规则）。
     */
    private PhoneRepairPrice pickBestPrice(List<PhoneRepairPrice> prices, String comp, FaultItemParam fault) {
        if (prices == null || prices.isEmpty()) {
            return null;
        }
        String category = mapComponentToCategory(comp);
        if (category == null) {
            return null;
        }
        List<PhoneRepairPrice> candidates = prices.stream()
                .filter(p -> p.getPriceCny() != null && !"官方未列出".equals(p.getStatus()))
                .filter(p -> (p.getPartCategory() != null && p.getPartCategory().contains(category)) || (p.getPartDetail() != null && p.getPartDetail().contains(category)))
                .toList();
        if (candidates.isEmpty()) {
            return null;
        }

        String compUpper = comp != null ? comp.toUpperCase() : "PANEL";
        String faultCode = fault != null && fault.getFaultCode() != null ? fault.getFaultCode() : "";
        String faultName = fault != null && fault.getFaultName() != null ? fault.getFaultName() : "";

        // 1. 屏幕部件针对性筛选：碎裂、漏液、绿线等属于总成级损坏，优先匹配“屏幕总成”或“内屏组件”，排除外屏玻璃维修
        if ("PANEL".equals(compUpper)) {
            boolean isSevere = "FAULT_SCREEN_BROKEN".equals(faultCode)
                    || "FAULT_SCREEN_LINE".equals(faultCode)
                    || Stream.of("碎", "漏液", "线", "失灵", "黑屏", "总成", "闪屏").anyMatch(faultName::contains);
            if (isSevere) {
                // 先优先匹配明确包含“总成”的备件（排除外屏）
                List<PhoneRepairPrice> assemblyCandidates = candidates.stream()
                        .filter(p -> {
                            String detail = p.getPartDetail() != null ? p.getPartDetail() : "";
                            return detail.contains("总成") && !detail.contains("外屏");
                        })
                        .toList();
                // 若无“总成”字样，再匹配“内屏”或“组件”
                if (assemblyCandidates.isEmpty()) {
                    assemblyCandidates = candidates.stream()
                            .filter(p -> {
                                String detail = p.getPartDetail() != null ? p.getPartDetail() : "";
                                return (detail.contains("内屏") || detail.contains("组件")) && !detail.contains("外屏");
                            })
                            .toList();
                }
                if (!assemblyCandidates.isEmpty()) {
                    List<PhoneRepairPrice> officialStd = assemblyCandidates.stream()
                            .filter(p -> "官方保外".equals(p.getPriceType()))
                            .toList();
                    if (!officialStd.isEmpty()) {
                        return officialStd.stream().min(Comparator.comparing(PhoneRepairPrice::getPriceCny)).orElse(officialStd.get(0));
                    }
                    return assemblyCandidates.stream().min(Comparator.comparing(PhoneRepairPrice::getPriceCny)).orElse(assemblyCandidates.get(0));
                }
            }
        }

        // 2. 摄像头部件针对性筛选：后摄故障优先匹配后摄模组或后置主摄
        if ("CAMERA".equals(compUpper)) {
            if ("FAULT_CAMERA_BLUR".equals(faultCode) || faultName.contains("后摄") || faultName.contains("主摄") || faultName.contains("马达")) {
                List<PhoneRepairPrice> rearMain = candidates.stream()
                        .filter(p -> {
                            String cat = p.getPartCategory() != null ? p.getPartCategory() : "";
                            String detail = p.getPartDetail() != null ? p.getPartDetail() : "";
                            return cat.contains("后置主") || cat.contains("相机模组") || detail.contains("后置主") || detail.contains("相机模组") || detail.contains("后摄");
                        })
                        .toList();
                if (!rearMain.isEmpty()) {
                    return rearMain.stream().min(Comparator.comparing(PhoneRepairPrice::getPriceCny)).orElse(rearMain.get(0));
                }
            }
        }

        // 3. 主板部件针对性筛选：进水/不开机优先匹配主板更换标准价
        if ("MAINBOARD".equals(compUpper)) {
            if ("FAULT_MAINBOARD_WATER".equals(faultCode) || faultName.contains("进水") || faultName.contains("进液") || faultName.contains("无法开机")) {
                List<PhoneRepairPrice> replaceMb = candidates.stream()
                        .filter(p -> {
                            String detail = p.getPartDetail() != null ? p.getPartDetail() : "";
                            return detail.contains("主板") && !detail.contains("维修") && !detail.contains("升级");
                        })
                        .toList();
                if (!replaceMb.isEmpty()) {
                    List<PhoneRepairPrice> officialStd = replaceMb.stream()
                            .filter(p -> "官方保外".equals(p.getPriceType()))
                            .toList();
                    if (!officialStd.isEmpty()) {
                        return officialStd.stream().min(Comparator.comparing(PhoneRepairPrice::getPriceCny)).orElse(officialStd.get(0));
                    }
                    return replaceMb.stream().min(Comparator.comparing(PhoneRepairPrice::getPriceCny)).orElse(replaceMb.get(0));
                }
            }
        }

        // 默认规则：优先官方保外标准价，若无则取活动价
        List<PhoneRepairPrice> officialStd = candidates.stream()
                .filter(p -> "官方保外".equals(p.getPriceType()))
                .toList();
        if (!officialStd.isEmpty()) {
            return officialStd.stream().min(Comparator.comparing(PhoneRepairPrice::getPriceCny)).orElse(officialStd.get(0));
        }
        return candidates.stream().min(Comparator.comparing(PhoneRepairPrice::getPriceCny)).orElse(candidates.get(0));
    }

    private String mapComponentToCategory(String comp) {
        if (comp == null) return null;
        return switch (comp.toUpperCase()) {
            case "PANEL" -> "屏幕";
            case "BATTERY" -> "电池";
            case "MAINBOARD" -> "主板";
            case "BACK_COVER" -> "后盖";
            case "CAMERA" -> "摄像头";
            case "CHARGING_PORT" -> "充电";
            case "SPEAKER" -> "扬声器";
            case "WHOLE" -> "整机";
            default -> null;
        };
    }

    /**
     * 汇总聚合多项故障判定结果。
     */
    private FunnelResult aggregateDispositions(
            FunnelInput input,
            LocalDate calcStartDate,
            LocalDate calcExpDate,
            int appliedMonths,
            String warrantySource,
            List<FaultItemDisposition> dispositions,
            List<PhoneRepairPrice> repairPrices,
            ResaleAssessment resaleAssessment
    ) {
        // 判定级别优先级排序：RECALL_FREE (1) > RETURN/REPLACE/FREE_REPAIR (1) > OFFICIAL_INSPECT (1) > COMMERCIAL_CLAIM (2) > OFFICIAL_PAID/THIRD_PARTY (3) > RECOMMEND_REPLACE/RECYCLE (3)
        int minTier = 3;
        String primaryStatus = "NEED_OFFLINE_QUOTE";
        String primaryReason = "RECOMMEND_REPAIR_OFFICIAL";

        boolean hasRecall = dispositions.stream().anyMatch(d -> "RECALL_FREE".equals(d.getVerdictAction()));
        boolean hasStatutoryFree = dispositions.stream().anyMatch(d -> List.of("RETURN", "REPLACE", "FREE_REPAIR").contains(d.getVerdictAction()));
        boolean hasInspect = dispositions.stream().anyMatch(d -> "OFFICIAL_INSPECT".equals(d.getVerdictAction()));
        boolean hasCommercial = dispositions.stream().anyMatch(d -> "COMMERCIAL_CLAIM".equals(d.getVerdictAction()));
        boolean hasRepair = dispositions.stream().anyMatch(d -> List.of("OFFICIAL_PAID", "THIRD_PARTY").contains(d.getVerdictAction()));
        boolean hasReplace = dispositions.stream().anyMatch(d -> List.of("RECOMMEND_REPLACE", "RECOMMEND_RECYCLE").contains(d.getVerdictAction()));
        boolean hasTier3SelfPaidFault = dispositions.stream().anyMatch(d -> d.getHitTier() != null && d.getHitTier() == 3);

        BigDecimal estimatedOfficialRepairFee = calculateAggregatedOfficialRepairFee(dispositions);
        ReplaceEvaluation replaceEval = resaleValuationService.evaluateReplacement(
                resaleAssessment,
                estimatedOfficialRepairFee,
                hasTier3SelfPaidFault,
                input.getOsSupported()
        );

        boolean strongReplace = ResaleValuationEngine.LEVEL_STRONG_RECOMMEND.equals(replaceEval.getRecommendationLevel());
        boolean considerReplace = ResaleValuationEngine.LEVEL_CONSIDER.equals(replaceEval.getRecommendationLevel());

        String overallVerdict;
        StringBuilder adviceBuilder = new StringBuilder();

        if (hasReplace || strongReplace) {
            minTier = 3;
            primaryStatus = "RECOMMEND_REPLACE";
            primaryReason = "RECOMMEND_REPLACE_HIGH_COST";
            overallVerdict = "RECOMMEND_REPLACE";
            if (hasStatutoryFree || hasRecall) {
                adviceBuilder.append("在国家法定或厂商官方保修期内，部分非人为故障项可全额免费保修，其余人为损坏/过保项");
            }
            if (StrUtil.isNotBlank(replaceEval.getReason())) {
                adviceBuilder.append(replaceEval.getReason());
            } else {
                adviceBuilder.append("维修综合费用接近或超过二手残值警戒线，建议停止大修转残值回收或换新；");
            }
        } else if (hasRepair) {
            minTier = 3;
            primaryStatus = "RECOMMEND_REPAIR";
            primaryReason = "RECOMMEND_REPAIR_OFFICIAL";
            overallVerdict = "RECOMMEND_REPAIR";
            if (hasStatutoryFree || hasRecall) {
                adviceBuilder.append("在国家法定或厂商官方保修期内，部分非人为故障项可全额免费保修，其余人为损坏/过保项需自费维修；");
            } else if (resaleAssessment == null || !resaleAssessment.isResaleAvailable()) {
                adviceBuilder.append("暂无该机型残值数据（后续支持智能估价），已按机龄与故障严重度给出自费维修参考；");
            } else {
                adviceBuilder.append("维修费用在残值可承受范围内，建议自费维修；");
            }
            if (considerReplace && StrUtil.isNotBlank(replaceEval.getReason())) {
                adviceBuilder.append(" ").append(replaceEval.getReason());
            }
        } else if (hasCommercial) {
            minTier = 2;
            primaryStatus = "COMMERCIAL_CLAIM";
            primaryReason = "COMMERCIAL_CLAIM_HIT";
            overallVerdict = "COMMERCIAL_CLAIM";
            adviceBuilder.append("处于商业保障有效期内，建议按理赔通道申请碎屏保/延保服务；");
        } else if (hasInspect) {
            minTier = 1;
            primaryStatus = "OFFICIAL_INSPECT";
            primaryReason = "OFFICIAL_INSPECT_PENDING";
            overallVerdict = "OFFICIAL_INSPECT";
            adviceBuilder.append("设备符合保修准入条件，故障原因需售后定责，建议送官方授权服务站免费检测；");
        } else if (hasRecall) {
            minTier = 1;
            primaryStatus = "OFFICIAL_RECALL";
            primaryReason = "RECALL_HIT";
            overallVerdict = "SPECIAL_RECALL";
            adviceBuilder.append("命中官方服务计划，可直接前往品牌官方售后中心享受免费召回检修；");
        } else if (hasStatutoryFree) {
            minTier = 1;
            primaryStatus = "STATUTORY_FREE";
            primaryReason = "STATUTORY_IN_WARRANTY";
            overallVerdict = "STATUTORY_FREE";
            adviceBuilder.append("在国家法定或厂商官方保修期内，非人为损坏项可全额免费保修；");
        } else {
            minTier = 3;
            primaryStatus = "NEED_OFFLINE_QUOTE";
            primaryReason = "PRICE_MISSING_NEED_QUOTE";
            overallVerdict = "NEED_OFFLINE_QUOTE";
            adviceBuilder.append("缺少报价数据，建议前往售后网点现场核价；");
        }

        // 拼接逐项简要动作
        List<String> actionPhrases = new ArrayList<>();
        for (FaultItemDisposition d : dispositions) {
            actionPhrases.add(d.getFaultName() + "：" + d.getActionDesc());
        }
        adviceBuilder.append("（清单：").append(String.join("；", actionPhrases)).append("）");

        // 一句话核心理由拼装
        String coreReason = dispositions.get(0).getReasonSummary();
        if (strongReplace && StrUtil.isNotBlank(replaceEval.getReason())) {
            coreReason = replaceEval.getReason();
        } else if (dispositions.size() > 1) {
            coreReason = "已对 " + dispositions.size() + " 项故障逐项核验：首选方案为" + dispositions.get(0).getActionDesc() + "，依据：" + dispositions.get(0).getReasonSummary();
        }

        String dataSourceGrade = (repairPrices != null && !repairPrices.isEmpty()) ? "LOCAL_RULE" : "FALLBACK_RULE";
        if (resaleAssessment != null && resaleAssessment.isFromNetwork()) {
            dataSourceGrade = "NETWORK_REF";
        }

        String recallAnnouncementUrl = dispositions.stream()
                .map(FaultItemDisposition::getRecallAnnouncementUrl)
                .filter(StrUtil::isNotBlank)
                .findFirst()
                .orElse(null);

        Map<String, Object> evidencePackage = new LinkedHashMap<>();
        evidencePackage.put("decisionFunnelVersion", "V2_FUNNEL");
        evidencePackage.put("calcStartDate", calcStartDate != null ? calcStartDate.toString() : null);
        evidencePackage.put("calcExpDate", calcExpDate != null ? calcExpDate.toString() : null);
        evidencePackage.put("appliedWarrantyMonths", appliedMonths);
        evidencePackage.put("warrantySource", warrantySource);
        evidencePackage.put("modelId", input.getModelId());
        evidencePackage.put("modelName", input.getModelName());
        evidencePackage.put("estimatedOfficialRepairFee", estimatedOfficialRepairFee);
        evidencePackage.put("resaleAssessment", toResaleEvidenceMap(resaleAssessment));
        evidencePackage.put("replaceEvaluation", toReplaceEvidenceMap(replaceEval));
        if (recallAnnouncementUrl != null) {
            evidencePackage.put("recallAnnouncementUrl", recallAnnouncementUrl);
        }

        Map<String, Object> nextAction = new LinkedHashMap<>();
        nextAction.put("type", "ACTION_GUIDE");
        nextAction.put("verdict", overallVerdict);
        nextAction.put("hint", adviceBuilder.toString());

        return FunnelResult.builder()
                .decisionFunnelVersion("V2_FUNNEL")
                .overallVerdict(overallVerdict)
                .overallAdvice(adviceBuilder.toString())
                .coreReason(coreReason)
                .dataSourceGrade(dataSourceGrade)
                .calcStartDate(calcStartDate)
                .calcExpDate(calcExpDate)
                .appliedWarrantyMonths(appliedMonths)
                .warrantySource(warrantySource)
                .verdictLevel(minTier)
                .verdictStatus(primaryStatus)
                .primaryReasonCode(primaryReason)
                .itemDispositions(dispositions)
                .estimatedOfficialRepairFee(estimatedOfficialRepairFee)
                .resaleAssessment(resaleAssessment)
                .replaceEvaluation(replaceEval)
                .recallAnnouncementUrl(recallAnnouncementUrl)
                .evidencePackage(evidencePackage)
                .nextAction(nextAction)
                .build();
    }

    /**
     * 汇总多故障预修官方总估价（与前端展示口径完全一致）：
     * 1. 全为一级免费/待定 -> 0
     * 2. 二级商业理赔 -> 累加免赔额
     * 3. 三级自费 -> 同部件去重取最高备件价 + 同机只收一次最高人工费
     */
    private BigDecimal calculateAggregatedOfficialRepairFee(List<FaultItemDisposition> dispositions) {
        if (dispositions == null || dispositions.isEmpty()) {
            return BigDecimal.ZERO;
        }
        boolean allTier1 = dispositions.stream().allMatch(d -> d.getHitTier() != null && d.getHitTier() == 1);
        if (allTier1) {
            return BigDecimal.ZERO;
        }

        BigDecimal tier2Total = BigDecimal.ZERO;
        Map<String, BigDecimal> maxPartByComp = new LinkedHashMap<>();
        BigDecimal maxLabor = BigDecimal.ZERO;

        for (FaultItemDisposition d : dispositions) {
            if (d.getHitTier() == null) continue;
            if (d.getHitTier() == 2) {
                if (d.getInsuranceDeductible() != null) {
                    tier2Total = tier2Total.add(d.getInsuranceDeductible());
                }
            } else if (d.getHitTier() == 3) {
                String compKey = StrUtil.blankToDefault(d.getComponentType(), StrUtil.blankToDefault(d.getFaultCode(), "UNKNOWN"));
                BigDecimal part = (d.getOfficialPartPrice() != null && d.getOfficialPartPrice().compareTo(BigDecimal.ZERO) > 0)
                        ? d.getOfficialPartPrice()
                        : (d.getOfficialTotalFee() != null && d.getOfficialTotalFee().compareTo(BigDecimal.ZERO) > 0 ? d.getOfficialTotalFee() : BigDecimal.ZERO);
                if (part.compareTo(BigDecimal.ZERO) > 0) {
                    BigDecimal existing = maxPartByComp.getOrDefault(compKey, BigDecimal.ZERO);
                    if (part.compareTo(existing) > 0) {
                        maxPartByComp.put(compKey, part);
                    }
                    BigDecimal labor = d.getOfficialLaborFee() != null ? d.getOfficialLaborFee() : BigDecimal.ZERO;
                    if (labor.compareTo(maxLabor) > 0) {
                        maxLabor = labor;
                    }
                }
            }
        }

        BigDecimal tier3PartsSum = maxPartByComp.values().stream().reduce(BigDecimal.ZERO, BigDecimal::add);
        return tier2Total.add(tier3PartsSum).add(maxLabor).setScale(2, RoundingMode.HALF_UP);
    }

    private Map<String, Object> toResaleEvidenceMap(ResaleAssessment r) {
        Map<String, Object> map = new LinkedHashMap<>();
        if (r == null) {
            map.put("resaleAvailable", false);
            return map;
        }
        map.put("modelId", r.getModelId());
        map.put("modelName", r.getModelName());
        map.put("resaleAvailable", r.isResaleAvailable());
        map.put("intactResaleValue", r.getIntactResaleValue());
        map.put("currentResaleValue", r.getCurrentResaleValue());
        map.put("damageDeductionAmount", r.getDamageDeductionAmount());
        map.put("damageDeductionRatio", r.getDamageDeductionRatio());
        map.put("resaleFloorApplied", r.isResaleFloorApplied());
        map.put("resaleFloorValue", r.getResaleFloorValue());
        map.put("launchPrice", r.getLaunchPrice());
        map.put("ageYears", r.getAgeYears());
        map.put("ageDepreciationFactor", r.getAgeDepreciationFactor());
        map.put("resaleSource", r.getResaleSource());
        map.put("resaleSourceDesc", r.getResaleSourceDesc());
        map.put("fromNetwork", r.isFromNetwork());
        List<Map<String, Object>> itemMaps = new ArrayList<>();
        if (r.getDeductionItems() != null) {
            for (ResaleDeductionItem item : r.getDeductionItems()) {
                Map<String, Object> im = new LinkedHashMap<>();
                im.put("componentType", item.getComponentType());
                im.put("componentLabel", item.getComponentLabel());
                im.put("faultName", item.getFaultName());
                im.put("deductionRatio", item.getDeductionRatio());
                im.put("deductionAmount", item.getDeductionAmount());
                im.put("reason", item.getReason());
                itemMaps.add(im);
            }
        }
        map.put("deductionItems", itemMaps);
        return map;
    }

    private Map<String, Object> toReplaceEvidenceMap(ReplaceEvaluation e) {
        Map<String, Object> map = new LinkedHashMap<>();
        if (e == null) {
            map.put("recommendationLevel", ResaleValuationEngine.LEVEL_NONE);
            map.put("suggestReplace", false);
            return map;
        }
        map.put("recommendationLevel", e.getRecommendationLevel());
        map.put("suggestReplace", e.isSuggestReplace());
        map.put("repairToIntactRatio", e.getRepairToIntactRatio());
        map.put("repairToCurrentRatio", e.getRepairToCurrentRatio());
        map.put("considerRatioThreshold", e.getConsiderRatioThreshold());
        map.put("recommendRatioThreshold", e.getRecommendRatioThreshold());
        map.put("reason", e.getReason());
        return map;
    }
}
