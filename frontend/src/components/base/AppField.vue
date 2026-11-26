<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    label: string
    forId: string
    required?: boolean
    optional?: boolean
    hideRequiredMark?: boolean
    hint?: string
    error?: string
  }>(),
  {
    required: false,
    optional: false,
    hideRequiredMark: false,
    hint: undefined,
    error: undefined,
  },
)

const messageId = computed(() => `${props.forId}-message`)
const hasMessage = computed(() => Boolean(props.error || props.hint))
</script>

<template>
  <div class="app-field" :class="{ 'has-error': Boolean(error) }">
    <div class="field-header">
      <label :for="forId" class="field-label">{{ label }}</label>
      <span v-if="required && !hideRequiredMark" class="field-badge required">必填</span>
      <span v-else-if="optional" class="field-badge optional">选填</span>
    </div>

    <div class="field-control">
      <slot :described-by="hasMessage ? messageId : undefined" />
    </div>

    <div
      v-if="hasMessage"
      :id="messageId"
      class="field-message"
      :class="{ error: Boolean(error) }"
      :role="error ? 'alert' : undefined"
    >
      {{ error || hint }}
    </div>
  </div>
</template>

<style scoped>
.app-field {
  display: flex;
  flex-direction: column;
  gap: 6px;
  font-family: inherit;
  font-size: var(--text-ui);
}

.field-header {
  display: flex;
  align-items: center;
  gap: 8px;
}

.field-label {
  font-size: var(--text-sm);
  font-weight: 600;
  color: var(--ink-1);
  line-height: var(--leading-sm);
}

.field-badge {
  font-size: var(--text-caption);
  line-height: 1;
  padding: 2px 5px;
  border-radius: var(--radius-xs);
  font-weight: 500;
}

.field-badge.required {
  color: var(--c-danger);
  background-color: transparent;
  padding: 0;
}

.field-badge.optional {
  color: var(--ink-3);
  background-color: var(--surface-sunken);
}

.field-control {
  width: 100%;
}

.field-message {
  font-size: var(--text-sm);
  line-height: var(--leading-sm);
  color: var(--ink-3);
}

.field-message.error {
  color: var(--feedback-danger);
}
</style>
