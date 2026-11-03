<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import type {
  ComponentType,
  FactAnswer,
  OfficialChannelLookupChannelVO,
  OfficialChannelLookupPriceVO,
  RedlineVO,
  VerdictLevel,
  VerifyResultVO,
} from '@/api/types'
import { evaluateWarranty, lookupOfficialChannel } from '@/api/verify'
import AppButton from '@/components/base/AppButton.vue'
import AppIcon from '@/components/base/AppIcon.vue'
import AppSelect from '@/components/base/AppSelect.vue'
import AppSkeleton from '@/components/base/AppSkeleton.vue'

const props = defineProps<{
  level: VerdictLevel
  brandName: string
  categoryCode: string
  componentType?: string | null
  assetId?: number
  reportDate?: string
  faultComponentName?: string | null
  faultDesc?: string | null
  answers?: Record<string, FactAnswer>
  redline?: RedlineVO | null
  readOnly?: boolean
}>()

const emit = defineEmits<{
  (e: 'evaluated', result: VerifyResultVO): void
}>()

// 渠道与价目四态
const channelLoading = ref(false)
const channelError = ref<string | null>(null)
const channelData = ref<OfficialChannelLookupChannelVO | null>(null)

const pricesLoading = ref(false)
const pricesError = ref<string | null>(null)
const pricesList = ref<OfficialChannelLookupPriceVO[]>([])

// 换新建议计算状态
const selectedPriceId = ref<string>('')
const isEvaluating = ref(false)
const evaluateError = ref<string | null>(null)

function formatPrice(val: number | null | undefined): string {
  if (val === null || val === undefined) return '—'
  return `¥${Number(val).toLocaleString('zh-CN', {
    minimumFractionDigits: 2,
    maximumFractionDigits: 2,
  })}`
}

const showRedlineBlock = computed(() => {
  if (props.readOnly) {
    return Boolean(props.redline)
  }
  return props.level === 4 || Boolean(props.redline)
})

const priceOptions = computed(() => {
  return pricesList.value.map((p) => ({
    value: String(p.id),
    label: `${p.serviceItemName} · ${formatPrice(p.referencePrice)}`,
  }))
})

// 红线对比条数据
const activeRedline = computed<RedlineVO | null>(() => props.redline ?? null)

const thresholdPercent = computed(() => {
  if (!activeRedline.value) return 65
  const t = Number(activeRedline.value.threshold)
  return t <= 1 ? Number((t * 100).toFixed(1)) : t
})

const barPercent = computed(() => {
  if (!activeRedline.value || activeRedline.value.ratio === null) return 0
  const r = Number(activeRedline.value.ratio) * 100
  return Math.min(Math.max(r, 0), 100)
})

const equationText = computed(() => {
  if (!activeRedline.value) return ''
  if (activeRedline.value.newPrice !== null && activeRedline.value.ratio !== null) {
    const ratioStr = (Number(activeRedline.value.ratio) * 100).toFixed(1)
    return `${formatPrice(activeRedline.value.repairPrice)} ÷ ${formatPrice(activeRedline.value.newPrice)} = ${ratioStr}%`
  }
  return `维修 ${formatPrice(activeRedline.value.repairPrice)}`
})

const adviceText = computed(() => {
  if (!activeRedline.value) return ''
  if (!activeRedline.value.evaluated || activeRedline.value.newPrice === null || activeRedline.value.ratio === null) {
    return '缺少新品参考价，无法判断'
  }
  if (activeRedline.value.suggestReplace) {
    return '超过阈值，建议考虑换新'
  }
  return '在阈值以内，可优先维修'
})

async function fetchOfficialLookup() {
  if (props.readOnly || !props.brandName || !props.categoryCode) return

  channelLoading.value = true
  channelError.value = null
  pricesLoading.value = true
  pricesError.value = null

  try {
    const res = await lookupOfficialChannel(
      props.brandName,
      props.categoryCode,
      props.componentType
    )
    channelData.value = res.channel
    pricesList.value = res.prices ?? []
  } catch (err: unknown) {
    const msg = err instanceof Error ? err.message : '查询失败'
    channelError.value = msg
    pricesError.value = msg
  } finally {
    channelLoading.value = false
    pricesLoading.value = false
  }
}

