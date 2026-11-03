<script setup lang="ts">
import { ref, reactive, computed, onMounted, nextTick } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppLayout from '@/components/AppLayout.vue'
import AppButton from '@/components/base/AppButton.vue'
import AppField from '@/components/base/AppField.vue'
import AppInput from '@/components/base/AppInput.vue'
import AppSelect from '@/components/base/AppSelect.vue'
import AppTextarea from '@/components/base/AppTextarea.vue'
import AppIcon from '@/components/base/AppIcon.vue'
import AppSkeleton from '@/components/base/AppSkeleton.vue'
import AppDialog from '@/components/base/AppDialog.vue'
import RuleStatusBadge from '@/components/admin/RuleStatusBadge.vue'
import PublishChecklist from '@/components/admin/PublishChecklist.vue'
import {
  getAdminRuleDetail,
  createAdminRuleDraft,
  updateAdminRuleDraft,
  publishAdminRule,
  deriveAdminRule,
  deleteAdminRuleDraft,
} from '@/api/admin'
import { ApiError } from '@/api/request'
import type {
  AdminRuleDetailVO,
  AdminRuleSavePayload,
  AuthorityLevel,
  ComponentType,
  FulfillmentMode,
  PurchaseChannel,
  StartDateSource,
} from '@/api/types'
import { CATEGORY_LABELS, CATEGORY_OPTIONS } from '@/config/category'
import {
  COMPONENT_TYPE_LABELS,
  COMPONENT_TYPE_OPTIONS,
  PURCHASE_CHANNEL_OPTIONS,
} from '@/config/asset'
import {
  AUTHORITY_LEVEL_OPTIONS,
  EXCLUSION_CODE_REGEX,
  FULFILLMENT_MODE_OPTIONS,
  RULE_CODE_REGEX,
  WARRANTY_MONTHS_MAX,
  WARRANTY_MONTHS_MIN,
} from '@/config/rule'
import { useToast } from '@/composables/useToast'

const route = useRoute()
const router = useRouter()
const toast = useToast()

const isEdit = computed(() => route.params.id !== undefined && route.params.id !== 'new')
const ruleId = computed(() => (isEdit.value ? Number(route.params.id) : null))

const loading = ref(false)
const saving = ref(false)
const publishing = ref(false)
const serverError = ref<string | null>(null)
const serverErrorAlertRef = ref<HTMLDivElement | null>(null)
const conflictDetected = ref(false)

// 详情缓存
const originalRule = ref<AdminRuleDetailVO | null>(null)

// 是否已发布/撤回（纯只读态）
const isReadOnly = computed(() => {
  if (!originalRule.value) return false
  return originalRule.value.isPublished || originalRule.value.publishedAt !== null
})

// 表单状态
const form = reactive<{
  ruleCode: string
  brandName: string
  categoryCode: string
  authorityLevel: AuthorityLevel
  fulfillmentMode: FulfillmentMode
  applicableModels: string[]
  applicableChannels: PurchaseChannel[]
  effectiveStartDate: string
  effectiveEndDate: string
  isLongTerm: boolean
  startDatePriority: { source: StartDateSource; label: string; checked: boolean }[]
  componentMonths: Record<ComponentType, string | number>
  exclusions: { exclusionCode: string; exclusionLabel: string }[]
  sourceUrl: string
  policySnapshot: string
  rowVersion: number
}>({
  ruleCode: '',
  brandName: '',
  categoryCode: 'PHONE',
  authorityLevel: 2,
  fulfillmentMode: 'REPAIR',
  applicableModels: [],
  applicableChannels: [],
  effectiveStartDate: '',
  effectiveEndDate: '',
  isLongTerm: false,
  startDatePriority: [
    { source: 'INVOICE', label: '发票开具日 (INVOICE)', checked: true },
    { source: 'RECEIVE', label: '签收交付日 (RECEIVE)', checked: true },
    { source: 'PURCHASE', label: '订单付款日 (PURCHASE)', checked: true },
  ],
  componentMonths: {
    WHOLE: '12',
    MAINBOARD: '',
    PANEL: '',
    BATTERY: '',
    ADAPTER: '',
    CHARGING_CASE: '',
    EARBUD_UNIT: '',
  },
  exclusions: [],
  sourceUrl: '',
  policySnapshot: '',
  rowVersion: 0,
})

// 字段局部错误
const errors = reactive<Record<string, string>>({})

// 型号标签输入框
const modelInput = ref('')

const commonExclusionSuggestions = [
  { code: 'WATER_DAMAGE', text: '设备进液、浸水、受潮等液损情形' },
  { code: 'PHYSICAL_CRACK', text: '外力导致的外壳破碎、裂屏或主板弯曲变形' },
  { code: 'UNAUTHORIZED_DISASSEMBLY', text: '未经品牌官方授权的擅自拆卸、改装或私修' },
]

const pageTitle = computed(() => {
  if (isReadOnly.value) return '规则详情'
  if (isEdit.value) return '编辑规则'
  return '新建规则'
})

const pageSubtitle = computed(() => {
  if (!isEdit.value) {
    return '填写规则标识与适用范围，保存为草稿'
  }
  const brand = form.brandName || '未命名品牌'
  const cat = CATEGORY_LABELS[form.categoryCode] ?? form.categoryCode
  const version = originalRule.value?.versionNo ?? 1
  return `${form.ruleCode} # v${version} · ${brand} ${cat}`
})

