<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRouter } from 'vue-router'
import * as assetApi from '@/api/asset'
import type { AssetStatsVO, AssetVO, ServiceStatus } from '@/api/types'
import { CATEGORY_LABELS, CATEGORY_OPTIONS } from '@/config/category'
import { SERVICE_STATUS_LABELS, SERVICE_STATUS_OPTIONS } from '@/config/asset'
import AppButton from '@/components/base/AppButton.vue'
import AppIcon from '@/components/base/AppIcon.vue'
import AppInput from '@/components/base/AppInput.vue'
import AppLayout from '@/components/AppLayout.vue'
import AppPagination from '@/components/base/AppPagination.vue'
import AppSelect from '@/components/base/AppSelect.vue'
import AppSkeleton from '@/components/base/AppSkeleton.vue'
import AppState from '@/components/base/AppState.vue'
import AssetStatBar from '@/components/asset/AssetStatBar.vue'

const router = useRouter()

const loading = ref(true)
const loadError = ref('')
const stats = ref<AssetStatsVO | null>(null)
const assetList = ref<AssetVO[]>([])
const total = ref(0)
const currentPage = ref(1)
const pageSize = ref(20)

const keyword = ref('')
const categoryCode = ref('')
const serviceStatus = ref('')

const categorySelectOptions = [
  { label: '全部分类', value: '' },
  ...CATEGORY_OPTIONS,
]

const statusSelectOptions = [
  { label: '全部状态', value: '' },
  ...SERVICE_STATUS_OPTIONS,
]

const hasFilters = computed(() =>
  Boolean(keyword.value.trim() || categoryCode.value || serviceStatus.value),
)

const activeFilters = computed(() => {
  const list: Array<{ key: string; label: string }> = []
  if (categoryCode.value) {
    list.push({
      key: 'category',
      label: `品类：${CATEGORY_LABELS[categoryCode.value] || categoryCode.value}`,
    })
  }
  if (serviceStatus.value) {
    list.push({
      key: 'status',
      label: `状态：${SERVICE_STATUS_LABELS[serviceStatus.value as ServiceStatus] || serviceStatus.value}`,
    })
  }
  if (keyword.value.trim()) {
    list.push({ key: 'keyword', label: `关键字：${keyword.value.trim()}` })
  }
  return list
})

onMounted(() => {
  loadData()
})

async function loadData() {
  loading.value = true
  loadError.value = ''
  try {
    const [statsRes, pageRes] = await Promise.all([
      assetApi.getAssetStats(),
      assetApi.pageAssets({
        page: currentPage.value,
        size: pageSize.value,
        keyword: keyword.value.trim() || undefined,
        categoryCode: categoryCode.value || undefined,
        serviceStatus: serviceStatus.value || undefined,
      }),
    ])
    stats.value = statsRes
    assetList.value = pageRes?.records || []
    total.value = pageRes?.total || 0
  } catch (err: unknown) {
    loadError.value = err instanceof Error ? err.message : '请稍后重试'
  } finally {
    loading.value = false
  }
}

function handleFilterChange() {
  currentPage.value = 1
  loadData()
}

function clearFilters() {
  keyword.value = ''
  categoryCode.value = ''
  serviceStatus.value = ''
  currentPage.value = 1
  loadData()
}

function removeFilter(key: string) {
  if (key === 'category') categoryCode.value = ''
  if (key === 'status') serviceStatus.value = ''
  if (key === 'keyword') keyword.value = ''
  currentPage.value = 1
  loadData()
}

function handlePageChange(page: number) {
  currentPage.value = page
  loadData()
}

function getPrimaryDate(asset: AssetVO): string {
  return asset.purchaseDate || asset.receiveDate || asset.invoiceDate || '未填'
}

function goToDetail(id: number) {
  router.push(`/assets/${id}`)
}
</script>

