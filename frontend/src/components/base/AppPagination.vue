<script setup lang="ts">
import { computed } from 'vue'
import AppButton from './AppButton.vue'
import AppIcon from './AppIcon.vue'

const props = defineProps<{
  page: number
  pageSize: number
  total: number
}>()

const emit = defineEmits<{
  (e: 'update:page', page: number): void
}>()

const totalPages = computed(() => Math.max(1, Math.ceil(props.total / props.pageSize)))

const pageWindow = computed(() => {
  const total = totalPages.value
  const current = props.page

  if (total <= 5) {
    return Array.from({ length: total }, (_, i) => i + 1)
  }

  let start = current - 2
  let end = current + 2

  if (start < 1) {
    start = 1
    end = 5
  } else if (end > total) {
    end = total
    start = total - 4
  }

  const pages: number[] = []
  for (let i = start; i <= end; i++) {
    pages.push(i)
  }
  return pages
})

function goTo(p: number) {
  if (p < 1 || p > totalPages.value || p === props.page) return
  emit('update:page', p)
}
</script>

<template>
  <nav class="app-pagination" aria-label="分页导航">
    <div class="pagination-info tnum">
      共 {{ total }} 条 · 第 {{ page }} / {{ totalPages }} 页
    </div>

    <div class="pagination-controls">
      <AppButton
        variant="secondary"
        size="sm"
        icon-only
        :disabled="page <= 1"
        aria-label="上一页"
        @click="goTo(page - 1)"
      >
        <AppIcon name="chevron-left" :size="16" />
      </AppButton>

      <div class="page-numbers">
        <button
          v-for="p in pageWindow"
          :key="p"
          type="button"
          class="page-number tnum"
          :class="{ 'is-current': p === page }"
          :aria-current="p === page ? 'page' : undefined"
          @click="goTo(p)"
        >
          {{ p }}
        </button>
      </div>

      <AppButton
        variant="secondary"
        size="sm"
        icon-only
        :disabled="page >= totalPages"
        aria-label="下一页"
        @click="goTo(page + 1)"
      >
        <AppIcon name="chevron-right" :size="16" />
      </AppButton>
    </div>
  </nav>
</template>

<style scoped>
.app-pagination {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
  padding: 12px 0;
  font-family: inherit;
  font-size: var(--text-ui);
}

.pagination-info {
  font-size: var(--text-sm);
  line-height: var(--leading-sm);
  color: var(--ink-3);
}

.pagination-controls {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.page-numbers {
  display: inline-flex;
  align-items: center;
  gap: 4px;
}

.page-number {
  min-width: 32px;
  height: 32px;
  padding: 0 6px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  font-family: inherit;
  font-size: var(--text-sm);
  font-weight: 500;
  color: var(--ink-2);
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  cursor: pointer;
  outline: none;
  transition:
    background-color var(--motion-fast) var(--ease-standard),
    border-color var(--motion-fast) var(--ease-standard),
    color var(--motion-fast) var(--ease-standard);
}

.page-number:hover:not(.is-current) {
  background-color: var(--surface-subtle);
  border-color: var(--line-strong);
}

.page-number.is-current {
  background-color: var(--brand);
  border-color: var(--brand);
  color: var(--brand-on);
  cursor: default;
}

.page-number:focus-visible {
  outline: 2px solid var(--brand);
  outline-offset: 2px;
}
</style>