// 标签增删
function addModelTag() {
  if (isReadOnly.value) return
  const val = modelInput.value.trim()
  if (val && !form.applicableModels.includes(val)) {
    form.applicableModels.push(val)
  }
  modelInput.value = ''
}

function removeModelTag(index: number) {
  if (isReadOnly.value) return
  form.applicableModels.splice(index, 1)
}

// 渠道勾选
function toggleChannel(ch: PurchaseChannel) {
  if (isReadOnly.value) return
  const idx = form.applicableChannels.indexOf(ch)
  if (idx > -1) {
    form.applicableChannels.splice(idx, 1)
  } else {
    form.applicableChannels.push(ch)
  }
}

// 优先级上下移动
function movePriority(index: number, direction: 'UP' | 'DOWN') {
  if (isReadOnly.value) return
  const target = direction === 'UP' ? index - 1 : index + 1
  if (target < 0 || target >= form.startDatePriority.length) return
  const itemA = form.startDatePriority[index]
  const itemB = form.startDatePriority[target]
  if (itemA && itemB) {
    form.startDatePriority[index] = itemB
    form.startDatePriority[target] = itemA
  }
}

// 排除条件增删
function addExclusionRow(code = '', text = '') {
  if (isReadOnly.value) return
  form.exclusions.push({ exclusionCode: code, exclusionLabel: text })
}

function removeExclusionRow(index: number) {
  if (isReadOnly.value) return
  form.exclusions.splice(index, 1)
}

function applyExclusionSuggestion(item: { code: string; text: string }) {
  if (isReadOnly.value) return
  const exists = form.exclusions.find((e) => e.exclusionCode === item.code)
  if (!exists) {
    form.exclusions.push({ exclusionCode: item.code, exclusionLabel: item.text })
  }
}

// 长期有效切换
function handleLongTermChange() {
  if (form.isLongTerm) {
    form.effectiveEndDate = ''
  }
}

function getPriorityLabel(source: StartDateSource): string {
  switch (source) {
    case 'INVOICE':
      return '发票开具日 (INVOICE)'
    case 'RECEIVE':
      return '签收交付日 (RECEIVE)'
    case 'PURCHASE':
      return '订单付款日 (PURCHASE)'
  }
}

async function loadDetail(id: number) {
  loading.value = true
  serverError.value = null
  conflictDetected.value = false

  try {
    const res = await getAdminRuleDetail(id)
    originalRule.value = res

    form.ruleCode = res.ruleCode
    form.brandName = res.brandName
    form.categoryCode = res.categoryCode
    form.authorityLevel = res.authorityLevel
    form.fulfillmentMode = res.fulfillmentMode
    form.applicableModels = res.applicableModels ? [...res.applicableModels] : []
    form.applicableChannels = res.applicableChannels ? [...res.applicableChannels] : []
    form.effectiveStartDate = res.effectiveStartDate || ''
    form.effectiveEndDate = res.effectiveEndDate || ''
    form.isLongTerm = !res.effectiveEndDate

    // 优先级排序恢复
    if (res.startDatePriority && res.startDatePriority.length > 0) {
      const order = res.startDatePriority
      const sorted: typeof form.startDatePriority = []
      for (const s of order) {
        sorted.push({
          source: s,
          label: getPriorityLabel(s),
          checked: true,
        })
      }
      const allSources: StartDateSource[] = ['INVOICE', 'RECEIVE', 'PURCHASE']
      for (const s of allSources) {
        if (!order.includes(s)) {
          sorted.push({
            source: s,
            label: getPriorityLabel(s),
            checked: false,
          })
        }
      }
      form.startDatePriority = sorted
    }

    // 部件月数回填
    for (const key of Object.keys(form.componentMonths) as ComponentType[]) {
      form.componentMonths[key] = ''
    }
    if (res.components) {
      for (const c of res.components) {
        form.componentMonths[c.componentType] = String(c.warrantyMonths)
      }
    }

    // 排除条件回填
    form.exclusions = res.exclusions ? res.exclusions.map((e) => ({ ...e })) : []

    form.sourceUrl = res.sourceUrl || ''
    form.policySnapshot = res.policySnapshotText || ''
    form.rowVersion = res.rowVersion
  } catch (err: unknown) {
    serverError.value = err instanceof Error ? err.message : '加载规则失败'
  } finally {
    loading.value = false
  }
}