async function handleEvaluateRedline() {
  if (!selectedPriceId.value || !props.assetId || !props.reportDate || !props.componentType) return

  isEvaluating.value = true
  evaluateError.value = null

  try {
    const res = await evaluateWarranty({
      assetId: props.assetId,
      faultComponent: props.componentType as ComponentType,
      faultComponentName: props.faultComponentName ?? undefined,
      faultDesc: props.faultDesc ?? undefined,
      reportDate: props.reportDate,
      factAnswers: props.answers,
      servicePriceId: Number(selectedPriceId.value),
    })
    emit('evaluated', res)
  } catch (err: unknown) {
    evaluateError.value = err instanceof Error ? err.message : '计算换新建议失败'
  } finally {
    isEvaluating.value = false
  }
}

onMounted(() => {
  fetchOfficialLookup()
})

watch(
  () => [props.brandName, props.categoryCode, props.componentType],
  () => {
    fetchOfficialLookup()
  }
)
</script>

<template>
  <div class="decision-panel-root">
    <!-- 块 1：官方售后渠道（仅在非只读时渲染） -->
    <section v-if="!readOnly" class="decision-section channel-section">
      <div class="section-header">
        <h3 class="section-title">官方售后渠道</h3>
      </div>

      <!-- 渠道加载态 -->
      <div v-if="channelLoading" class="skeleton-box" aria-busy="true">
        <AppSkeleton variant="row" :count="2" />
      </div>

      <!-- 渠道失败态 (V1) -->
      <div v-else-if="channelError" class="state-inline-box error-box">
        <span class="error-text">查询失败，可重试</span>
        <AppButton variant="secondary" size="sm" @click="fetchOfficialLookup">
          重新查询
        </AppButton>
      </div>

      <!-- 渠道空态 (V1: 仅成功且为 null 时) -->
      <div v-else-if="!channelData" class="state-inline-box empty-box">
        该品牌与品类还没有登记官方渠道。
      </div>

      <!-- 渠道就绪展示 -->
      <div v-else class="channel-details">
        <div v-if="channelData.officialHotline" class="channel-row">
          <span class="channel-label">服务热线</span>
          <a :href="'tel:' + channelData.officialHotline" class="channel-link tnum">
            {{ channelData.officialHotline }}
          </a>
        </div>

        <div class="channel-links-row">
          <a
            v-if="channelData.warrantyQueryUrl"
            :href="channelData.warrantyQueryUrl"
            target="_blank"
            rel="noopener noreferrer"
            class="channel-ext-link"
          >
            <span>保修查询</span>
            <AppIcon name="external" :size="14" />
          </a>
          <a
            v-if="channelData.serviceMapUrl"
            :href="channelData.serviceMapUrl"
            target="_blank"
            rel="noopener noreferrer"
            class="channel-ext-link"
          >
            <span>服务网点</span>
            <AppIcon name="external" :size="14" />
          </a>
          <a
            v-if="channelData.onlineRepairUrl"
            :href="channelData.onlineRepairUrl"
            target="_blank"
            rel="noopener noreferrer"
            class="channel-ext-link"
          >
            <span>在线报修</span>
            <AppIcon name="external" :size="14" />
          </a>
        </div>

        <!-- 寄修指引折叠 -->
        <details v-if="channelData.mailRepairGuide" class="guide-details">
          <summary class="guide-summary">寄修指引</summary>
          <div class="guide-body">{{ channelData.mailRepairGuide }}</div>
        </details>
      </div>
    </section>

    <!-- 块 2：维修还是换新（level === 4 || redline） -->
    <section v-if="showRedlineBlock" class="decision-section comparison-section">
      <div class="section-header">
        <div class="title-with-desc">
          <h3 class="section-title">维修还是换新</h3>
          <span class="section-subtitle">按官方保外参考价与新品参考价对比</span>
        </div>
      </div>

      <!-- 非只读模式下的计算操作区 -->
      <div v-if="!readOnly" class="calculate-area">
        <!-- 价目加载态 -->
        <div v-if="pricesLoading" class="skeleton-box" aria-busy="true">
          <AppSkeleton variant="row" :count="1" />
        </div>

        <!-- 价目失败态 -->
        <div v-else-if="pricesError" class="state-inline-box error-box">
          <span class="error-text">价目查询失败，可重试</span>
          <AppButton variant="secondary" size="sm" @click="fetchOfficialLookup">
            重新查询
          </AppButton>
        </div>

        <!-- 价目为空 -->
        <div v-else-if="pricesList.length === 0" class="state-inline-box empty-box">
          该品牌与品类还没有登记保外参考价目。
        </div>

        <!-- 有价目选择与计算按钮 -->
        <div v-else class="calculate-controls">
          <div class="select-wrapper">
            <AppSelect
              v-model="selectedPriceId"
              :options="priceOptions"
              placeholder="选择维修服务项"
            />
          </div>
          <div class="action-row">
            <AppButton
              variant="primary"
              :disabled="!selectedPriceId || isEvaluating"
              :loading="isEvaluating"
              @click="handleEvaluateRedline"
            >
              计算换新建议
            </AppButton>
            <span class="action-hint">该操作会新增一条核验记录</span>
          </div>
          <div v-if="evaluateError" class="evaluate-error" role="alert">
            {{ evaluateError }}
          </div>
        </div>
      </div>

      <!-- 红线结果展示区（仅在 activeRedline 存在时渲染） -->
      <div v-if="activeRedline" class="result-area">
        <!-- 三行数据 -->
        <dl class="stat-dl">
          <div class="stat-row">
            <dt class="stat-dt">维修价</dt>
            <dd class="stat-dd tnum">{{ formatPrice(activeRedline.repairPrice) }}</dd>
          </div>
          <div class="stat-row">
            <dt class="stat-dt">新品参考价</dt>
            <dd class="stat-dd tnum">
              {{ activeRedline.newPrice !== null ? formatPrice(activeRedline.newPrice) : '—' }}
            </dd>
          </div>
          <div class="stat-row">
            <dt class="stat-dt">维修价 ÷ 新品参考价</dt>
            <dd class="stat-dd tnum">
              {{
                activeRedline.ratio !== null
                  ? `${(Number(activeRedline.ratio) * 100).toFixed(1)}%`
                  : '—'
              }}
            </dd>
          </div>
        </dl>

        <!-- 算式一行 -->
        <div class="equation-line tnum">{{ equationText }}</div>

        <!-- 中性对比条 (evaluated === false 或 ratio === null 时不画) -->
        <div
          v-if="activeRedline.evaluated && activeRedline.ratio !== null"
          class="bar-wrapper"
        >
          <div
            class="bar-track"
            :style="{
              '--bar': `${barPercent}%`,
              '--threshold': `${thresholdPercent}%`,
            }"
          >
            <!-- 超过阈值区 -->
            <div
              v-if="activeRedline.suggestReplace"
              class="bar-over-zone"
            />
            <!-- 填充条 -->
            <div class="bar-fill" />
            <!-- 阈值虚线 -->
            <div class="bar-threshold-line">
              <span class="threshold-label">换新阈值 {{ thresholdPercent }}%</span>
            </div>
          </div>
        </div>

        <!-- 结论文案（中性文字，不得用红绿表示值不值） -->
        <div class="advice-block">
          <p class="advice-text">{{ adviceText }}</p>
        </div>
      </div>
    </section>
  </div>
