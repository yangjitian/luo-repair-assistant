<script setup lang="ts">
import { ref, reactive, computed, onMounted, nextTick, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppLayout from '@/components/AppLayout.vue'
import AppButton from '@/components/base/AppButton.vue'
import AppField from '@/components/base/AppField.vue'
import AppInput from '@/components/base/AppInput.vue'
import AppSelect from '@/components/base/AppSelect.vue'
import AppTextarea from '@/components/base/AppTextarea.vue'
import AppIcon from '@/components/base/AppIcon.vue'
import AppSkeleton from '@/components/base/AppSkeleton.vue'
import AppState from '@/components/base/AppState.vue'
import PriceRowsEditor, { type EditablePriceItem } from '@/components/admin/PriceRowsEditor.vue'
import {
  getAdminChannelDetail,
  createAdminChannel,
  updateAdminChannel,
} from '@/api/admin'
import { ApiError } from '@/api/request'
import type {
  AdminChannelDetailVO,
  AdminChannelSavePayload,
  ComponentType,
} from '@/api/types'
import { CATEGORY_LABELS, CATEGORY_OPTIONS } from '@/config/category'
import {
  CHANNEL_FIELD_LIMITS,
  PRICE_SECTION_COPY,
} from '@/config/channel'
import { useToast } from '@/composables/useToast'

const route = useRoute()
const router = useRouter()
const toast = useToast()

const isEdit = computed(() => route.params.id !== undefined && route.params.id !== 'new')
const channelId = computed(() => (isEdit.value ? Number(route.params.id) : null))

const loading = ref(false)
const saving = ref(false)
const loadError = ref<string | null>(null)
const isNotFound = ref(false)

const serverError = ref<string | null>(null)
const serverErrorAlertRef = ref<HTMLDivElement | null>(null)

const channelDetail = ref<AdminChannelDetailVO | null>(null)

const form = reactive<{
  brandName: string
  categoryCode: string
  officialHotline: string
  warrantyQueryUrl: string
  serviceMapUrl: string
  onlineRepairUrl: string
  mailRepairGuide: string
  remark: string
  prices: EditablePriceItem[]
}>({
  brandName: '',
  categoryCode: 'PHONE',
  officialHotline: '',
  warrantyQueryUrl: '',
  serviceMapUrl: '',
  onlineRepairUrl: '',
  mailRepairGuide: '',
  remark: '',
  prices: [],
})

const errors = reactive<Record<string, string>>({})

const categoryLabel = computed(() => {
  const code = channelDetail.value?.categoryCode || form.categoryCode
  return CATEGORY_LABELS[code] ?? code
})

async function loadDetail(id: number) {
  loading.value = true
  loadError.value = null
  isNotFound.value = false
  serverError.value = null

  try {
    const res = await getAdminChannelDetail(id)
    channelDetail.value = res

    form.brandName = res.brandName || ''
    form.categoryCode = res.categoryCode || 'PHONE'
    form.officialHotline = res.officialHotline || ''
    form.warrantyQueryUrl = res.warrantyQueryUrl || ''
    form.serviceMapUrl = res.serviceMapUrl || ''
    form.onlineRepairUrl = res.onlineRepairUrl || ''
    form.mailRepairGuide = res.mailRepairGuide || ''
    form.remark = res.remark || ''

    if (res.prices && Array.isArray(res.prices)) {
      form.prices = res.prices.map((p) => ({
        serviceItemName: p.serviceItemName,
        componentType: (p.componentType || '') as ComponentType | '',
        referencePrice: p.referencePrice !== null && p.referencePrice !== undefined ? String(p.referencePrice) : '',
        priceNote: p.priceNote || '',
      }))
    } else {
      form.prices = []
    }
  } catch (err: unknown) {
    if (err instanceof ApiError && err.code === 404) {
      isNotFound.value = true
      loadError.value = '该渠道不存在或已被删除'
    } else {
      isNotFound.value = false
      loadError.value = err instanceof Error ? err.message : '渠道详情加载失败，请稍后重试'
    }
  } finally {
    loading.value = false
  }
}

function addPriceRow() {
  form.prices.push({
    serviceItemName: '',
    componentType: '',
    referencePrice: '',
    priceNote: '',
  })
}

function removePriceRow(index: number) {
  form.prices.splice(index, 1)
  Object.keys(errors).forEach((key) => {
    if (key.startsWith('price_')) {
      delete errors[key]
    }
  })
}

function validateForm(): boolean {
  Object.keys(errors).forEach((k) => delete errors[k])
  serverError.value = null

  let firstErrorId: string | null = null
  function recordError(id: string, fieldKey: string, msg: string) {
    errors[fieldKey] = msg
    if (!firstErrorId) {
      firstErrorId = id
    }
  }

  // 1. 品牌名称
  const brand = form.brandName.trim()
  if (!brand) {
    recordError('brandNameInput', 'brandName', '品牌名称不能为空')
  } else if (brand.length > CHANNEL_FIELD_LIMITS.BRAND_NAME) {
    recordError('brandNameInput', 'brandName', `品牌名称不能超过 ${CHANNEL_FIELD_LIMITS.BRAND_NAME} 个字符`)
  }

  // 2. 官方服务热线
  if (form.officialHotline && form.officialHotline.length > CHANNEL_FIELD_LIMITS.HOTLINE) {
    recordError('officialHotlineInput', 'officialHotline', `官方服务热线不能超过 ${CHANNEL_FIELD_LIMITS.HOTLINE} 个字符`)
  }

  // 3. 服务入口链接校验
  const validateUrl = (url: string, fieldName: string, id: string, key: string) => {
    const trimmed = url.trim()
    if (!trimmed) return
    if (trimmed.length > CHANNEL_FIELD_LIMITS.URL) {
      recordError(id, key, `${fieldName}不能超过 ${CHANNEL_FIELD_LIMITS.URL} 个字符`)
      return
    }
    if (!trimmed.startsWith('http://') && !trimmed.startsWith('https://')) {
      recordError(id, key, `${fieldName}必须以 http:// 或 https:// 开头`)
    }
  }

  validateUrl(form.warrantyQueryUrl, '保修状态查询链接', 'warrantyQueryUrlInput', 'warrantyQueryUrl')
  validateUrl(form.serviceMapUrl, '服务网点与直营店链接', 'serviceMapUrlInput', 'serviceMapUrl')
  validateUrl(form.onlineRepairUrl, '在线预约报修链接', 'onlineRepairUrlInput', 'onlineRepairUrl')

  // 4. 备注
  if (form.remark && form.remark.length > CHANNEL_FIELD_LIMITS.REMARK) {
    recordError('remarkInput', 'remark', `备注不能超过 ${CHANNEL_FIELD_LIMITS.REMARK} 个字符`)
  }

  // 5. 价目表行校验
  const seenNames = new Set<string>()
  for (let i = 0; i < form.prices.length; i++) {
    const p = form.prices[i]
    if (!p) continue

    const name = p.serviceItemName.trim()
    if (!name) {
      recordError(`price_name_${i}`, `price_name_${i}`, '维修项名称不能为空')
    } else if (name.length > CHANNEL_FIELD_LIMITS.SERVICE_ITEM_NAME) {
      recordError(`price_name_${i}`, `price_name_${i}`, `维修项名称不能超过 ${CHANNEL_FIELD_LIMITS.SERVICE_ITEM_NAME} 个字符`)
    } else if (seenNames.has(name)) {
      recordError(`price_name_${i}`, `price_name_${i}`, `维修项「${name}」在同一渠道内不能重复`)
    } else {
      seenNames.add(name)
    }

    const priceStr = String(p.referencePrice).trim()
    if (!priceStr) {
      recordError(`price_ref_${i}`, `price_ref_${i}`, '参考价不能为空')
    } else {
      const num = Number(priceStr)
      if (isNaN(num) || num < 0) {
        recordError(`price_ref_${i}`, `price_ref_${i}`, '参考价必须为大于等于 0 的数值')
      } else {
        const parts = priceStr.split('.')
        if (parts.length > 2) {
          recordError(`price_ref_${i}`, `price_ref_${i}`, '参考价格式不正确')
        } else if (parts.length === 2 && parts[1]!.length > 2) {
          recordError(`price_ref_${i}`, `price_ref_${i}`, '参考价最多两位小数')
        } else if (parts[0]!.replace(/^0+/, '').length > CHANNEL_FIELD_LIMITS.REFERENCE_PRICE_INTEGER_MAX) {
          recordError(`price_ref_${i}`, `price_ref_${i}`, `参考价整数位不能超过 ${CHANNEL_FIELD_LIMITS.REFERENCE_PRICE_INTEGER_MAX} 位`)
        }
      }
    }

    if (p.priceNote && p.priceNote.length > CHANNEL_FIELD_LIMITS.PRICE_NOTE) {
      recordError(`price_note_${i}`, `price_note_${i}`, `价格口径说明不能超过 ${CHANNEL_FIELD_LIMITS.PRICE_NOTE} 个字符`)
    }
  }

  if (firstErrorId) {
    nextTick(() => {
      document.getElementById(firstErrorId!)?.focus()
    })
    return false
  }

  return true
}

function buildPayload(): AdminChannelSavePayload {
  return {
    brandName: form.brandName.trim(),
    categoryCode: form.categoryCode.trim(),
    officialHotline: form.officialHotline.trim() || null,
    warrantyQueryUrl: form.warrantyQueryUrl.trim() || null,
    serviceMapUrl: form.serviceMapUrl.trim() || null,
    onlineRepairUrl: form.onlineRepairUrl.trim() || null,
    mailRepairGuide: form.mailRepairGuide.trim() || null,
    remark: form.remark.trim() || null,
    prices: form.prices.map((p) => ({
      serviceItemName: p.serviceItemName.trim(),
      componentType: p.componentType ? (p.componentType as ComponentType) : null,
      referencePrice: Number(p.referencePrice),
      priceNote: p.priceNote.trim() || null,
    })),
  }
}

async function handleSave() {
  if (!validateForm()) return
  saving.value = true
  serverError.value = null

  try {
    const payload = buildPayload()
    if (isEdit.value && channelId.value) {
      await updateAdminChannel(channelId.value, payload)
      toast.success('渠道已保存')
      await loadDetail(channelId.value)
    } else {
      const newId = await createAdminChannel(payload)
      toast.success('渠道已创建')
      await router.replace(`/admin/channels/${newId}`)
      await loadDetail(newId)
    }
  } catch (err: unknown) {
    if (err instanceof ApiError) {
      serverError.value = err.message
    } else if (err instanceof Error) {
      serverError.value = err.message
    } else {
      serverError.value = '保存渠道失败，请稍后重试'
    }
    nextTick(() => {
      serverErrorAlertRef.value?.focus()
    })
  } finally {
    saving.value = false
  }
}

watch(
  () => route.params.id,
  async (newId, oldId) => {
    if (newId && newId !== 'new' && newId !== oldId) {
      if (channelDetail.value?.id !== Number(newId)) {
        await loadDetail(Number(newId))
      }
    }
  },
)

onMounted(async () => {
  if (isEdit.value && channelId.value) {
    await loadDetail(channelId.value)
  }
})
</script>

<template>
  <AppLayout>
    <div class="channel-edit-root">
      <!-- 6.1 页头 -->
      <header class="page-header">
        <div class="header-titles">
          <h1 class="page-title">{{ isEdit ? '编辑渠道' : '新建渠道' }}</h1>
          <div v-if="!loading && !loadError" class="subtitle-row">
            <p class="page-subtitle">
              {{ isEdit ? `${channelDetail?.brandName || form.brandName} · ${categoryLabel}` : '填写品牌、服务入口与保外参考价目，保存后立即生效。' }}
            </p>
            <span v-if="isEdit && channelDetail?.updatedAt" class="updated-time tnum">
              更新时间：{{ channelDetail.updatedAt }}
            </span>
          </div>
        </div>

        <!-- 页头主操作 -->
        <div v-if="!loading && !loadError" class="header-actions">
          <AppButton
            variant="primary"
            :loading="saving"
            :disabled="saving"
            @click="handleSave"
          >
            {{ saving ? '保存中…' : '保存' }}
          </AppButton>
        </div>
      </header>

      <!-- 服务端错误汇总条 (role="alert", tabindex="-1") -->
      <div
        v-if="serverError"
        ref="serverErrorAlertRef"
        class="server-error-banner"
        role="alert"
        tabindex="-1"
      >
        <div class="server-error-info">
          <AppIcon name="alert" :size="18" class="server-error-icon" />
          <span>{{ serverError }}</span>
        </div>
        <AppButton
          variant="ghost"
          size="sm"
          aria-label="关闭错误提示"
          @click="serverError = null"
        >
          <template #icon>
            <AppIcon name="close" :size="14" />
          </template>
        </AppButton>
      </div>

      <!-- 6.4 加载中骨架 -->
      <div v-if="loading" class="skeleton-container" aria-busy="true">
        <AppSkeleton variant="block" :count="4" />
      </div>

      <!-- 6.4 加载失败态 -->
      <div v-else-if="loadError" class="state-container">
        <AppState
          variant="error"
          :title="isNotFound ? '该渠道不存在或已被删除' : '渠道详情加载失败'"
          :description="isNotFound ? '所访问的渠道记录不存在或已被其他管理员删除' : (loadError || '请稍后重试')"
        >
          <template #action>
            <AppButton
              v-if="isNotFound"
              to="/admin/channels"
              variant="secondary"
            >
              返回列表
            </AppButton>
            <AppButton
              v-else
              variant="secondary"
              @click="channelId ? loadDetail(channelId) : undefined"
            >
              重新加载
            </AppButton>
          </template>
        </AppState>
      </div>

      <!-- 6.2 正常表单：三个固定分区 -->
      <form v-else class="channel-form" novalidate @submit.prevent="handleSave">
        <!-- 01 渠道主体 -->
        <section class="editor-section">
          <div class="section-header">
            <h2 class="section-title">01 渠道主体</h2>
            <p class="section-desc">同一品牌在同一品类下只能有一条渠道记录，重复保存会被服务端拒绝。</p>
          </div>

          <div class="form-grid-01">
            <!-- 品牌名称 -->
            <AppField
              for-id="brandNameInput"
              label="品牌名称"
              required
              :error="errors.brandName"
            >
              <template #default="{ describedBy }">
                <AppInput
                  id="brandNameInput"
                  v-model="form.brandName"
                  :maxlength="CHANNEL_FIELD_LIMITS.BRAND_NAME"
                  placeholder="例如：小米"
                  :invalid="Boolean(errors.brandName)"
                  :described-by="describedBy"
                  :disabled="saving"
                />
              </template>
            </AppField>

            <!-- 适用品类 -->
            <AppField
              for-id="categoryCodeSelect"
              label="适用品类"
              required
            >
              <AppSelect
                id="categoryCodeSelect"
                v-model="form.categoryCode"
                :options="CATEGORY_OPTIONS"
                :disabled="saving"
              />
            </AppField>

            <!-- 官方服务热线 -->
            <AppField
              for-id="officialHotlineInput"
              label="官方服务热线"
              :error="errors.officialHotline"
              class="full-width"
            >
              <template #default="{ describedBy }">
                <AppInput
                  id="officialHotlineInput"
                  v-model="form.officialHotline"
                  :maxlength="CHANNEL_FIELD_LIMITS.HOTLINE"
                  placeholder="例如：400-100-5678"
                  :invalid="Boolean(errors.officialHotline)"
                  :described-by="describedBy"
                  :disabled="saving"
                  class="tnum"
                />
              </template>
            </AppField>
          </div>
        </section>

        <!-- 02 服务入口 -->
        <section class="editor-section">
          <div class="section-header">
            <h2 class="section-title">02 服务入口</h2>
            <p class="section-desc">录入品牌官方查询与服务直达链接，便于核验时直接跳转。</p>
          </div>

          <div class="form-grid-02">
            <!-- 保修状态查询链接 -->
            <AppField
              for-id="warrantyQueryUrlInput"
              label="保修状态查询链接"
              hint="以 http:// 或 https:// 开头"
              :error="errors.warrantyQueryUrl"
            >
              <AppInput
                id="warrantyQueryUrlInput"
                v-model="form.warrantyQueryUrl"
                :maxlength="CHANNEL_FIELD_LIMITS.URL"
                placeholder="https://checkcoverage.apple.com/cn/zh/"
                :invalid="Boolean(errors.warrantyQueryUrl)"
                :disabled="saving"
              />
            </AppField>

            <!-- 服务网点与直营店链接 -->
            <AppField
              for-id="serviceMapUrlInput"
              label="服务网点与直营店链接"
              hint="以 http:// 或 https:// 开头"
              :error="errors.serviceMapUrl"
            >
              <AppInput
                id="serviceMapUrlInput"
                v-model="form.serviceMapUrl"
                :maxlength="CHANNEL_FIELD_LIMITS.URL"
                placeholder="https://locate.apple.com/cn/zh/"
                :invalid="Boolean(errors.serviceMapUrl)"
                :disabled="saving"
              />
            </AppField>

            <!-- 在线预约报修链接 -->
            <AppField
              for-id="onlineRepairUrlInput"
              label="在线预约报修链接"
              hint="以 http:// 或 https:// 开头"
              :error="errors.onlineRepairUrl"
            >
              <AppInput
                id="onlineRepairUrlInput"
                v-model="form.onlineRepairUrl"
                :maxlength="CHANNEL_FIELD_LIMITS.URL"
                placeholder="https://getsupport.apple.com/repair"
                :invalid="Boolean(errors.onlineRepairUrl)"
                :disabled="saving"
              />
            </AppField>

            <!-- 寄修与送修指引 -->
            <AppField
              for-id="mailRepairGuideInput"
              label="寄修与送修指引"
              hint="纯文本，保存后会显示在核验结果的官方渠道信息里"
              :error="errors.mailRepairGuide"
            >
              <template #default="{ describedBy }">
                <AppTextarea
                  id="mailRepairGuideInput"
                  v-model="form.mailRepairGuide"
                  :rows="4"
                  placeholder="例如：支持顺丰上门取件，双向免运费；送修前请备份个人数据并关闭设备查找锁..."
                  :invalid="Boolean(errors.mailRepairGuide)"
                  :described-by="describedBy"
                  :disabled="saving"
                />
              </template>
            </AppField>

            <!-- 备注 -->
            <AppField
              for-id="remarkInput"
              label="备注"
              hint="仅管理员可见，不展示给消费者"
              :error="errors.remark"
            >
              <template #default="{ describedBy }">
                <AppTextarea
                  id="remarkInput"
                  v-model="form.remark"
                  :rows="3"
                  :maxlength="CHANNEL_FIELD_LIMITS.REMARK"
                  placeholder="内部备注、渠道更新频率说明等..."
                  :invalid="Boolean(errors.remark)"
                  :described-by="describedBy"
                  :disabled="saving"
                />
              </template>
            </AppField>
          </div>
        </section>

        <!-- 03 保外参考价目 -->
        <section class="editor-section">
          <div class="section-header">
            <h2 class="section-title">03 保外参考价目</h2>
            <p class="section-desc">{{ PRICE_SECTION_COPY.SECTION_DESC }}</p>
          </div>

          <PriceRowsEditor
            v-model="form.prices"
            :errors="errors"
            :disabled="saving"
            @add="addPriceRow"
            @remove="removePriceRow"
          />
        </section>
      </form>
    </div>
  </AppLayout>
</template>

<style scoped>
.channel-edit-root {
  display: flex;
  flex-direction: column;
}

/* 6.1 页头 */
.page-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 24px;
}