// 客户端提交校验
function validateForm(): boolean {
  Object.keys(errors).forEach((k) => delete errors[k])
  serverError.value = null

  let firstErrorId: string | null = null
  function recordError(id: string, fieldKey: string, msg: string) {
    errors[fieldKey] = msg
    if (!firstErrorId) firstErrorId = id
  }

  // 1. 规则标识
  if (!isEdit.value) {
    if (!form.ruleCode.trim()) {
      recordError('ruleCodeInput', 'ruleCode', '规则编码不能为空')
    } else if (!RULE_CODE_REGEX.test(form.ruleCode.trim())) {
      recordError(
        'ruleCodeInput',
        'ruleCode',
        '大写字母开头，可含数字与下划线，最长 32 位'
      )
    }
  }

  if (!form.brandName.trim()) {
    recordError('brandNameInput', 'brandName', '品牌名称不能为空')
  }

  // 2. 适用范围
  if (!form.effectiveStartDate) {
    recordError('startDateInput', 'effectiveStartDate', '生效起始日期不能为空')
  }

  if (!form.isLongTerm && form.effectiveEndDate) {
    if (form.effectiveEndDate < form.effectiveStartDate) {
      recordError('endDateInput', 'effectiveEndDate', '失效日期不能早于生效起始日期')
    }
  }

  const selectedPriority = form.startDatePriority.filter((p) => p.checked)
  if (selectedPriority.length === 0) {
    recordError('prioritySection', 'startDatePriority', '至少选择一个起算日优先级')
  }

  // 3. 部件保修 (0–600 个月)
  for (const row of COMPONENT_TYPE_OPTIONS) {
    const rawVal = form.componentMonths[row.value]
    const val = rawVal !== undefined && rawVal !== null ? String(rawVal).trim() : ''
    if (val !== '') {
      const num = Number(val)
      if (!Number.isInteger(num) || num < WARRANTY_MONTHS_MIN || num > WARRANTY_MONTHS_MAX) {
        recordError(
          `component_${row.value}`,
          `component_${row.value}`,
          `保修月数需在 ${WARRANTY_MONTHS_MIN} 至 ${WARRANTY_MONTHS_MAX} 之间`
        )
      }
    }
  }

  // 4. 免责排除条件
  const seenCodes = new Set<string>()
  for (let i = 0; i < form.exclusions.length; i++) {
    const item = form.exclusions[i]
    if (!item) continue
    const code = item.exclusionCode.trim()
    if (!code) {
      recordError(`exclusion_code_${i}`, `exclusion_code_${i}`, '免责编码不能为空')
    } else if (!EXCLUSION_CODE_REGEX.test(code)) {
      recordError(
        `exclusion_code_${i}`,
        `exclusion_code_${i}`,
        '大写字母或数字或下划线，最长 32 位'
      )
    } else if (seenCodes.has(code)) {
      recordError(`exclusion_code_${i}`, `exclusion_code_${i}`, `免责编码 ${code} 重复`)
    } else {
      seenCodes.add(code)
    }

    if (!item.exclusionLabel.trim()) {
      recordError(`exclusion_label_${i}`, `exclusion_label_${i}`, '展示文案不能为空')
    }
  }

  // 5. 政策链接长度
  if (form.sourceUrl && form.sourceUrl.trim().length > 512) {
    recordError('sourceUrlInput', 'sourceUrl', '政策来源链接不能超过 512 字符')
  }

  if (firstErrorId) {
    nextTick(() => {
      document.getElementById(firstErrorId!)?.focus()
    })
    return false
  }

  return true
}

function buildPayload(): AdminRuleSavePayload {
  const selectedPriority = form.startDatePriority
    .filter((p) => p.checked)
    .map((p) => p.source)

  const components: { componentType: string; warrantyMonths: number }[] = []
  for (const row of COMPONENT_TYPE_OPTIONS) {
    const rawVal = form.componentMonths[row.value]
    const val = rawVal !== undefined && rawVal !== null ? String(rawVal).trim() : ''
    if (val !== '') {
      components.push({
        componentType: row.value,
        warrantyMonths: Number(val),
      })
    }
  }

  const exclusions = form.exclusions.map((e) => ({
    exclusionCode: e.exclusionCode.trim(),
    exclusionLabel: e.exclusionLabel.trim(),
  }))

  return {
    ruleCode: form.ruleCode.trim(),
    brandName: form.brandName.trim(),
    categoryCode: form.categoryCode.trim(),
    authorityLevel: form.authorityLevel,
    fulfillmentMode: form.fulfillmentMode,
    applicableModels: [...form.applicableModels],
    applicableChannels: [...form.applicableChannels],
    effectiveStartDate: form.effectiveStartDate,
    effectiveEndDate: form.isLongTerm ? null : form.effectiveEndDate || null,
    startDatePriority: selectedPriority,
    policySnapshotText: form.policySnapshot.trim() || null,
    sourceUrl: form.sourceUrl.trim() || null,
    rowVersion: form.rowVersion,
    components,
    exclusions,
  }
}

// 错误处理：V7 统一使用 role="alert" 汇总条，不猜分区
function handleApiError(err: unknown) {
  const apiErr = err as { code?: number; message?: string }
  if (err instanceof ApiError || apiErr?.code === 409) {
    if (apiErr?.code === 409) {
      conflictDetected.value = true
      return
    }
    serverError.value = apiErr?.message || '请求失败'
  } else if (err instanceof Error) {
    serverError.value = err.message
  } else {
    serverError.value = '请求失败，请稍后重试'
  }

  nextTick(() => {
    serverErrorAlertRef.value?.focus()
  })
}

// 保存草稿
async function handleSaveDraft() {
  if (!validateForm()) return
  saving.value = true
  serverError.value = null

  try {
    const payload = buildPayload()
    if (isEdit.value && ruleId.value) {
      await updateAdminRuleDraft(ruleId.value, payload)
      await loadDetail(ruleId.value)
      toast.success('草稿已保存')
    } else {
      const newId = await createAdminRuleDraft(payload)
      toast.success('草稿已保存')
      router.replace(`/admin/rules/${newId}`)
    }
  } catch (err: unknown) {
    handleApiError(err)
  } finally {
    saving.value = false
  }
}

// 弹窗确认状态 (V2)
const publishDialogOpen = ref(false)
const deleteDialogOpen = ref(false)
const deriveDialogOpen = ref(false)
const refreshConfirmDialogOpen = ref(false)

function openPublishDialog() {
  if (!validateForm()) return
  publishDialogOpen.value = true
}