<template>
  <AppLayout>
    <div class="page-container">
      <!-- 页头 (5.1) -->
      <header class="page-header">
        <div class="header-content">
          <h1 class="page-title">我的物品</h1>
          <p class="page-subtitle">管理购买日期、部件保修与核验记录</p>
        </div>
        <div class="header-actions">
          <AppButton to="/assets/new" variant="primary" size="md">
            <template #icon>
              <AppIcon name="plus" :size="16" />
            </template>
            添加物品
          </AppButton>
        </div>
      </header>

      <!-- 统计条 (5.2) -->
      <div class="stats-section">
        <AssetStatBar :stats="stats" :loading="loading" />
      </div>

      <!-- 筛选工具条 (5.3) -->
      <div class="filter-section">
        <div class="filter-bar">
          <div class="filter-search">
            <AppInput
              v-model="keyword"
              placeholder="搜索品牌、系列或型号"
              @blur="handleFilterChange"
              @keyup.enter="handleFilterChange"
            />
          </div>
          <div class="filter-select">
            <AppSelect
              v-model="categoryCode"
              :options="categorySelectOptions"
              @change="handleFilterChange"
            />
          </div>
          <div class="filter-select">
            <AppSelect
              v-model="serviceStatus"
              :options="statusSelectOptions"
              @change="handleFilterChange"
            />
          </div>
        </div>

        <!-- 激活的筛选条件 Chips -->
        <div v-if="activeFilters.length > 0" class="filter-chips-row">
          <span class="chips-label">已筛选：</span>
          <div class="chips-list">
            <span
              v-for="chip in activeFilters"
              :key="chip.key"
              class="filter-chip"
            >
              <span>{{ chip.label }}</span>
              <button
                type="button"
                class="chip-close"
                :aria-label="`移除${chip.label}`"
                @click="removeFilter(chip.key)"
              >
                <AppIcon name="close" :size="12" />
              </button>
            </span>
            <button
              type="button"
              class="clear-filters-btn"
              @click="clearFilters"
            >
              清空
            </button>
          </div>
        </div>
      </div>

      <!-- 列表四种状态 (5.5) -->
      <div class="list-section">
        <!-- 1. 加载中骨架屏 -->
        <div v-if="loading" class="skeleton-wrapper" aria-busy="true">
          <AppSkeleton variant="row" :count="6" />
        </div>

        <!-- 2. 出错状态 -->
        <AppState
          v-else-if="loadError"
          variant="error"
          title="档案加载失败"
          :description="loadError"
          action-text="重新加载"
          @action="loadData"
        />

        <!-- 3. 空库状态 (库里无任何档案) -->
        <AppState
          v-else-if="!hasFilters && assetList.length === 0"
          variant="empty"
          title="还没有物品档案"
          description="登记第一件物品，之后每次核验都能对上日期和部件"
        >
          <template #action>
            <AppButton to="/assets/new" variant="primary" size="md">
              添加第一件物品
            </AppButton>
          </template>
        </AppState>

        <!-- 4. 筛选无结果状态 -->
        <AppState
          v-else-if="hasFilters && assetList.length === 0"
          variant="empty"
          title="没有符合条件的档案"
          description="换个关键字，或清空筛选条件"
        >
          <template #action>
            <AppButton variant="secondary" size="md" @click="clearFilters">
              清空筛选
            </AppButton>
          </template>
        </AppState>

        <!-- 正常数据列表 (5.4) -->
        <div v-else class="table-container">
          <table class="assets-table">
            <thead>
              <tr>
                <th scope="col" class="th-item">物品</th>
                <th scope="col" class="th-category">品类</th>
                <th scope="col" class="th-date">关键日期</th>
                <th scope="col" class="th-status">状态</th>
                <th scope="col" class="th-parts">部件</th>
                <th scope="col" class="th-action">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr
                v-for="asset in assetList"
                :key="asset.id"
                class="data-row"
                @click="goToDetail(asset.id)"
              >
                <!-- 物品列 (第一行品牌+型号，第二行系列) -->
                <td class="td-item">
                  <div class="item-primary">
                    <RouterLink
                      :to="`/assets/${asset.id}`"
                      class="item-title-link"
                      @click.stop
                    >
                      {{ asset.brandName }} {{ asset.modelExact || '' }}
                    </RouterLink>
                    <span
                      class="mobile-status-badge status-badge"
                      :class="`status-${asset.serviceStatus.toLowerCase()}`"
                    >
                      {{
                        SERVICE_STATUS_LABELS[asset.serviceStatus] ||
                        asset.serviceStatus
                      }}
                    </span>
                  </div>
                  <div class="item-secondary">
                    {{ asset.seriesName || '—' }}
                  </div>
                  <!-- 移动端第 2 行补充字段 -->
                  <div class="mobile-subline">
                    <span>{{
                      CATEGORY_LABELS[asset.categoryCode] || asset.categoryCode
                    }}</span>
                    <span class="dot">·</span>
                    <span>{{ getPrimaryDate(asset) }}</span>
                    <span class="dot">·</span>
                    <span>{{ asset.componentCount }} 个部件</span>
                  </div>
                </td>

                <!-- 品类 -->
                <td class="td-category">
                  {{
                    CATEGORY_LABELS[asset.categoryCode] || asset.categoryCode
                  }}
                </td>

                <!-- 关键日期 -->
                <td class="td-date tnum">
                  {{ getPrimaryDate(asset) }}
                </td>

                <!-- 状态徽标 (中性底，FAULTY加粗) -->
                <td class="td-status">
                  <span
                    class="status-badge"
                    :class="`status-${asset.serviceStatus.toLowerCase()}`"
                  >
                    {{
                      SERVICE_STATUS_LABELS[asset.serviceStatus] ||
                      asset.serviceStatus
                    }}
                  </span>
                </td>

                <!-- 部件 -->
                <td class="td-parts tnum">{{ asset.componentCount }} 个</td>

                <!-- 操作 -->
                <td class="td-action">
                  <RouterLink
                    :to="`/assets/${asset.id}`"
                    class="view-link"
                    :aria-label="`查看 ${asset.brandName} ${asset.modelExact || ''} 详情`"
                    @click.stop
                  >
                    查看
                  </RouterLink>
                </td>
              </tr>
            </tbody>
          </table>

          <!-- 分页器 (5.6) -->
          <div v-if="total > pageSize" class="pagination-wrapper">
            <AppPagination
              :page="currentPage"
              :page-size="pageSize"
              :total="total"
              @update:page="handlePageChange"
            />
          </div>
        </div>
      </div>
    </div>
  </AppLayout>
