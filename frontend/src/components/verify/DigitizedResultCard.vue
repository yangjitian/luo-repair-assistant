<script setup lang="ts">
import { computed } from 'vue'
import type {
  OfficialServiceLinksVO,
  PhoneModelVO,
  PublicDecisionConfigVO,
  ResaleAssessmentVO,
  VerifyRecordDetailVO,
  VerifyResultVO,
} from '@/api/types'

interface Props {
  // 核验结果对象（支持核验页 VerifyResultVO 或记录详情页 VerifyRecordDetailVO）
  result?: VerifyResultVO | VerifyRecordDetailVO | null
  // 关联机型（提供 launchPrice, resaleValue, releaseDate, osSupported 等）
  modelObj?: PhoneModelVO | null
  // 轻量实时残值预览（在未生成结果或 0 故障阶段提前展示）
  resalePreview?: ResaleAssessmentVO | null
  resaleLoading?: boolean
  // 公共决策配置（用于动态换新阈值刻度展示）
  decisionConfig?: PublicDecisionConfigVO | null
  // 选填附加保障
  warrantyType?: string | null
  warrantyEndDate?: string | null
  deductibleAmount?: number | null
  // 加载与错误态
  loading?: boolean
  // 是否正在后台就地实时计价（不卸载卡片，仅数字变化）
  updating?: boolean
  error?: string | null
  // 是否处于数据待刷新状态
  isStale?: boolean
}

const props = withDefaults(defineProps<Props>(), {
  result: null,
  modelObj: null,
  resalePreview: null,
  resaleLoading: false,
  decisionConfig: null,
  warrantyType: 'NONE',
  warrantyEndDate: '',
  deductibleAmount: undefined,
  loading: false,
  updating: false,
  error: null,
  isStale: false,
})

const emit = defineEmits<{
  (e: 'refresh'): void
}>()

function today(): string {
  return new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Shanghai' }).format(new Date())
}
const todayStr = today()

const hasCardContext = computed(
  () => Boolean(props.result || props.resalePreview || props.modelObj),
)

const recommendThreshold = computed<number>(
  () =>
    props.result?.replaceRecommendRatio ??
    props.decisionConfig?.replacement_thresholds?.strong_recommend_ratio ??
    0.5,
)

const considerThreshold = computed<number>(
  () =>
    props.result?.replaceConsiderRatio ??
    props.decisionConfig?.replacement_thresholds?.consider_ratio ??
    0.35,
)

function sanitizeExternalUrl(url: string | null | undefined): string | null {
  if (!url) return null
  const trimmed = url.trim()
  if (/^https?:\/\//i.test(trimmed)) {
    return trimmed
  }
  return null
}

const officialLinks = computed<{
  brandLabel: string
  warrantyQueryUrl: string | null
  serviceCenterUrl: string | null
  sparePartPriceUrl: string | null
  recallAnnouncementUrl: string | null
  officialSupportPhone: string | null
} | null>(() => {
  const raw: OfficialServiceLinksVO | null | undefined = props.result?.officialServiceLinks
  if (!raw) return null
  const warrantyQueryUrl = sanitizeExternalUrl(raw.warrantyQueryUrl)
  const serviceCenterUrl = sanitizeExternalUrl(raw.serviceCenterUrl)
  const sparePartPriceUrl = sanitizeExternalUrl(raw.sparePartPriceUrl)
  const recallAnnouncementUrl = sanitizeExternalUrl(raw.recallAnnouncementUrl)
  const officialSupportPhone = raw.officialSupportPhone?.trim() || null
  if (
    !warrantyQueryUrl &&
    !serviceCenterUrl &&
    !sparePartPriceUrl &&
    !recallAnnouncementUrl &&
    !officialSupportPhone
  ) {
    return null
  }
  const brandLabel = raw.brandCn?.trim() || raw.brand?.trim() || '品牌官方'
  return {
    brandLabel,
    warrantyQueryUrl,
    serviceCenterUrl,
    sparePartPriceUrl,
    recallAnnouncementUrl,
    officialSupportPhone,
  }
})

const activeResale = computed<ResaleAssessmentVO | null>(() => {
  if (props.result?.resaleAssessment) {
    return props.result.resaleAssessment
  }
  if (props.resalePreview) {
    return props.resalePreview
  }
  if (props.modelObj) {
    const hasVal = props.modelObj.resaleValue != null && props.modelObj.resaleValue > 0
    return {
      modelId: props.modelObj.modelId,
      modelName: props.modelObj.modelName,
      resaleAvailable: hasVal,
      intactResaleValue: hasVal ? props.modelObj.resaleValue! : null,
      currentResaleValue: hasVal ? props.modelObj.resaleValue! : null,
      damageDeductionAmount: 0,
      damageDeductionRatio: 0,
      resaleFloorApplied: false,
      resaleFloorValue: hasVal ? Math.round(props.modelObj.resaleValue! * 0.12) : null,
      launchPrice: props.modelObj.launchPrice ?? null,
      ageYears: null,
      ageDepreciationFactor: null,
      resaleSource: hasVal ? 'MODEL_BASELINE' : 'UNAVAILABLE',
      resaleSourceDesc: hasVal ? '本地机型库完好参考残值' : '暂无残值数据（后续支持智能估价）',
      fromNetwork: false,
      deductionItems: [],
    }
  }
  return null
})

/* ---------------- 1. 结论徽标 ---------------- */
const verdictBadge = computed(() => {
  if (!props.result) {
    if (props.modelObj || props.resalePreview) {
      return {
        text: '评 · 已加载机型残值基线',
        tone: 'info',
        desc: '请勾选故障项，系统将同步核算预估维修价、折损后残值与换新建议',
      }
    }
    return null
  }
  const verdict = props.result.overallVerdict
  if (
    verdict === 'STATUTORY_FREE' ||
    verdict === 'FREE_REPAIR' ||
    verdict === 'SPECIAL_RECALL' ||
    verdict === 'OFFICIAL_FREE' ||
    verdict === 'OFFICIAL_RECALL'
  ) {
    return {
      text: '修 · 官方免费保修',
      tone: 'success',
      desc: '符合法定三包或特例召回条件，享官方全额免费修复',
    }
  }
  if (verdict === 'OFFICIAL_INSPECT') {
    return {
      text: '检 · 官方检测定责',
      tone: 'info',
      desc: '设备符合在保条件，故障责任待售后服务网点现场检测判定',
    }
  }
  if (verdict === 'COMMERCIAL_CLAIM' || verdict === 'INSURANCE_CLAIM') {
    return {
      text: '修 · 商业保险理赔',
      tone: 'info',
      desc: '商业碎屏险/延保生效中，支付自付额即可修复',
    }
  }
  if (
    verdict === 'RECOMMEND_REPAIR' ||
    verdict === 'PAID_REPAIR_ECONOMIC'
  ) {
    return {
      text: '修 · 建议自费维修',
      tone: 'primary',
      desc: '维修报价未触及残值换新红线，自费维修具备经济价值',
    }
  }
  if (
    verdict === 'RECOMMEND_REPLACE' ||
    verdict === 'REPLACE_RECOMMENDED'
  ) {
    return {
      text: '换 · 建议直接换新机',
      tone: 'danger',
      desc: `预修成本已击穿 ${Math.round(recommendThreshold.value * 100)}% 残值红线或高于当前残值，修不如换`,
    }
  }
  if (verdict === 'NEED_OFFLINE_QUOTE') {
    return {
      text: '询 · 需现场核价',
      tone: 'warning',
      desc: '当前机型备件需前往品牌官方售后中心现场核价',
    }
  }
  if (verdict === 'INFO_CONFLICT') {
    return {
      text: '拦 · 事实逻辑冲突',
      tone: 'warning',
      desc: '录入凭据与渠道或发布日自相矛盾，信息需核实',
    }
  }
  return {
    text: '评 · 综合处置方案',
    tone: 'neutral',
    desc: props.result.coreReason || '已完成多维核验评估',
  }
})

