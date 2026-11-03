<script setup lang="ts">
import type { AssetStatsVO } from '@/api/types'

defineProps<{
  stats: AssetStatsVO | null
  loading?: boolean
}>()
</script>

<template>
  <dl class="asset-stat-bar">
    <div class="stat-item">
      <dt class="stat-label">全部档案</dt>
      <dd class="stat-value tnum">{{ stats?.total ?? 0 }}</dd>
    </div>
    <div class="stat-divider" aria-hidden="true" />
    <div class="stat-item">
      <dt class="stat-label">正常服役</dt>
      <dd class="stat-value tnum">{{ stats?.normal ?? 0 }}</dd>
    </div>
    <div class="stat-divider" aria-hidden="true" />
    <div class="stat-item">
      <dt class="stat-label">故障待修</dt>
      <dd class="stat-value tnum">{{ stats?.faulty ?? 0 }}</dd>
    </div>
    <div class="stat-divider" aria-hidden="true" />
    <div class="stat-item">
      <dt class="stat-label">咨询中</dt>
      <dd class="stat-value tnum">{{ stats?.inquiring ?? 0 }}</dd>
    </div>
  </dl>
</template>

<style scoped>
.asset-stat-bar {
  display: flex;
  align-items: center;
  margin: 0;
  padding: 16px 0;
  border-top: 1px solid var(--line);
  border-bottom: 1px solid var(--line);
}

.stat-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.stat-label {
  font-size: var(--text-caption);
  line-height: var(--leading-caption);
  color: var(--ink-3);
}

.stat-value {
  margin: 0;
  font-size: var(--text-h2);
  line-height: var(--leading-h2);
  font-weight: 600;
  color: var(--ink-1);
}

.stat-divider {
  width: 1px;
  height: 36px;
  background-color: var(--line);
  margin: 0 24px;
}

@media (max-width: 639px) {
  .asset-stat-bar {
    display: grid;
    grid-template-columns: 1fr 1fr;
    gap: 16px;
    padding: 12px 0;
  }
  .stat-divider {
    display: none;
  }
  .stat-value {
    font-size: var(--text-title);
    line-height: var(--leading-title);
  }
}
</style>