</template>

<style scoped>
.page-container {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

/* 页头 */
.page-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.page-title {
  font-size: var(--text-h1);
  line-height: var(--leading-h1);
  font-weight: 600;
  color: var(--ink-1);
}

.page-subtitle {
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-3);
  margin-top: 4px;
}

/* 筛选工具条 */
.filter-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.filter-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.filter-search {
  flex: 1;
  min-width: 240px;
}

.filter-select {
  width: 160px;
}

.filter-chips-row {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--text-sm);
  color: var(--ink-3);
}

.chips-list {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.filter-chip {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  padding: 2px 8px;
  background-color: var(--surface-subtle);
  border: 1px solid var(--line);
  border-radius: var(--radius-pill);
  color: var(--ink-2);
  font-size: var(--text-caption);
}

.chip-close {
  background: transparent;
  border: none;
  padding: 0;
  cursor: pointer;
  color: var(--ink-3);
  display: flex;
  align-items: center;
  justify-content: center;
}
.chip-close:hover {
  color: var(--ink-1);
}

.clear-filters-btn {
  background: transparent;
  border: none;
  padding: 0 4px;
  color: var(--brand);
  font-size: var(--text-caption);
  cursor: pointer;
}
.clear-filters-btn:hover {
  text-decoration: underline;
}

/* 表格容器 */
.table-container {
  display: flex;
  flex-direction: column;
}

.assets-table {
  width: 100%;
  border-collapse: collapse;
  text-align: left;
}

.assets-table thead tr {
  height: 44px;
  border-bottom: 1px solid var(--line);
}

.assets-table th {
  padding: 0 12px;
  font-size: var(--text-caption);
  line-height: var(--leading-caption);
  font-weight: 500;
  color: var(--ink-3);
  white-space: nowrap;
}

.assets-table tbody tr {
  height: 56px;
  border-bottom: 1px solid var(--line);
  cursor: pointer;
  transition: background-color var(--motion-fast) var(--ease-standard);
}
.assets-table tbody tr:hover {
  background-color: var(--surface-subtle);
}

.assets-table td {
  padding: 0 12px;
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-2);
}

.th-item,
.td-item {
  width: 32%;
}

.item-primary {
  display: flex;
  align-items: center;
  gap: 8px;
}

.item-title-link {
  color: var(--ink-1);
  font-weight: 500;
  text-decoration: none;
}
.item-title-link:hover {
  color: var(--brand);
}

.item-secondary {
  font-size: var(--text-caption);
  line-height: var(--leading-caption);
  color: var(--ink-3);
}

.mobile-status-badge,
.mobile-subline {
  display: none;
}

/* 状态徽标 (中性底，FAULTY加粗) */
.status-badge {
  display: inline-flex;
  align-items: center;
  padding: 2px 8px;
  border-radius: var(--radius-xs);
  background-color: var(--surface-subtle);
  color: var(--ink-2);
  font-size: var(--text-caption);
  line-height: var(--leading-caption);
  white-space: nowrap;
}

.status-badge.status-faulty {
  color: var(--ink-1);
  font-weight: 600;
}

.view-link {
  color: var(--brand);
  text-decoration: none;
  font-size: var(--text-ui);
  font-weight: 500;
}
.view-link:hover {
  text-decoration: underline;
}

.pagination-wrapper {
  margin-top: 24px;
  display: flex;
  justify-content: flex-end;
}

/* 移动端折行 (< 960px) */
@media (max-width: 959px) {
  .assets-table thead {
    display: none;
  }

  .assets-table,
  .assets-table tbody,
  .assets-table tr,
  .assets-table td {
    display: block;
    width: 100%;
  }

  .assets-table tbody tr {
    height: auto;
    padding: 16px 0;
  }

  .td-item {
    width: 100%;
    padding: 0;
  }

  .item-primary {
    justify-content: space-between;
  }

  .mobile-status-badge {
    display: inline-flex;
  }

  .mobile-subline {
    display: flex;
    align-items: center;
    gap: 6px;
    font-size: var(--text-caption);
    color: var(--ink-3);
    margin-top: 6px;
  }

  .mobile-subline .dot {
    color: var(--ink-4);
  }

  .td-category,
  .td-date,
  .td-status,
  .td-parts,
  .td-action {
    display: none;
  }
}
</style>
