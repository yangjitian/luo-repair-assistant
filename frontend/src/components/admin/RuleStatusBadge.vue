<script setup lang="ts">
import { computed } from 'vue'
import { RULE_STATUS_LABELS, type RuleStatus } from '@/config/rule'

const props = defineProps<{
  status?: RuleStatus
  isPublished?: boolean
  publishedAt?: string | null
}>()

const resolvedStatus = computed<RuleStatus>(() => {
  if (props.status) return props.status
  if (props.isPublished) return 'PUBLISHED'
  if (props.publishedAt) return 'WITHDRAWN'
  return 'DRAFT'
})

const label = computed(() => RULE_STATUS_LABELS[resolvedStatus.value])
</script>

<template>
  <span class="status-badge" :class="`is-${resolvedStatus.toLowerCase()}`">
    <span class="status-dot" aria-hidden="true" />
    <span class="status-text">{{ label }}</span>
  </span>
</template>

<style scoped>
.status-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 22px;
  padding: 0 8px;
  background-color: var(--surface-subtle);
  border: 1px solid var(--line);
  border-radius: var(--radius-pill);
  font-size: var(--text-caption);
  line-height: 1;
  color: var(--ink-2);
  user-select: none;
  white-space: nowrap;
}

.status-dot {
  width: 6px;
  height: 6px;
  border-radius: var(--radius-pill);
  background-color: var(--ink-4);
  flex-shrink: 0;
}

.is-published .status-dot {
  background-color: var(--ink-2);
}

.is-draft .status-dot {
  background-color: var(--ink-4);
}

.is-withdrawn .status-dot {
  background-color: var(--line-strong);
}
</style>