/* ---------------- 2. 主数字行（三个，等宽并排） ---------------- */
const mainNumbers = computed(() => {
  if (!hasCardContext.value) return null

  const resale = activeResale.value
  const resaleAvailable = Boolean(resale?.resaleAvailable && resale.currentResaleValue != null)
  const intactResaleValue = resaleAvailable ? resale!.intactResaleValue : null
  const currentResaleValue = resaleAvailable ? resale!.currentResaleValue : null
  const damageDeductionAmount = resale?.damageDeductionAmount ?? 0
  const damageDeductionRatio = resale?.damageDeductionRatio ?? 0

  // 未产生核验结果（仅选机型 / 0 故障）时：提前并列展示残值，维修价显示 ¥0 待勾选故障
  if (!props.result) {
    return {
      repairFee: 0,
      repairFeeUnverified: false,
      repairNote: '待勾选故障',
      intactResaleValue,
      currentResaleValue,
      resaleAvailable,
      resaleUnverified: !resaleAvailable,
      damageDeductionAmount,
      damageDeductionRatio,
      resaleFloorApplied: Boolean(resale?.resaleFloorApplied),
      ratioText: '—',
      ratioPct: null as number | null,
      ratioTone: 'neutral',
      ratioSubNote: resaleAvailable ? '勾选故障后对比' : '暂无残值数据',
      ratioUnverified: !resaleAvailable,
      hasTier3SelfPaid: false,
    }
  }

  const disps = props.result.faultDispositions || []

  // 1. 预估维修价（优先采用后端同源汇总值，兼容历史旧记录前端兜底聚合）
  let repairFee: number | null = props.result.estimatedOfficialRepairFee ?? null
  let repairFeeUnverified = false
  let repairNote = '官方指导价'

  const allTier1 = disps.length > 0 && disps.every((d) => d.hitTier === 1)
  const tier2Items = disps.filter((d) => d.hitTier === 2)
  const tier3Items = disps.filter((d) => d.hitTier === 3)
  const hasTier1Free = disps.some(
    (d) => d.hitTier === 1 && ['FREE_REPAIR', 'RETURN', 'REPLACE', 'RECALL_FREE'].includes(d.verdictAction),
  )
  const hasTier1Inspect = disps.some((d) => d.hitTier === 1 && d.verdictAction === 'OFFICIAL_INSPECT')

  let unpricedCount = 0
  tier3Items.forEach((d) => {
    const price =
      d.officialPartPrice !== undefined && d.officialPartPrice !== null && d.officialPartPrice > 0
        ? d.officialPartPrice
        : d.officialTotalFee && d.officialTotalFee > 0
          ? d.officialTotalFee
          : 0
    if (price <= 0) {
      unpricedCount++
    }
  })

  if (allTier1) {
    repairFee = 0
    repairNote = hasTier1Inspect ? '待售后定责' : '三包/召回全免'
  } else {
    if (repairFee === null) {
      let tier2Total = 0
      if (tier2Items.length > 0) {
        tier2Total = tier2Items.reduce((acc, d) => acc + (d.insuranceDeductible ?? props.deductibleAmount ?? 0), 0)
      }
      const componentMaxPartPrice = new Map<string, number>()
      let maxLabor = 0
      tier3Items.forEach((d) => {
        const compKey = d.componentType || d.faultCode || 'UNKNOWN'
        const price =
          d.officialPartPrice !== undefined && d.officialPartPrice !== null && d.officialPartPrice > 0
            ? d.officialPartPrice
            : d.officialTotalFee && d.officialTotalFee > 0
              ? d.officialTotalFee
              : 0
        if (price > 0) {
          const curMax = componentMaxPartPrice.get(compKey) || 0
          if (price > curMax) {
            componentMaxPartPrice.set(compKey, price)
          }
          const labor = d.officialLaborFee || 0
          if (labor > maxLabor) {
            maxLabor = labor
          }
        }
      })
      const tier3PartsSum = Array.from(componentMaxPartPrice.values()).reduce((sum, p) => sum + p, 0)
      repairFee = tier2Total + tier3PartsSum + maxLabor
    }

    const hasPricedTier3 = (repairFee ?? 0) > 0 && unpricedCount < tier3Items.length
    const hasUnpricedTier3 = tier3Items.length > 0 && unpricedCount > 0

    if (tier3Items.length > 0 && unpricedCount === tier3Items.length && tier2Items.length === 0) {
      repairFee = null
      repairFeeUnverified = true
      repairNote = '暂无官方标价'
    } else {
      repairFeeUnverified = hasUnpricedTier3
      if (hasTier1Free && hasPricedTier3) {
        repairNote = '部分在保已免收'
      } else if (tier2Items.length > 0 && hasPricedTier3) {
        repairNote = hasUnpricedTier3 ? '自付+部分备件' : '自付与工料总计'
      } else if (tier2Items.length > 0 && tier3Items.length === 0) {
        repairNote = '商业保障自付额'
      } else {
        repairNote = hasUnpricedTier3 ? '部分备件待核' : '官方工料费总计'
      }
    }
  }

  // 3. 维修价占完好残值比
  const recTh = recommendThreshold.value
  const conTh = considerThreshold.value
  const hasTier3SelfPaid = tier3Items.length > 0
  let ratioText = '—'
  let ratioPct: number | null = null
  let ratioTone = 'neutral'
  let ratioSubNote = '在安全区间内'
  let ratioUnverified = false

  if (repairFee === 0) {
    ratioText = '0.0%'
    ratioPct = 0
    ratioTone = 'success'
    ratioSubNote = allTier1 ? '免费保障不计费' : '在安全区间内'
    ratioUnverified = false
  } else if (
    repairFee !== null &&
    resaleAvailable &&
    intactResaleValue != null &&
    intactResaleValue > 0
  ) {
    const ratio = props.result.repairToIntactRatio ?? repairFee / intactResaleValue
    ratioPct = ratio * 100
    ratioText = `${ratioPct.toFixed(1)}%`
    if (
      hasTier3SelfPaid &&
      (props.result.replaceRecommendation === 'STRONG_RECOMMEND' ||
        ratio >= recTh ||
        (currentResaleValue != null && repairFee > currentResaleValue))
    ) {
      ratioTone = 'danger'
      ratioSubNote =
        currentResaleValue != null && repairFee > currentResaleValue
          ? '已超折损后残值'
          : `超 ${Math.round(recTh * 100)}% 红线`
    } else if (
      hasTier3SelfPaid &&
      (props.result.replaceRecommendation === 'CONSIDER' || ratio >= conTh)
    ) {
      ratioTone = 'warning'
      ratioSubNote = `超 ${Math.round(conTh * 100)}% 警戒`
    } else {
      ratioTone = 'success'
      ratioSubNote = hasTier3SelfPaid ? '在安全区间内' : '保障赔付区间'
    }
    ratioUnverified = repairFeeUnverified
  } else {
    ratioText = '—'
    ratioUnverified = true
    ratioSubNote = resaleAvailable ? '缺官方标价' : '暂无残值数据'
  }

  return {
    repairFee,
    repairFeeUnverified,
    repairNote,
    intactResaleValue,
    currentResaleValue,
    resaleAvailable,
    resaleUnverified: !resaleAvailable,
    damageDeductionAmount,
    damageDeductionRatio,
    resaleFloorApplied: Boolean(resale?.resaleFloorApplied),
    ratioText,
    ratioPct,
    ratioTone,
    ratioSubNote,
    ratioUnverified,
    hasTier3SelfPaid,
  }
})

