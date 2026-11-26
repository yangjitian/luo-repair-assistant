<script setup lang="ts">
import { nextTick, onMounted, ref, watch } from 'vue'
import { useRoute } from 'vue-router'
import AppLayout from '@/components/AppLayout.vue'
import AppButton from '@/components/base/AppButton.vue'
import AppHighlight from '@/components/base/AppHighlight.vue'
import PhoneModelPicker from '@/components/verify/PhoneModelPicker.vue'
import DigitizedResultCard from '@/components/verify/DigitizedResultCard.vue'
import { getAssetDetail } from '@/api/asset'
import { estimateResale, evaluateWarranty, getPublicDecisionConfig } from '@/api/verify'
import type {
  FaultItemPayload,
  PhoneModelVO,
  PublicDecisionConfigVO,
  ResaleAssessmentVO,
  VerifyEvaluatePayload,
  VerifyResultVO,
} from '@/api/types'
import { useToast } from '@/composables/useToast'

const route = useRoute()
const toast = useToast()

function today(): string {
  return new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Shanghai' }).format(new Date())
}
const todayStr = today()

/* ---------------- 6 大事实表单状态 ---------------- */
// 1. 设备：品牌与型号（系统支持标准库受控选择）
const selectedBrand = ref<string>('apple')
const selectedSubBrand = ref<string | null>('')
const selectedSeries = ref<string | null>('')
const selectedModelName = ref<string | null>('')
const selectedModelId = ref<string>('')
const selectedModelObj = ref<PhoneModelVO | null>(null)
const modelPickerError = ref<string | null>(null)
const prefilledModelId = ref<string | null>(null)
const resalePreview = ref<ResaleAssessmentVO | null>(null)
const resaleLoading = ref(false)
const decisionConfig = ref<PublicDecisionConfigVO | null>(null)
let currentResaleReqId = 0

function onSelectedModelChange(m: PhoneModelVO | null) {
  selectedModelObj.value = m
  if (!m || (prefilledModelId.value && m.modelId !== prefilledModelId.value)) {
    assetId.value = null
    prefilledModelId.value = null
  }
  if (m) {
    modelPickerError.value = null
    // 选定机型即刻给出残值预览基线，随后同步向后端请求精确机龄/物损残值
    if (m.resaleValue != null && m.resaleValue > 0) {
      resalePreview.value = {
        modelId: m.modelId,
        modelName: m.modelName,
        resaleAvailable: true,
        intactResaleValue: m.resaleValue,
        currentResaleValue: m.resaleValue,
        damageDeductionAmount: 0,
        damageDeductionRatio: 0,
        resaleFloorApplied: false,
        resaleFloorValue: Math.round(m.resaleValue * 0.12),
        launchPrice: m.launchPrice ?? null,
        ageYears: null,
        ageDepreciationFactor: null,
        resaleSource: 'MODEL_BASELINE',
        resaleSourceDesc: '本地机型库完好基线参考残值',
        fromNetwork: false,
        deductionItems: [],
      }
    } else {
      resalePreview.value = {
        modelId: m.modelId,
        modelName: m.modelName,
        resaleAvailable: false,
        intactResaleValue: null,
        currentResaleValue: null,
        damageDeductionAmount: 0,
        damageDeductionRatio: 0,
        resaleFloorApplied: false,
        resaleFloorValue: null,
        launchPrice: m.launchPrice ?? null,
        ageYears: null,
        ageDepreciationFactor: null,
        resaleSource: 'UNAVAILABLE',
        resaleSourceDesc: '暂无残值数据（后续支持智能估价）',
        fromNetwork: false,
        deductionItems: [],
      }
    }
    refreshResalePreview()
    triggerAutoUpdate()
  } else {
    result.value = null
    resalePreview.value = null
  }
}

// 2. 时间：凭据类型与起算日
const PROOF_TYPES = [
  { code: 'INVOICE', label: '官方发票', priority: '1 (最高)', hint: '全国统一机打/电子发票，以开票日起算' },
  { code: 'RECEIPT', label: '签收凭证', priority: '2 (次优)', hint: '电商物流签收单或提货凭证，无发票以签收日起算' },
  { code: 'ACTIVATION', label: '激活记录', priority: '3', hint: '官方联网首次开机激活日期（可在官网查验）' },
  { code: 'PURCHASE', label: '购买记录', priority: '4', hint: '官方商城或自营店订单付款成交日期' },
]
const selectedProofType = ref<string>('INVOICE')
const startDate = ref<string>(todayStr)
const dateWarning = ref<string>('')

// 3. 渠道：购买渠道
const CHANNELS = [
  { code: 'OFFICIAL', label: '国行正规渠道', hint: '大陆官方直营、授权专卖店或品牌自营电商' },
  { code: 'PARALLEL', label: '非国行（水货）', hint: '港澳台版、美版、日版等非中国大陆版本' },
  { code: 'SECOND_HAND', label: '无凭证二手', hint: '个人二手交易、闲置转让，无官方发票及购买凭证' },
]
const selectedChannel = ref<string>('OFFICIAL')

