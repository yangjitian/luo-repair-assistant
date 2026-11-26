<script setup lang="ts">
import { computed, nextTick, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import * as assetApi from '@/api/asset'
import type {
  AssetCreatePayload,
  PurchaseChannel,
} from '@/api/types'
import { useCategoryDict } from '@/composables/useCategoryDict'
import {
  PURCHASE_CHANNEL_OPTIONS,
  SERVICE_STATUS_OPTIONS,
} from '@/config/asset'
import AppButton from '@/components/base/AppButton.vue'
import AppField from '@/components/base/AppField.vue'
import AppInput from '@/components/base/AppInput.vue'
import AppLayout from '@/components/AppLayout.vue'
import AppSelect from '@/components/base/AppSelect.vue'
import AppSkeleton from '@/components/base/AppSkeleton.vue'
import AppState from '@/components/base/AppState.vue'
import AppTextarea from '@/components/base/AppTextarea.vue'
import PhoneModelPicker from '@/components/verify/PhoneModelPicker.vue'
import type { PhoneModelVO } from '@/api/types'
import { useToast } from '@/composables/useToast'

const route = useRoute()
const router = useRouter()
const toast = useToast()
const { categoryOptions, loadCategories } = useCategoryDict()

const isEdit = computed(() => Boolean(route.params.id))
const assetId = computed(() =>
  route.params.id ? Number(route.params.id) : null,
)

const todayStr = new Intl.DateTimeFormat('en-CA', { timeZone: 'Asia/Shanghai' }).format(new Date())
const initialModelExact = ref<string | null>(null)

const loading = ref(false)
const submitting = ref(false)
const serverError = ref('')
const loadError = ref('')

const form = ref<AssetCreatePayload>({
  categoryCode: 'PHONE',
  brandName: 'apple',
  subBrand: '',
  modelId: '',
  seriesName: '',
  modelExact: '',
  serialNoMask: '',
  serviceStatus: 'NORMAL',
  purchaseChannel: 'OFFICIAL',
  salesRegion: 'CN_MAINLAND',
  purchaseDate: '',
  receiveDate: '',
  invoiceDate: '',
  activationDate: '',
  paidAmount: null,
  currentRefPrice: null,
  remark: '',
})

function onModelPicked(m: PhoneModelVO | null) {
  if (m) {
    delete errors.value.modelExact
    delete errors.value.brandName
    if (m.launchPrice && !form.value.paidAmount) {
      form.value.paidAmount = m.launchPrice
    }
    if (m.resaleValue && !form.value.currentRefPrice) {
      form.value.currentRefPrice = m.resaleValue
    }
  }
}

const errors = ref<Record<string, string>>({})

const channelSelectOptions = [
  { label: '未选择', value: '' },
  ...PURCHASE_CHANNEL_OPTIONS,
]

/**
 * 销售地区：取值必须落在后端 AssetCreateRequest 的 @Pattern 枚举域内。
 * 留空会让规则引擎报 MISSING_REGION，判定停在 L3（信息不足），
 * 因此这里默认选中国大陆 —— 与 applicable_regions 的 CN_MAINLAND 对齐。
 */
const regionSelectOptions = [
  // 详情 VO 不回传 salesRegion，编辑页只能显示"未记录"；选它表示保持库中原值
  { label: '未记录（保持不变）', value: '' },
  { label: '中国大陆', value: 'CN_MAINLAND' },
  { label: '中国香港', value: 'CN_HK' },
  { label: '中国澳门', value: 'CN_MO' },
  { label: '中国台湾', value: 'CN_TW' },
  { label: '海外', value: 'OVERSEAS' },
  { label: '暂不确定', value: 'UNKNOWN' },
]

onMounted(async () => {
  loadCategories()
  if (isEdit.value && assetId.value) {
    loading.value = true
    loadError.value = ''
    try {
      const data = await assetApi.getAssetDetail(assetId.value)
      initialModelExact.value = data.modelExact || null
      form.value = {
        categoryCode: data.categoryCode,
        brandName: data.brandName,
        subBrand: data.subBrand || '',
        modelId: data.modelId || '',
        seriesName: data.seriesName || '',
        modelExact: data.modelExact || '',
        serialNoMask: data.serialNoMask || '',
        serviceStatus: data.serviceStatus,
        purchaseChannel: data.purchaseChannel || null,
        // 详情 VO 不回传 salesRegion，回填为空即"不修改"（后端对空白值跳过赋值）
        salesRegion: data.salesRegion || '',
        purchaseDate: data.purchaseDate || '',
        receiveDate: data.receiveDate || '',
        invoiceDate: data.invoiceDate || '',
        activationDate: data.activationDate || '',
        paidAmount: data.paidAmount,
        currentRefPrice: data.currentRefPrice,
        remark: data.remark || '',
      }
    } catch (err: unknown) {
      loadError.value =
        err instanceof Error ? err.message : '获取档案详情失败'
    } finally {
      loading.value = false
    }
  }
})

function validateField(field: string) {
  delete errors.value[field]

  if (field === 'brandName' || field === 'modelExact') {
    delete errors.value.modelExact
    delete errors.value.brandName
    if (!form.value.brandName || !form.value.modelExact) {
      errors.value.modelExact = '请选择系统收录的标准机型'
    }
  }

  if (field === 'serialNoMask') {
    if (form.value.serialNoMask && form.value.serialNoMask.length > 32) {
      errors.value.serialNoMask = '序列号掩码不能超过 32 个字符'
    }
  }

  if (
    field === 'dates' ||
    field === 'purchaseDate' ||
    field === 'receiveDate' ||
    field === 'invoiceDate' ||
    field === 'activationDate'
  ) {
    delete errors.value.purchaseDate
    const hasDate = Boolean(
      form.value.purchaseDate ||
        form.value.receiveDate ||
        form.value.invoiceDate ||
        form.value.activationDate,
    )
    if (!hasDate) {
      errors.value.purchaseDate = '购买 / 收货 / 开票 / 激活日期至少填写一个'
    } else if (
      form.value.purchaseDate &&
      form.value.receiveDate &&
      form.value.receiveDate < form.value.purchaseDate
    ) {
      errors.value.purchaseDate = '收货日期不能早于购买日期'
    } else if (form.value.purchaseDate && form.value.purchaseDate > todayStr) {
      errors.value.purchaseDate = '购买日期不能晚于今天'
    } else if (form.value.receiveDate && form.value.receiveDate > todayStr) {
      errors.value.purchaseDate = '收货日期不能晚于今天'
    } else if (form.value.invoiceDate && form.value.invoiceDate > todayStr) {
      errors.value.purchaseDate = '开票日期不能晚于今天'
    } else if (form.value.activationDate && form.value.activationDate > todayStr) {
      errors.value.purchaseDate = '激活日期不能晚于今天'
    }
  }

  if (field === 'paidAmount') {
    if (
      form.value.paidAmount !== null &&
      form.value.paidAmount !== undefined &&
      String(form.value.paidAmount) !== ''
    ) {
      const num = Number(form.value.paidAmount)
      if (isNaN(num) || num < 0) {
        errors.value.paidAmount = '金额不能为负数'
      }
    }
  }

  if (field === 'currentRefPrice') {
    if (
      form.value.currentRefPrice !== null &&
      form.value.currentRefPrice !== undefined &&
      String(form.value.currentRefPrice) !== ''
    ) {
      const num = Number(form.value.currentRefPrice)
      if (isNaN(num) || num < 0) {
        errors.value.currentRefPrice = '金额不能为负数'
      }
    }
  }
}

function validateAll(): boolean {
  validateField('brandName')
  validateField('seriesName')
  validateField('modelExact')
  validateField('serialNoMask')
  validateField('dates')
  validateField('paidAmount')
  validateField('currentRefPrice')

  const errorKeys = Object.keys(errors.value)
  if (errorKeys.length > 0) {
    const firstKey = errorKeys[0]
    nextTick(() => {
      document.getElementById(`field-${firstKey}`)?.focus()
    })
    return false
  }
  return true
}

async function onSubmit() {
  if (submitting.value) return
  serverError.value = ''

  if (!validateAll()) return

  submitting.value = true
  try {
    const payload: AssetCreatePayload = {
      categoryCode: form.value.categoryCode,
      brandName: form.value.brandName.trim(),
      subBrand: form.value.subBrand?.trim() || null,
      modelId: form.value.modelId || null,
      seriesName: form.value.seriesName?.trim() || null,
      modelExact: form.value.modelExact?.trim() || null,
      serialNoMask: form.value.serialNoMask?.trim() || null,
      serviceStatus: form.value.serviceStatus,
      purchaseChannel: (form.value.purchaseChannel as PurchaseChannel) || null,
      salesRegion: form.value.salesRegion || null,
      purchaseDate: form.value.purchaseDate || null,
      receiveDate: form.value.receiveDate || null,
      invoiceDate: form.value.invoiceDate || null,
      activationDate: form.value.activationDate || null,
      paidAmount:
        form.value.paidAmount !== null && String(form.value.paidAmount) !== ''
          ? Number(form.value.paidAmount)
          : null,
      currentRefPrice:
        form.value.currentRefPrice !== null &&
        String(form.value.currentRefPrice) !== ''
          ? Number(form.value.currentRefPrice)
          : null,
      remark: form.value.remark?.trim() || null,
    }

    if (isEdit.value && assetId.value) {
      await assetApi.updateAsset(assetId.value, payload)
      toast.show('修改已保存', 'success')
      await router.replace(`/assets/${assetId.value}`)
    } else {
      const created = await assetApi.createAsset(payload)
      toast.show('档案已创建', 'success')
      await router.replace(`/assets/${created}`)
    }
  } catch (err: unknown) {
    serverError.value =
      err instanceof Error ? err.message : '提交失败，请稍后重试'
    nextTick(() => {
      document.getElementById('form-server-error')?.focus()
    })
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <AppLayout>
    <div class="form-page-container">
      <!-- 页头 (7.1) -->
      <header class="page-header">
        <h1 class="page-title">{{ isEdit ? '编辑档案' : '添加物品' }}</h1>
        <p class="page-subtitle">
          至少填写一个日期；部件保修可在详情页补充。
        </p>
      </header>

      <!-- 错误状态 (编辑态加载详情失败) -->
      <AppState
        v-if="loadError"
        variant="error"
        title="档案加载失败"
        :description="loadError"
        action-text="重新加载"
        @action="router.go(0)"
      />

      <!-- 骨架屏 -->
      <div v-else-if="loading" class="form-skeleton" aria-busy="true">
        <AppSkeleton variant="row" :count="8" />
      </div>

      <!-- 表单主体 -->
      <form v-else class="asset-form" novalidate @submit.prevent="onSubmit">
        <!-- 服务端错误条 -->
        <p
          v-if="serverError"
          id="form-server-error"
          class="server-error-alert"
          role="alert"
          tabindex="-1"
        >
          {{ serverError }}
        </p>

        <!-- 分组 1: 基本信息 -->
        <fieldset class="form-group" :disabled="submitting">
          <legend class="group-title">基本信息</legend>
          <div class="group-grid">
            <!-- 品类 (必选) -->
            <AppField label="品类" for-id="field-categoryCode" required>
              <template #default="{ describedBy }">
                <AppSelect
                  id="field-categoryCode"
                  v-model="form.categoryCode"
                  :options="categoryOptions"
                  :described-by="describedBy"
                />
              </template>
            </AppField>

            <!-- 手机机型三级联动选择 (固定选项，禁止手填) -->
            <div class="span-2-col">
              <PhoneModelPicker
                v-model="form.modelId as any"
                v-model:brand="form.brandName"
                v-model:sub-brand="form.subBrand as any"
                v-model:series="form.seriesName as any"
                v-model:model-name="form.modelExact as any"
                :initial-custom-text="isEdit ? initialModelExact : null"
                :error="errors.modelExact"
                :disabled="submitting"
                @change="onModelPicked"
              />
            </div>

            <!-- 序列号掩码 -->
            <AppField
              label="序列号掩码"
              for-id="field-serialNoMask"
              optional
              hint="只保存掩码，不保存完整序列号"
              :error="errors.serialNoMask"
            >
              <template #default="{ describedBy }">
                <AppInput
                  id="field-serialNoMask"
                  v-model="form.serialNoMask!"
                  placeholder="例如：C02****0123"
                  :maxlength="32"
                  :invalid="Boolean(errors.serialNoMask)"
                  :described-by="describedBy"
                  @blur="validateField('serialNoMask')"
                />
              </template>
            </AppField>

            <!-- 服务状态 (5项) -->
            <AppField label="服务状态" for-id="field-serviceStatus" required>
              <template #default="{ describedBy }">
                <AppSelect
                  id="field-serviceStatus"
                  v-model="form.serviceStatus"
                  :options="SERVICE_STATUS_OPTIONS"
                  :described-by="describedBy"
                />
              </template>
            </AppField>
          </div>
        </fieldset>

        <!-- 分组 2: 购买与凭证 -->
        <fieldset class="form-group" :disabled="submitting">
          <legend class="group-title">购买与凭证</legend>
          <div class="group-grid">
            <!-- 购买渠道 -->
            <AppField label="购买渠道" for-id="field-purchaseChannel" optional>
              <template #default="{ describedBy }">
                <AppSelect
                  id="field-purchaseChannel"
                  v-model="form.purchaseChannel as any"
                  :options="channelSelectOptions"
                  :described-by="describedBy"
                />
              </template>
            </AppField>

            <!-- 购买日期 -->
            <AppField
              label="购买日期"
              for-id="field-purchaseDate"
              optional
              :error="errors.purchaseDate"
            >
              <template #default="{ describedBy }">
                <AppInput
                  id="field-purchaseDate"
                  v-model="form.purchaseDate!"
                  type="date"
                  :max="todayStr"
                  :invalid="Boolean(errors.purchaseDate)"
                  :described-by="describedBy"
                  @blur="validateField('dates')"
                />
              </template>
            </AppField>

            <!-- 收货日期 -->
            <AppField label="收货日期" for-id="field-receiveDate" optional>
              <template #default="{ describedBy }">
                <AppInput
                  id="field-receiveDate"
                  v-model="form.receiveDate!"
                  type="date"
                  :max="todayStr"
                  :described-by="describedBy"
                  @blur="validateField('dates')"
                />
              </template>
            </AppField>

            <!-- 开票日期 -->
            <AppField label="开票日期" for-id="field-invoiceDate" optional>
              <template #default="{ describedBy }">
                <AppInput
                  id="field-invoiceDate"
                  v-model="form.invoiceDate!"
                  type="date"
                  :max="todayStr"
                  :described-by="describedBy"
                  @blur="validateField('dates')"
                />
              </template>
            </AppField>

            <!-- 激活日期 -->
            <AppField label="激活日期" for-id="field-activationDate" optional>
              <template #default="{ describedBy }">
                <AppInput
                  id="field-activationDate"
                  v-model="form.activationDate!"
                  type="date"
                  :max="todayStr"
                  :described-by="describedBy"
                  @blur="validateField('dates')"
                />
              </template>
            </AppField>

            <!-- 销售地区：缺省会让规则引擎报 MISSING_REGION，核验只能停在 L3 -->
            <AppField
              label="销售地区"
              for-id="field-salesRegion"
              optional
              hint="决定适用哪一地区的保修政策，留空将无法给出明确结论"
            >
              <template #default="{ describedBy }">
                <AppSelect
                  id="field-salesRegion"
                  v-model="form.salesRegion as any"
                  :options="regionSelectOptions"
                  :described-by="describedBy"
                />
              </template>
            </AppField>
          </div>
        </fieldset>

        <!-- 分组 3: 价格与备注 -->
        <fieldset class="form-group" :disabled="submitting">
          <legend class="group-title">价格与备注</legend>
          <div class="group-grid">
            <!-- 实付金额 -->
            <AppField
              label="实付金额"
              for-id="field-paidAmount"
              optional
              :error="errors.paidAmount"
            >
              <template #default="{ describedBy }">
                <div class="amount-field-row">
                  <AppInput
                    id="field-paidAmount"
                    v-model="form.paidAmount as any"
                    type="number"
                    inputmode="decimal"
                    placeholder="0.00"
                    :invalid="Boolean(errors.paidAmount)"
                    :described-by="describedBy"
                    @blur="validateField('paidAmount')"
                  />
                  <span class="amount-suffix">元</span>
                </div>
              </template>
            </AppField>

            <!-- 当前参考价 -->
            <AppField
              label="当前参考价"
              for-id="field-currentRefPrice"
              optional
              :error="errors.currentRefPrice"
            >
              <template #default="{ describedBy }">
                <div class="amount-field-row">
                  <AppInput
                    id="field-currentRefPrice"
                    v-model="form.currentRefPrice as any"
                    type="number"
                    inputmode="decimal"
                    placeholder="0.00"
                    :invalid="Boolean(errors.currentRefPrice)"
                    :described-by="describedBy"
                    @blur="validateField('currentRefPrice')"
                  />
                  <span class="amount-suffix">元</span>
                </div>
              </template>
            </AppField>

            <!-- 备注 (跨两列) -->
            <div class="span-2-col">
              <AppField label="备注" for-id="field-remark" optional>
                <template #default="{ describedBy }">
                  <AppTextarea
                    id="field-remark"
                    v-model="form.remark!"
                    placeholder="记录外观成色、发票存放位置等补充说明"
                    :rows="3"
                    :described-by="describedBy"
                  />
                </template>
              </AppField>
            </div>
          </div>
        </fieldset>

        <!-- 提交动作区 -->
        <div class="form-actions-row">
          <AppButton
            type="button"
            variant="secondary"
            size="md"
            @click="router.back()"
          >
            取消
          </AppButton>
          <AppButton
            type="submit"
            variant="primary"
            size="md"
            :loading="submitting"
          >
            {{ isEdit ? '保存修改' : '创建档案' }}
          </AppButton>
        </div>
      </form>
    </div>
  </AppLayout>
</template>

<style scoped>
.form-page-container {
  display: flex;
  flex-direction: column;
  gap: 32px;
}

.page-header {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.page-title {
  font-size: var(--text-h1);
  line-height: var(--leading-h1);
  font-weight: 600;
  color: var(--ink-1);
}

.page-subtitle {
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-3);
  margin: 0;
}

.form-skeleton {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.asset-form {
  display: flex;
  flex-direction: column;
  gap: 36px;
}

.server-error-alert {
  margin: 0;
  padding: 12px 16px;
  background-color: var(--feedback-danger-bg);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  color: var(--feedback-danger);
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
}

.form-group {
  border: none;
  padding: 0;
  margin: 0;
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.group-title {
  font-size: var(--text-title);
  line-height: var(--leading-title);
  font-weight: 600;
  color: var(--ink-1);
  padding-bottom: 12px;
  border-bottom: 1px solid var(--line);
  width: 100%;
}

.group-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 16px 24px;
}

.span-2-col {
  grid-column: 1 / -1;
}

.amount-field-row {
  display: flex;
  align-items: center;
  gap: 8px;
}
.amount-field-row > :deep(.app-input) {
  flex: 1;
}
.amount-suffix {
  font-size: var(--text-ui);
  color: var(--ink-3);
  flex-shrink: 0;
}

.form-actions-row {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  padding-top: 24px;
  border-top: 1px solid var(--line);
}

@media (max-width: 959px) {
  .group-grid {
    grid-template-columns: 1fr;
    gap: 16px;
  }
}
</style>