/* ---------------- 2.5 对比进度条与换新推荐 ---------------- */
const resaleCompareView = computed(() => {
  if (!mainNumbers.value || !mainNumbers.value.resaleAvailable) return null
  const intact = mainNumbers.value.intactResaleValue
  const current = mainNumbers.value.currentResaleValue
  if (!intact || intact <= 0 || current == null) return null

  const currentKeepPct = Math.max(0, Math.min(100, Math.round((current / intact) * 1000) / 10))
  const deductionPct = Math.round((mainNumbers.value.damageDeductionRatio ?? 0) * 1000) / 10
  const repairFee = mainNumbers.value.repairFee
  const repairPctRaw = repairFee != null ? Math.round((repairFee / intact) * 1000) / 10 : 0
  const repairBarWidth = Math.max(0, Math.min(100, repairPctRaw))

  const recLevel = props.result?.replaceRecommendation || 'NONE'
  let repairBarTone = 'success'
  if (recLevel === 'STRONG_RECOMMEND' || mainNumbers.value.ratioTone === 'danger') {
    repairBarTone = 'danger'
  } else if (recLevel === 'CONSIDER' || mainNumbers.value.ratioTone === 'warning') {
    repairBarTone = 'warning'
  }

  return {
    intact,
    current,
    currentKeepPct,
    deductionPct,
    deductionItems: activeResale.value?.deductionItems || [],
    floorApplied: mainNumbers.value.resaleFloorApplied,
    floorValue: activeResale.value?.resaleFloorValue ?? Math.round(intact * 0.12),
    repairFee,
    repairPctRaw,
    repairBarWidth,
    repairBarTone,
    recommendThresholdPct: Math.round(recommendThreshold.value * 100),
    considerThresholdPct: Math.round(considerThreshold.value * 100),
  }
})

const replaceBanner = computed(() => {
  if (!props.result) return null
  const level = props.result.replaceRecommendation
  if (level !== 'STRONG_RECOMMEND' && level !== 'CONSIDER') {
    return null
  }
  return {
    level,
    title: level === 'STRONG_RECOMMEND' ? '换新推荐 · 强烈建议换新机' : '性价比提醒 · 维修性价比偏低，可考虑换新',
    reason:
      props.result.replaceReason ||
      '当前预估维修成本偏高，建议结合整机折损残值评估以旧换新方案。',
  }
})

/* ---------------- 3. 次要数字与进度条 ---------------- */
const secondaryNumbers = computed(() => {
  if (!props.result) return null

  // 1. 保修状态与剩余天数
  let warrantyTitle = '在保'
  let warrantyDaysText = '生效中'
  let warrantyTone = 'success'
  let warrantyUnverified = false

  if (!props.result.calcExpDate) {
    warrantyTitle = '到期期待查'
    warrantyDaysText = '起算日待核实'
    warrantyTone = 'warning'
    warrantyUnverified = true
  } else {
    const expTime = new Date(props.result.calcExpDate).getTime()
    const nowTime = new Date(todayStr).getTime()
    const diffDays = Math.round((expTime - nowTime) / (1000 * 3600 * 24))

    if (diffDays >= 0) {
      warrantyTitle = '法定在保'
      warrantyDaysText = `剩余 ${diffDays} 天`
      warrantyTone = 'success'
    } else {
      warrantyTitle = '已过保'
      warrantyDaysText = `超期 ${Math.abs(diffDays)} 天`
      warrantyTone = 'danger'
    }

    if (
      (props.warrantyType === 'ACCIDENTAL_SCREEN' || props.warrantyType === 'OFFICIAL_EXTENDED') &&
      (!props.warrantyEndDate || props.warrantyEndDate >= todayStr)
    ) {
      warrantyTitle = '附加保障中'
      warrantyTone = 'info'
    }
  }

  // 2. 已使用年限 / 预期寿命进度条（基准 4.5 年）
  const startDateStr = props.result.calcStartDate
  let usedYears = 0
  let usedPercent = 0
  let lifespanText = '—'

  if (startDateStr) {
    const startMs = new Date(startDateStr).getTime()
    const nowMs = new Date(todayStr).getTime()
    const diffYears = Math.max(0, (nowMs - startMs) / (1000 * 3600 * 24 * 365.25))
    usedYears = Math.round(diffYears * 10) / 10
    usedPercent = Math.min(100, Math.round((usedYears / 4.5) * 100))
    lifespanText = `已用 ${usedYears} 年 / 4.5 年基准`
  }

  // 3. 系统更新支持剩余时间
  let osTitle = '系统维护中'
  let osSub = '官方支持周期内'
  let osUnverified = false

  if (props.modelObj) {
    if (props.modelObj.osSupported === false) {
      osTitle = '大版本已停更'
      osSub = '停止大版本更新'
    } else if (props.modelObj.releaseDate) {
      const relYear = new Date(props.modelObj.releaseDate).getFullYear()
      const curYear = new Date().getFullYear()
      const endYear = relYear + 4
      const remain = endYear - curYear
      if (remain > 0) {
        osTitle = `剩余约 ${remain} 年`
        osSub = `大版本维护至 ${endYear}`
      } else {
        osTitle = '安全维护期'
        osSub = `上市超 ${curYear - relYear} 年`
      }
    } else if (props.modelObj.osSupported === true) {
      osTitle = '持续维护中'
      osSub = '享受官方更新'
    } else {
      osTitle = '周期未标注'
      osSub = '待官方确认'
      osUnverified = true
    }
  } else {
    osTitle = '周期待查'
    osSub = '未关联机型'
    osUnverified = true
  }

  return {
    warrantyTitle,
    warrantyDaysText,
    warrantyTone,
    warrantyUnverified,
    usedYears,
    usedPercent,
    lifespanText,
    osTitle,
    osSub,
    osUnverified,
  }
})

/* ---------------- 4. 保障时间轴分段条 ---------------- */
const timelineSegments = computed(() => {
  if (!props.result || !props.result.calcStartDate) return null

  const startMs = new Date(props.result.calcStartDate).getTime()
  const expMs = props.result.calcExpDate
    ? new Date(props.result.calcExpDate).getTime()
    : startMs + 365 * 24 * 3600 * 1000
  const nowMs = new Date(todayStr).getTime()

  let extMs = expMs
  if (props.warrantyEndDate) {
    const parsedExt = new Date(props.warrantyEndDate).getTime()
    if (parsedExt > expMs) extMs = parsedExt
  }

  const endMs = Math.max(extMs, nowMs) + 60 * 24 * 3600 * 1000
  const totalDuration = Math.max(1, endMs - startMs)

  const officialWidth = Math.min(100, Math.max(5, ((expMs - startMs) / totalDuration) * 100))
  const extWidth =
    extMs > expMs
      ? Math.min(100 - officialWidth, Math.max(5, ((extMs - expMs) / totalDuration) * 100))
      : 0
  const cursorLeft = Math.min(100, Math.max(0, ((nowMs - startMs) / totalDuration) * 100))

  return {
    officialWidth,
    extWidth,
    cursorLeft,
    startDate: props.result.calcStartDate,
    expDate: props.result.calcExpDate || '保修到期',
    extEndDate: props.warrantyEndDate || '',
  }
})