// 4. 故障：常见故障标签与自定义故障
interface FaultTagOption {
  code: string
  name: string
  component: string
  defaultAttr: 'NON_HUMAN' | 'HUMAN_DAMAGE' | 'PENDING'
  severity: 'LOW' | 'MEDIUM' | 'HIGH'
}
const COMMON_FAULTS: FaultTagOption[] = [
  { code: 'FAULT_SCREEN_BROKEN', name: '屏幕碎裂 / 漏液', component: 'PANEL', defaultAttr: 'HUMAN_DAMAGE', severity: 'HIGH' },
  { code: 'FAULT_SCREEN_LINE', name: '屏幕绿线 / 触控失灵', component: 'PANEL', defaultAttr: 'NON_HUMAN', severity: 'HIGH' },
  { code: 'FAULT_BATTERY_DRAIN', name: '电池衰减 / 鼓包', component: 'BATTERY', defaultAttr: 'NON_HUMAN', severity: 'MEDIUM' },
  { code: 'FAULT_BACK_COVER', name: '后盖碎裂 / 掉漆', component: 'BACK_COVER', defaultAttr: 'HUMAN_DAMAGE', severity: 'LOW' },
  { code: 'FAULT_MAINBOARD_WATER', name: '主板进水 / 无法开机', component: 'MAINBOARD', defaultAttr: 'HUMAN_DAMAGE', severity: 'HIGH' },
  { code: 'FAULT_MAINBOARD_CRASH', name: '无故死机 / 定屏重启', component: 'MAINBOARD', defaultAttr: 'NON_HUMAN', severity: 'HIGH' },
  { code: 'FAULT_CAMERA_BLUR', name: '后摄模糊 / 抖动马达异常', component: 'CAMERA', defaultAttr: 'NON_HUMAN', severity: 'MEDIUM' },
  { code: 'FAULT_PORT_LOOSE', name: '尾插松动 / 充不进电', component: 'CHARGING_PORT', defaultAttr: 'PENDING', severity: 'MEDIUM' },
  { code: 'FAULT_SPEAKER_NOISE', name: '扬声器杂音 / 无声', component: 'SPEAKER', defaultAttr: 'NON_HUMAN', severity: 'LOW' },
]

interface SelectedFaultItem {
  id: string
  code: string
  name: string
  component: string
  attribution: 'NON_HUMAN' | 'HUMAN_DAMAGE' | 'PENDING'
  severity: 'LOW' | 'MEDIUM' | 'HIGH'
  customText?: string
}
const selectedFaults = ref<SelectedFaultItem[]>([
  {
    id: 'f-1',
    code: 'FAULT_SCREEN_LINE',
    name: '屏幕绿线 / 触控失灵',
    component: 'PANEL',
    attribution: 'NON_HUMAN',
    severity: 'HIGH',
  },
])
const customFaultInput = ref<string>('')

// 5. 附加保障：延保 / 碎屏险（选填，默认“无”）
const WARRANTY_OPTIONS = [
  { code: 'NONE', label: '无附加保障（默认）' },
  { code: 'OFFICIAL_EXTENDED', label: '官方延保' },
  { code: 'ACCIDENTAL_SCREEN', label: '碎屏险 / AppleCare+' },
]
const selectedWarrantyType = ref<string>('NONE')
const warrantyEndDate = ref<string>('')
const deductibleAmount = ref<number | undefined>(undefined)

// 6. 维修史：私拆 / 第三方维修（选填，默认“无私拆”）
const hasUnauthorizedRepair = ref<boolean>(false)

/* ---------------- 决策提交与实时计算 ---------------- */
const submitting = ref(false)
const updating = ref(false)
const submitError = ref<string | null>(null)
const result = ref<VerifyResultVO | null>(null)
const assetId = ref<number | null>(null)
let currentRequestId = 0

// 监听起算日，禁止未来日期
watch(startDate, (newDate) => {
  if (newDate && newDate > todayStr) {
    dateWarning.value = '保修起算日不可晚于今天，请选择真实有效日期'
  } else {
    dateWarning.value = ''
  }
})

// 故障项添加与切换
function toggleCommonFault(tag: FaultTagOption) {
  const existingIdx = selectedFaults.value.findIndex((f) => f.code === tag.code)
  if (existingIdx >= 0) {
    selectedFaults.value.splice(existingIdx, 1)
  } else {
    selectedFaults.value.push({
      id: `f-${Date.now()}-${Math.random().toString(36).slice(2, 6)}`,
      code: tag.code,
      name: tag.name,
      component: tag.component,
      attribution: tag.defaultAttr,
      severity: tag.severity,
    })
  }
}

function addCustomFault() {
  const text = customFaultInput.value.trim()
  if (!text) return
  selectedFaults.value.push({
    id: `f-${Date.now()}`,
    code: 'CUSTOM_FAULT',
    name: text,
    component: 'WHOLE',
    attribution: 'PENDING',
    severity: 'MEDIUM',
    customText: text,
  })
  customFaultInput.value = ''
}