.header-titles {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.page-title {
  margin: 0;
  font-size: var(--text-h1);
  font-weight: 600;
  color: var(--ink-1);
  line-height: 1.2;
}

.subtitle-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 12px;
}

.page-subtitle {
  margin: 0;
  font-size: var(--text-ui);
  color: var(--ink-3);
  line-height: 1.5;
}

.updated-time {
  font-size: var(--text-sm);
  color: var(--ink-4);
}

.header-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-shrink: 0;
}

/* 服务端错误汇总条 */
.server-error-banner {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 10px 14px;
  margin-bottom: 20px;
  background-color: var(--feedback-danger-bg);
  border: 1px solid var(--feedback-danger);
  border-radius: var(--radius-md);
  color: var(--feedback-danger);
  font-size: var(--text-ui);
  outline: none;
}

.server-error-info {
  display: flex;
  align-items: center;
  gap: 8px;
}

.server-error-icon {
  flex-shrink: 0;
}

/* 状态容器与骨架 */
.skeleton-container,
.state-container {
  padding: 48px 0;
}

/* 表单分区通用样式 */
.channel-form {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.editor-section {
  padding: 24px;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
}

.section-header {
  margin-bottom: 20px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--line);
}

.section-title {
  margin: 0 0 6px;
  font-size: var(--text-title);
  font-weight: 600;
  color: var(--ink-1);
}

.section-desc {
  margin: 0;
  font-size: var(--text-sm);
  color: var(--ink-3);
  line-height: 1.5;
}

/* 01 渠道主体网格 */
.form-grid-01 {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 20px;
}

.form-grid-01 .full-width {
  grid-column: 1 / -1;
}

/* 02 服务入口垂直堆叠 */
.form-grid-02 {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

/* 响应式调整 */
@media (max-width: 959px) {
  .form-grid-01 {
    grid-template-columns: 1fr;
  }
}

@media (max-width: 639px) {
  .page-header {
    flex-direction: column;
    align-items: stretch;
  }

  .header-actions {
    justify-content: flex-end;
  }
}
</style>
