<script setup lang="ts">
import AppButton from '@/components/base/AppButton.vue'
import AppField from '@/components/base/AppField.vue'
import AppInput from '@/components/base/AppInput.vue'
import AppSelect from '@/components/base/AppSelect.vue'
import AppIcon from '@/components/base/AppIcon.vue'
import {
  CHANNEL_COMPONENT_OPTIONS,
  CHANNEL_FIELD_LIMITS,
  PRICE_SECTION_COPY,
} from '@/config/channel'
import type { ComponentType } from '@/api/types'

export interface EditablePriceItem {
  serviceItemName: string
  componentType: ComponentType | ''
  referencePrice: string | number
  priceNote: string
}

const props = withDefaults(
  defineProps<{
    modelValue: EditablePriceItem[]
    errors?: Record<string, string>
    disabled?: boolean
  }>(),
  {
    errors: () => ({}),
    disabled: false,
  },
)

const emit = defineEmits<{
  (e: 'add'): void
  (e: 'remove', index: number): void
}>()

function handleAdd() {
  if (props.disabled) return
  emit('add')
}

function handleRemove(index: number) {
  if (props.disabled) return
  emit('remove', index)
}
</script>

<template>
  <div class="price-rows-editor">
    <!-- 空态：无条目时整块不渲染表格 -->
    <div v-if="modelValue.length === 0" class="price-empty-state">
      <div class="empty-icon-wrap" aria-hidden="true">
        <AppIcon name="info" :size="24" class="empty-icon" />
      </div>
      <p class="empty-text">{{ PRICE_SECTION_COPY.EMPTY_DESC }}</p>
      <div class="empty-actions">
        <AppButton
          variant="secondary"
          size="sm"
          :disabled="disabled"
          @click="handleAdd"
        >
          <template #icon>
            <AppIcon name="plus" :size="16" />
          </template>
          添加第一条价目
        </AppButton>
      </div>
    </div>

    <!-- 列表表格 -->
    <div v-else class="price-table-wrapper">
      <div class="table-scroll">
        <table class="price-table">
          <thead>
            <tr>
              <th scope="col" class="th-name">维修项目名称</th>
              <th scope="col" class="th-type">对应部件类型</th>
              <th scope="col" class="th-price">参考价（元）</th>
              <th scope="col" class="th-note">价格口径说明</th>
              <th scope="col" class="th-actions">操作</th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="(row, idx) in modelValue"
              :key="idx"
              class="price-row"
            >
              <!-- 维修项目名称 -->
              <td class="td-name">
                <AppField
                  :for-id="`price_name_${idx}`"
                  :label="`第 ${idx + 1} 项 维修项目名称`"
                  :error="errors[`price_name_${idx}`]"
                  class="table-cell-field"
                >
                  <template #default="{ describedBy }">
                    <AppInput
                      :id="`price_name_${idx}`"
                      v-model="row.serviceItemName"
                      :maxlength="CHANNEL_FIELD_LIMITS.SERVICE_ITEM_NAME"
                      placeholder="例如：更换屏幕总成"
                      :invalid="Boolean(errors[`price_name_${idx}`])"
                      :described-by="describedBy"
                      :disabled="disabled"
                    />
                  </template>
                </AppField>
              </td>

              <!-- 对应部件类型 -->
              <td class="td-type">
                <AppField
                  :for-id="`price_type_${idx}`"
                  :label="`第 ${idx + 1} 项 对应部件类型`"
                  class="table-cell-field"
                >
                  <AppSelect
                    :id="`price_type_${idx}`"
                    v-model="row.componentType"
                    :options="CHANNEL_COMPONENT_OPTIONS"
                    :disabled="disabled"
                  />
                </AppField>
              </td>

              <!-- 参考价（元） -->
              <td class="td-price">
                <AppField
                  :for-id="`price_ref_${idx}`"
                  :label="`第 ${idx + 1} 项 参考价`"
                  :error="errors[`price_ref_${idx}`]"
                  class="table-cell-field"
                >
                  <template #default="{ describedBy }">
                    <AppInput
                      :id="`price_ref_${idx}`"
                      v-model="row.referencePrice"
                      inputmode="decimal"
                      placeholder="0.00"
                      :invalid="Boolean(errors[`price_ref_${idx}`])"
                      :described-by="describedBy"
                      :disabled="disabled"
                      class="price-number-input tnum"
                    />
                  </template>
                </AppField>
              </td>

              <!-- 价格口径说明 -->
              <td class="td-note">
                <AppField
                  :for-id="`price_note_${idx}`"
                  :label="`第 ${idx + 1} 项 价格口径说明`"
                  :error="errors[`price_note_${idx}`]"
                  class="table-cell-field"
                >
                  <template #default="{ describedBy }">
                    <AppInput
                      :id="`price_note_${idx}`"
                      v-model="row.priceNote"
                      :maxlength="CHANNEL_FIELD_LIMITS.PRICE_NOTE"
                      placeholder="例如：含 100 元人工费"
                      :invalid="Boolean(errors[`price_note_${idx}`])"
                      :described-by="describedBy"
                      :disabled="disabled"
                    />
                  </template>
                </AppField>
              </td>

              <!-- 操作 -->
              <td class="td-actions">
                <AppButton
                  variant="ghost"
                  size="sm"
                  :disabled="disabled"
                  :aria-label="row.serviceItemName.trim() ? `删除价目 ${row.serviceItemName.trim()}` : `删除第 ${idx + 1} 条价目`"
                  @click="handleRemove(idx)"
                >
                  删除
                </AppButton>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <!-- 表格下方操作与提示 -->
      <div class="price-table-footer">
        <div class="footer-left">
          <AppButton
            variant="secondary"
            size="sm"
            :disabled="disabled"
            @click="handleAdd"
          >
            <template #icon>
              <AppIcon name="plus" :size="16" />
            </template>
            添加一条价目
          </AppButton>
        </div>
        <div class="footer-right">
          <span class="footer-notice tnum">
            共 {{ modelValue.length }} 条。{{ PRICE_SECTION_COPY.REPLACE_NOTICE }}
          </span>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.price-rows-editor {
  display: flex;
  flex-direction: column;
}

