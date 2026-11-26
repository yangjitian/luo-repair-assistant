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
  padding: 52px 24px;
  background-color: var(--c-surface);
  border: 1px solid var(--c-line);
  border-radius: var(--radius-md);
  font-family: inherit;
}

.state-icon {
  margin-bottom: 10px;
  width: 52px;
  height: 52px;
  border-radius: 15px;
  background-color: var(--c-sunken);
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: var(--c-ink-3);
}

.default-icon.empty {
  color: var(--ink-3);
}

.default-icon.error {
  color: var(--c-danger);
}

.state-content {
  max-width: 440px;
}

.state-title {
  font-size: var(--text-title);
  line-height: 1.4;
  font-weight: 700;
  color: var(--ink-1);
}

.state-description {
  margin-top: 6px;
  font-size: var(--text-ui);
  line-height: 1.7;
  color: var(--ink-3);
}

.state-action {
  margin-top: 16px;
  display: inline-flex;
  align-items: center;
  gap: 8px;
}
</style>
