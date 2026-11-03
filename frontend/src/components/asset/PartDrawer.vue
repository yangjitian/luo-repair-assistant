<script setup lang="ts">
import { reactive, ref, watch } from 'vue'
import type { ComponentType, ComponentVO } from '@/api/types'
import { COMPONENT_TYPE_OPTIONS } from '@/config/asset'
import AppButton from '@/components/base/AppButton.vue'
import AppDrawer from '@/components/base/AppDrawer.vue'
import AppField from '@/components/base/AppField.vue'
import AppInput from '@/components/base/AppInput.vue'
import AppSelect from '@/components/base/AppSelect.vue'
import { createComponent, updateComponent } from '@/api/asset'
import { useToast } from '@/composables/useToast'

const props = defineProps<{
  open: boolean
  assetId: number
  component: ComponentVO | null
}>()

const emit = defineEmits<{
  (e: 'update:open', val: boolean): void
  (e: 'saved'): void
}>()

const toast = useToast()
const submitting = ref(false)

const form = reactive({
  componentType: 'MAINBOARD' as ComponentType,
  componentName: '',
  specNote: '',
  warrantyMonths: null as number | null,
  customExpiryDate: '',
})

const errors = reactive({
  componentName: '',
  specNote: '',
  warrantyMonths: '',
  expiryRule: '',
})

watch(
  () => props.open,
  (val) => {
    if (val) {
      errors.componentName = ''
      errors.specNote = ''
      errors.warrantyMonths = ''
      errors.expiryRule = ''
      if (props.component) {
        form.componentType = props.component.componentType
        form.componentName = props.component.componentName
        form.specNote = props.component.specNote || ''
        form.warrantyMonths = props.component.warrantyMonths
        form.customExpiryDate = props.component.customExpiryDate || ''
      } else {
        form.componentType = 'MAINBOARD'
        form.componentName = ''
        form.specNote = ''
        form.warrantyMonths = null
        form.customExpiryDate = ''
      }
    }
  },
)

function validate(): boolean {
  let ok = true
  errors.componentName = ''
  errors.specNote = ''
  errors.warrantyMonths = ''
  errors.expiryRule = ''

  if (!form.componentName.trim()) {
    errors.componentName = '请输入部件名称'
    ok = false
  } else if (form.componentName.length > 64) {
    errors.componentName = '部件名称不能超过 64 个字符'
    ok = false
  }

  if (form.specNote && form.specNote.length > 128) {
    errors.specNote = '规格备注不能超过 128 个字符'
    ok = false
  }

  if (
    form.warrantyMonths !== null &&
    form.warrantyMonths !== undefined &&
    String(form.warrantyMonths) !== ''
  ) {
    const num = Number(form.warrantyMonths)
    if (isNaN(num) || !Number.isInteger(num) || num < 0 || num > 120) {
      errors.warrantyMonths = '保修月数需为 0 至 120 的整数'
      ok = false
    }
  }

  const hasMonths =
    form.warrantyMonths !== null &&
    form.warrantyMonths !== undefined &&
    String(form.warrantyMonths) !== ''
  const hasDate = Boolean(form.customExpiryDate)

  if (!hasMonths && !hasDate) {
    errors.expiryRule = '手填保修月数与手填到期日至少填写一个'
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
      componentType: form.componentType,
      componentName: form.componentName.trim(),
      specNote: form.specNote.trim() || null,
      warrantyMonths:
        form.warrantyMonths !== null && String(form.warrantyMonths) !== ''
          ? Number(form.warrantyMonths)
          : null,
      customExpiryDate: form.customExpiryDate || null,
    }

    if (props.component) {
      await updateComponent(props.assetId, props.component.id, payload)
      toast.show('部件已保存', 'success')
    } else {
      await createComponent(props.assetId, payload)
      toast.show('部件已添加', 'success')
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
    :title="component ? '编辑部件' : '添加部件'"
    :width="480"
    @update:open="emit('update:open', $event)"
  >
    <form class="drawer-form" novalidate @submit.prevent="onSubmit">
      <div class="drawer-fields">
        <!-- 部件类型 -->
        <AppField label="部件类型" for-id="part-type" required>
          <template #default="{ describedBy }">
            <AppSelect
              id="part-type"
              v-model="form.componentType"
              :options="COMPONENT_TYPE_OPTIONS"
              :described-by="describedBy"
            />
          </template>
        </AppField>

        <!-- 部件名称 -->
        <AppField
          label="部件名称"
          for-id="part-name"
          required
          :error="errors.componentName"
        >
          <template #default="{ describedBy }">
            <AppInput
              id="part-name"
              v-model="form.componentName"
              placeholder="例如：原装主板、电池组件"
              :maxlength="64"
              :invalid="Boolean(errors.componentName)"
              :described-by="describedBy"
            />
          </template>
        </AppField>

        <!-- 规格备注 -->
        <AppField
          label="规格备注"
          for-id="part-spec"
          optional
          :error="errors.specNote"
        >
          <template #default="{ describedBy }">
            <AppInput
              id="part-spec"
              v-model="form.specNote"
              placeholder="例如：5000mAh、OLED 屏幕"
              :maxlength="128"
              :invalid="Boolean(errors.specNote)"
              :described-by="describedBy"
            />
          </template>
        </AppField>

        <!-- 手填保修月数 -->
        <AppField
          label="手填保修月数"
          for-id="part-months"
          optional
          :error="errors.warrantyMonths"
          hint="0 至 120 的整数"
        >
          <template #default="{ describedBy }">
            <AppInput
              id="part-months"
              v-model="form.warrantyMonths as any"
              type="number"
              inputmode="numeric"
              placeholder="例如：12"
              :invalid="Boolean(errors.warrantyMonths)"
              :described-by="describedBy"
            />
          </template>
        </AppField>

        <!-- 手填到期日 -->
        <AppField
          label="手填到期日"
          for-id="part-expiry"
          optional
          hint="两者都填时，核验优先以到期日为准"
        >
          <template #default="{ describedBy }">
            <AppInput
              id="part-expiry"
              v-model="form.customExpiryDate"
              type="date"
              :described-by="describedBy"
            />
          </template>
        </AppField>

        <!-- 至少填一个的提示/错误 -->
        <p v-if="errors.expiryRule" class="expiry-rule-error" role="alert">
          {{ errors.expiryRule }}
        </p>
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

.expiry-rule-error {
  margin: 0;
  font-size: var(--text-caption);
  line-height: var(--leading-caption);
  color: var(--feedback-danger);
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