async function confirmPublish() {
  publishing.value = true
  serverError.value = null
  publishDialogOpen.value = false

  try {
    const payload = buildPayload()
    let currentId = ruleId.value

    // 若新建或改动，先持久化草稿
    if (!isEdit.value || !currentId) {
      currentId = await createAdminRuleDraft(payload)
    } else {
      await updateAdminRuleDraft(currentId, payload)
    }

    await publishAdminRule(currentId, form.rowVersion)
    toast.success('规则已发布')
    router.push('/admin/rules')
  } catch (err: unknown) {
    handleApiError(err)
  } finally {
    publishing.value = false
  }
}

function openDeriveDialog() {
  deriveDialogOpen.value = true
}

async function confirmDerive() {
  if (!ruleId.value) return
  deriveDialogOpen.value = false
  try {
    const newId = await deriveAdminRule(ruleId.value, form.rowVersion)
    toast.success('已派生新版本草稿')
    router.push(`/admin/rules/${newId}`)
  } catch (err: unknown) {
    handleApiError(err)
  }
}

function openDeleteDialog() {
  deleteDialogOpen.value = true
}

async function confirmDeleteDraft() {
  if (!ruleId.value) return
  deleteDialogOpen.value = false
  try {
    await deleteAdminRuleDraft(ruleId.value)
    toast.success('草稿已删除')
    router.replace('/admin/rules')
  } catch (err: unknown) {
    handleApiError(err)
  }
}

function handleRefreshConflict() {
  refreshConfirmDialogOpen.value = true
}

async function confirmRefreshConflict() {
  refreshConfirmDialogOpen.value = false
  if (ruleId.value) {
    await loadDetail(ruleId.value)
    toast.success('已刷新最新内容')
  }
}

onMounted(async () => {
  if (isEdit.value && ruleId.value) {
    await loadDetail(ruleId.value)
  }
})
</script>

