<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import type { ExtendedWarrantyVO } from '@/api/types'
import AppButton from '@/components/base/AppButton.vue'
import AppDrawer from '@/components/base/AppDrawer.vue'
import AppField from '@/components/base/AppField.vue'
import AppInput from '@/components/base/AppInput.vue'
import AppTextarea from '@/components/base/AppTextarea.vue'
import { createExtendedWarranty, updateExtendedWarranty } from '@/api/asset'
import { useToast } from '@/composables/useToast'

const props = defineProps<{
  open: boolean
  assetId: number
  warranty: ExtendedWarrantyVO | null
}>()

const emit = defineEmits<{
  (e: 'update:open', val: boolean): void
  (e: 'saved'): void
}>()

const toast = useToast()
const submitting = ref(false)

const form = reactive({
  provider: '',
  policyNo: '',
  startDate: '',
  endDate: '',
  amount: null as number | null,
  remark: '',
})

const errors = reactive({
  provider: '',
  policyNo: '',
  dateRange: '',
  amount: '',
  remark: '',
})

watch(
  () => props.open,
  (val) => {
    if (val) {
      errors.provider = ''
      errors.policyNo = ''
      errors.dateRange = ''
      errors.amount = ''
      errors.remark = ''
      if (props.warranty) {
        form.provider = props.warranty.provider
        form.policyNo = props.warranty.policyNo || ''
        form.startDate = props.warranty.startDate || ''
        form.endDate = props.warranty.endDate || ''
        form.amount = props.warranty.amount
        form.remark = props.warranty.remark || ''
      } else {
        form.provider = ''
        form.policyNo = ''
        form.startDate = ''
        form.endDate = ''
        form.amount = null
        form.remark = ''
      }
    }
  },
)

function validate(): boolean {
  let ok = true
  errors.provider = ''
  errors.policyNo = ''
  errors.dateRange = ''
  errors.amount = ''
  errors.remark = ''

  if (!form.provider.trim()) {
    errors.provider = '请输入提供方'
    ok = false
  } else if (form.provider.length > 64) {
    errors.provider = '提供方不能超过 64 个字符'
    ok = false
  }

  if (form.policyNo && form.policyNo.length > 64) {
    errors.policyNo = '保单号不能超过 64 个字符'
    ok = false
  }

  if (form.startDate && form.endDate && form.endDate < form.startDate) {
    errors.dateRange = '结束日期不得早于开始日期'
    ok = false
  }

  if (
    form.amount !== null &&
    form.amount !== undefined &&
    String(form.amount) !== ''
  ) {
    const num = Number(form.amount)
    if (isNaN(num) || num < 0) {
      errors.amount = '金额不能为负数'
      ok = false
    }
  }

  if (form.remark && form.remark.length > 255) {
    errors.remark = '备注不能超过 255 个字符'
    ok = false
  }

  return ok
}

async function onSubmit() {
  if (submitting.value) return
  if (!validate()) return

  submitting.value = true
  try {
    const payload = {
      provider: form.provider.trim(),
      policyNo: form.policyNo.trim() || null,
      startDate: form.startDate || null,
      endDate: form.endDate || null,
      amount:
        form.amount !== null && String(form.amount) !== ''
          ? Number(form.amount)
          : null,
      remark: form.remark.trim() || null,
    }

    if (props.warranty) {
      await updateExtendedWarranty(
        props.assetId,
        props.warranty.id,
        payload,
      )
      toast.show('延保已保存', 'success')
    } else {
      await createExtendedWarranty(props.assetId, payload)
      toast.show('延保已添加', 'success')
    }
    emit('update:open', false)
    emit('saved')
  } catch (err: unknown) {
    const msg = err instanceof Error ? err.message : '保存失败'
    toast.show(msg, 'error')
  } finally {
    submitting.value = false
  }
}
</script>

