<script setup lang="ts">
import { computed } from 'vue'
import AppBadge from '@/components/base/AppBadge.vue'
import { diffUtcDays, START_DATE_SOURCE_LABELS } from '@/config/verify'

const props = defineProps<{
  startDate: string | null
  startSource: string | null
  expiryDate: string | null
  reportDate: string
}>()

const sourceLabel = computed(() => {
  if (!props.startSource) return ''
  return (START_DATE_SOURCE_LABELS as Record<string, string>)[props.startSource] ?? props.startSource
})

const timelineStatus = computed(() => {
  if (!props.expiryDate) {
    return {
      tone: 'unknown',
      badgeText: '日期不足',
      remainingText: '无法计算',
    }
  }

  const diff = diffUtcDays(props.expiryDate, props.reportDate)
  if (diff < 0) {
    return {
      tone: 'expired',
      badgeText: '已过期',
      remainingText: `超期 ${Math.abs(diff)} 天`,
    }
  }

  if (diff <= 30) {
    return {
      tone: 'expiring',
      badgeText: '30 天内到期',
      remainingText: `剩 ${diff} 天`,
    }
  }

  return {
    tone: 'active',
    badgeText: '保修中',
    remainingText: `剩 ${diff} 天`,
  }
})
</script>

<template>
  <div class="timeline-root">
    <dl class="timeline-dl">
      <div class="timeline-row">
        <dt class="timeline-dt">保修起算日</dt>
        <dd class="timeline-dd">
          <template v-if="startDate">
            <span class="tnum">{{ startDate }}</span>
            <span v-if="sourceLabel" class="source-hint">（{{ sourceLabel }}）</span>
          </template>
          <span v-else>—</span>
        </dd>
      </div>

      <div class="timeline-row">
        <dt class="timeline-dt">保修到期日</dt>
        <dd class="timeline-dd tnum">{{ expiryDate || '—' }}</dd>
      </div>

      <div class="timeline-row">
        <dt class="timeline-dt">故障申报日</dt>
        <dd class="timeline-dd tnum">{{ reportDate }}</dd>
      </div>

      <div class="timeline-row">
        <dt class="timeline-dt">剩余时间</dt>
        <dd class="timeline-dd status-cell">
          <AppBadge kind="status" :tone="timelineStatus.tone">
            {{ timelineStatus.badgeText }}
          </AppBadge>
          <span class="remaining-text tnum">{{ timelineStatus.remainingText }}</span>
        </dd>
      </div>
    </dl>
  </div>
</template>

<style scoped>
.timeline-root {
  width: 100%;
}

.timeline-dl {
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
}

.timeline-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 0;
  border-bottom: 1px solid var(--line);
  font-size: var(--text-ui);
}

.timeline-row:last-child {
  border-bottom: none;
}

.timeline-dt {
  color: var(--ink-3);
  font-weight: 400;
}

.timeline-dd {
  margin: 0;
  color: var(--ink-1);
  display: flex;
  align-items: center;
  gap: 8px;
}

.source-hint {
  font-size: var(--text-caption);
  color: var(--ink-3);
}

.status-cell {
  display: flex;
  align-items: center;
  gap: 8px;
}

.remaining-text {
  font-size: var(--text-ui);
  color: var(--ink-2);
}


@media (max-width: 639.98px) {
  .timeline-row {
    flex-direction: column;
    align-items: flex-start;
    gap: 4px;
    padding: 10px 0;
  }

  .timeline-dd {
    width: 100%;
    justify-content: flex-end;
  }
}
</style>
