<script setup lang="ts">
import { computed, ref } from 'vue'
import AppIcon from './AppIcon.vue'

const props = withDefaults(
  defineProps<{
    modelValue?: string | number
    id?: string
    size?: 'md' | 'lg'
    invalid?: boolean
    disabled?: boolean
    placeholder?: string
    autocomplete?: string
    inputmode?:
      | 'text'
      | 'decimal'
      | 'numeric'
      | 'tel'
      | 'search'
      | 'email'
      | 'url'
    maxlength?: number
    type?: string
    describedBy?: string
    passwordToggle?: boolean
  }>(),
  {
    modelValue: '',
    id: undefined,
    size: 'md',
    invalid: false,
    disabled: false,
    placeholder: undefined,
    autocomplete: undefined,
    inputmode: undefined,
    maxlength: undefined,
    type: 'text',
    describedBy: undefined,
    passwordToggle: false,
  },
)

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
  (e: 'blur', event: FocusEvent): void
  (e: 'focus', event: FocusEvent): void
}>()

const revealed = ref(false)
const canTogglePassword = computed(() => props.type === 'password' && props.passwordToggle)
const effectiveType = computed(() =>
  canTogglePassword.value && revealed.value ? 'text' : props.type,
)

function onInput(event: Event) {
  const target = event.target as HTMLInputElement
  emit('update:modelValue', target.value)
}
</script>

<template>
  <div class="input-wrap" :class="[`size-${size}`, { 'has-toggle': canTogglePassword }]">
    <input
      :id="id"
      :type="effectiveType"
      :value="modelValue"
      :disabled="disabled"
      :placeholder="placeholder"
      :autocomplete="autocomplete"
      :inputmode="inputmode"
      :maxlength="maxlength"
      :aria-invalid="invalid ? 'true' : undefined"
      :aria-describedby="describedBy"
      class="app-input"
      :class="{ 'is-invalid': invalid }"
      @input="onInput"
      @blur="emit('blur', $event)"
      @focus="emit('focus', $event)"
    />
    <button
      v-if="canTogglePassword"
      type="button"
      class="pwd-toggle"
      :disabled="disabled"
      :aria-label="revealed ? '隐藏密码' : '显示密码'"
      :aria-pressed="revealed"
      @click="revealed = !revealed"
    >
      <AppIcon :name="revealed ? 'eye-off' : 'eye'" :size="16" />
    </button>
  </div>
</template>

<style scoped>
.input-wrap {
  position: relative;
  width: 100%;
  display: flex;
  align-items: center;
}

.app-input {
  display: block;
  width: 100%;
  height: 36px;
  padding: 0 11px;
  font-family: inherit;
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-1);
  background-color: var(--c-surface);
  border: 1px solid var(--c-line-2);
  border-radius: var(--radius-sm);
  outline: none;
  transition:
    border-color var(--motion-fast) var(--ease-standard),
    box-shadow var(--motion-fast) var(--ease-standard),
    background-color var(--motion-fast) var(--ease-standard);
}

.size-lg .app-input {
  height: 42px;
  padding: 0 13px;
  font-size: 14px;
  border-radius: 9px;
}

.has-toggle .app-input {
  padding-right: 40px;
}

.app-input::placeholder {
  color: var(--ink-4);
}

.app-input:hover:not(:disabled):not(.is-invalid) {
  border-color: #b5ab99;
}

.app-input:focus {
  border-color: var(--c-primary);
  box-shadow: 0 0 0 3px var(--c-primary-ring);
}

.app-input.is-invalid {
  border-color: var(--c-danger);
}

.app-input.is-invalid:focus {
  border-color: var(--c-danger);
  box-shadow: 0 0 0 3px var(--c-danger-soft);
}

.app-input:disabled {
  background-color: var(--c-sunken);
  color: var(--ink-4);
  cursor: not-allowed;
}

.pwd-toggle {
  position: absolute;
  right: 7px;
  top: 50%;
  transform: translateY(-50%);
  width: 28px;
  height: 28px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: transparent;
  border: none;
  border-radius: 6px;
  color: var(--c-ink-3);
  transition:
    color var(--e-fast) var(--e-ease),
    background-color var(--e-fast) var(--e-ease);
}

.pwd-toggle:hover:not(:disabled) {
  color: var(--c-ink);
  background-color: var(--c-surface-2);
}
</style>
