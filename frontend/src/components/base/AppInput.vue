<script setup lang="ts">
withDefaults(
  defineProps<{
    modelValue?: string | number
    id?: string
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
  }>(),
  {
    modelValue: '',
    id: undefined,
    invalid: false,
    disabled: false,
    placeholder: undefined,
    autocomplete: undefined,
    inputmode: undefined,
    maxlength: undefined,
    type: 'text',
    describedBy: undefined,
  },
)

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
  (e: 'blur', event: FocusEvent): void
  (e: 'focus', event: FocusEvent): void
}>()

function onInput(event: Event) {
  const target = event.target as HTMLInputElement
  emit('update:modelValue', target.value)
}
</script>

<template>
  <input
    :id="id"
    :type="type"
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
</template>

<style scoped>
.app-input {
  display: block;
  width: 100%;
  height: 44px;
  padding: 0 14px;
  font-family: inherit;
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-1);
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  outline: none;
  transition:
    border-color var(--motion-fast) var(--ease-standard),
    box-shadow var(--motion-fast) var(--ease-standard),
    background-color var(--motion-fast) var(--ease-standard);
}

.app-input::placeholder {
  color: var(--ink-4);
}

.app-input:hover:not(:disabled):not(.is-invalid) {
  border-color: var(--line-strong);
}

.app-input:focus {
  border-color: var(--brand);
  box-shadow: 0 0 0 3px var(--brand-ring);
}

.app-input.is-invalid {
  border-color: var(--feedback-danger);
}

.app-input.is-invalid:focus {
  border-color: var(--feedback-danger);
  box-shadow: 0 0 0 3px var(--feedback-danger-bg);
}

.app-input:disabled {
  background-color: var(--surface-sunken);
  color: var(--ink-4);
  cursor: not-allowed;
}
</style>