</template>

<style scoped>
.decision-panel-root {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.decision-section {
  padding: 16px 20px;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
}

.section-header {
  margin-bottom: 14px;
}

.title-with-desc {
  display: flex;
  align-items: baseline;
  gap: 10px;
  flex-wrap: wrap;
}

.section-title {
  margin: 0;
  font-size: var(--text-h3);
  font-weight: 600;
  color: var(--ink-1);
}

.section-subtitle {
  font-size: var(--text-caption);
  color: var(--ink-3);
}

.skeleton-box {
  padding: 8px 0;
}

.state-inline-box {
  padding: 12px 14px;
  background-color: var(--surface-subtle);
  border-radius: var(--radius-sm);
  font-size: var(--text-ui);
  color: var(--ink-2);
}

.error-box {
  display: flex;
  align-items: center;
  gap: 12px;
}

.error-text {
  color: var(--feedback-danger);
}

.empty-box {
  color: var(--ink-3);
}

/* 渠道详情 */
.channel-details {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.channel-row {
  display: flex;
  align-items: center;
  gap: 12px;
  font-size: var(--text-ui);
}

.channel-label {
  color: var(--ink-3);
}

.channel-link {
  color: var(--brand);
  text-decoration: none;
  font-weight: 500;
}

.channel-link:hover {
  text-decoration: underline;
}

.channel-links-row {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
}

.channel-ext-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: var(--text-ui);
  color: var(--brand);
  text-decoration: none;
}

.channel-ext-link:hover {
  text-decoration: underline;
}

.guide-details {
  margin-top: 4px;
  border-top: 1px solid var(--line);
  padding-top: 10px;
}

.guide-summary {
  cursor: pointer;
  font-size: var(--text-ui);
  color: var(--ink-2);
  font-weight: 500;
}

.guide-body {
  margin-top: 8px;
  font-size: var(--text-sm);
  color: var(--ink-3);
  line-height: 1.5;
  white-space: pre-wrap;
}

/* 换新计算操作 */
.calculate-controls {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 16px;
}

.select-wrapper {
  max-width: 400px;
}

.action-row {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.action-hint {
  font-size: var(--text-caption);
  color: var(--ink-3);
}

.evaluate-error {
  color: var(--feedback-danger);
  font-size: var(--text-sm);
}

/* 结果区 */
.result-area {
  margin-top: 16px;
  border-top: 1px solid var(--line);
  padding-top: 16px;
}

.stat-dl {
  margin: 0 0 12px;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.stat-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: var(--text-ui);
}

.stat-dt {
  color: var(--ink-3);
}

.stat-dd {
  margin: 0;
  font-weight: 500;
  color: var(--ink-1);
}

.equation-line {
  font-size: var(--text-ui);
  color: var(--ink-2);
  margin-bottom: 14px;
  padding: 8px 12px;
  background-color: var(--surface-subtle);
  border-radius: var(--radius-sm);
}

/* 对比条 */
.bar-wrapper {
  margin: 28px 0 16px;
  position: relative;
}

.bar-track {
  position: relative;
  height: 12px;
  background-color: var(--redline-track);
  border-radius: var(--radius-pill);
  overflow: visible;
}

.bar-over-zone {
  position: absolute;
  left: var(--threshold);
  right: 0;
  top: 0;
  bottom: 0;
  background-color: var(--redline-over-zone);
  border-top-right-radius: var(--radius-pill);
  border-bottom-right-radius: var(--radius-pill);
}

.bar-fill {
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: var(--bar);
  max-width: 100%;
  background-color: var(--redline-fill);
  border-radius: var(--radius-pill);
}

.bar-threshold-line {
  position: absolute;
  left: var(--threshold);
  top: -6px;
  bottom: -6px;
  width: 2px;
  border-left: 2px dashed var(--redline-threshold);
  z-index: 2;
}

.threshold-label {
  position: absolute;
  bottom: 100%;
  left: 50%;
  transform: translateX(-50%);
  margin-bottom: 4px;
  font-size: 11px;
  font-family: var(--font-mono);
  color: var(--ink-3);
  white-space: nowrap;
}

.advice-block {
  margin-top: 12px;
}

.advice-text {
  margin: 0;
  font-size: var(--text-ui);
  color: var(--ink-1);
  font-weight: 500;
}

</style>