<template>
  <AppLayout>
    <div class="rule-edit-root">
      <!-- 6.1 页头 -->
      <header class="page-header">
        <div class="header-titles">
          <div class="title-with-badge">
            <h1 class="page-title">{{ pageTitle }}</h1>
            <RuleStatusBadge
              v-if="isEdit"
              :is-published="originalRule?.isPublished"
              :published-at="originalRule?.publishedAt"
            />
          </div>
          <p class="page-subtitle">{{ pageSubtitle }}</p>
        </div>

        <!-- 页头主操作 -->
        <div class="header-actions">
          <template v-if="!isReadOnly">
            <AppButton
              variant="secondary"
              :loading="saving"
              :disabled="saving || publishing"
              @click="handleSaveDraft"
            >
              保存草稿
            </AppButton>
            <AppButton
              variant="primary"
              :loading="publishing"
              :disabled="saving || publishing"
              @click="openPublishDialog"
            >
              发布规则
            </AppButton>
          </template>
          <template v-else>
            <AppButton
              variant="primary"
              @click="openDeriveDialog"
            >
              派生新版本
            </AppButton>
          </template>
        </div>
      </header>

      <!-- 6.5 只读态说明条 -->
      <div v-if="isReadOnly" class="readonly-banner">
        已发布版本不可修改，需要调整请派生新版本。
      </div>

      <!-- 409 冲突提示条 -->
      <div
        v-if="conflictDetected"
        class="conflict-banner"
        role="alert"
      >
        <div class="conflict-info">
          <AppIcon name="alert" :size="18" class="conflict-icon" />
          <span>内容已被其他管理员修改，请刷新后重试。</span>
        </div>
        <AppButton variant="secondary" size="sm" @click="handleRefreshConflict">
          刷新
        </AppButton>
      </div>

      <!-- 服务端错误汇总条 (V7) -->
      <div
        v-if="serverError"
        ref="serverErrorAlertRef"
        class="server-error-banner"
        role="alert"
        tabindex="-1"
      >
        <AppIcon name="alert" :size="18" class="error-icon" />
        <span>{{ serverError }}</span>
      </div>

      <!-- 加载态骨架屏 -->
      <div v-if="loading" class="skeleton-wrapper" aria-busy="true">
        <AppSkeleton variant="block" :count="4" />
      </div>

      <!-- 表单主体（5 个固定分区） -->
      <form v-else class="edit-form" @submit.prevent>
        <!-- 分区 01: 规则标识 -->
        <section class="form-section">
          <div class="section-header">
            <h2 class="section-title">01 规则标识</h2>
            <p class="section-desc">设定系统内规则代号、适用品牌品类与判定权威层级。</p>
          </div>
          <div class="section-content grid-two-col">
            <AppField
              for-id="ruleCodeInput"
              label="规则编码"
              :required="!isEdit"
              :error="errors.ruleCode"
              hint="大写字母开头，可含数字与下划线，最长 32 位"
            >
              <AppInput
                id="ruleCodeInput"
                v-model="form.ruleCode"
                placeholder="例如：APPLE_PHONE_STATUTORY_2026"
                :disabled="isEdit || isReadOnly"
                :maxlength="32"
              />
            </AppField>

            <AppField
              for-id="brandNameInput"
              label="品牌"
              :required="true"
              :error="errors.brandName"
            >
              <AppInput
                id="brandNameInput"
                v-model="form.brandName"
                placeholder="例如：Apple / 华为 / 联想"
                :disabled="isReadOnly"
                :maxlength="64"
              />
            </AppField>

            <AppField for-id="categorySelect" label="品类" :required="true">
              <AppSelect
                id="categorySelect"
                v-model="form.categoryCode"
                :options="CATEGORY_OPTIONS"
                :disabled="isReadOnly"
              />
            </AppField>

            <AppField for-id="authoritySelect" label="权威等级" :required="true">
              <AppSelect
                id="authoritySelect"
                v-model="form.authorityLevel"
                :options="AUTHORITY_LEVEL_OPTIONS"
                :disabled="isReadOnly"
              />
            </AppField>

            <AppField for-id="fulfillmentSelect" label="履约方式" :required="true">
              <AppSelect
                id="fulfillmentSelect"
                v-model="form.fulfillmentMode"
                :options="FULFILLMENT_MODE_OPTIONS"
                :disabled="isReadOnly"
              />
            </AppField>
          </div>
        </section>

        <!-- 分区 02: 适用范围 -->
        <section class="form-section">
          <div class="section-header">
            <h2 class="section-title">02 适用范围</h2>
            <p class="section-desc">限定型号、渠道与生效区间，配置起算日推算优先次序。</p>
          </div>
          <div class="section-content">
            <!-- 适用型号标签 -->
            <div class="form-sub-block">
              <label class="field-label-text">适用型号</label>
              <p class="field-sub-hint">不填表示不限型号；回车或点击添加加入标签。</p>
              <div v-if="!isReadOnly" class="tag-input-row">
                <AppInput
                  id="modelTagInput"
                  v-model="modelInput"
                  placeholder="例如：iPhone 15 Pro Max"
                  @keydown.enter.prevent="addModelTag"
                />
                <AppButton variant="secondary" @click="addModelTag">添加</AppButton>
              </div>
              <div class="tags-container">
                <span
                  v-for="(model, idx) in form.applicableModels"
                  :key="idx"
                  class="model-tag"
                >
                  <span>{{ model }}</span>
                  <button
                    v-if="!isReadOnly"
                    type="button"
                    class="tag-close-btn"
                    :aria-label="`删除型号 ${model}`"
                    @click="removeModelTag(idx)"
                  >
                    <AppIcon name="close" :size="12" />
                  </button>
                </span>
                <span v-if="form.applicableModels.length === 0" class="empty-tag-note">
                  未配置适用型号（表示适用于该品牌该品类全部型号）
                </span>
              </div>
            </div>

            <!-- 适用渠道多选 -->
            <div class="form-sub-block">
              <label class="field-label-text">适用渠道</label>
              <p class="field-sub-hint">未勾选表示适用于全部销售渠道。</p>
              <div class="checkbox-group">
                <label
                  v-for="ch in PURCHASE_CHANNEL_OPTIONS"
                  :key="ch.value"
                  class="checkbox-label"
                >
                  <input
                    type="checkbox"
                    :value="ch.value"
                    :checked="form.applicableChannels.includes(ch.value)"
                    :disabled="isReadOnly"
                    class="native-checkbox"
                    @change="toggleChannel(ch.value)"
                  />
                  <span>{{ ch.label }}</span>
                </label>
              </div>
            </div>

            <!-- 生效区间 -->
            <div class="grid-two-col">
              <AppField
                for-id="startDateInput"
                label="生效起始日"
                :required="true"
                :error="errors.effectiveStartDate"
              >
                <input
                  id="startDateInput"
                  v-model="form.effectiveStartDate"
                  type="date"
                  :disabled="isReadOnly"
                  class="native-date-input"
                  required
                />
              </AppField>

              <AppField
                for-id="endDateInput"
                label="生效结束日"
                :optional="true"
                :error="errors.effectiveEndDate"
              >
                <div class="end-date-control">
                  <input
                    id="endDateInput"
                    v-model="form.effectiveEndDate"
                    type="date"
                    :disabled="isReadOnly || form.isLongTerm"
                    class="native-date-input"
                  />
                  <label class="long-term-toggle">
                    <input
                      v-model="form.isLongTerm"
                      type="checkbox"
                      :disabled="isReadOnly"
                      class="native-checkbox"
                      @change="handleLongTermChange"
                    />
                    <span>长期有效</span>
                  </label>
                </div>
              </AppField>
            </div>

            <!-- 起算日优先级 -->
            <div id="prioritySection" class="form-sub-block">
              <label class="field-label-text">起算日优先级</label>
              <p class="field-sub-hint">至少勾选一项，排在前面的日期优先作为保修起算基准。</p>
              <div v-if="errors.startDatePriority" class="field-error-msg" role="alert">
                {{ errors.startDatePriority }}
              </div>
              <ul class="priority-list">
                <li
                  v-for="(p, idx) in form.startDatePriority"
                  :key="p.source"
                  class="priority-row"
                >
                  <label class="priority-check-label">
                    <input
                      v-model="p.checked"
                      type="checkbox"
                      :disabled="isReadOnly"
                      class="native-checkbox"
                    />
                    <span>{{ p.label }}</span>
                  </label>
                  <div v-if="!isReadOnly" class="priority-actions">
                    <button
                      type="button"
                      class="order-btn"
                      :disabled="idx === 0"
                      aria-label="上移"
                      @click="movePriority(idx, 'UP')"
                    >
                      &uarr;
                    </button>
                    <button
                      type="button"
                      class="order-btn"
                      :disabled="idx === form.startDatePriority.length - 1"
                      aria-label="下移"
                      @click="movePriority(idx, 'DOWN')"
                    >
                      &darr;
                    </button>
                  </div>
                </li>
              </ul>
            </div>
          </div>
        </section>

        <!-- 分区 03: 部件保修 -->
        <section class="form-section">
          <div class="section-header">
            <h2 class="section-title">03 部件保修</h2>
            <p class="section-desc">留空表示该规则不单独配置此部件，填 0 表示明确不保；取值范围 0–600 个月。</p>
          </div>
          <div class="section-content">
            <div class="component-rows-list">
              <div
                v-for="row in COMPONENT_TYPE_OPTIONS"
                :key="row.value"
                class="component-item-row"
              >
                <div class="component-meta">
                  <span class="component-title">{{ COMPONENT_TYPE_LABELS[row.value] }}</span>
                </div>
                <div class="component-input-wrapper">
                  <input
                    :id="`component_${row.value}`"
                    v-model="form.componentMonths[row.value]"
                    type="number"
                    inputmode="numeric"
                    min="0"
                    max="600"
                    placeholder="留空=不配置"
                    :disabled="isReadOnly"
                    class="native-number-input tnum"
                  />
                  <span class="unit-text">个月</span>
                </div>
                <div
                  v-if="errors[`component_${row.value}`]"
                  class="field-error-msg"
                  role="alert"
                >
                  {{ errors[`component_${row.value}`] }}
                </div>
              </div>
            </div>
          </div>
        </section>

        <!-- 分区 04: 排除条件 -->
        <section class="form-section">
          <div class="section-header">
            <h2 class="section-title">04 排除条件</h2>
            <p class="section-desc">动态设定该规则免责排除判定项。核验时若回答「是」，将触发 L2 不符合结论。</p>
          </div>
          <div class="section-content">
            <!-- 快捷预设建议 -->
            <div v-if="!isReadOnly" class="suggestions-row">
              <span class="suggestion-label">快捷添加预设条件：</span>
              <div class="suggestion-chips">
                <button
                  v-for="s in commonExclusionSuggestions"
                  :key="s.code"
                  type="button"
                  class="suggestion-chip-btn"
                  @click="applyExclusionSuggestion(s)"
                >
                  + {{ s.code }}
                </button>
              </div>
            </div>

            <!-- 动态排除项列表 -->
            <div v-if="form.exclusions.length > 0" class="exclusions-table-wrapper">
              <table class="exclusions-table">
                <thead>
                  <tr>
                    <th scope="col" class="th-ex-code">排除编码</th>
                    <th scope="col" class="th-ex-label">展示文案</th>
                    <th v-if="!isReadOnly" scope="col" class="th-ex-op">操作</th>
                  </tr>
                </thead>
                <tbody>
                  <tr v-for="(ex, idx) in form.exclusions" :key="idx">
                    <td>
                      <input
                        :id="`exclusion_code_${idx}`"
                        v-model="ex.exclusionCode"
                        type="text"
                        placeholder="例如：WATER_DAMAGE"
                        :disabled="isReadOnly"
                        maxlength="32"
                        class="native-text-input font-mono"
                      />
                      <div
                        v-if="errors[`exclusion_code_${idx}`]"
                        class="field-error-msg"
                        role="alert"
                      >
                        {{ errors[`exclusion_code_${idx}`] }}
                      </div>
                    </td>
                    <td>
                      <input
                        :id="`exclusion_label_${idx}`"
                        v-model="ex.exclusionLabel"
                        type="text"
                        placeholder="例如：设备进液、浸水、受潮等液损情形"
                        :disabled="isReadOnly"
                        maxlength="128"
                        class="native-text-input"
                      />
                      <div
                        v-if="errors[`exclusion_label_${idx}`]"
                        class="field-error-msg"
                        role="alert"
                      >
                        {{ errors[`exclusion_label_${idx}`] }}
                      </div>
                    </td>
                    <td v-if="!isReadOnly" class="td-ex-op">
                      <AppButton
                        variant="ghost"
                        size="sm"
                        @click="removeExclusionRow(idx)"
                      >
                        删除
                      </AppButton>
                    </td>
                  </tr>
                </tbody>
              </table>
            </div>

            <div v-else class="empty-exclusions-block">
              没有排除条件，核验时不会触发免责判断。
            </div>

            <div v-if="!isReadOnly" class="add-exclusion-row">
              <AppButton variant="secondary" size="sm" @click="addExclusionRow()">
                添加排除条件
              </AppButton>
            </div>
          </div>
        </section>

        <!-- 分区 05: 政策依据 -->
        <section class="form-section">
          <div class="section-header">
            <h2 class="section-title">05 政策依据</h2>
            <p class="section-desc">录入官方来源 URL 及法律条款快照，确保核验结果可追溯、可审计。</p>
          </div>
          <div class="section-content">
            <AppField
              for-id="sourceUrlInput"
              label="政策来源链接"
              :optional="true"
              :error="errors.sourceUrl"
              hint="发布必填，需以 http:// 或 https:// 开头，最长 512 字符"
            >
              <AppInput
                id="sourceUrlInput"
                v-model="form.sourceUrl"
                placeholder="https://www.apple.com.cn/legal/warranty/products/iphone-chinese-mainland.html"
                :disabled="isReadOnly"
                :maxlength="512"
              />
            </AppField>

            <div class="textarea-field-row">
              <AppField
                for-id="policySnapshotInput"
                label="政策原文快照"
                :optional="true"
                hint="最长 20000 字符"
              >
                <AppTextarea
                  id="policySnapshotInput"
                  v-model="form.policySnapshot"
                  placeholder="在此粘贴官方政策或法定三包文件原文..."
                  :rows="8"
                  :disabled="isReadOnly"
                  :maxlength="20000"
                  class="policy-textarea font-mono"
                />
              </AppField>
            </div>
          </div>
        </section>

        <!-- 6.3 发布校验区块 (新增，位于分区之后、危险区之前) -->
        <PublishChecklist :source-url="form.sourceUrl" />

        <!-- 6.4 危险区（仅草稿态） -->
        <section v-if="!isReadOnly && isEdit" class="danger-zone">
          <div class="danger-header">
            <h3 class="danger-title">删除草稿</h3>
            <p class="danger-desc">删除后规则、部件与排除条件一并移除，不可恢复。</p>
          </div>
          <div class="danger-action">
            <AppButton variant="danger" @click="openDeleteDialog">
              删除草稿
            </AppButton>
          </div>
        </section>
      </form>

      <!-- V2 弹窗交互：发布确认 -->
      <AppDialog
        v-model:open="publishDialogOpen"
        :title="`确认发布规则 ${form.ruleCode}#v${originalRule?.versionNo ?? 1}？`"
        description="发布后该版本将生效并参与保修核验，且不可原地修改。"
      >
        <template #footer>
          <AppButton
            variant="secondary"
            :disabled="publishing"
            @click="publishDialogOpen = false"
          >
            取消
          </AppButton>
          <AppButton
            variant="primary"
            :loading="publishing"
            @click="confirmPublish"
          >
            发布规则
          </AppButton>
        </template>
      </AppDialog>

      <!-- V2 弹窗交互：派生确认 -->
      <AppDialog
        v-model:open="deriveDialogOpen"
        title="确认派生新版本？"
        :description="`将基于 v${originalRule?.versionNo} 派生新版本草稿，上一版本生效区间会自动收口。`"
      >
        <template #footer>
          <AppButton
            variant="secondary"
            @click="deriveDialogOpen = false"
          >
            取消
          </AppButton>
          <AppButton
            variant="primary"
            @click="confirmDerive"
          >
            派生新版本
          </AppButton>
        </template>
      </AppDialog>

      <!-- V2 弹窗交互：删除确认 -->
      <AppDialog
        v-model:open="deleteDialogOpen"
        title="确认删除该规则草稿？"
        description="删除后规则、部件与排除条件一并移除，不可恢复。"
      >
        <template #footer>
          <AppButton
            variant="secondary"
            @click="deleteDialogOpen = false"
          >
            取消
          </AppButton>
          <AppButton
            variant="danger"
            @click="confirmDeleteDraft"
          >
            删除草稿
          </AppButton>
        </template>
      </AppDialog>

      <!-- 409 刷新二次确认弹窗 -->
      <AppDialog
        v-model:open="refreshConfirmDialogOpen"
        title="确认刷新？"
        description="重新拉取最新数据将丢弃当前未保存的本地修改。"
      >
        <template #footer>
          <AppButton
            variant="secondary"
            @click="refreshConfirmDialogOpen = false"
          >
            取消
          </AppButton>
          <AppButton
            variant="primary"
            @click="confirmRefreshConflict"
          >
            刷新数据
          </AppButton>
        </template>
      </AppDialog>
    </div>
  </AppLayout>
