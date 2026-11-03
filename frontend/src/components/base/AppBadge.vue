<script setup lang="ts">
withDefaults(
  defineProps<{
    kind: 'verdict' | 'status' | 'source' | 'neutral'
    tone: string
    dot?: boolean
  }>(),
  {
    dot: false,
  },
)
</script>

<template>
  <span class="app-badge" :class="[`kind-${kind}`, `tone-${tone.toLowerCase()}`]">
    <span v-if="dot" class="badge-dot" aria-hidden="true" />
    <span class="badge-text">
      <slot />
    </span>
  </span>
</template>

<style scoped>
.app-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 22px;
  padding: 0 8px;
  font-size: var(--text-caption);
  line-height: 1;
  font-weight: 500;
  border-radius: var(--radius-pill);
  border: 1px solid transparent;
  white-space: nowrap;
  user-select: none;
  font-variant-numeric: tabular-nums;
}

.badge-dot {
  width: 6px;
  height: 6px;
  border-radius: var(--radius-pill);
  background-color: currentColor;
  flex-shrink: 0;
}

/* 结论 (Verdict L1–L6) */
.kind-verdict.tone-l1 {
  color: var(--verdict-l1-fg);
  background-color: var(--verdict-l1-bg);
  border-color: var(--verdict-l1-border);
}
.kind-verdict.tone-l2 {
  color: var(--verdict-l2-fg);
  background-color: var(--verdict-l2-bg);
  border-color: var(--verdict-l2-border);
}
.kind-verdict.tone-l3 {
  color: var(--verdict-l3-fg);
  background-color: var(--verdict-l3-bg);
  border-color: var(--verdict-l3-border);
}
.kind-verdict.tone-l4 {
  color: var(--verdict-l4-fg);
  background-color: var(--verdict-l4-bg);
  border-color: var(--verdict-l4-border);
}
.kind-verdict.tone-l5 {
  color: var(--verdict-l5-fg);
  background-color: var(--verdict-l5-bg);
  border-color: var(--verdict-l5-border);
}
.kind-verdict.tone-l6 {
  color: var(--verdict-l6-fg);
  background-color: var(--verdict-l6-bg);
  border-color: var(--verdict-l6-border);
}

/* 生命周期 (Status) */
.kind-status.tone-active {
  color: var(--status-active-fg);
  background-color: var(--status-active-bg);
}
.kind-status.tone-expiring {
  color: var(--status-expiring-fg);
  background-color: var(--status-expiring-bg);
}
.kind-status.tone-expired {
  color: var(--status-expired-fg);
  background-color: var(--status-expired-bg);
}
.kind-status.tone-unknown {
  color: var(--status-unknown-fg);
  background-color: var(--status-unknown-bg);
}

/* 来源 (Source) */
.kind-source.tone-rule {
  color: var(--source-rule-fg);
  background-color: var(--source-rule-bg);
}
.kind-source.tone-user {
  color: var(--source-user-fg);
  background-color: var(--source-user-bg);
}

/* 中性 (Neutral) */
.kind-neutral {
  color: var(--ink-2);
  background-color: var(--surface-sunken);
  border-color: var(--line);
}
</style>