<template>
  <AppDrawer
    :open="open"
    :title="warranty ? '编辑延保' : '添加延保'"
    :width="480"
    @update:open="emit('update:open', $event)"
  >
    <form class="drawer-form" novalidate @submit.prevent="onSubmit">
      <div class="drawer-fields">
        <!-- 提供方 -->
        <AppField
          label="提供方"
          for-id="warranty-provider"
          required
          :error="errors.provider"
        >
          <template #default="{ describedBy }">
            <AppInput
              id="warranty-provider"
              v-model="form.provider"
              placeholder="例如：AppleCare+、京东延保"
              :maxlength="64"
              :invalid="Boolean(errors.provider)"
              :described-by="describedBy"
            />
          </template>
        </AppField>

        <!-- 保单号 -->
        <AppField
          label="保单号"
          for-id="warranty-policy"
          optional
          :error="errors.policyNo"
        >
          <template #default="{ describedBy }">
            <AppInput
              id="warranty-policy"
              v-model="form.policyNo"
              placeholder="例如：POL-2025-001"
              :maxlength="64"
              :invalid="Boolean(errors.policyNo)"
              :described-by="describedBy"
            />
          </template>
        </AppField>

        <!-- 开始日期 -->
        <AppField label="开始日期" for-id="warranty-start" optional>
          <template #default="{ describedBy }">
            <AppInput
              id="warranty-start"
              v-model="form.startDate"
              type="date"
              :described-by="describedBy"
            />
          </template>
        </AppField>

        <!-- 结束日期 -->
        <AppField
          label="结束日期"
          for-id="warranty-end"
          optional
          :error="errors.dateRange"
        >
          <template #default="{ describedBy }">
            <AppInput
              id="warranty-end"
              v-model="form.endDate"
              type="date"
              :invalid="Boolean(errors.dateRange)"
              :described-by="describedBy"
            />
          </template>
        </AppField>

        <!-- 金额 -->
        <AppField
          label="延保金额"
          for-id="warranty-amount"
          optional
          :error="errors.amount"
        >
          <template #default="{ describedBy }">
            <div class="amount-input-row">
              <AppInput
                id="warranty-amount"
                v-model="form.amount as any"
                type="number"
                inputmode="decimal"
                placeholder="0.00"
                :invalid="Boolean(errors.amount)"
                :described-by="describedBy"
              />
              <span class="amount-unit">元</span>
            </div>
          </template>
        </AppField>

        <!-- 备注 -->
        <AppField
          label="备注"
          for-id="warranty-remark"
          optional
          :error="errors.remark"
        >
          <template #default="{ describedBy }">
            <AppTextarea
              id="warranty-remark"
              v-model="form.remark"
              placeholder="保障范围或理赔须知等"
              :maxlength="255"
              :rows="3"
              :invalid="Boolean(errors.remark)"
              :described-by="describedBy"
            />
          </template>
        </AppField>
      </div>

      <div class="drawer-actions">
        <AppButton
          type="button"
          variant="secondary"
          size="md"
          @click="emit('update:open', false)"
        >
          取消
        </AppButton>
        <AppButton
          type="submit"
          variant="primary"
          size="md"
          :loading="submitting"
        >
          {{ submitting ? '保存中…' : '保存' }}
        </AppButton>
      </div>
    </form>
  </AppDrawer>
</template>

<style scoped>
.drawer-form {
  display: flex;
  flex-direction: column;
  height: 100%;
}

.drawer-fields {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 16px;
  overflow-y: auto;
  padding: 4px 0;
}

.amount-input-row {
  display: flex;
  align-items: center;
  gap: 8px;
}
.amount-input-row > :deep(.app-input) {
  flex: 1;
}
.amount-unit {
  font-size: var(--text-ui);
  color: var(--ink-3);
  flex-shrink: 0;
}

.drawer-actions {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  padding-top: 20px;
  margin-top: 16px;
  border-top: 1px solid var(--line);
}
</style>