/* ---------------- 5. 为什么 (Why This Result) - 最多3条，每条1句 ---------------- */
const whyItems = computed<string[]>(() => {
  if (!props.result) {
    if (activeResale.value) {
      return activeResale.value.resaleAvailable
        ? [
            `已按机龄与本地基线估算当前完好残值约 ¥${activeResale.value.intactResaleValue}（${activeResale.value.resaleSourceDesc}）。`,
            '请勾选或添加故障项，系统将实时扣除物损折旧并给出维修/换新决策。',
          ]
        : [
            '暂无残值数据（后续支持智能估价），勾选故障后将依据三包政策、官方备件价与机龄系统状态给出处置倾向。',
          ]
    }
    return []
  }

  const items: string[] = []

  // 1. 成本与残值依据
  if (mainNumbers.value) {
    if (mainNumbers.value.repairFee === 0) {
      items.push('符合免费保修/召回或待定责准入条件，当前预估维修自付成本 ¥0.00。')
    } else if (!mainNumbers.value.resaleAvailable) {
      items.push('暂无残值数据（后续支持智能估价），本次结论基于官方备件报价、机龄及系统维护周期推算。')
    } else if (mainNumbers.value.repairFee != null && mainNumbers.value.intactResaleValue) {
      const intact = mainNumbers.value.intactResaleValue
      const current = mainNumbers.value.currentResaleValue ?? intact
      if (props.result.replaceRecommendation === 'STRONG_RECOMMEND') {
        items.push(
          `预估官方维修费 ¥${mainNumbers.value.repairFee} 占完好残值（¥${intact}）的 ${mainNumbers.value.ratioText}（当前折损残值 ¥${current}），已击穿换新红线。`,
        )
      } else if (props.result.replaceRecommendation === 'CONSIDER') {
        const conPct = Math.round(considerThreshold.value * 100)
        const recPct = Math.round(recommendThreshold.value * 100)
        items.push(
          `预估官方维修费 ¥${mainNumbers.value.repairFee} 占完好残值（¥${intact}）的 ${mainNumbers.value.ratioText}（当前折损残值 ¥${current}），处于 ${conPct}%–${recPct}% 性价比偏低区间。`,
        )
      } else {
        items.push(
          `预估官方维修费 ¥${mainNumbers.value.repairFee} 占完好残值（¥${intact}）的 ${mainNumbers.value.ratioText}（当前折损残值 ¥${current}），处于安全维修区间。`,
        )
      }
    }
  }

  // 2. 质保依据
  if (secondaryNumbers.value) {
    if (secondaryNumbers.value.warrantyTitle.includes('在保')) {
      items.push(`设备处于法定质保期内（${secondaryNumbers.value.warrantyDaysText}），非人为性能故障依法享免收备件与工时费。`)
    } else if (secondaryNumbers.value.warrantyTitle.includes('过保')) {
      items.push(`设备已超出法定 12 个月保修期（${secondaryNumbers.value.warrantyDaysText}），后续维修按官方标准工料自费核算。`)
    }
  }

  // 3. 系统寿命依据
  if (secondaryNumbers.value && !secondaryNumbers.value.osUnverified) {
    if (secondaryNumbers.value.osTitle.includes('停更')) {
      items.push('该机型已停止大版本操作系统更新，硬件寿命接近周期尾声。')
    } else {
      items.push(`该机型大版本系统处于活跃维护期（${secondaryNumbers.value.osTitle}），修复后仍具备稳定服役价值。`)
    }
  }

  return items.slice(0, 3)
})

/* ---------------- 6. 行动建议 - 严格1句话 ---------------- */
const actionAdvice = computed<string>(() => {
  if (!props.result) return ''
  if (props.result.overallAdvice) {
    return props.result.overallAdvice
  }
  const v = props.result.overallVerdict
  if (v === 'STATUTORY_FREE' || v === 'FREE_REPAIR' || v === 'SPECIAL_RECALL') {
    return '建议携带购机凭证前往官方授权网点申请法定三包免费检修。'
  }
  if (v === 'COMMERCIAL_CLAIM' || v === 'INSURANCE_CLAIM') {
    return '建议联系承保方申请商业碎屏险理赔，支付自付额完成官方维修。'
  }
  if (v === 'RECOMMEND_REPLACE' || v === 'REPLACE_RECOMMENDED') {
    return '预修报价已击穿残值红线，建议停止自费大修转官方以旧换新或残值回收。'
  }
  return '建议前往品牌官方直营店或授权服务中心现场核价自费维修。'
})
</script>

