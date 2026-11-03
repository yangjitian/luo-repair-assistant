<script setup lang="ts">
withDefaults(
  defineProps<{
    modelValue?: string
    id?: string
    invalid?: boolean
    disabled?: boolean
    placeholder?: string
    maxlength?: number
    rows?: number
    describedBy?: string
  }>(),
  {
    modelValue: '',
    id: undefined,
    invalid: false,
    disabled: false,
    placeholder: undefined,
    maxlength: undefined,
    rows: 4,
    describedBy: undefined,
  },
)

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
  (e: 'blur', event: FocusEvent): void
  (e: 'focus', event: FocusEvent): void
}>()

function onInput(event: Event) {
  const target = event.target as HTMLTextAreaElement
  emit('update:modelValue', target.value)
}
</script>

<template>
  <textarea
    :id="id"
    :rows="rows"
    :value="modelValue"
    :disabled="disabled"
    :placeholder="placeholder"
    :maxlength="maxlength"
    :aria-invalid="invalid ? 'true' : undefined"
    :aria-describedby="describedBy"
    class="app-textarea"
    :class="{ 'is-invalid': invalid }"
    @input="onInput"
    @blur="emit('blur', $event)"
    @focus="emit('focus', $event)"
  />
</template>

<style scoped>
.app-textarea {
  display: block;
  width: 100%;
  min-height: 96px;
  padding: 10px 14px;
  font-family: inherit;
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-1);
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  outline: none;
  resize: vertical;
  transition:
    border-color var(--motion-fast) var(--ease-standard),
    box-shadow var(--motion-fast) var(--ease-standard),
    background-color var(--motion-fast) var(--ease-standard);
}

.app-textarea::placeholder {
  color: var(--ink-4);
}

.app-textarea:hover:not(:disabled):not(.is-invalid) {
  border-color: var(--line-strong);
}

.app-textarea:focus {
  border-color: var(--brand);
  box-shadow: 0 0 0 3px var(--brand-ring);
}

.app-textarea.is-invalid {
  border-color: var(--feedback-danger);
}

.app-textarea.is-invalid:focus {
  border-color: var(--feedback-danger);
  box-shadow: 0 0 0 3px var(--feedback-danger-bg);
}

.app-textarea:disabled {
  background-color: var(--surface-sunken);
  color: var(--ink-4);
  cursor: not-allowed;
}
</style>
