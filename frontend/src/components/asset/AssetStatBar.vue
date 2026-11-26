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
    <div class="stat-item">
      <dt class="stat-label">正常服役</dt>
      <dd class="stat-value tnum">{{ stats?.normal ?? 0 }}</dd>
    </div>
    <div class="stat-item">
      <dt class="stat-label">故障待修</dt>
      <dd class="stat-value tnum">{{ stats?.faulty ?? 0 }}</dd>
    </div>
    <div class="stat-item">
      <dt class="stat-label">咨询中</dt>
      <dd class="stat-value tnum">{{ stats?.inquiring ?? 0 }}</dd>
    </div>
  </dl>
</template>

<style scoped>
.asset-stat-bar {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 12px;
  margin: 0;
  padding: 0;
  border: none;
}

.stat-item {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 15px 17px;
  background: var(--c-surface);
  border: 1px solid var(--c-line);
  border-radius: var(--radius-md);
  overflow: hidden;
}

.stat-item::before {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 3px;
  background: var(--c-primary);
}

.stat-item:nth-of-type(2)::before {
  background: var(--c-success);
}
.stat-item:nth-of-type(3)::before {
  background: var(--c-warning);
}
.stat-item:nth-of-type(4)::before {
  background: var(--c-info);
}

.stat-label {
  font-size: var(--text-caption);
  line-height: 1.5;
  color: var(--c-ink-3);
}

.stat-value {
  margin: 0;
  font-family: var(--f-serif);
  font-size: 27px;
  line-height: 1.2;
  font-weight: 700;
  color: var(--c-ink);
}

.stat-divider {
  display: none;
}

@media (max-width: 959px) {
  .asset-stat-bar {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}

@media (max-width: 639px) {
  .asset-stat-bar {
    gap: 8px;
  }

  .stat-item {
    padding: 12px 14px;
  }

  .stat-value {
    font-size: 22px;
  }
}
</style>
