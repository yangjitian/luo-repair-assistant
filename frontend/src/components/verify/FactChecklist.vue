<script setup lang="ts">
import type { ExclusionOptionVO, FactAnswer } from '@/api/types'
import AppButton from '@/components/base/AppButton.vue'
import AppSkeleton from '@/components/base/AppSkeleton.vue'
import AppState from '@/components/base/AppState.vue'

const props = defineProps<{
  exclusions: ExclusionOptionVO[]
  loading?: boolean
  error?: string | null
  modelValue: Record<string, FactAnswer>
}>()

const emit = defineEmits<{
  (e: 'update:modelValue', val: Record<string, FactAnswer>): void
  (e: 'retry'): void
}>()

const answerOptions: Array<{ value: FactAnswer; label: string }> = [
  { value: 'TRUE', label: '是' },
  { value: 'FALSE', label: '否' },
  { value: 'UNKNOWN', label: '不确定' },
]

function updateAnswer(code: string, value: FactAnswer) {
  const updated = { ...props.modelValue, [code]: value }
  emit('update:modelValue', updated)
}
</script>

<template>
  <div class="fact-checklist-root">
    <div class="fact-header">
      <div class="fact-title-row">
        <h3 class="fact-title">事实确认单</h3>
        <span v-if="!loading && !error && exclusions.length > 0" class="fact-count">
          共 {{ exclusions.length }} 题
        </span>
      </div>
      <p class="fact-hint">默认为「不确定」；不确定会进入人工核实（L5）。</p>
    </div>

    <!-- 加载态骨架屏 -->
    <div v-if="loading" class="skeleton-wrapper" aria-busy="true">
      <AppSkeleton variant="row" :count="3" />
    </div>

    <!-- 错误态 -->
    <div v-else-if="error" class="state-wrapper">
      <AppState
        variant="error"
        title="确认单加载失败"
        :description="error"
      >
        <template #action>
          <AppButton variant="secondary" @click="emit('retry')">重新获取</AppButton>
        </template>
      </AppState>
    </div>

    <!-- 空题中性块 -->
    <div v-else-if="exclusions.length === 0" class="empty-neutral-block">
      当前品牌与品类没有已发布的免责条件，可直接提交。若没有适用规则，结论会是「需人工核实」。
    </div>

    <!-- 题目列表 -->
    <div v-else class="fact-list">
      <fieldset
        v-for="item in exclusions"
        :key="item.code"
        class="fact-item"
      >
        <legend class="fact-legend">
          <span class="fact-label">{{ item.label }}</span>
          <span class="fact-code">{{ item.code }}</span>
        </legend>
        <div class="fact-options">
          <label
            v-for="opt in answerOptions"
            :key="opt.value"
            class="fact-radio-label"
            :class="{ 'is-selected': modelValue[item.code] === opt.value }"
          >
            <input
              type="radio"
              :name="'fact_' + item.code"
              :value="opt.value"
              :checked="modelValue[item.code] === opt.value"
              class="fact-radio-input"
              @change="updateAnswer(item.code, opt.value)"
            />
            <span class="option-text">{{ opt.label }}</span>
            <span class="option-raw">({{ opt.value }})</span>
          </label>
        </div>
      </fieldset>
    </div>
  </div>
</template>

<style scoped>
.fact-checklist-root {
  width: 100%;
}

.fact-header {
  margin-bottom: 16px;
}

.fact-title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 4px;
}

.fact-title {
  margin: 0;
  font-size: var(--text-h3);
  font-weight: 600;
  color: var(--ink-1);
}

.fact-count {
  font-size: var(--text-caption);
  color: var(--ink-3);
  font-variant-numeric: tabular-nums;
}

.fact-hint {
  margin: 0;
  font-size: var(--text-sm);
  color: var(--ink-3);
}

.skeleton-wrapper {
  padding: 8px 0;
}

.state-wrapper {
  padding: 24px 0;
}

.empty-neutral-block {
  padding: 14px 16px;
  background-color: var(--surface-subtle);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  font-size: var(--text-ui);
  color: var(--ink-2);
  line-height: 1.5;
}

.fact-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.fact-item {
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  padding: 14px 16px;
  margin: 0;
  background-color: var(--surface);
}

.fact-legend {
  float: left;
  width: 100%;
  margin-bottom: 12px;
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  gap: 8px;
}

.fact-label {
  font-size: var(--text-ui);
  font-weight: 500;
  color: var(--ink-1);
  line-height: 1.4;
}

.fact-code {
  font-family: var(--font-mono);
  font-size: var(--text-caption);
  color: var(--ink-4);
  flex-shrink: 0;
}

.fact-options {
  clear: both;
  display: flex;
  align-items: center;
  gap: 20px;
  flex-wrap: wrap;
}

.fact-radio-label {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
  padding: 4px 8px;
  border-radius: var(--radius-sm);
  font-size: var(--text-ui);
  color: var(--ink-2);
  user-select: none;
  transition: background-color 0.15s ease;
}

.fact-radio-label:hover {
  background-color: var(--surface-subtle);
}

.fact-radio-input {
  accent-color: var(--brand);
  margin: 0;
  cursor: pointer;
}

.fact-radio-input:focus-visible {
  outline: 2px solid var(--brand);
  outline-offset: 2px;
}

.fact-radio-label.is-selected {
  font-weight: 500;
  color: var(--ink-1);
}

.option-text {
  color: var(--ink-1);
}

.option-raw {
  font-family: var(--font-mono);
  font-size: var(--text-caption);
  color: var(--ink-4);
}

@media (max-width: 639.98px) {
  .fact-legend {
    flex-direction: column;
    align-items: flex-start;
    gap: 4px;
  }

  .fact-options {
    gap: 12px;
  }
}
</style>