</template>

<style scoped>
.rule-edit-root {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 24px;
}

/* 6.1 页头 */
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.title-with-badge {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 6px;
  flex-wrap: wrap;
}

.page-title {
  margin: 0;
  font-size: var(--text-h1);
  font-weight: 600;
  color: var(--ink-1);
}

.page-subtitle {
  margin: 0;
  font-size: var(--text-ui);
  color: var(--ink-3);
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

/* 提示条 */
.readonly-banner {
  padding: 12px 16px;
  background-color: var(--surface-subtle);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  font-size: var(--text-ui);
  color: var(--ink-2);
}

.conflict-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 12px 16px;
  background-color: var(--feedback-danger-bg);
  color: var(--feedback-danger);
  border-radius: var(--radius-sm);
  font-size: var(--text-ui);
}

.conflict-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.conflict-icon {
  flex-shrink: 0;
}

.server-error-banner {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 12px 16px;
  background-color: var(--feedback-danger-bg);
  color: var(--feedback-danger);
  border-radius: var(--radius-sm);
  font-size: var(--text-ui);
  outline: none;
}

.error-icon {
  flex-shrink: 0;
}

.skeleton-wrapper {
  padding: 24px 0;
}

/* 表单分区通用样式 */
.edit-form {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.form-section {
  padding: 20px 24px;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
}

.section-header {
  border-bottom: 1px solid var(--line);
  padding-bottom: 12px;
  margin-bottom: 20px;
}

.section-title {
  margin: 0 0 4px 0;
  font-size: var(--text-title);
  font-weight: 600;
  color: var(--ink-1);
}

.section-desc {
  margin: 0;
  font-size: var(--text-sm);
  color: var(--ink-3);
}

.section-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.grid-two-col {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px 24px;
}

.form-sub-block {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.field-label-text {
  font-size: var(--text-ui);
  font-weight: 500;
  color: var(--ink-1);
}

.field-sub-hint {
  margin: 0;
  font-size: var(--text-caption);
  color: var(--ink-3);
}

.field-error-msg {
  font-size: var(--text-caption);
  color: var(--feedback-danger);
}

/* 适用型号标签 */
.tag-input-row {
  display: flex;
  gap: 10px;
  max-width: 480px;
}

.tags-container {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 6px;
}

.model-tag {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 4px 10px;
  background-color: var(--surface-subtle);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  font-size: var(--text-sm);
  color: var(--ink-1);
}

.tag-close-btn {
  background: none;
  border: none;
  padding: 0;
  color: var(--ink-3);
  cursor: pointer;
  display: inline-flex;
  align-items: center;
}

.tag-close-btn:hover {
  color: var(--ink-1);
}

.empty-tag-note {
  font-size: var(--text-caption);
  color: var(--ink-4);
}

/* 渠道多选 */
.checkbox-group {
  display: flex;
  flex-wrap: wrap;
  gap: 16px;
}

.checkbox-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: var(--text-ui);
  color: var(--ink-2);
  cursor: pointer;
}

.native-checkbox {
  accent-color: var(--brand);
  cursor: pointer;
}

/* 日期与时间控件 */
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

.native-date-input:disabled {
  background-color: var(--surface-sunken);
  color: var(--ink-4);
  cursor: not-allowed;
}

.end-date-control {
  display: flex;
  align-items: center;
  gap: 12px;
}

.long-term-toggle {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: var(--text-sm);
  color: var(--ink-2);
  white-space: nowrap;
  cursor: pointer;
}

/* 优先级排序 */
.priority-list {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
  max-width: 500px;
}

.priority-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 14px;
  background-color: var(--surface-subtle);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
}

