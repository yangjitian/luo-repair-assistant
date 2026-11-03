<script setup lang="ts">
import { computed } from 'vue'
import AppIcon from '@/components/base/AppIcon.vue'

const props = defineProps<{
  currentStep: number
}>()

const emit = defineEmits<{
  (e: 'selectStep', step: number): void
}>()

const steps = [
  { step: 1, num: '01', title: '选择档案' },
  { step: 2, num: '02', title: '故障与事实确认' },
  { step: 3, num: '03', title: '结论' },
]

const currentStepItem = computed(() => {
  return steps.find((s) => s.step === props.currentStep) ?? { step: 1, num: '01', title: '选择档案' }
})

function handleClick(step: number) {
  if (step < props.currentStep) {
    emit('selectStep', step)
  }
}
</script>

<template>
  <nav class="stepper-root" aria-label="核验流程步骤">
    <!-- 移动端 <640px 紧凑单行文本 -->
    <div class="stepper-mobile" aria-hidden="true">
      第 {{ currentStepItem.step }} 步 / 共 3 步 · {{ currentStepItem.title }}
    </div>

    <!-- 桌面与平板步骤列表 -->
    <ol class="stepper-desktop">
      <li
        v-for="item in steps"
        :key="item.step"
        class="stepper-item"
        :class="{
          'is-active': item.step === currentStep,
          'is-completed': item.step < currentStep,
          'is-pending': item.step > currentStep,
        }"
      >
        <button
          type="button"
          class="stepper-btn"
          :disabled="item.step >= currentStep"
          :aria-current="item.step === currentStep ? 'step' : undefined"
          @click="handleClick(item.step)"
        >
          <span class="step-num">
            <AppIcon
              v-if="item.step < currentStep"
              name="check"
              :size="16"
              class="completed-icon"
              aria-label="已完成"
            />
            <span v-else>{{ item.num }}</span>
          </span>
          <span class="step-title">{{ item.title }}</span>
        </button>
      </li>
    </ol>
  </nav>
</template>

<style scoped>
.stepper-root {
  width: 100%;
  margin-bottom: 24px;
}

.stepper-mobile {
  display: none;
  font-size: var(--text-sm);
  font-weight: 600;
  color: var(--ink-1);
  padding: 10px 14px;
  background-color: var(--surface-subtle);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
}

.stepper-desktop {
  display: flex;
  list-style: none;
  padding: 0;
  margin: 0;
  border-bottom: 1px solid var(--line);
  gap: 24px;
}

.stepper-item {
  display: flex;
  align-items: center;
}

.stepper-btn {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 12px 0;
  background: transparent;
  border: none;
  font-family: inherit;
  font-size: var(--text-ui);
  color: var(--ink-3);
  cursor: pointer;
  position: relative;
  transition: color 0.15s ease;
}

.stepper-btn:focus-visible {
  outline: 2px solid var(--brand);
  outline-offset: 4px;
}

.step-num {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  width: 24px;
  height: 24px;
  font-family: var(--font-mono);
  font-size: var(--text-caption);
  border-radius: 50%;
  background-color: var(--surface-sunken);
  color: var(--ink-3);
}

.completed-icon {
  color: var(--brand);
}

/* 激活步骤 */
.is-active .stepper-btn {
  color: var(--ink-1);
  font-weight: 600;
  cursor: default;
}

.is-active .stepper-btn::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: -1px;
  height: 2px;
  background-color: var(--brand);
}

.is-active .step-num {
  background-color: var(--brand);
  color: var(--brand-on);
}

/* 已完成步骤 */
.is-completed .stepper-btn {
  color: var(--ink-2);
}

.is-completed .stepper-btn:hover {
  color: var(--brand);
}

.is-completed .step-num {
  background-color: var(--surface-subtle);
  border: 1px solid var(--line-strong);
}

/* 未到达步骤 */
.is-pending .stepper-btn {
  color: var(--ink-4);
  cursor: not-allowed;
}

@media (max-width: 639.98px) {
  .stepper-desktop {
    display: none;
  }

  .stepper-mobile {
    display: block;
  }
}
</style>