/* 空态卡片 */
.price-empty-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 36px 20px;
  background-color: var(--surface-subtle);
  border: 1px dashed var(--line);
  border-radius: var(--radius-md);
  text-align: center;
}

.empty-icon-wrap {
  display: inline-flex;
  margin-bottom: 12px;
  color: var(--ink-4);
}

.empty-text {
  max-width: 540px;
  margin: 0 0 16px;
  font-size: var(--text-ui);
  color: var(--ink-2);
  line-height: 1.5;
}

/* 表格布局 */
.price-table-wrapper {
  background-color: var(--surface);
  overflow: hidden;
}

.table-scroll {
  overflow-x: auto;
}

.price-table {
  width: 100%;
  border-collapse: collapse;
  text-align: left;
  min-width: 860px;
}

.price-table th {
  height: 44px;
  padding: 0 12px;
  background-color: var(--surface-subtle);
  color: var(--ink-3);
  font-size: var(--text-caption);
  font-weight: 500;
  border-bottom: 1px solid var(--line);
  white-space: nowrap;
}

.price-table td {
  padding: 8px 12px;
  border-bottom: 1px solid var(--line);
  vertical-align: top;
}

.price-row:last-child td {
  border-bottom: none;
}

/* 列宽分配 */
.th-name, .td-name {
  width: 240px;
  min-width: 220px;
}

.th-type, .td-type {
  width: 180px;
}

.th-price, .td-price {
  width: 160px;
}

.th-note, .td-note {
  min-width: 200px;
}

.th-actions, .td-actions {
  width: 80px;
  text-align: right;
  white-space: nowrap;
  vertical-align: middle;
}

/* 单元格 AppField 适配 */
.table-cell-field {
  margin: 0;
}

.table-cell-field :deep(.field-header) {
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

.table-cell-field :deep(.field-control .app-input),
.table-cell-field :deep(.field-control .app-select) {
  height: 40px;
}

.table-cell-field :deep(.field-message) {
  margin-top: 4px;
  font-size: var(--text-caption);
}

/* 表格底部 */
.price-table-footer {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 12px;
  padding: 12px 16px;
  background-color: var(--surface-subtle);
  border-top: 1px solid var(--line);
}

.footer-notice {
  font-size: var(--text-caption);
  color: var(--ink-3);
}
</style>
