<script setup lang="ts">
import { ref, computed, onMounted, watch, nextTick } from 'vue'
import { useRoute } from 'vue-router'
import AppLayout from '@/components/AppLayout.vue'
import AppButton from '@/components/base/AppButton.vue'
import AppField from '@/components/base/AppField.vue'
import AppInput from '@/components/base/AppInput.vue'
import AppTextarea from '@/components/base/AppTextarea.vue'
import AppBadge from '@/components/base/AppBadge.vue'
import VerifyStepper from '@/components/verify/VerifyStepper.vue'
import AssetOptionList from '@/components/verify/AssetOptionList.vue'
import FactChecklist from '@/components/verify/FactChecklist.vue'
import VerifyResultPanel from '@/components/verify/VerifyResultPanel.vue'
import { getAssetDetail } from '@/api/asset'
import { listExclusions, evaluateWarranty } from '@/api/verify'
import type {
  AssetVO,
  AssetDetailVO,
  ComponentType,
  ExclusionOptionVO,
  FactAnswer,
  VerifyEvaluatePayload,
  VerifyResultVO,
} from '@/api/types'
import { FAULT_COMPONENT_OPTIONS } from '@/config/verify'
import { SERVICE_STATUS_LABELS } from '@/config/asset'

const route = useRoute()

// 当前流程步骤：1 选档案 | 2 故障与事实确认 | 3 结论
const currentStep = ref<1 | 2 | 3>(1)
const stepHeadingRef = ref<HTMLHeadingElement | null>(null)
const serverAlertRef = ref<HTMLDivElement | null>(null)

// 步骤 1：档案选择
const selectedAssetId = ref<number | null>(null)
const selectedAsset = ref<AssetVO | AssetDetailVO | null>(null)
const blockedAsset = ref<AssetDetailVO | AssetVO | null>(null)
const blockedReason = ref<string | null>(null)

// 步骤 2：故障与事实表单
const faultComponent = ref<ComponentType>('WHOLE')
const faultComponentName = ref('')
const faultDesc = ref('')

function getTodayDateStr(): string {
  const d = new Date()
  const year = d.getFullYear()
  const month = String(d.getMonth() + 1).padStart(2, '0')
  const day = String(d.getDate()).padStart(2, '0')
  return `${year}-${month}-${day}`
}
const todayStr = getTodayDateStr()
const reportDate = ref(todayStr)
const dateError = ref<string | null>(null)

// 动态排除条件题目与用户作答
const exclusions = ref<ExclusionOptionVO[]>([])
const exclusionsLoading = ref(false)
const exclusionsError = ref<string | null>(null)
const factAnswers = ref<Record<string, FactAnswer>>({})

// 提交状态与结论
const submitting = ref(false)
const submitError = ref<string | null>(null)
const verifyResult = ref<VerifyResultVO | null>(null)

// 档案阻断判断
const isAssetBlocked = computed(() => {
  if (!selectedAsset.value) return false
  const status = selectedAsset.value.serviceStatus
  return status === 'SOLD' || status === 'SCRAPPED'
})

function focusStepHeading() {
  nextTick(() => {
    stepHeadingRef.value?.focus()
  })
}

function handleAssetSelect(id: number | null) {
  selectedAssetId.value = id
}

function handleAssetDirectSelect(asset: AssetVO) {
  selectedAsset.value = asset
  selectedAssetId.value = asset.id
}

// 步骤 1 -> 步骤 2
async function proceedToStep2() {
  if (!selectedAsset.value || isAssetBlocked.value) return
  currentStep.value = 2
  focusStepHeading()
  await fetchExclusions()
}

// 步骤 2 返回 步骤 1
function backToStep1() {
  currentStep.value = 1
  focusStepHeading()
}

function handleStepClick(step: number) {
  if (step === 1) {
    backToStep1()
  } else if (step === 2 && currentStep.value === 3) {
    currentStep.value = 2
    focusStepHeading()
  }
}

// 故障部件切换时重新拉题并保留已作答项
watch(faultComponent, async () => {
  if (currentStep.value === 2 && selectedAsset.value) {
    await fetchExclusions()
  }
})