.priority-check-label {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  font-size: var(--text-ui);
  color: var(--ink-1);
  cursor: pointer;
}

.priority-actions {
  display: inline-flex;
  gap: 6px;
}

.order-btn {
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-xs);
  width: 26px;
  height: 26px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  color: var(--ink-2);
}

.order-btn:hover:not(:disabled) {
  border-color: var(--line-strong);
  color: var(--ink-1);
}

.order-btn:disabled {
  opacity: 0.4;
  cursor: not-allowed;
}

/* 部件列表 */
.component-rows-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.component-item-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 14px;
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  background-color: var(--surface-subtle);
  flex-wrap: wrap;
  gap: 10px;
}

.component-title {
  font-size: var(--text-ui);
  font-weight: 500;
  color: var(--ink-1);
}

.component-input-wrapper {
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.native-number-input {
  width: 140px;
  height: 38px;
  padding: 0 10px;
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  background-color: var(--surface);
  font-family: inherit;
  font-size: var(--text-ui);
  color: var(--ink-1);
  box-sizing: border-box;
}

.native-number-input:focus {
  outline: none;
  border-color: var(--brand);
  box-shadow: 0 0 0 3px var(--brand-ring);
}

.native-number-input:disabled {
  background-color: var(--surface-sunken);
  color: var(--ink-4);
  cursor: not-allowed;
}

.unit-text {
  font-size: var(--text-ui);
  color: var(--ink-3);
}

/* 排除条件建议 */
.suggestions-row {
  display: flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
  margin-bottom: 6px;
}

.suggestion-label {
  font-size: var(--text-caption);
  color: var(--ink-3);
}

.suggestion-chips {
  display: flex;
  gap: 8px;
  flex-wrap: wrap;
}

.suggestion-chip-btn {
  background: var(--surface-subtle);
  border: 1px dashed var(--line-strong);
  border-radius: var(--radius-sm);
  padding: 4px 8px;
  font-size: var(--text-caption);
  color: var(--brand);
  cursor: pointer;
  font-family: var(--font-mono);
}

.suggestion-chip-btn:hover {
  background-color: var(--surface);
  border-color: var(--brand);
}

/* 排除条件表格 */
.exclusions-table-wrapper {
  overflow-x: auto;
}

.exclusions-table {
  width: 100%;
  border-collapse: collapse;
}

.exclusions-table th {
  height: 40px;
  background-color: var(--surface-subtle);
  color: var(--ink-3);
  font-size: var(--text-caption);
  font-weight: 500;
  text-align: left;
  padding: 0 10px;
  border-bottom: 1px solid var(--line);
}

.exclusions-table td {
  padding: 8px 10px;
  border-bottom: 1px solid var(--line);
  vertical-align: top;
}

.th-ex-code {
  width: 30%;
  min-width: 180px;
}

.th-ex-label {
  width: 60%;
  min-width: 240px;
}

.th-ex-op {
  width: 10%;
  text-align: right;
  white-space: nowrap;
}

.td-ex-op {
  text-align: right;
}

.native-text-input {
  width: 100%;
  height: 38px;
  padding: 0 10px;
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  background-color: var(--surface);
  font-family: inherit;
  font-size: var(--text-ui);
  color: var(--ink-1);
  box-sizing: border-box;
}

.native-text-input:focus {
  outline: none;
  border-color: var(--brand);
  box-shadow: 0 0 0 3px var(--brand-ring);
}

.native-text-input:disabled {
  background-color: var(--surface-sunken);
  color: var(--ink-4);
  cursor: not-allowed;
}

.empty-exclusions-block {
  padding: 14px 16px;
  background-color: var(--surface-subtle);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  font-size: var(--text-ui);
  color: var(--ink-3);
}

.add-exclusion-row {
  margin-top: 10px;
}

.textarea-field-row {
  margin-top: 12px;
}

/* 危险区 */
.danger-zone {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20px 24px;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-left: 3px solid var(--feedback-danger);
  border-radius: var(--radius-sm);
  flex-wrap: wrap;
  gap: 16px;
}

.danger-title {
  margin: 0 0 4px 0;
  font-size: var(--text-title);
  font-weight: 600;
  color: var(--feedback-danger);
}

.danger-desc {
  margin: 0;
  font-size: var(--text-sm);
  color: var(--ink-3);
}

.font-mono {
  font-family: var(--font-mono);
}


@media (max-width: 959.98px) {
  .grid-two-col {
    grid-template-columns: 1fr;
    gap: 16px;
  }
}
</style>
