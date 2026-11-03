<script setup lang="ts">
import { computed } from 'vue'
import AppIcon from '@/components/base/AppIcon.vue'
import { PUBLISH_CHECK_ITEMS } from '@/config/rule'

const props = defineProps<{
  sourceUrl?: string
}>()

const isUrlValid = computed(() => {
  const url = (props.sourceUrl || '').trim()
  return Boolean(url && (url.startsWith('http://') || url.startsWith('https://')))
})
</script>

<template>
  <div class="publish-checklist-root">
    <div class="checklist-header">
      <h3 class="checklist-title">发布校验</h3>
      <p class="checklist-subtitle">发布时会执行以下三项检查，任一项不通过则无法发布。</p>
    </div>

    <ul class="checklist-items">
      <!-- 1. 政策来源链接 -->
      <li class="check-item" :class="{ 'is-passed': isUrlValid }">
        <div class="item-left">
          <span class="icon-box" aria-hidden="true">
            <AppIcon v-if="isUrlValid" name="check" :size="16" />
            <AppIcon v-else name="close" :size="16" />
          </span>
          <span class="item-text">{{ PUBLISH_CHECK_ITEMS[0].text }}</span>
        </div>
        <span class="item-status">
          {{ isUrlValid ? '通过' : '未通过' }}
        </span>
      </li>

      <!-- 2. 上一版本收口 -->
      <li class="check-item is-server">
        <div class="item-left">
          <span class="icon-box" aria-hidden="true">
            <AppIcon name="info" :size="16" />
          </span>
          <span class="item-text">{{ PUBLISH_CHECK_ITEMS[1].text }}</span>
        </div>
        <span class="item-status server-note">发布时由服务端校验</span>
      </li>

      <!-- 3. 生效区间重叠 -->
      <li class="check-item is-server">
        <div class="item-left">
          <span class="icon-box" aria-hidden="true">
            <AppIcon name="info" :size="16" />
          </span>
          <span class="item-text">{{ PUBLISH_CHECK_ITEMS[2].text }}</span>
        </div>
        <span class="item-status server-note">发布时由服务端校验</span>
      </li>
    </ul>
  </div>
</template>

<style scoped>
.publish-checklist-root {
  width: 100%;
  padding: 20px;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
}

.checklist-header {
  margin-bottom: 16px;
}

.checklist-title {
  margin: 0 0 6px 0;
  font-size: var(--text-title);
  font-weight: 600;
  color: var(--ink-1);
}

.checklist-subtitle {
  margin: 0;
  font-size: var(--text-sm);
  color: var(--ink-3);
}

.checklist-items {
  list-style: none;
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.check-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 12px 14px;
  background-color: var(--surface-subtle);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  font-size: var(--text-ui);
  color: var(--ink-3);
}

.item-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.icon-box {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  color: var(--ink-3);
  flex-shrink: 0;
}

.item-text {
  color: var(--ink-2);
}

.item-status {
  font-size: var(--text-sm);
  font-weight: 500;
  color: var(--ink-3);
  white-space: nowrap;
  flex-shrink: 0;
}

/* 通过态高亮（中性 ink-1，不上色） */
.check-item.is-passed {
  color: var(--ink-1);
}

.check-item.is-passed .icon-box {
  color: var(--ink-1);
}

.check-item.is-passed .item-text {
  color: var(--ink-1);
  font-weight: 500;
}

.check-item.is-passed .item-status {
  color: var(--ink-1);
  font-weight: 600;
}

.server-note {
  font-size: var(--text-caption);
  color: var(--ink-3);
}

@media (max-width: 639.98px) {
  .check-item {
    flex-direction: column;
    align-items: flex-start;
    gap: 8px;
  }

  .item-status {
    align-self: flex-end;
  }
}
</style>