<template>
  <div class="digitized-result-root">
    <!-- 状态 A：首次加载（仅在没有任何机型上下文时展示整块 loading 遮罩） -->
    <div v-if="loading && !hasCardContext" class="digitized-loading-box">
      <div class="mini-spinner" />
      <span class="loading-text">正在依据官方机型价目表与残值基线实时计算…</span>
    </div>

    <!-- 状态 B：首次错误态（仅在无上下文时展示整块 error） -->
    <div v-else-if="error && !hasCardContext" class="digitized-error-box">
      <span class="error-badge">核验异常</span>
      <p class="error-msg">{{ error }}</p>
    </div>

    <!-- 状态 C：空数据占位 -->
    <div v-else-if="!hasCardContext" class="digitized-empty-placeholder">
      请先在左侧选择手机品牌与具体型号
    </div>

    <!-- 状态 D：正常数字化结果卡片（选定机型即刻同屏展示官方估价与残值） -->
    <div v-else class="digitized-card">
      <!-- 0. 待更新状态轻量提示条 -->
      <div v-if="isStale && !updating" class="stale-indicator-banner">
        <span class="stale-dot" />
        <span class="stale-text">表单选择已修改，点击「查看结果」更新核验</span>
        <button type="button" class="stale-btn" @click="emit('refresh')">更新结果</button>
      </div>

      <!-- 1. 结论徽标与局部计算指示器 -->
      <div class="verdict-banner-row">
        <span class="verdict-badge" :class="`tone-${verdictBadge?.tone}`">
          {{ verdictBadge?.text }}
        </span>
        <div class="header-status-side">
          <span v-if="updating || resaleLoading" class="inline-calc-pill">
            <span class="pulse-dot" />
            <span class="calc-text">实时计价中…</span>
          </span>
          <span v-else-if="result?.dataSourceGrade" class="source-tag">
            {{ result.dataSourceGrade === 'LOCAL_RULE' ? '官方本地规则' : result.dataSourceGrade === 'NETWORK_REF' ? '联网参考数据' : '通用规则兜底' }}
          </span>
          <span v-else-if="activeResale?.resaleSourceDesc" class="source-tag">
            {{ activeResale.resaleAvailable ? '已加载残值基线' : '无残值数据' }}
          </span>
        </div>
      </div>

      <!-- 2. 主数字行（三个，等宽并排：预修估价 / 机型当前残值 / 维修占残值比） -->
      <div v-if="mainNumbers" class="main-numbers-grid">
        <!-- 数字 1：预估维修价 -->
        <div class="num-col">
          <div class="num-label">
            预修官方估价
            <span class="origin-tag">官方</span>
          </div>
          <div class="num-val-line">
            <template v-if="mainNumbers.repairFeeUnverified && mainNumbers.repairFee === null">
              <span class="unverified-badge">[待核价]</span>
            </template>
            <template v-else>
              <span class="currency">¥</span>
              <span class="val font-mono" :class="{ 'is-updating': updating }">
                {{ mainNumbers.repairFee }}
              </span>
              <span v-if="mainNumbers.repairFeeUnverified" class="unverified-badge-mini">[部分待核]</span>
            </template>
          </div>
          <div class="num-sub-note">{{ mainNumbers.repairNote }}</div>
        </div>

        <!-- 数字 2：机型当前残值（实时物损折减） -->
        <div class="num-col">
          <div class="num-label">
            机型当前残值
            <span v-if="mainNumbers.damageDeductionAmount > 0 && mainNumbers.resaleAvailable" class="deduct-tag">已扣损</span>
          </div>
          <div class="num-val-line">
            <template v-if="!mainNumbers.resaleAvailable">
              <span class="unverified-badge">暂无残值</span>
            </template>
            <template v-else>
              <span class="currency">¥</span>
              <span class="val font-mono" :class="{ 'is-updating': updating || resaleLoading }">
                {{ mainNumbers.currentResaleValue }}
              </span>
            </template>
          </div>
          <div class="num-sub-note">
            <template v-if="!mainNumbers.resaleAvailable">
              暂无残值数据（后续支持智能估价）
            </template>
            <template v-else-if="mainNumbers.damageDeductionAmount > 0">
              完好基线 ¥{{ mainNumbers.intactResaleValue }} · 折损 -{{ (mainNumbers.damageDeductionRatio * 100).toFixed(1).replace(/\.0$/, '') }}%
              <span v-if="mainNumbers.resaleFloorApplied" class="floor-mini-pill">保底12%</span>
            </template>
            <template v-else>
              完好基线 ¥{{ mainNumbers.intactResaleValue }}（无物损扣减）
            </template>
          </div>
        </div>

        <!-- 数字 3：维修价占完好残值比 -->
        <div class="num-col" :class="`ratio-tone-${mainNumbers.ratioTone}`">
          <div class="num-label">预修占残值比</div>
          <div class="num-val-line">
            <span class="val font-mono" :class="{ 'is-updating': updating || resaleLoading }">
              {{ mainNumbers.ratioText }}
            </span>
          </div>
          <div class="num-sub-note">{{ mainNumbers.ratioSubNote }}</div>
        </div>
      </div>

      <!-- 2.5 醒目换新推荐横幅（仅自费场景达标时触发，免费/商业保障不误触） -->
      <div
        v-if="replaceBanner"
        class="replace-recommend-banner"
        :class="replaceBanner.level === 'STRONG_RECOMMEND' ? 'is-strong' : 'is-consider'"
        role="status"
      >
        <div class="replace-banner-head">
          <span class="replace-pill">{{ replaceBanner.title }}</span>
        </div>
        <p class="replace-reason">{{ replaceBanner.reason }}</p>
      </div>

      <!-- 2.6 预修官方估价 vs 机型残值对比条 & 物损折减明细 -->
      <div v-if="resaleCompareView" class="resale-compare-panel">
        <div class="compare-head">
          <span class="compare-title">预修估价 vs 机型残值账目对比</span>
          <span class="compare-source font-mono">{{ activeResale?.resaleSourceDesc }}</span>
        </div>

        <!-- 进度条 A：物损后残值留存 -->
        <div class="compare-meter-group">
          <div class="meter-label-row">
            <span>物损后当前残值 / 完好基线</span>
            <span class="font-mono meter-nums">
              ¥{{ resaleCompareView.current }} / ¥{{ resaleCompareView.intact }}（留存 {{ resaleCompareView.currentKeepPct }}%）
            </span>
          </div>
          <div class="meter-track">
            <div
              class="meter-fill tone-resale"
              :style="{ width: `${resaleCompareView.currentKeepPct}%` }"
            />
          </div>
        </div>

        <!-- 进度条 B：预修占残值比（含 35% 与 50% 阈值刻度） -->
        <div v-if="result && resaleCompareView.repairFee !== null" class="compare-meter-group">
          <div class="meter-label-row">
            <span>预修官方估价 vs 换新红线（{{ resaleCompareView.recommendThresholdPct }}%）</span>
            <span class="font-mono meter-nums">
              ¥{{ resaleCompareView.repairFee }}（占完好 {{ resaleCompareView.repairPctRaw }}%）
            </span>
          </div>
          <div class="meter-track has-markers">
            <div
              class="meter-fill"
              :class="`tone-${resaleCompareView.repairBarTone}`"
              :style="{ width: `${resaleCompareView.repairBarWidth}%` }"
            />
            <span
              class="threshold-tick is-consider"
              :style="{ left: `${resaleCompareView.considerThresholdPct}%` }"
              :title="`考虑换新警戒线 ${resaleCompareView.considerThresholdPct}%`"
            />
            <span
              class="threshold-tick is-recommend"
              :style="{ left: `${resaleCompareView.recommendThresholdPct}%` }"
              :title="`建议换新红线 ${resaleCompareView.recommendThresholdPct}%`"
            />
          </div>
          <div class="marker-legend">
            <span>0%</span>
            <span>{{ resaleCompareView.considerThresholdPct }}% 性价比警戒</span>
            <span>{{ resaleCompareView.recommendThresholdPct }}% 换新红线</span>
          </div>
        </div>

        <!-- 物损扣减原因标签 -->
        <div v-if="resaleCompareView.deductionItems.length > 0" class="deduction-chips-row">
          <span class="deduction-chips-label">物损折减项：</span>
          <span
            v-for="dItem in resaleCompareView.deductionItems"
            :key="dItem.componentType"
            class="deduction-chip"
          >
            {{ dItem.reason }}
          </span>
          <span v-if="resaleCompareView.floorApplied" class="deduction-chip is-floor">
            已触及 ¥{{ resaleCompareView.floorValue }}（12%）废机保底残值
          </span>
        </div>
      </div>

      <!-- 无残值时的轻量提示（未出完整结果前也可见） -->
      <div v-else-if="activeResale && !activeResale.resaleAvailable" class="resale-unavailable-note">
        <strong>残值降级提示：</strong>{{ activeResale.resaleSourceDesc }}，系统将依据官方备件价、机龄与系统维护状态为您输出参考倾向。
      </div>

      <!-- 3. 次要数字与进度条 -->
      <div v-if="secondaryNumbers" class="secondary-numbers-panel">
        <div class="sec-row">
          <div class="sec-item">
            <span class="sec-k">保修状态：</span>
            <span class="sec-v" :class="`status-${secondaryNumbers.warrantyTone}`">
              {{ secondaryNumbers.warrantyTitle }} · {{ secondaryNumbers.warrantyDaysText }}
            </span>
          </div>
          <div class="sec-item">
            <span class="sec-k">系统支持：</span>
            <span class="sec-v font-mono">
              {{ secondaryNumbers.osTitle }}
              <span v-if="secondaryNumbers.osUnverified" class="unverified-badge-mini">[未核实]</span>
            </span>
          </div>
        </div>

        <!-- 寿命进度条 -->
        <div class="lifespan-progress-box">
          <div class="progress-info-line">
            <span class="progress-label">寿命使用进度：</span>
            <span class="progress-val font-mono">{{ secondaryNumbers.lifespanText }}</span>
          </div>
          <div class="progress-bar-track">
            <div
              class="progress-bar-fill"
              :style="{ width: `${secondaryNumbers.usedPercent}%` }"
              :class="{ 'is-high': secondaryNumbers.usedPercent >= 75 }"
            />
          </div>
        </div>
      </div>

      <!-- 4. 保障时间轴 -->
      <div v-if="timelineSegments" class="coverage-timeline-block">
        <div class="timeline-title-line">
          <span>保障覆盖时间轴</span>
          <span class="timeline-dates font-mono">
            {{ timelineSegments.startDate }} 起算
          </span>
        </div>
        <div class="timeline-track">
          <!-- 官方保修段 -->
          <div
            class="timeline-segment seg-official"
            :style="{ width: `${timelineSegments.officialWidth}%` }"
            title="官方三包期"
          >
            三包期
          </div>
          <!-- 延保段 -->
          <div
            v-if="timelineSegments.extWidth > 0"
            class="timeline-segment seg-extended"
            :style="{ width: `${timelineSegments.extWidth}%` }"
            title="商业延保期"
          >
            延保
          </div>
          <!-- 当前位置标记点 -->
          <div
            class="timeline-cursor"
            :style="{ left: `${timelineSegments.cursorLeft}%` }"
            title="今天"
          >
            <span class="cursor-dot" />
            <span class="cursor-label">今天</span>
          </div>
        </div>
      </div>

      <!-- 4.5 逐项故障处置清单（多故障实时可见） -->
      <div v-if="result?.faultDispositions && result.faultDispositions.length > 0" class="dispositions-compact-block">
        <div class="disp-block-title">逐项处置明细（{{ result.faultDispositions.length }} 项）</div>
        <div class="disp-compact-list">
          <div
            v-for="d in result.faultDispositions"
            :key="d.faultCode + '_' + d.sortOrder"
            class="disp-compact-item"
          >
            <div class="disp-compact-top">
              <span class="disp-compact-name">{{ d.faultName }}</span>
              <span class="disp-tier-pill" :class="`tier-${d.hitTier}`">
                {{ d.hitTier === 1 ? '一级免费/定责' : d.hitTier === 2 ? '二级商业理赔' : d.hitTier === 0 ? '逻辑拦截' : '三级自费' }}
                · {{ d.actionName || d.actionDesc || d.verdictAction }}
              </span>
            </div>
            <div class="disp-compact-sub">
              <span v-if="d.hitTier === 3 && d.officialTotalFee != null && d.officialTotalFee > 0" class="font-mono disp-fee-tag">
                官方 ¥{{ d.officialTotalFee }}
              </span>
              <span v-else-if="d.hitTier === 2 && d.insuranceDeductible != null" class="font-mono disp-fee-tag">
                自付 ¥{{ d.insuranceDeductible }}
              </span>
              <span v-else-if="d.hitTier === 1" class="font-mono disp-fee-tag is-free">¥0</span>
              <span class="disp-reason-text">{{ d.reasonSummary }}</span>
            </div>
          </div>
        </div>
      </div>

      <!-- 5. 为什么 (Why this result) - ≤ 3条，每条1句 -->
      <div v-if="whyItems.length > 0" class="why-block">
        <div class="why-header">判定依据：</div>
        <ul class="why-list">
          <li v-for="(item, idx) in whyItems" :key="idx" class="why-item">
            {{ item }}
          </li>
        </ul>
      </div>

      <!-- 6. 行动建议 - 严格1句话 -->
      <div v-if="actionAdvice" class="action-advice-box">
        <strong>行动建议：</strong>{{ actionAdvice }}
      </div>

      <!-- 6.5 官方服务直达通道（来自品牌政策与召回计划配置） -->
      <div v-if="officialLinks" class="official-links-card">
        <div class="official-links-head">
          <span class="official-links-title">官方服务直达（{{ officialLinks.brandLabel }}）</span>
          <span v-if="officialLinks.officialSupportPhone" class="official-phone-tag font-mono">
            客服热线 {{ officialLinks.officialSupportPhone }}
          </span>
        </div>
        <div class="official-links-grid">
          <a
            v-if="officialLinks.warrantyQueryUrl"
            :href="officialLinks.warrantyQueryUrl"
            target="_blank"
            rel="noopener noreferrer"
            class="official-link-btn"
          >
            <span class="olink-label">官方保修查询 ↗</span>
            <span class="olink-sub">序列号/IMEI 官网核验</span>
          </a>
          <a
            v-if="officialLinks.serviceCenterUrl"
            :href="officialLinks.serviceCenterUrl"
            target="_blank"
            rel="noopener noreferrer"
            class="official-link-btn"
          >
            <span class="olink-label">查找附近官方网点 ↗</span>
            <span class="olink-sub">直营及授权售后服务中心</span>
          </a>
          <a
            v-if="officialLinks.sparePartPriceUrl"
            :href="officialLinks.sparePartPriceUrl"
            target="_blank"
            rel="noopener noreferrer"
            class="official-link-btn"
          >
            <span class="olink-label">官方备件价查询 ↗</span>
            <span class="olink-sub">原厂备件公示指导价</span>
          </a>
          <a
            v-if="officialLinks.recallAnnouncementUrl"
            :href="officialLinks.recallAnnouncementUrl"
            target="_blank"
            rel="noopener noreferrer"
            class="official-link-btn is-recall"
          >
            <span class="olink-label">官方召回/特例公告 ↗</span>
            <span class="olink-sub">对应免费延保服务计划</span>
          </a>
        </div>
      </div>

      <!-- 7. 折叠区：依据与假设 / 局限性 -->
      <div class="accordions-container">
        <details class="digitized-details">
          <summary class="details-summary">计算依据与假设</summary>
          <div class="details-content">
            <p>1. 凭据优先级按「发票 → 签收单 → 激活日 → 订单购买日」顺位起算法定 12 个月三包。</p>
            <p>
              2. 物损后残值按损坏部件权重叠加扣减并设废机回收保底；仅三级自费场景下，预修估价 ≥ 完好残值
              {{ Math.round(recommendThreshold * 100) }}% 或高于当前残值时触发建议换新（{{
                Math.round(considerThreshold * 100)
              }}%–{{ Math.round(recommendThreshold * 100) }}% 提示性价比偏低）。
            </p>
            <p>3. 智能手机设计寿命参考行业典型 4.5 年基准模型折算。</p>
          </div>
        </details>

        <details class="digitized-details">
          <summary class="details-summary">局限性与数据来源</summary>
          <div class="details-content">
            <p>1. 备件价格来源：各品牌官网售后公开备件指导价目录（{{ result?.dataSourceGrade || '官方本地规则' }}）。</p>
            <p>2. 二手残值来源：{{ activeResale?.resaleSourceDesc || '本地机型基线' }}，实际回收价受成色与电池健康度波动，此处作为量化参考基准。</p>
            <p>3. 实际维修方案以官方网点授权工程师拆机定责与最终工单为准。</p>
            <p class="query-date-line">评估基准日：{{ result?.reportDate || todayStr }}</p>
          </div>
        </details>
      </div>
    </div>
  </div>