function removeFaultItem(id: string) {
  selectedFaults.value = selectedFaults.value.filter((f) => f.id !== id)
}

// 返回修改
function returnToEdit() {
  const formEl = document.getElementById('fact-form')
  formEl?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

function scrollToResult() {
  document.getElementById('decision-result-view')?.scrollIntoView({ behavior: 'smooth', block: 'start' })
}

function buildFaultPayloads(): FaultItemPayload[] {
  return selectedFaults.value.map((f) => ({
    faultCode: f.code,
    faultName: f.name,
    componentType: f.component,
    faultAttribution: f.attribution,
    severity: f.severity,
    customText: f.customText,
  }))
}

async function refreshResalePreview() {
  if (!selectedModelId.value && !selectedModelName.value) {
    resalePreview.value = null
    return
  }
  const reqId = ++currentResaleReqId
  resaleLoading.value = true
  try {
    const res = await estimateResale({
      modelId: selectedModelId.value || undefined,
      brandName: selectedBrand.value,
      modelExact: selectedModelName.value || undefined,
      startDate: startDate.value || undefined,
      reportDate: todayStr,
      faultItems: buildFaultPayloads(),
    })
    if (reqId === currentResaleReqId) {
      resalePreview.value = res
    }
  } catch {
    // 残值预览异常时不阻断核验主流程
  } finally {
    if (reqId === currentResaleReqId) {
      resaleLoading.value = false
    }
  }
}

// 核心核验请求逻辑
async function runEvaluation(isSilent = false, saveRecord = false) {
  if (!selectedModelId.value || !startDate.value || startDate.value > todayStr || selectedFaults.value.length === 0) {
    return
  }

  submitError.value = null
  const reqId = ++currentRequestId

  const faultPayloads = buildFaultPayloads()

  const payload: VerifyEvaluatePayload = {
    assetId: assetId.value ?? undefined,
    brandName: selectedBrand.value,
    subBrand: selectedSubBrand.value || undefined,
    modelExact: selectedModelName.value || undefined,
    modelId: selectedModelId.value,
    purchaseChannel: selectedChannel.value,
    proofType: selectedProofType.value,
    startDate: startDate.value,
    warrantyType: selectedWarrantyType.value,
    warrantyEndDate: selectedWarrantyType.value !== 'NONE' && warrantyEndDate.value ? warrantyEndDate.value : undefined,
    deductibleAmount: selectedWarrantyType.value !== 'NONE' && deductibleAmount.value !== undefined ? Number(deductibleAmount.value) : undefined,
    unauthorizedRepair: hasUnauthorizedRepair.value,
    faultItems: faultPayloads,
    reportDate: todayStr,
    saveRecord,
  }

  // 若已有结果（就地增减故障），使用 updating 模式，卡片主体不卸载，仅价格数字就地平滑过渡
  if (result.value !== null) {
    updating.value = true
  } else {
    submitting.value = true
  }

  try {
    const res = await evaluateWarranty(payload)
    if (reqId === currentRequestId) {
      result.value = res
      if (res.resaleAssessment) {
        resalePreview.value = res.resaleAssessment
      }
      if (res.assetId && !assetId.value) {
        assetId.value = res.assetId
      }
      if (saveRecord && res.recordId) {
        toast.success('结论已锁定并保存至核验记录')
      }
    }
  } catch (err: unknown) {
    if (reqId === currentRequestId) {
      submitError.value =
        err instanceof Error ? err.message : '核验服务调用异常，请检查网络或稍后重试'
      if (!isSilent) {
        toast.error(submitError.value || '核验失败')
      }
    }
  } finally {
    if (reqId === currentRequestId) {
      submitting.value = false
      updating.value = false
    }
  }
}

// 防抖就地局部实时更新（用户增减故障项时静默重新计算官方价与残值，不落库保存）
let autoUpdateTimer: ReturnType<typeof setTimeout> | null = null
function triggerAutoUpdate() {
  if (autoUpdateTimer) clearTimeout(autoUpdateTimer)
  autoUpdateTimer = setTimeout(() => {
    if (selectedFaults.value.length === 0) {
      result.value = null
      refreshResalePreview()
      return
    }
    if (selectedModelId.value && startDate.value && startDate.value <= todayStr) {
      runEvaluation(true, false)
    } else if (selectedModelId.value) {
      refreshResalePreview()
    }
  }, 200)
}

// 用户添加、移除或切换故障项，实时计算价格
watch(
  selectedFaults,
  () => {
    triggerAutoUpdate()
  },
  { deep: true },
)

// 监听起算日、保障、维修史变更，实时计算
watch(
  [
    startDate,
    selectedChannel,
    selectedProofType,
    selectedWarrantyType,
    warrantyEndDate,
    deductibleAmount,
    hasUnauthorizedRepair,
  ],
  () => {
    triggerAutoUpdate()
  },
)

watch(selectedBrand, () => {
  // 品牌切换重置机型和结果
  selectedModelId.value = ''
  selectedModelObj.value = null
  result.value = null
  resalePreview.value = null
  assetId.value = null
  prefilledModelId.value = null
})

// 显式提交按钮点击
async function handleEvaluate() {
  submitError.value = null
  modelPickerError.value = null

  if (!selectedModelId.value) {
    modelPickerError.value = '请在上方选择系统支持的标准机型（若搜索无结果说明暂不支持该机型）'
    submitError.value = modelPickerError.value
    toast.error(submitError.value)
    return
  }
  if (!startDate.value) {
    submitError.value = '请选择保修起算日期'
    toast.error(submitError.value)
    return
  }
  if (startDate.value > todayStr) {
    submitError.value = '保修起算日不可晚于今天，请检查日期'
    toast.error(submitError.value)
    return
  }
  if (selectedFaults.value.length === 0) {
    submitError.value = '请至少选择或添加一项故障'
    toast.error(submitError.value)
    return
  }

  await runEvaluation(false, true)
  nextTick(() => {
    scrollToResult()
  })
}

function printResult() {
  window.print()
}

// 页面初始化
onMounted(async () => {
  getPublicDecisionConfig()
    .then((cfg) => {
      decisionConfig.value = cfg
    })
    .catch(() => {
      // 保留组件内置默认阈值兜底
    })

  const routeAssetId = Number(route.params.assetId || route.query.assetId)
  if (!Number.isNaN(routeAssetId) && routeAssetId > 0) {
    try {
      const a = await getAssetDetail(routeAssetId)
      assetId.value = a.id
      if (a.brandName) {
        selectedBrand.value = a.brandName.toLowerCase()
      }
      if (a.subBrand) selectedSubBrand.value = a.subBrand
      if (a.seriesName) selectedSeries.value = a.seriesName
      if (a.modelExact) selectedModelName.value = a.modelExact
      if (a.modelId) {
        selectedModelId.value = a.modelId
        prefilledModelId.value = a.modelId
      }
      if (a.purchaseChannel) selectedChannel.value = a.purchaseChannel
      if (a.invoiceDate) {
        selectedProofType.value = 'INVOICE'
        startDate.value = a.invoiceDate
      } else if (a.receiveDate) {
        selectedProofType.value = 'RECEIPT'
        startDate.value = a.receiveDate
      } else if (a.activationDate) {
        selectedProofType.value = 'ACTIVATION'
        startDate.value = a.activationDate
      } else if (a.purchaseDate) {
        selectedProofType.value = 'PURCHASE'
        startDate.value = a.purchaseDate
      }
      hasUnauthorizedRepair.value = Boolean(a.unauthorizedRepair)
      if (a.extendedWarranties && a.extendedWarranties.length > 0) {
        const w = a.extendedWarranties[0]
        if (w) {
          selectedWarrantyType.value = w.warrantyType === 'SCREEN' ? 'ACCIDENTAL_SCREEN' : 'OFFICIAL_EXTENDED'
          warrantyEndDate.value = w.endDate || ''
          deductibleAmount.value = w.deductibleAmount ?? undefined
        }
      }

      // 预填资产后，执行一次初始核验
      if (selectedModelId.value) {
        nextTick(() => {
          runEvaluation(true)
        })
      }
    } catch {
      // 忽略预填异常
    }
  }
})
</script>

<template>
  <AppLayout>
    <div class="wf-page">
      <div class="wf-container">
        <!-- 头部导引 -->
        <header class="wf-hero">
          <div class="hero-top-bar">
            <div class="wf-hero-badge">◈ 手机维修核验 · 数字化决策</div>
            <!-- 移动端快速跳转结果锚点 -->
            <button
              v-if="result"
              type="button"
              class="mobile-jump-btn"
              @click="scrollToResult"
            >
              查看核验结果 ↓
            </button>
          </div>
          <h1 class="wf-title">精准诊断手机<AppHighlight>还值不值得修</AppHighlight></h1>
          <p class="wf-desc">
            遵循国家法定三包法、6 大主流品牌官方特例召回计划与 4,800+ 款备件真实指导价，左侧事实录入即时在右侧产出量化决策指标。
          </p>
        </header>

        <div class="wf-grid">
          <!-- 左侧：6 类事实输入表单 -->
          <div id="fact-form" class="wf-form-card">
            <div class="form-header">
              <div class="form-badge">左栏 · 事实录入</div>
              <h2 class="form-title">录入手机 6 类关键事实</h2>
              <p class="form-sub">机型选择严格受控于系统支持库，选定必填项后右侧即时呈现数字化结果。</p>
            </div>

            <!-- 事实 1. 设备 (必填) -->
            <div class="fact-section">
              <div class="fact-label">
                <span class="fact-num">1</span>
                <span class="fact-name">选择品牌、系列与机型</span>
                <span class="fact-tag required">必填</span>
              </div>
              <p class="section-desc">仅支持系统收录的 6 大主流品牌主流机型，未支持机型禁止提交以防伪决策：</p>

              <!-- 复用通用机型选择器组件 -->
              <PhoneModelPicker
                v-model="selectedModelId"
                v-model:brand="selectedBrand"
                v-model:sub-brand="selectedSubBrand"
                v-model:series="selectedSeries"
                v-model:model-name="selectedModelName"
                :error="modelPickerError"
                @change="onSelectedModelChange"
              />
            </div>

            <!-- 事实 2. 时间 (必填) -->
            <div class="fact-section">
              <div class="fact-label">
                <span class="fact-num">2</span>
                <span class="fact-name">有效凭据类型与起算日</span>
                <span class="fact-tag required">必填</span>
              </div>
              <p class="section-desc">法律依据优先级：发票 → 签收凭证 → 首次激活 → 订单购买。</p>

              <div class="proof-grid">
                <div
                  v-for="p in PROOF_TYPES"
                  :key="p.code"
                  class="proof-card"
                  :class="{ active: selectedProofType === p.code }"
                  @click="selectedProofType = p.code"
                >
                  <div class="proof-top">
                    <span class="proof-label">{{ p.label }}</span>
                    <span class="proof-priority">{{ p.priority }}</span>
                  </div>
                  <div class="proof-hint">{{ p.hint }}</div>
                </div>
              </div>

              <div class="date-input-wrap">
                <label class="input-hint-label">保修起算日期（不可晚于今天）</label>
                <input
                  v-model="startDate"
                  type="date"
                  :max="todayStr"
                  class="date-picker-input"
                  @change="triggerAutoUpdate"
                />
                <span v-if="dateWarning" class="warning-text">{{ dateWarning }}</span>
              </div>
            </div>

            <!-- 事实 3. 渠道 (必填) -->
            <div class="fact-section">
              <div class="fact-label">
                <span class="fact-num">3</span>
                <span class="fact-name">购买渠道</span>
                <span class="fact-tag required">必填</span>
              </div>
              <div class="channel-grid">
                <div
                  v-for="ch in CHANNELS"
                  :key="ch.code"
                  class="channel-card"
                  :class="{ active: selectedChannel === ch.code }"
                  @click="selectedChannel = ch.code"
                >
                  <div class="channel-title">{{ ch.label }}</div>
                  <div class="channel-desc">{{ ch.hint }}</div>
                </div>
              </div>
            </div>

            <!-- 事实 4. 故障 (必填，至少1项) -->
            <div class="fact-section">
              <div class="fact-label">
                <span class="fact-num">4</span>
                <span class="fact-name">故障清单（支持多选与定责）</span>
                <span class="fact-tag required">必选至少1项</span>
              </div>
              <p class="section-desc">点击快速添加常见故障标签，或在下方输入自定义故障：</p>

              <!-- 常见故障便签快捷选 -->
              <div class="fault-chips-wrap">
                <button
                  v-for="tag in COMMON_FAULTS"
                  :key="tag.code"
                  type="button"
                  class="fault-tag-btn"
                  :class="{ active: selectedFaults.some(f => f.code === tag.code) }"
                  @click="toggleCommonFault(tag)"
                >
                  {{ tag.name }}
                </button>
              </div>

              <!-- 自定义故障录入 -->
              <div class="custom-fault-box">
                <input
                  v-model="customFaultInput"
                  type="text"
                  placeholder="其他自定义故障（如：摔后闪光灯不亮、听筒杂音等）…"
                  class="custom-fault-input"
                  @keydown.enter.prevent="addCustomFault"
                />
                <button type="button" class="btn-add-fault" @click="addCustomFault">添加故障</button>
              </div>

              <!-- 已选故障项定责卡片列表 -->
              <div class="selected-faults-list">
                <div class="list-title">待核验故障清单（{{ selectedFaults.length }} 项）：</div>
                <div v-for="item in selectedFaults" :key="item.id" class="fault-item-card">
                  <div class="fault-item-header">
                    <span class="fault-item-name">{{ item.name }}</span>
                    <button type="button" class="btn-remove-fault" @click="removeFaultItem(item.id)">移除</button>
                  </div>
                  <div class="fault-attr-row">
                    <span class="attr-title">故障定责属性：</span>
                    <label class="attr-radio">
                      <input v-model="item.attribution" type="radio" :name="'attr-' + item.id" value="NON_HUMAN" />
                      <span>非人为损坏 (三包范围)</span>
                    </label>
                    <label class="attr-radio">
                      <input v-model="item.attribution" type="radio" :name="'attr-' + item.id" value="HUMAN_DAMAGE" />
                      <span>人为损坏 (跌落/进液)</span>
                    </label>
                    <label class="attr-radio">
                      <input v-model="item.attribution" type="radio" :name="'attr-' + item.id" value="PENDING" />
                      <span>责任待定 (待官方检测)</span>
                    </label>
                  </div>
                </div>
              </div>
            </div>

            <!-- 事实 5. 附加保障 (选填，默认“无”) -->
            <div class="fact-section">
              <div class="fact-label">
                <span class="fact-num">5</span>
                <span class="fact-name">附加商业保障（延保 / 碎屏险）</span>
                <span class="fact-tag optional">选填 · 默认“无”</span>
              </div>
              <div class="warranty-toggle-row">
                <button
                  v-for="w in WARRANTY_OPTIONS"
                  :key="w.code"
                  type="button"
                  class="toggle-btn"
                  :class="{ active: selectedWarrantyType === w.code }"
                  @click="selectedWarrantyType = w.code"
                >
                  {{ w.label }}
                </button>
              </div>

              <!-- 展开二级配置 -->
              <div v-if="selectedWarrantyType !== 'NONE'" class="warranty-sub-panel">
                <div class="sub-field">
                  <label>保障有效期截止日（可选）：</label>
                  <input v-model="warrantyEndDate" type="date" class="date-picker-input" />
                </div>
                <div class="sub-field">
                  <label>自付服务费 / 免赔额（元，如碎屏自付 ¥188）：</label>
                  <input
                    v-model="deductibleAmount"
                    type="number"
                    placeholder="留空则按险种默认标准计算"
                    class="number-input"
                  />
                </div>
              </div>
            </div>

            <!-- 事实 6. 维修史 (选填，默认“无私拆”) -->
            <div class="fact-section">
              <div class="fact-label">
                <span class="fact-num">6</span>
                <span class="fact-name">私拆与第三方维修史</span>
                <span class="fact-tag optional">选填 · 默认“无私拆”</span>
              </div>
              <div class="repair-history-row">
                <button
                  type="button"
                  class="toggle-btn"
                  :class="{ active: !hasUnauthorizedRepair }"
                  @click="hasUnauthorizedRepair = false"
                >
                  ✓ 无私拆与第三方维修（默认）
                </button>
                <button
                  type="button"
                  class="toggle-btn danger-hover"
                  :class="{ active: hasUnauthorizedRepair }"
                  @click="hasUnauthorizedRepair = true"
                >
                  ⚠ 曾在非官方店维修或私拆
                </button>
              </div>
            </div>

            <!-- 提交按钮 -->
            <div class="submit-action-area">
              <div v-if="submitError" class="error-banner">{{ submitError }}</div>
              <AppButton
                variant="primary"
                size="lg"
                class="btn-full-submit"
                :disabled="submitting || Boolean(dateWarning)"
                @click="handleEvaluate"
              >
                {{ submitting ? '正在依据 363 款机型价目表实时核验…' : (result?.recordId ? '重新核验并锁定结论 →' : '锁定结论并保存留档 →') }}
              </AppButton>
            </div>
          </div>

          <!-- 右侧：数字化结果展示区（Sticky 粘性定位） -->
          <div id="decision-result-view" class="wf-result-col">
            <div class="result-sticky-wrapper">
              <div class="result-card-header">
                <span class="result-header-title">核验数字化结果</span>
                <span v-if="result" class="result-header-meta">
                  基准日: {{ result.reportDate || todayStr }}
                </span>
              </div>

              <!-- 复用右栏数字化结果组件 -->
              <DigitizedResultCard
                :result="result"
                :model-obj="selectedModelObj"
                :resale-preview="resalePreview"
                :resale-loading="resaleLoading"
                :decision-config="decisionConfig"
                :warranty-type="selectedWarrantyType"
                :warranty-end-date="warrantyEndDate"
                :deductible-amount="deductibleAmount"
                :loading="submitting && !result && !resalePreview"
                :updating="updating || resaleLoading"
                :error="submitError"
                @refresh="handleEvaluate"
              />

              <!-- 底部操作按钮 -->
              <div v-if="result && !submitting" class="result-actions-bar">
                <button type="button" class="btn-sec" @click="returnToEdit">调整核验条件</button>
                <button type="button" class="btn-sec" @click="printResult">打印留档结论</button>
                <RouterLink to="/verify/records" class="btn-sec link-btn">查看核验记录{{ result?.recordId ? '（已留档）' : '' }}</RouterLink>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </AppLayout>
</template>

<style scoped>
.wf-page {
  padding: 24px 16px 80px;
  background-color: var(--c-canvas, #f7f4ee);
  min-height: 100vh;
  color: var(--c-ink, #1b1a16);
  font-family: var(--f-sans, system-ui, sans-serif);
}

.wf-container {
  max-width: 1240px;
  margin: 0 auto;
}

.wf-hero {
  margin-bottom: 24px;
}

.hero-top-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.wf-hero-badge {
  display: inline-block;
  font-size: 12px;
  font-weight: 700;
  color: var(--c-primary, #b4512a);
  background: var(--c-primary-soft, #fbeee8);
  padding: 4px 10px;
  border-radius: var(--r-pill, 9999px);
  letter-spacing: 0.05em;
}

.mobile-jump-btn {
  display: none;
  font-size: 12px;
  font-weight: 700;
  background: var(--c-primary, #b4512a);
  color: #ffffff;
  border: none;
  padding: 6px 12px;
  border-radius: var(--r-pill, 9999px);
  cursor: pointer;
}

@media (max-width: 1024px) {
  .mobile-jump-btn {
    display: inline-block;
  }
}

.wf-title {
  font-family: var(--f-serif, serif);
  font-size: 28px;
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
  margin: 0 0 8px;
  letter-spacing: -0.02em;
}

.wf-desc {
  font-size: 14px;
  color: var(--c-ink-2, #4e4a42);
  margin: 0;
  max-width: 720px;
  line-height: 1.6;
}

.wf-grid {
  display: grid;
  grid-template-columns: 560px 1fr;
  gap: 24px;
  align-items: start;
}

@media (max-width: 1024px) {
  .wf-grid {
    grid-template-columns: 1fr;
  }
}

/* 左侧表单卡片 */
.wf-form-card {
  background: var(--c-surface, #ffffff);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-lg, 12px);
  padding: 24px;
  box-shadow: 0 2px 8px rgba(27, 26, 22, 0.04);
}

.form-header {
  margin-bottom: 20px;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--c-line, #e5dfd3);
}

.form-badge {
  font-size: 11px;
  font-weight: 700;
  color: var(--c-primary, #b4512a);
  text-transform: uppercase;
  margin-bottom: 4px;
}

.form-title {
  font-family: var(--f-serif, serif);
  font-size: 20px;
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
  margin: 0 0 4px;
}

.form-sub {
  font-size: 13px;
  color: var(--c-ink-3, #8a8377);
  margin: 0;
}

.fact-section {
  margin-bottom: 24px;
  padding-bottom: 20px;
  border-bottom: 1px dashed var(--c-line, #e5dfd3);
}

.fact-label {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.fact-num {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 22px;
  height: 22px;
  border-radius: 50%;
  background: var(--c-ink, #1b1a16);
  color: #ffffff;
  font-size: 12px;
  font-weight: 700;
}

.fact-name {
  font-size: 15px;
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
}

.fact-tag {
  font-size: 11px;
  padding: 2px 7px;
  border-radius: 4px;
  font-weight: 600;
}

.fact-tag.required {
  background: var(--c-danger-soft, #f8ecea);
  color: var(--c-danger-ink, #8c3a33);
}

.fact-tag.optional {
  background: var(--c-sunken, #efe9de);
  color: var(--c-ink-3, #8a8377);
}

.section-desc {
  font-size: 12px;
  color: var(--c-ink-2, #4e4a42);
  margin: 0 0 12px;
  line-height: 1.5;
}

/* 凭据类型网格 */
.proof-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 8px;
  margin-bottom: 14px;
}

.proof-card {
  padding: 10px 12px;
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-md, 8px);
  cursor: pointer;
  background: var(--c-surface, #ffffff);
  transition: all 0.15s;
}

.proof-card:hover {
  background: var(--c-surface-2, #fcfaf6);
  border-color: var(--c-line-2, #d3cbbb);
}

.proof-card.active {
  border-color: var(--c-primary, #b4512a);
  background: var(--c-primary-soft, #fbeee8);
}

.proof-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 4px;
}

.proof-label {
  font-size: 13px;
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
}

.proof-priority {
  font-size: 10px;
  font-weight: 700;
  background: var(--c-sunken, #efe9de);
  color: var(--c-ink-2, #4e4a42);
  padding: 1px 5px;
  border-radius: 3px;
}

.proof-hint {
  font-size: 11px;
  color: var(--c-ink-3, #8a8377);
  line-height: 1.4;
}

.input-hint-label {
  display: block;
  font-size: 12px;
  color: var(--c-ink-2, #4e4a42);
  margin-bottom: 6px;
  font-weight: 500;
}

.date-picker-input {
  width: 100%;
  padding: 9px 12px;
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-md, 8px);
  font-size: 13px;
  box-sizing: border-box;
  background: var(--c-surface, #ffffff);
  color: var(--c-ink, #1b1a16);
}

.date-picker-input:focus {
  border-color: var(--c-primary, #b4512a);
  outline: none;
}

.warning-text {
  display: block;
  font-size: 12px;
  color: var(--c-danger, #a8433b);
  margin-top: 4px;
}

/* 渠道网格 */
.channel-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 8px;
}

.channel-card {
  padding: 10px 8px;
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-md, 8px);
  text-align: center;
  cursor: pointer;
  background: var(--c-surface, #ffffff);
  transition: all 0.15s;
}

.channel-card:hover {
  background: var(--c-surface-2, #fcfaf6);
}

.channel-card.active {
  border-color: var(--c-primary, #b4512a);
  background: var(--c-primary-soft, #fbeee8);
}

.channel-title {
  font-size: 12px;
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
}

.channel-desc {
  font-size: 10px;
  color: var(--c-ink-3, #8a8377);
  margin-top: 3px;
  line-height: 1.3;
}

/* 故障标签 */
.fault-chips-wrap {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  margin-bottom: 12px;
}

.fault-tag-btn {
  padding: 6px 10px;
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-sm, 6px);
  background: var(--c-surface, #ffffff);
  font-size: 12px;
  color: var(--c-ink-2, #4e4a42);
  cursor: pointer;
  transition: all 0.12s;
}

.fault-tag-btn:hover {
  border-color: var(--c-line-2, #d3cbbb);
  background: var(--c-surface-2, #fcfaf6);
}

.fault-tag-btn.active {
  background: var(--c-ink, #1b1a16);
  color: #ffffff;
  border-color: var(--c-ink, #1b1a16);
}

.custom-fault-box {
  display: flex;
  gap: 6px;
  margin-bottom: 14px;
}

.custom-fault-input {
  flex: 1;
  padding: 8px 10px;
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-sm, 6px);
  font-size: 12px;
}

.custom-fault-input:focus {
  border-color: var(--c-primary, #b4512a);
  outline: none;
}

.btn-add-fault {
  padding: 0 14px;
  background: var(--c-sunken, #efe9de);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-sm, 6px);
  font-size: 12px;
  font-weight: 600;
  color: var(--c-ink, #1b1a16);
  cursor: pointer;
}

.btn-add-fault:hover {
  background: var(--c-line, #e5dfd3);
}

/* 已选故障项定责卡片 */
.selected-faults-list {
  background: var(--c-surface-2, #fcfaf6);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-md, 8px);
  padding: 12px;
}

.list-title {
  font-size: 12px;
  font-weight: 700;
  color: var(--c-ink-2, #4e4a42);
  margin-bottom: 8px;
}

.fault-item-card {
  background: var(--c-surface, #ffffff);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-sm, 6px);
  padding: 10px;
  margin-bottom: 8px;
}

.fault-item-card:last-child {
  margin-bottom: 0;
}

.fault-item-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 8px;
}

.fault-item-name {
  font-size: 13px;
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
}

.btn-remove-fault {
  background: transparent;
  border: none;
  font-size: 11px;
  color: var(--c-danger, #a8433b);
  cursor: pointer;
}

.fault-attr-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
  font-size: 11px;
  color: var(--c-ink-2, #4e4a42);
}

.attr-radio {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  cursor: pointer;
}

/* 附加保障 */
.warranty-toggle-row, .repair-history-row {
  display: flex;
  gap: 8px;
}

.toggle-btn {
  flex: 1;
  padding: 9px 10px;
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-sm, 6px);
  background: var(--c-surface, #ffffff);
  font-size: 12px;
  font-weight: 600;
  color: var(--c-ink-2, #4e4a42);
  cursor: pointer;
  transition: all 0.12s;
  text-align: center;
}

.toggle-btn:hover {
  background: var(--c-surface-2, #fcfaf6);
}

.toggle-btn.active {
  border-color: var(--c-primary, #b4512a);
  background: var(--c-primary-soft, #fbeee8);
  color: var(--c-primary, #b4512a);
}

.toggle-btn.danger-hover.active {
  border-color: var(--c-danger, #a8433b);
  background: var(--c-danger-soft, #f8ecea);
  color: var(--c-danger-ink, #8c3a33);
}

.warranty-sub-panel {
  background: var(--c-surface-2, #fcfaf6);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-sm, 6px);
  padding: 12px;
  margin-top: 10px;
}

.sub-field {
  margin-bottom: 8px;
}

.sub-field:last-child {
  margin-bottom: 0;
}

.sub-field label {
  display: block;
  font-size: 11px;
  color: var(--c-ink-2, #4e4a42);
  margin-bottom: 4px;
}

.number-input {
  width: 100%;
  padding: 7px 10px;
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-sm, 6px);
  font-size: 12px;
  box-sizing: border-box;
}

.submit-action-area {
  margin-top: 24px;
}

.error-banner {
  padding: 8px 12px;
  background: var(--c-danger-soft, #f8ecea);
  border: 1px solid var(--c-danger, #a8433b);
  border-radius: var(--r-sm, 6px);
  color: var(--c-danger-ink, #8c3a33);
  font-size: 13px;
  margin-bottom: 12px;
}

.btn-full-submit {
  width: 100%;
}

/* 右侧结果列：Sticky 粘性定位 */
.wf-result-col {
  position: sticky;
  top: 24px;
}

.result-sticky-wrapper {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.result-card-header {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  padding: 0 4px;
}

.result-header-title {
  font-family: var(--f-serif, serif);
  font-size: 16px;
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
}

.result-header-meta {
  font-size: 11px;
  color: var(--c-ink-3, #8a8377);
  font-family: var(--f-mono, monospace);
}

.result-actions-bar {
  display: flex;
  gap: 10px;
  margin-top: 4px;
}

.btn-sec {
  flex: 1;
  padding: 9px;
  background: var(--c-surface, #ffffff);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-md, 8px);
  font-size: 13px;
  font-weight: 600;
  color: var(--c-ink, #1b1a16);
  cursor: pointer;
  text-align: center;
  text-decoration: none;
  transition: all 0.15s;
}

.btn-sec:hover {
  background: var(--c-surface-2, #fcfaf6);
  border-color: var(--c-line-2, #d3cbbb);
}

.link-btn {
  display: inline-flex;
  align-items: center;
  justify-content: center;
}
</style>
