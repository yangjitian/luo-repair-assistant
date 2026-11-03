<script setup lang="ts">
import { computed } from 'vue'

const props = withDefaults(
  defineProps<{
    variant?: 'text' | 'block' | 'row'
    count?: number
    height?: string | number
  }>(),
  {
    variant: 'text',
    count: 1,
    height: undefined,
  },
)

const resolvedHeight = computed(() => {
  if (props.height !== undefined) {
    return typeof props.height === 'number' ? `${props.height}px` : props.height
  }
  if (props.variant === 'text') return '16px'
  if (props.variant === 'row') return '44px'
  if (props.variant === 'block') return '120px'
  return '16px'
})
</script>

<template>
  <div class="app-skeleton-group">
    <span class="sr-only">正在加载</span>
    <div
      v-for="i in count"
      :key="i"
      aria-hidden="true"
      class="app-skeleton"
      :class="`variant-${variant}`"
      :style="{ height: resolvedHeight }"
    />
  </div>
</template>

<style scoped>
.app-skeleton-group {
  display: flex;
  flex-direction: column;
  gap: 10px;
  width: 100%;
}

.app-skeleton {
  width: 100%;
  background-color: var(--surface-sunken);
  border-radius: var(--radius-sm);
}

.variant-text {
  border-radius: var(--radius-xs);
  width: 100%;
}

.app-skeleton-group > .variant-text:last-child:not(:only-child) {
  width: 60%;
}

.variant-block {
  border-radius: var(--radius-md);
}

.variant-row {
  border-radius: var(--radius-sm);
}
</style>