</template>

<style scoped>
.digitized-result-root {
  width: 100%;
}

/* 状态 A：加载中 */
.digitized-loading-box {
  background: var(--c-surface, #ffffff);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-lg, 12px);
  padding: 36px 20px;
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
}

.mini-spinner {
  width: 28px;
  height: 28px;
  border: 3px solid var(--c-sunken, #efe9de);
  border-top-color: var(--c-primary, #b4512a);
  border-radius: 50%;
  animation: spin 0.8s linear infinite;
}

.loading-text {
  font-size: 13px;
  color: var(--c-ink-3, #8a8377);
}

@keyframes spin {
  to { transform: rotate(360deg); }
}

/* 状态 B：错误态 */
.digitized-error-box {
  background: var(--c-danger-soft, #f8ecea);
  border: 1px solid var(--c-danger, #a8433b);
  border-radius: var(--r-md, 8px);
  padding: 16px;
}

.error-badge {
  font-size: 11px;
  font-weight: 700;
  color: var(--c-danger-ink, #8c3a33);
}

.error-msg {
  font-size: 13px;
  color: var(--c-danger-ink, #8c3a33);
  margin: 4px 0 0;
}

/* 状态 C：空状态占位（严格单行，克制无图） */
.digitized-empty-placeholder {
  background: var(--c-surface, #ffffff);
  border: 1px dashed var(--c-line-2, #d3cbbb);
  border-radius: var(--r-lg, 12px);
  padding: 48px 24px;
  text-align: center;
  font-size: 13px;
  color: var(--c-ink-3, #8a8377);
  letter-spacing: 0.02em;
}

/* 状态 D：数字化结果卡片 */
.digitized-card {
  background: var(--c-surface, #ffffff);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-lg, 12px);
  padding: 20px;
  box-shadow: 0 2px 8px rgba(27, 26, 22, 0.04);
  display: flex;
  flex-direction: column;
  gap: 16px;
}

/* 0. 待刷新状态提示条 */
.stale-indicator-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  background: var(--c-warning-soft, #faf0dc);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-md, 8px);
  font-size: 12px;
  color: var(--c-warning-ink, #7a5a18);
  gap: 8px;
}

.stale-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--c-primary, #b4512a);
  flex-shrink: 0;
}

.stale-text {
  flex: 1;
  font-weight: 500;
}

.stale-btn {
  font-size: 11px;
  font-weight: 600;
  padding: 2px 8px;
  background: var(--c-surface, #ffffff);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-sm, 4px);
  color: var(--c-ink-1, #1b1a16);
  cursor: pointer;
  transition: all 0.15s ease;
}

.stale-btn:hover {
  border-color: var(--c-primary, #b4512a);
  color: var(--c-primary, #b4512a);
}

/* 1. 结论徽标 */
.verdict-banner-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.verdict-badge {
  font-size: 13px;
  font-weight: 800;
  padding: 4px 12px;
  border-radius: var(--r-pill, 9999px);
  letter-spacing: 0.02em;
}

.verdict-badge.tone-success {
  background: var(--c-success-soft, #eaf3ee);
  color: var(--c-success-ink, #2f6249);
}

.verdict-badge.tone-info {
  background: var(--c-info-soft, #eaf2f1);
  color: var(--c-info-ink, #3a625f);
}

.verdict-badge.tone-primary {
  background: var(--c-primary-soft, #fbeee8);
  color: var(--c-primary, #b4512a);
}

.verdict-badge.tone-danger {
  background: var(--c-danger-soft, #f8ecea);
  color: var(--c-danger-ink, #8c3a33);
}

.verdict-badge.tone-warning {
  background: var(--c-warning-soft, #faf0dc);
  color: var(--c-warning-ink, #7a5a18);
}

.source-tag {
  font-size: 11px;
  color: var(--c-ink-3, #8a8377);
}

.header-status-side {
  display: flex;
  align-items: center;
  gap: 6px;
}

.inline-calc-pill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  font-size: 11px;
  color: var(--c-primary, #b4512a);
  background: var(--c-primary-soft, #fbeee8);
  padding: 2px 8px;
  border-radius: var(--r-pill, 9999px);
  font-weight: 600;
}

.pulse-dot {
  width: 5px;
  height: 5px;
  border-radius: 50%;
  background: var(--c-primary, #b4512a);
  animation: pulse-dot-anim 0.8s infinite alternate ease-in-out;
}

@keyframes pulse-dot-anim {
  0% {
    opacity: 0.3;
    transform: scale(0.8);
  }
  100% {
    opacity: 1;
    transform: scale(1.2);
  }
}

/* 2. 主数字行（三个，等宽并排） */
.main-numbers-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
  background: var(--c-surface-2, #fcfaf6);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-md, 8px);
  padding: 12px 8px;
}

.num-col {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  border-right: 1px solid var(--c-line, #e5dfd3);
}

.num-col:last-child {
  border-right: none;
}

.num-label {
  font-size: 11px;
  color: var(--c-ink-3, #8a8377);
  margin-bottom: 4px;
  display: flex;
  align-items: center;
  gap: 3px;
}

.origin-tag {
  font-size: 9px;
  padding: 0 3px;
  background: var(--c-sunken, #efe9de);
  border-radius: 2px;
  color: var(--c-ink-2, #4e4a42);
}

.num-val-line {
  display: flex;
  align-items: baseline;
  justify-content: center;
  gap: 2px;
  min-height: 28px;
}

.currency {
  font-size: 13px;
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
}

.val {
  font-size: 18px;
  font-weight: 800;
  color: var(--c-ink, #1b1a16);
  font-variant-numeric: tabular-nums;
  transition: opacity 0.2s ease, transform 0.2s ease;
}

.val.is-updating {
  opacity: 0.45;
  transform: scale(0.96);
}

.num-col.ratio-tone-danger .val {
  color: var(--c-danger, #a8433b);
}

.num-col.ratio-tone-warning .val {
  color: var(--c-warning-ink, #7a5a18);
}

.num-col.ratio-tone-success .val {
  color: var(--c-success-ink, #2f6249);
}

.deduct-tag {
  font-size: 9px;
  padding: 0 4px;
  background: var(--c-warning-soft, #faf0dc);
  color: var(--c-warning-ink, #7a5a18);
  border-radius: 3px;
  font-weight: 700;
}

.floor-mini-pill {
  display: inline-block;
  margin-left: 4px;
  padding: 0 4px;
  font-size: 9px;
  font-weight: 700;
  border-radius: 3px;
  background: var(--c-danger-soft, #f8ecea);
  color: var(--c-danger-ink, #8c3a33);
}

/* 2.5 换新推荐横幅 */
.replace-recommend-banner {
  border-radius: var(--r-md, 8px);
  padding: 10px 12px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.replace-recommend-banner.is-strong {
  background: var(--c-danger-soft, #f8ecea);
  border: 1px solid var(--c-danger, #a8433b);
}

.replace-recommend-banner.is-consider {
  background: var(--c-warning-soft, #faf0dc);
  border: 1px solid var(--c-warning, #b7861f);
}

.replace-banner-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.replace-pill {
  font-size: 12px;
  font-weight: 800;
}

.replace-recommend-banner.is-strong .replace-pill {
  color: var(--c-danger-ink, #8c3a33);
}

.replace-recommend-banner.is-consider .replace-pill {
  color: var(--c-warning-ink, #7a5a18);
}

.replace-reason {
  margin: 0;
  font-size: 12px;
  line-height: 1.5;
  color: var(--c-ink, #1b1a16);
}

/* 2.6 残值对比进度条 */
.resale-compare-panel {
  background: var(--c-surface-2, #fcfaf6);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-md, 8px);
  padding: 10px 12px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.compare-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  flex-wrap: wrap;
}

.compare-title {
  font-size: 12px;
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
}

.compare-source {
  font-size: 10px;
  color: var(--c-ink-3, #8a8377);
}

.compare-meter-group {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.meter-label-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 8px;
  font-size: 11px;
  color: var(--c-ink-2, #4e4a42);
}

.meter-nums {
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
  font-variant-numeric: tabular-nums;
}

.meter-track {
  position: relative;
  height: 7px;
  background: var(--c-sunken, #efe9de);
  border-radius: var(--r-pill, 9999px);
  overflow: hidden;
}

.meter-track.has-markers {
  overflow: visible;
}

.meter-fill {
  height: 100%;
  border-radius: var(--r-pill, 9999px);
  transition: width 0.25s ease;
}

.meter-fill.tone-resale {
  background: var(--c-info, #4e7a78);
}

.meter-fill.tone-success {
  background: var(--c-success, #556a5b);
}

.meter-fill.tone-warning {
  background: var(--c-warning, #b7861f);
}

.meter-fill.tone-danger {
  background: var(--c-danger, #a8433b);
}

.threshold-tick {
  position: absolute;
  top: -2px;
  bottom: -2px;
  width: 2px;
  transform: translateX(-50%);
}

.threshold-tick.is-consider {
  background: var(--c-warning, #b7861f);
}

.threshold-tick.is-recommend {
  background: var(--c-danger, #a8433b);
}

.marker-legend {
  display: flex;
  justify-content: space-between;
  font-size: 10px;
  color: var(--c-ink-3, #8a8377);
}

.deduction-chips-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 5px;
  padding-top: 4px;
  border-top: 1px dashed var(--c-line, #e5dfd3);
}

.deduction-chips-label {
  font-size: 11px;
  color: var(--c-ink-3, #8a8377);
}

.deduction-chip {
  font-size: 10px;
  padding: 2px 6px;
  border-radius: 4px;
  background: var(--c-warning-soft, #faf0dc);
  color: var(--c-warning-ink, #7a5a18);
  font-weight: 600;
}

.deduction-chip.is-floor {
  background: var(--c-danger-soft, #f8ecea);
  color: var(--c-danger-ink, #8c3a33);
}

.resale-unavailable-note {
  background: var(--c-warning-soft, #faf0dc);
  border: 1px solid #e8d7ae;
  border-radius: var(--r-md, 8px);
  padding: 8px 10px;
  font-size: 11.5px;
  color: var(--c-warning-ink, #7a5a18);
  line-height: 1.5;
}

/* 4.5 逐项处置明细 */
.dispositions-compact-block {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.disp-block-title {
  font-size: 12px;
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
}

.disp-compact-list {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.disp-compact-item {
  background: var(--c-surface-2, #fcfaf6);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-sm, 6px);
  padding: 7px 10px;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.disp-compact-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.disp-compact-name {
  font-size: 12px;
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
}

.disp-tier-pill {
  font-size: 10px;
  font-weight: 700;
  padding: 1px 6px;
  border-radius: 9999px;
}

.disp-tier-pill.tier-1 {
  background: var(--c-success-soft, #eaf3ee);
  color: var(--c-success-ink, #2f6249);
}

.disp-tier-pill.tier-2 {
  background: var(--c-info-soft, #eaf2f1);
  color: var(--c-info-ink, #3a625f);
}

.disp-tier-pill.tier-3 {
  background: var(--c-primary-soft, #fbeee8);
  color: var(--c-primary, #b4512a);
}

.disp-tier-pill.tier-0 {
  background: var(--c-warning-soft, #faf0dc);
  color: var(--c-warning-ink, #7a5a18);
}

.disp-compact-sub {
  display: flex;
  align-items: baseline;
  gap: 6px;
  font-size: 11px;
  color: var(--c-ink-2, #4e4a42);
  line-height: 1.45;
}

.disp-fee-tag {
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
  flex-shrink: 0;
}

.disp-fee-tag.is-free {
  color: var(--c-success-ink, #2f6249);
}

.disp-reason-text {
  color: var(--c-ink-2, #4e4a42);
}

.unverified-badge {
  font-size: 12px;
  font-weight: 700;
  color: var(--c-warning-ink, #7a5a18);
  background: var(--c-warning-soft, #faf0dc);
  padding: 2px 6px;
  border-radius: 3px;
}

.unverified-badge-mini {
  font-size: 10px;
  font-weight: 700;
  color: var(--c-warning-ink, #7a5a18);
  margin-left: 2px;
}

.num-sub-note {
  font-size: 10px;
  color: var(--c-ink-3, #8a8377);
  margin-top: 2px;
}

/* 3. 次要数字与进度条 */
.secondary-numbers-panel {
  background: var(--c-surface-2, #fcfaf6);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-md, 8px);
  padding: 10px 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.sec-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 12px;
}

.sec-k {
  color: var(--c-ink-3, #8a8377);
}

.sec-v {
  font-weight: 700;
}

.sec-v.status-success {
  color: var(--c-success-ink, #2f6249);
}

.sec-v.status-danger {
  color: var(--c-danger, #a8433b);
}

.sec-v.status-info {
  color: var(--c-info-ink, #3a625f);
}

.lifespan-progress-box {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.progress-info-line {
  display: flex;
  justify-content: space-between;
  font-size: 11px;
}

.progress-label {
  color: var(--c-ink-3, #8a8377);
}

.progress-val {
  color: var(--c-ink-2, #4e4a42);
  font-weight: 600;
  font-variant-numeric: tabular-nums;
}

.progress-bar-track {
  height: 6px;
  background: var(--c-line, #e5dfd3);
  border-radius: var(--r-pill, 9999px);
  overflow: hidden;
}

.progress-bar-fill {
  height: 100%;
  background: var(--c-primary, #b4512a);
  border-radius: var(--r-pill, 9999px);
  transition: width 0.3s ease;
}

.progress-bar-fill.is-high {
  background: var(--c-danger, #a8433b);
}

/* 4. 保障时间轴 */
.coverage-timeline-block {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.timeline-title-line {
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  color: var(--c-ink-3, #8a8377);
}

.timeline-track {
  position: relative;
  height: 18px;
  background: var(--c-sunken, #efe9de);
  border-radius: 4px;
  display: flex;
  overflow: visible;
}

.timeline-segment {
  height: 100%;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 10px;
  font-weight: 700;
  color: #ffffff;
}

.timeline-segment.seg-official {
  background: var(--c-success, #556a5b);
  border-radius: 4px 0 0 4px;
}

.timeline-segment.seg-extended {
  background: var(--c-info, #4e7a78);
  border-radius: 0 4px 4px 0;
}

.timeline-cursor {
  position: absolute;
  top: -4px;
  transform: translateX(-50%);
  display: flex;
  flex-direction: column;
  align-items: center;
  z-index: 2;
  pointer-events: none;
}

.cursor-dot {
  width: 8px;
  height: 8px;
  background: var(--c-ink, #1b1a16);
  border: 2px solid #ffffff;
  border-radius: 50%;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.2);
}

.cursor-label {
  font-size: 9px;
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
  background: #ffffff;
  padding: 0 2px;
  border-radius: 2px;
  margin-top: 2px;
  border: 1px solid var(--c-line, #e5dfd3);
  line-height: 1.1;
}

/* 5. 为什么 (Why this result) */
.why-block {
  font-size: 12px;
  color: var(--c-ink-2, #4e4a42);
  line-height: 1.5;
}

.why-header {
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
  margin-bottom: 4px;
}

.why-list {
  margin: 0;
  padding-left: 16px;
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.why-item {
  color: var(--c-ink-2, #4e4a42);
}

/* 6. 行动建议 */
.action-advice-box {
  background: var(--c-surface-2, #fcfaf6);
  border-left: 3px solid var(--c-primary, #b4512a);
  padding: 8px 10px;
  font-size: 12px;
  color: var(--c-ink, #1b1a16);
  line-height: 1.45;
  border-radius: 0 var(--r-sm, 6px) var(--r-sm, 6px) 0;
}

/* 7. 折叠区 */
.accordions-container {
  display: flex;
  flex-direction: column;
  gap: 6px;
  border-top: 1px solid var(--c-line, #e5dfd3);
  padding-top: 10px;
}

.digitized-details {
  font-size: 11px;
  color: var(--c-ink-3, #8a8377);
}

.details-summary {
  cursor: pointer;
  font-weight: 600;
  color: var(--c-ink-2, #4e4a42);
  padding: 3px 0;
  user-select: none;
}

.details-summary:hover {
  color: var(--c-primary, #b4512a);
}

.details-content {
  padding: 6px 8px;
  background: var(--c-surface-2, #fcfaf6);
  border-radius: var(--r-sm, 6px);
  margin-top: 4px;
  line-height: 1.6;
}

.details-content p {
  margin: 0 0 4px;
}

.details-content p:last-child {
  margin-bottom: 0;
}

.query-date-line {
  font-size: 10px;
  color: var(--c-ink-4, #b8b1a4);
  margin-top: 4px;
}

/* 6.5 官方服务直达通道 */
.official-links-card {
  background: var(--c-surface-2, #fcfaf6);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-md, 8px);
  padding: 10px 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.official-links-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
  flex-wrap: wrap;
}

.official-links-title {
  font-size: 12px;
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
}

.official-phone-tag {
  font-size: 11px;
  color: var(--c-ink-2, #4e4a42);
  background: var(--c-surface, #ffffff);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: 999px;
  padding: 1px 8px;
}

.official-links-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(150px, 1fr));
  gap: 8px;
}

.official-link-btn {
  display: flex;
  flex-direction: column;
  gap: 2px;
  padding: 8px 10px;
  background: var(--c-surface, #ffffff);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-sm, 6px);
  text-decoration: none;
  color: var(--c-ink, #1b1a16);
  transition: border-color 140ms ease, background 140ms ease;
}

.official-link-btn:hover {
  border-color: var(--c-primary, #b4512a);
  background: var(--c-primary-soft, #fbeee8);
}

.official-link-btn.is-recall {
  border-color: var(--c-success-ring, rgba(46, 125, 86, 0.35));
}

.olink-label {
  font-size: 12px;
  font-weight: 600;
  color: var(--c-primary, #b4512a);
}

.official-link-btn.is-recall .olink-label {
  color: var(--c-success-ink, #215e3f);
}

.olink-sub {
  font-size: 11px;
  color: var(--c-ink-3, #8a8377);
}
</style>
