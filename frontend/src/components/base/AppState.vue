<script setup lang="ts">
import AppIcon from './AppIcon.vue'

withDefaults(
  defineProps<{
    variant: 'empty' | 'error'
    title: string
    description?: string
  }>(),
  {
    description: undefined,
  },
)
</script>

<template>
  <div class="app-state" :class="`variant-${variant}`" :role="variant === 'error' ? 'alert' : 'status'">
    <div class="state-icon" aria-hidden="true">
      <slot name="icon">
        <AppIcon v-if="variant === 'error'" name="alert" :size="32" class="default-icon error" />
        <AppIcon v-else name="info" :size="32" class="default-icon empty" />
      </slot>
    </div>

    <div class="state-content">
      <h3 class="state-title">{{ title }}</h3>
      <p v-if="description" class="state-description">{{ description }}</p>
    </div>

    <div v-if="$slots.action" class="state-action">
      <slot name="action" />
    </div>
  </div>
</template>

<style scoped>
.app-state {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  text-align: center;
  padding: 48px 24px;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  font-family: inherit;
}

.state-icon {
  margin-bottom: 16px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
}

.default-icon.empty {
  color: var(--ink-4);
}

.default-icon.error {
  color: var(--feedback-danger);
}

.state-content {
  max-width: 440px;
}

.state-title {
  font-size: var(--text-title);
  line-height: var(--leading-title);
  font-weight: 600;
  color: var(--ink-1);
}

.state-description {
  margin-top: 8px;
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-3);
}

.state-action {
  margin-top: 20px;
  display: inline-flex;
  align-items: center;
  gap: 12px;
}
</style>