async function fetchExclusions() {
  if (!selectedAsset.value) return
  exclusionsLoading.value = true
  exclusionsError.value = null
  try {
    const list = await listExclusions(selectedAsset.value.id, faultComponent.value)
    exclusions.value = list
    // 答案迁移：新出现的题目默认 UNKNOWN，已作答的沿用旧答案
    const newAnswers: Record<string, FactAnswer> = {}
    for (const item of list) {
      const existing = factAnswers.value[item.code]
      if (existing) {
        newAnswers[item.code] = existing
      } else {
        newAnswers[item.code] = 'UNKNOWN'
      }
    }
    factAnswers.value = newAnswers
  } catch (err: unknown) {
    exclusionsError.value = err instanceof Error ? err.message : '加载事实确认单失败'
  } finally {
    exclusionsLoading.value = false
  }
}

function validateForm(): boolean {
  dateError.value = null
  if (!reportDate.value) {
    dateError.value = '申报日不能为空'
    return false
  }
  if (reportDate.value > todayStr) {
    dateError.value = '申报日不能晚于今天'
    return false
  }
  return true
}

// 提交核验请求
async function handleSubmitEvaluate() {
  if (!selectedAsset.value || isAssetBlocked.value) return
  if (!validateForm()) return

  submitting.value = true
  submitError.value = null

  const payload: VerifyEvaluatePayload = {
    assetId: selectedAsset.value.id,
    faultComponent: faultComponent.value,
    faultComponentName: faultComponentName.value.trim() || undefined,
    faultDesc: faultDesc.value.trim() || undefined,
    reportDate: reportDate.value,
    factAnswers: factAnswers.value,
  }

  try {
    const res = await evaluateWarranty(payload)
    verifyResult.value = res
    currentStep.value = 3
    window.scrollTo({ top: 0 })
    focusStepHeading()
  } catch (err: unknown) {
    submitError.value = err instanceof Error ? err.message : '核验评定失败，请稍后重试'
    nextTick(() => {
      serverAlertRef.value?.focus()
    })
  } finally {
    submitting.value = false
  }
}

// 再次核验：清空故障表单与答案，保留 assetId 回到步骤 2
function handleReverify() {
  faultComponent.value = 'WHOLE'
  faultComponentName.value = ''
  faultDesc.value = ''
  reportDate.value = todayStr
  factAnswers.value = {}
  submitError.value = null
  verifyResult.value = null
  currentStep.value = 2
  focusStepHeading()
  fetchExclusions()
}

const recordsUrl = computed(() => {
  if (selectedAsset.value) {
    return `/verify/records?assetId=${selectedAsset.value.id}`
  }
  return '/verify/records'
})

onMounted(async () => {
  const paramId = route.params.assetId
  if (paramId) {
    const id = Number(paramId)
    if (!Number.isNaN(id)) {
      try {
        const data = await getAssetDetail(id)
        selectedAsset.value = data
        selectedAssetId.value = data.id

        if (data.serviceStatus === 'SOLD' || data.serviceStatus === 'SCRAPPED') {
          // V5: 阻断停在步骤 1，显示阻断原因
          blockedAsset.value = data
          blockedReason.value =
            data.serviceStatus === 'SOLD'
              ? '该物品已转手，不能发起核验'
              : '该物品已报废，不能发起核验'
          currentStep.value = 1
        } else {
          // 可正常核验，直接进入步骤 2
          currentStep.value = 2
          await fetchExclusions()
          focusStepHeading()
        }
      } catch {
        // 若指定档案加载失败，回退到步骤 1 列表
        currentStep.value = 1
      }
    }
  }
})
</script>

