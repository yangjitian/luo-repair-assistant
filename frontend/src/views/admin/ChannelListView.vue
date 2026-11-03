<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import AppLayout from '@/components/AppLayout.vue'
import AppButton from '@/components/base/AppButton.vue'
import AppInput from '@/components/base/AppInput.vue'
import AppSelect from '@/components/base/AppSelect.vue'
import AppSkeleton from '@/components/base/AppSkeleton.vue'
import AppState from '@/components/base/AppState.vue'
import AppPagination from '@/components/base/AppPagination.vue'
import AppDialog from '@/components/base/AppDialog.vue'
import AppIcon from '@/components/base/AppIcon.vue'
import ChannelEntryLinks from '@/components/admin/ChannelEntryLinks.vue'
import { pageAdminChannels, deleteAdminChannel } from '@/api/admin'
import type { AdminChannelVO } from '@/api/types'
import { CATEGORY_LABELS, CATEGORY_OPTIONS } from '@/config/category'
import { useToast } from '@/composables/useToast'

const toast = useToast()

const loading = ref(false)
const serverError = ref<string | null>(null)
const actionError = ref<string | null>(null)

const channels = ref<AdminChannelVO[]>([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = 20

// 筛选字段
const keyword = ref('')
const categoryCode = ref('')

const categoryFilterOptions = computed(() => [
  { label: '全部分类', value: '' },
  ...CATEGORY_OPTIONS,
])

const hasActiveFilter = computed(() => {
  return Boolean(keyword.value.trim() || categoryCode.value)
})

const activeFilterDescriptions = computed(() => {
  const chips: Array<{ id: string; label: string }> = []
  if (keyword.value.trim()) {
    chips.push({ id: 'keyword', label: `关键字: ${keyword.value.trim()}` })
  }
  if (categoryCode.value) {
    chips.push({
      id: 'category',
      label: `品类: ${CATEGORY_LABELS[categoryCode.value] ?? categoryCode.value}`,
    })
  }
  return chips
})

onMounted(() => {
  loadChannels()
})

async function loadChannels() {
  loading.value = true
  serverError.value = null
  actionError.value = null
  try {
    const res = await pageAdminChannels({
      page: currentPage.value,
      size: pageSize,
      keyword: keyword.value.trim() || undefined,
      categoryCode: categoryCode.value || undefined,
    })
    channels.value = res.records
    total.value = res.total
  } catch (err: unknown) {
    serverError.value = err instanceof Error ? err.message : '加载官方渠道列表失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  currentPage.value = 1
  loadChannels()
}

function handleFilterChange() {
  currentPage.value = 1
  loadChannels()
}

function handleClearFilter() {
  keyword.value = ''
  categoryCode.value = ''
  currentPage.value = 1
  loadChannels()
}

function handlePageChange(newPage: number) {
  currentPage.value = newPage
  loadChannels()
}

// 删除弹窗 (V2)
const actionTarget = ref<AdminChannelVO | null>(null)
const deleteDialogOpen = ref(false)
const deleteSubmitting = ref(false)

function openDeleteDialog(c: AdminChannelVO) {
  actionTarget.value = c
  actionError.value = null
  deleteDialogOpen.value = true
}

const deleteDialogDescription = computed(() => {
  if (!actionTarget.value) return ''
  const count = actionTarget.value.priceCount
  if (count > 0) {
    return `该渠道下的 ${count} 条保外参考价目会一并删除，不可恢复。已产生的核验记录不受影响，仍保留当时的价目快照。`
  }
  return '该渠道下暂无保外参考价目。删除后不可恢复。已产生的核验记录不受影响。'
})

async function confirmDelete() {
  if (!actionTarget.value) return
  deleteSubmitting.value = true
  actionError.value = null

  try {
    await deleteAdminChannel(actionTarget.value.id)
    toast.success('官方渠道已删除')
    deleteDialogOpen.value = false

    // 若删完当前页仅剩的 1 条且处于非首页，回退到上一页
    if (channels.value.length === 1 && currentPage.value > 1) {
      currentPage.value--
    }
    await loadChannels()
  } catch (err: unknown) {
    actionError.value = err instanceof Error ? err.message : '删除官方渠道失败，请稍后重试'
  } finally {
    deleteSubmitting.value = false
  }
}
</script>

<template>
  <AppLayout>
    <div class="channel-list-root">
      <!-- 5.1 页头 -->
      <header class="page-header">
        <div class="header-titles">
          <h1 class="page-title">官方售后渠道</h1>
          <p class="page-subtitle">
            维护各品牌的官方服务入口与保外参考价目，核验时按品牌与品类匹配。
          </p>
        </div>
        <div class="header-actions">
          <AppButton to="/admin/channels/new" variant="primary">
            <template #icon>
              <AppIcon name="plus" :size="16" />
            </template>
            新建渠道
          </AppButton>
        </div>
      </header>

      <!-- 5.2 筛选区 -->
      <section class="toolbar-section">
        <div class="filter-controls-grid">
          <div class="filter-item search-item">
            <label for="channelSearchInput" class="sr-only">搜索品牌名称</label>
            <AppInput
              id="channelSearchInput"
              v-model="keyword"
              placeholder="搜索品牌名称"
              @keydown.enter="handleSearch"
              @blur="handleSearch"
            />
          </div>
          <div class="filter-item">
            <label for="categoryFilterSelect" class="sr-only">品类筛选</label>
            <AppSelect
              id="categoryFilterSelect"
              v-model="categoryCode"
              :options="categoryFilterOptions"
              @update:model-value="handleFilterChange"
            />
          </div>
        </div>

        <!-- 激活筛选时的 Chip 条 -->
        <div v-if="hasActiveFilter" class="filter-chip-row">
          <span class="chip-prefix">已筛选：</span>
          <span
            v-for="c in activeFilterDescriptions"
            :key="c.id"
            class="chip-tag"
          >
            {{ c.label }}
          </span>
          <button type="button" class="clear-chip-btn" @click="handleClearFilter">
            清空
          </button>
        </div>
      </section>

      <!-- 失败提示汇总条 (V7) -->
      <div
        v-if="actionError"
        class="action-error-banner"
        role="alert"
        tabindex="-1"
      >
        <AppIcon name="alert" :size="18" class="alert-icon" />
        <span>{{ actionError }}</span>
      </div>

      <!-- 5.4 四种状态与表格展示 -->
      <!-- 加载态骨架屏 -->
      <div v-if="loading" class="skeleton-wrapper" aria-busy="true">
        <AppSkeleton variant="row" :count="6" />
      </div>

      <!-- 出错态 -->
      <div v-else-if="serverError" class="state-container">
        <AppState
          variant="error"
          title="渠道列表加载失败"
          :description="serverError || '请稍后重试'"
        >
          <template #action>
            <AppButton variant="secondary" @click="loadChannels">重新加载</AppButton>
          </template>
        </AppState>
      </div>

      <!-- 筛选无结果 -->
      <div v-else-if="channels.length === 0 && hasActiveFilter" class="state-container">
        <AppState
          variant="empty"
          title="没有符合条件的渠道"
          description="换个关键字，或清空筛选条件"
        >
          <template #action>
            <AppButton variant="secondary" @click="handleClearFilter">清空筛选</AppButton>
          </template>
        </AppState>
      </div>

      <!-- 空库 -->
      <div v-else-if="channels.length === 0" class="state-container">
        <AppState
          variant="empty"
          title="还没有官方售后渠道"
          description="录入品牌的官方服务入口与保外参考价目，核验时才能给出维修决策参考"
        >
          <template #action>
            <AppButton to="/admin/channels/new" variant="primary">
              <template #icon>
                <AppIcon name="plus" :size="16" />
              </template>
              新建第一个渠道
            </AppButton>
          </template>
        </AppState>
      </div>

      <!-- 5.3 数据表格 -->
      <div v-else class="table-root">
        <div class="table-container">
          <table class="channels-table">
            <thead>
              <tr>
                <th scope="col" class="th-brand sticky-col">品牌 / 品类</th>
                <th scope="col" class="th-hotline">官方热线</th>
                <th scope="col" class="th-entry">服务入口</th>
                <th scope="col" class="th-prices">价目数</th>
                <th scope="col" class="th-updated">更新时间</th>
                <th scope="col" class="th-actions">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="c in channels" :key="c.id" class="table-row">
                <!-- 首列吸附：品牌 + 品类 -->
                <td class="td-brand sticky-col">
                  <div class="brand-title">{{ c.brandName }}</div>
                  <div class="category-subtitle">
                    {{ CATEGORY_LABELS[c.categoryCode] ?? c.categoryCode }}
                  </div>
                </td>

                <!-- 官方热线 -->
                <td class="td-hotline tnum">
                  <span v-if="c.officialHotline">{{ c.officialHotline }}</span>
                  <span v-else class="empty-mark">—</span>
                </td>

                <!-- 服务入口 -->
                <td class="td-entry">
                  <ChannelEntryLinks
                    :brand-name="c.brandName"
                    :warranty-query-url="c.warrantyQueryUrl"
                    :service-map-url="c.serviceMapUrl"
                    :online-repair-url="c.onlineRepairUrl"
                  />
                </td>

                <!-- 价目数（纯数字右对齐） -->
                <td class="td-prices tnum">
                  {{ c.priceCount }}
                </td>

                <!-- 更新时间 -->
                <td class="td-updated tnum">
                  {{ c.updatedAt }}
                </td>

                <!-- 行操作（最多两个：编辑 + 删除） -->
                <td class="td-actions">
                  <div class="actions-cell">
                    <AppButton
                      variant="ghost"
                      size="sm"
                      :to="`/admin/channels/${c.id}`"
                      :disabled="deleteSubmitting"
                    >
                      编辑
                    </AppButton>
                    <AppButton
                      variant="danger"
                      size="sm"
                      :loading="deleteSubmitting && actionTarget?.id === c.id"
                      :disabled="deleteSubmitting"
                      :aria-label="`删除 ${c.brandName} · ${CATEGORY_LABELS[c.categoryCode] ?? c.categoryCode}`"
                      @click="openDeleteDialog(c)"
                    >
                      删除
                    </AppButton>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <!-- 5.6 分页 -->
        <div v-if="total > pageSize" class="pagination-footer">
          <AppPagination
            :page="currentPage"
            :page-size="pageSize"
            :total="total"
            @update:page="handlePageChange"
          />
        </div>
      </div>

      <!-- 5.5 删除弹窗 -->
      <AppDialog
        v-model:open="deleteDialogOpen"
        :title="`删除「${actionTarget?.brandName} · ${CATEGORY_LABELS[actionTarget?.categoryCode ?? ''] ?? actionTarget?.categoryCode}」的官方渠道？`"
        :description="deleteDialogDescription"
      >
        <template #footer>
          <AppButton
            variant="secondary"
            :disabled="deleteSubmitting"
            @click="deleteDialogOpen = false"
          >
            取消
          </AppButton>
          <AppButton
            variant="danger"
            :loading="deleteSubmitting"
            @click="confirmDelete"
          >
            删除渠道
          </AppButton>
        </template>
      </AppDialog>
    </div>
  </AppLayout>
</template>

<style scoped>
.channel-list-root {
  display: flex;
  flex-direction: column;
}

/* 5.1 页头 */
.page-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 24px;
}

.header-titles {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.page-title {
  margin: 0;
  font-size: var(--text-h1);
  font-weight: 600;
  color: var(--ink-1);
  letter-spacing: -0.01em;
}

.page-subtitle {
  margin: 0;
  font-size: var(--text-ui);
  color: var(--ink-3);
  line-height: 1.5;
}

.header-actions {
  flex-shrink: 0;
}

/* 5.2 筛选区 */
.toolbar-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 20px;
}

.filter-controls-grid {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 12px;
}

.filter-item {
  width: 180px;
}

.filter-item.search-item {
  width: 280px;
}

@media (max-width: 640px) {
  .filter-item,
  .filter-item.search-item {
    width: 100%;
  }
}

/* 筛选 Chip 行 */
.filter-chip-row {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  font-size: var(--text-sm);
  color: var(--ink-2);
}

.chip-prefix {
  color: var(--ink-3);
}

.chip-tag {
  display: inline-flex;
  align-items: center;
  padding: 2px 8px;
  background-color: var(--surface-subtle);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  color: var(--ink-1);
}

.clear-chip-btn {
  background: none;
  border: none;
  color: var(--brand);
  font-size: var(--text-sm);
  cursor: pointer;
  padding: 2px 4px;
  text-decoration: underline;
}

.clear-chip-btn:hover {
  opacity: 0.8;
}

/* 失败提示汇总条 */
.action-error-banner {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 10px 14px;
  margin-bottom: 16px;
  background-color: var(--feedback-danger-bg);
  border: 1px solid var(--feedback-danger);
  border-radius: var(--radius-md);
  color: var(--feedback-danger);
  font-size: var(--text-ui);
}

.alert-icon {
  flex-shrink: 0;
}

/* 状态容器与骨架 */
.skeleton-wrapper,
.state-container {
  padding: 32px 0;
}

/* 5.3 表格 */
.table-root {
  display: flex;
  flex-direction: column;
}

.table-container {
  width: 100%;
  overflow-x: auto;
  border: 1px solid var(--line);
  border-radius: 0;
  background-color: var(--surface);
}

.channels-table {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--text-ui);
  min-width: 860px;
}

.channels-table th {
  height: 44px;
  background-color: var(--surface-subtle);
  color: var(--ink-3);
  font-size: var(--text-caption);
  font-weight: 500;
  text-align: left;
  padding: 0 12px;
  border-bottom: 1px solid var(--line);
  white-space: nowrap;
}

.channels-table td {
  height: 56px;
  padding: 0 12px;
  border-bottom: 1px solid var(--line);
  color: var(--ink-1);
  vertical-align: middle;
}

.table-row:hover {
  background-color: var(--surface-subtle);
}

/* 粘性首列 (仅在横向滚动时固定) */
.sticky-col {
  position: sticky;
  left: 0;
  background-color: var(--surface);
  z-index: 2;
}

.table-row:hover .sticky-col {
  background-color: var(--surface-subtle);
}

/* 列定义与样式 */
.th-brand, .td-brand {
  min-width: 160px;
  width: 200px;
}

.brand-title {
  font-weight: 500;
  color: var(--ink-1);
}

.category-subtitle {
  font-size: var(--text-sm);
  color: var(--ink-3);
  margin-top: 2px;
}

.th-hotline, .td-hotline {
  width: 150px;
  white-space: nowrap;
}

.th-entry, .td-entry {
  min-width: 220px;
}

.th-prices, .td-prices {
  width: 90px;
  text-align: right;
  white-space: nowrap;
}

.th-updated, .td-updated {
  width: 170px;
  font-size: var(--text-sm);
  color: var(--ink-3);
  white-space: nowrap;
}

.th-actions, .td-actions {
  width: 130px;
  text-align: right;
  white-space: nowrap;
}

.actions-cell {
  display: inline-flex;
  align-items: center;
  justify-content: flex-end;
  gap: 8px;
}

.empty-mark {
  color: var(--ink-4);
}

.pagination-footer {
  margin-top: 20px;
  display: flex;
  justify-content: flex-end;
}

.sr-only {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}
</style>
