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
  gap: 5px;
  height: 21px;
  padding: 0 8px;
  font-size: var(--text-caption);
  line-height: 1;
  font-weight: 700;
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

/* 结论 (Verdict L1–L6 & Tiers) */
.kind-verdict.tone-tier1,
.kind-verdict.tone-l6 {
  color: #15803d;
  background-color: #f0fdf4;
  border-color: #bbf7d0;
}
.kind-verdict.tone-tier2 {
  color: #0369a1;
  background-color: #f0f9ff;
  border-color: #bae6fd;
}
.kind-verdict.tone-tier3,
.kind-verdict.tone-l4 {
  color: #c2410c;
  background-color: #fff7ed;
  border-color: #fed7aa;
}
.kind-verdict.tone-tier0,
.kind-verdict.tone-l1 {
  color: #6b7280;
  background-color: #f3f4f6;
  border-color: #e5e7eb;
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
.kind-verdict.tone-l5 {
  color: var(--verdict-l5-fg);
  background-color: var(--verdict-l5-bg);
  border-color: var(--verdict-l5-border);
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