<template>
  <AppLayout>
    <div class="workflow-root">
      <!-- 页头：§5.1 -->
      <header class="workflow-header">
        <h1 class="page-title">保修核验</h1>
        <p class="page-subtitle">选择物品、确认故障与事实，按适用规则版本给出结论。</p>
      </header>

      <!-- 步骤条：§5.2 -->
      <VerifyStepper
        :current-step="currentStep"
        @select-step="handleStepClick"
      />

      <!-- ================= 步骤 1: 选择档案 ================= -->
      <section v-if="currentStep === 1" class="step-card">
        <h2 ref="stepHeadingRef" class="step-heading sr-only" tabindex="-1">
          选择要核验的消费品档案
        </h2>

        <AssetOptionList
          :selected-id="selectedAssetId"
          :blocked-asset="blockedAsset"
          :blocked-reason="blockedReason"
          @update:selected-id="handleAssetSelect"
          @select="handleAssetDirectSelect"
        />

        <div class="step-footer">
          <AppButton
            variant="primary"
            :disabled="!selectedAsset || isAssetBlocked"
            @click="proceedToStep2"
          >
            下一步
          </AppButton>
        </div>
      </section>

      <!-- ================= 步骤 2: 故障与事实确认 ================= -->
      <section v-else-if="currentStep === 2" class="step-card">
        <h2 ref="stepHeadingRef" class="step-heading" tabindex="-1">
          故障与事实确认
        </h2>

        <!-- 6.1 只读摘要条 -->
        <div v-if="selectedAsset" class="asset-summary-bar">
          <div class="summary-info">
            <span class="summary-name">
              {{ selectedAsset.brandName }} {{ selectedAsset.modelExact || '' }}
            </span>
            <AppBadge kind="neutral" tone="default">
              {{ SERVICE_STATUS_LABELS[selectedAsset.serviceStatus] ?? selectedAsset.serviceStatus }}
            </AppBadge>
          </div>
          <AppButton variant="ghost" size="sm" @click="backToStep1">
            更换
          </AppButton>
        </div>

        <!-- 服务端错误汇总条 -->
        <div
          v-if="submitError"
          ref="serverAlertRef"
          class="server-error-banner"
          role="alert"
          tabindex="-1"
        >
          {{ submitError }}
        </div>

        <form class="step-form" @submit.prevent="handleSubmitEvaluate">
          <!-- 6.2 故障部件卡片组 (真 radio 语义, V3) -->
          <fieldset class="component-fieldset">
            <legend class="component-legend">故障部件</legend>
            <div class="component-grid">
              <label
                v-for="opt in FAULT_COMPONENT_OPTIONS"
                :key="opt.value"
                class="component-card"
                :class="{ 'is-selected': faultComponent === opt.value }"
              >
                <input
                  v-model="faultComponent"
                  type="radio"
                  name="faultComponentGroup"
                  :value="opt.value"
                  class="component-radio-input"
                />
                <span class="component-name">{{ opt.label }}</span>
                <span class="component-desc">{{ opt.desc }}</span>
              </label>
            </div>
          </fieldset>

          <!-- 故障名称与申报日 -->
          <div class="form-row-grid">
            <AppField for-id="faultComponentNameInput" label="故障名称" :optional="true">
              <AppInput
                id="faultComponentNameInput"
                v-model="faultComponentName"
                placeholder="例如：屏幕右侧出现竖向色带"
                :maxlength="64"
              />
            </AppField>

            <AppField for-id="reportDateInput" label="申报日" :required="true" :error="dateError ?? undefined">
              <input
                id="reportDateInput"
                v-model="reportDate"
                type="date"
                :max="todayStr"
                class="native-date-input"
                required
              />
            </AppField>
          </div>

          <!-- 故障描述 -->
          <div class="form-full-row">
            <AppField for-id="faultDescInput" label="故障描述" :optional="true">
              <AppTextarea
                id="faultDescInput"
                v-model="faultDesc"
                :rows="4"
                placeholder="请详细描述故障出现的时机、伴随现象等"
                :maxlength="2000"
              />
            </AppField>
          </div>

          <!-- 6.3 事实确认单 -->
          <div class="fact-section">
            <FactChecklist
              :exclusions="exclusions"
              :loading="exclusionsLoading"
              :error="exclusionsError"
              v-model="factAnswers"
              @retry="fetchExclusions"
            />
          </div>

          <!-- 6.4 提交动作区 -->
          <div class="step-actions">
            <AppButton variant="secondary" @click="backToStep1">
              返回上一步
            </AppButton>
            <AppButton
              variant="primary"
              type="submit"
              :disabled="submitting || Boolean(exclusionsError)"
              :loading="submitting"
            >
              {{ submitting ? '核验中…' : '提交核验' }}
            </AppButton>
          </div>
        </form>
      </section>

      <!-- ================= 步骤 3: 结论 ================= -->
      <section v-else-if="currentStep === 3 && verifyResult" class="step-card">
        <h2 ref="stepHeadingRef" class="step-heading" tabindex="-1">
          核验结论
        </h2>

        <VerifyResultPanel
          :result="verifyResult"
          :asset-id="selectedAsset?.id"
          :category-code="selectedAsset?.categoryCode"
          :fault-component="faultComponent"
          :fault-component-name="faultComponentName"
          :fault-desc="faultDesc"
          :report-date="reportDate"
          :answers="factAnswers"
          @evaluated="verifyResult = $event"
        />

        <!-- 页脚动作区 -->
        <footer class="verdict-footer">
          <div class="footer-actions">
            <AppButton variant="secondary" :to="recordsUrl">
              查看该物品的核验记录
            </AppButton>
            <div class="repeat-group">
              <AppButton variant="primary" @click="handleReverify">
                再次核验
              </AppButton>
              <span class="repeat-hint">会新增一条核验记录</span>
            </div>
          </div>
        </footer>
      </section>
    </div>
  </AppLayout>
