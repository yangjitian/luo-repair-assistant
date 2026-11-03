<script setup lang="ts">
import AppIcon from './AppIcon.vue'

withDefaults(
  defineProps<{
    modelValue?: string | number
    id?: string
    invalid?: boolean
    disabled?: boolean
    placeholder?: string
    describedBy?: string
    options: Array<{
      label: string
      value: string | number
      disabled?: boolean
    }>
  }>(),
  {
    modelValue: '',
    id: undefined,
    invalid: false,
    disabled: false,
    placeholder: undefined,
    describedBy: undefined,
  },
)

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
  (e: 'change', event: Event): void
  (e: 'blur', event: FocusEvent): void
}>()

function onChange(event: Event) {
  const target = event.target as HTMLSelectElement
  emit('update:modelValue', target.value)
  emit('change', event)
}
</script>

<template>
  <div class="app-select-wrapper" :class="{ 'is-disabled': disabled }">
    <select
      :id="id"
      :value="modelValue"
      :disabled="disabled"
      :aria-invalid="invalid ? 'true' : undefined"
      :aria-describedby="describedBy"
      class="app-select"
      :class="{ 'is-invalid': invalid, 'is-placeholder': !modelValue && placeholder }"
      @change="onChange"
      @blur="emit('blur', $event)"
    >
      <option v-if="placeholder" value="" disabled :selected="!modelValue">
        {{ placeholder }}
      </option>
      <option
        v-for="opt in options"
        :key="opt.value"
        :value="opt.value"
        :disabled="opt.disabled"
      >
        {{ opt.label }}
      </option>
    </select>
    <span class="chevron-icon" aria-hidden="true">
      <AppIcon name="chevron-down" :size="16" />
    </span>
  </div>
</template>

<style scoped>
.app-select-wrapper {
  position: relative;
  display: block;
  width: 100%;
}

.app-select {
  display: block;
  width: 100%;
  height: 44px;
  padding: 0 36px 0 14px;
  font-family: inherit;
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-1);
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  outline: none;
  cursor: pointer;
  appearance: none;
  -webkit-appearance: none;
  -moz-appearance: none;
  transition:
    border-color var(--motion-fast) var(--ease-standard),
    box-shadow var(--motion-fast) var(--ease-standard),
    background-color var(--motion-fast) var(--ease-standard);
}

.app-select.is-placeholder {
  color: var(--ink-4);
}

.app-select:hover:not(:disabled):not(.is-invalid) {
  border-color: var(--line-strong);
}

.app-select:focus {
  border-color: var(--brand);
  box-shadow: 0 0 0 3px var(--brand-ring);
}

.app-select.is-invalid {
  border-color: var(--feedback-danger);
}

.app-select.is-invalid:focus {
  border-color: var(--feedback-danger);
  box-shadow: 0 0 0 3px var(--feedback-danger-bg);
}

.app-select:disabled {
  background-color: var(--surface-sunken);
  color: var(--ink-4);
  cursor: not-allowed;
}

.chevron-icon {
  position: absolute;
  right: 12px;
  top: 50%;
  transform: translateY(-50%);
  pointer-events: none;
  color: var(--ink-3);
  display: inline-flex;
  align-items: center;
}
</style>
