<script setup lang="ts">
import { onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import AppLayout from '@/components/AppLayout.vue'
import AppButton from '@/components/base/AppButton.vue'
import AppSelect from '@/components/base/AppSelect.vue'
import AppBadge from '@/components/base/AppBadge.vue'
import AppPagination from '@/components/base/AppPagination.vue'
import AppSkeleton from '@/components/base/AppSkeleton.vue'
import AppState from '@/components/base/AppState.vue'
import { ignoreUnmatchedQueueItem, pageUnmatchedQueue } from '@/api/admin'
import type { UnmatchedQueueVO } from '@/api/types'
import { useToast } from '@/composables/useToast'

const toast = useToast()

const loading = ref(true)
const records = ref<UnmatchedQueueVO[]>([])
const total = ref(0)
const statusFilter = ref('PENDING')
const page = ref(1)
const size = 20

async function fetchQueue() {
  loading.value = true
  try {
    const res = await pageUnmatchedQueue(statusFilter.value, page.value, size)
    records.value = res.records || []
    total.value = res.total || 0
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '加载未命中队列失败')
  } finally {
    loading.value = false
  }
}

function handleStatusChange() {
  page.value = 1
  fetchQueue()
}

function handlePageChange(p: number) {
  page.value = p
  fetchQueue()
}

async function handleIgnore(row: UnmatchedQueueVO) {
  try {
    await ignoreUnmatchedQueueItem(row.id)
    toast.success(`已忽略 ${row.rawModel}`)
    await fetchQueue()
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '忽略操作失败')
  }
}

function statusBadgeTone(st: string): string {
  if (st === 'ADDED') return 'success'
  if (st === 'IGNORED') return 'neutral'
  return 'warning'
}

function statusLabel(st: string): string {
  if (st === 'ADDED') return '已建档'
  if (st === 'IGNORED') return '已忽略'
  return '待处理'
}

onMounted(fetchQueue)
</script>

<template>
  <AppLayout>
    <div class="admin-page">
      <header class="admin-header">
        <div>
          <h1 class="admin-title">未命中机型队列</h1>
          <p class="admin-subtitle">自动捕获用户端未能命中本地库的冷门/新发机型，按查询热度降序汇总，支持一键建档反哺知识库。</p>
        </div>
        <div class="admin-actions">
          <AppButton variant="secondary" @click="fetchQueue">刷新队列</AppButton>
        </div>
      </header>

      <section class="admin-card admin-filter-bar">
        <div class="admin-filter-item">
          <AppSelect
            v-model="statusFilter"
            :options="[
              { label: '待处理 (PENDING)', value: 'PENDING' },
              { label: '已建档 (ADDED)', value: 'ADDED' },
              { label: '已忽略 (IGNORED)', value: 'IGNORED' },
              { label: '全部状态', value: 'ALL' },
            ]"
            @change="handleStatusChange"
          />
        </div>
      </section>

      <section class="admin-card">
        <AppSkeleton v-if="loading" variant="row" :count="6" />
        <AppState v-else-if="records.length === 0" variant="empty" title="当前筛选下暂无未命中机型" />
        <div v-else class="admin-table-wrap">
          <table class="admin-table">
            <thead>
              <tr>
                <th>原始输入品牌</th>
                <th>原始输入型号</th>
                <th>归一化聚合键</th>
                <th>累计未命中次数</th>
                <th>最近查询时间</th>
                <th>状态</th>
                <th>关联建档 ID</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="row in records" :key="row.id">
                <td>{{ row.rawBrand || '—' }}</td>
                <td><strong>{{ row.rawModel }}</strong></td>
                <td class="tnum muted-text">{{ row.normalizedKey }}</td>
                <td class="tnum"><strong>{{ row.hitCount }}</strong></td>
                <td class="tnum">{{ row.lastQueriedAt }}</td>
                <td>
                  <AppBadge kind="status" :tone="statusBadgeTone(row.status)">
                    {{ statusLabel(row.status) }}
                  </AppBadge>
                </td>
                <td class="tnum">
                  <RouterLink
                    v-if="row.linkedModelId"
                    :to="`/admin/models/${encodeURIComponent(row.linkedModelId)}`"
                    class="op-link"
                  >
                    {{ row.linkedModelId }}
                  </RouterLink>
                  <span v-else class="muted-text">—</span>
                </td>
                <td>
                  <div class="row-ops">
                    <RouterLink
                      v-if="row.status !== 'ADDED'"
                      :to="{
                        path: '/admin/models/new',
                        query: {
                          brand: row.rawBrand || '',
                          modelName: row.rawModel,
                          queueId: String(row.id),
                        },
                      }"
                      class="op-link"
                    >
                      一键建档 →
                    </RouterLink>
                    <button
                      v-if="row.status === 'PENDING'"
                      type="button"
                      class="op-link op-link-muted"
                      @click="handleIgnore(row)"
                    >
                      忽略
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div v-if="total > size" style="margin-top: 16px">
          <AppPagination :page="page" :page-size="size" :total="total" @update:page="handlePageChange" />
        </div>
      </section>
    </div>
  </AppLayout>
</template>

<style scoped>
@import '@/styles/admin.css';

.muted-text {
  font-size: 12px;
  color: var(--c-ink-3);
}
</style>