</template>

<style scoped>
.workflow-root {
  width: 100%;
}

.workflow-header {
  margin-bottom: 24px;
}

.page-title {
  margin: 0 0 6px 0;
  font-size: var(--text-h1);
  font-weight: 600;
  color: var(--ink-1);
}

.page-subtitle {
  margin: 0;
  font-size: var(--text-ui);
  color: var(--ink-3);
}

.step-card {
  padding: 24px;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
}

.step-heading {
  margin: 0 0 20px;
  font-size: var(--text-h2);
  font-weight: 600;
  color: var(--ink-1);
  outline: none;
}

.sr-only {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}

/* 步骤 1 底部操作 */
.step-footer {
  margin-top: 24px;
  display: flex;
  justify-content: flex-end;
}

/* 步骤 2 顶部摘要条 */
.asset-summary-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 16px;
  background-color: var(--surface-subtle);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  margin-bottom: 24px;
}

.summary-info {
  display: flex;
  align-items: center;
  gap: 10px;
}

.summary-name {
  font-size: var(--text-ui);
  font-weight: 600;
  color: var(--ink-1);
}

/* 服务端错误汇总条 */
.server-error-banner {
  margin-bottom: 20px;
  padding: 12px 16px;
  background-color: var(--feedback-danger-bg);
  color: var(--feedback-danger);
  border-radius: var(--radius-sm);
  font-size: var(--text-ui);
  outline: none;
}

.step-form {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

/* 部件单选网格 (V3) */
.component-fieldset {
  border: none;
  padding: 0;
  margin: 0;
}

.component-legend {
  font-size: var(--text-ui);
  font-weight: 600;
  color: var(--ink-1);
  margin-bottom: 12px;
}

.component-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 12px;
}

.component-card {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 12px 14px;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  cursor: pointer;
  position: relative;
  transition: border-color 0.15s ease, box-shadow 0.15s ease;
}

.component-card:hover {
  border-color: var(--line-strong);
}

.component-card.is-selected {
  border-color: var(--brand);
  box-shadow: 0 0 0 1px var(--brand);
}

.component-radio-input {
  position: absolute;
  opacity: 0;
  width: 0;
  height: 0;
  pointer-events: none;
}

.component-radio-input:focus-visible + .component-name {
  text-decoration: underline;
}

.component-name {
  font-size: var(--text-ui);
  font-weight: 600;
  color: var(--ink-1);
}

.component-desc {
  font-size: var(--text-caption);
  color: var(--ink-3);
  line-height: 1.4;
}

/* 表单两列网格 */
.form-row-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}

.form-full-row {
  width: 100%;
}

.native-date-input {
  width: 100%;
  height: 44px;
  padding: 0 12px;
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  background-color: var(--surface);
  font-family: inherit;
  font-size: var(--text-ui);
  color: var(--ink-1);
  box-sizing: border-box;
}

.native-date-input:focus {
  outline: none;
  border-color: var(--brand);
  box-shadow: 0 0 0 3px var(--brand-ring);
}

/* 事实确认区 */
.fact-section {
  border-top: 1px solid var(--line);
  padding-top: 24px;
}

/* 动作区 */
.step-actions {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-top: 8px;
}

/* 结论页脚 */
.verdict-footer {
  margin-top: 32px;
  padding-top: 20px;
  border-top: 1px solid var(--line);
}

.footer-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 16px;
  flex-wrap: wrap;
}

.repeat-group {
  display: flex;
  align-items: center;
  gap: 10px;
}

.repeat-hint {
  font-size: var(--text-caption);
  color: var(--ink-3);
}

@media (max-width: 767.98px) {
  .component-grid {
    grid-template-columns: repeat(auto-fill, minmax(160px, 1fr));
  }

  .form-row-grid {
    grid-template-columns: 1fr;
    gap: 16px;
  }
}

@media (max-width: 639.98px) {
  .component-grid {
    grid-template-columns: 1fr;
  }

  .step-actions {
    flex-direction: column-reverse;
    gap: 12px;
  }

  .step-actions button {
    width: 100%;
  }

  .footer-actions {
    flex-direction: column;
    align-items: stretch;
  }

  .repeat-group {
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
