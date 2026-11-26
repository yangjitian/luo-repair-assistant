<script setup lang="ts">
import { ref, computed, onMounted, watch } from 'vue'
import { useRoute, useRouter, RouterLink } from 'vue-router'
import AppLayout from '@/components/AppLayout.vue'
import AppButton from '@/components/base/AppButton.vue'
import AppSelect from '@/components/base/AppSelect.vue'
import AppBadge from '@/components/base/AppBadge.vue'
import AppSkeleton from '@/components/base/AppSkeleton.vue'
import AppState from '@/components/base/AppState.vue'
import AppPagination from '@/components/base/AppPagination.vue'
import AppDialog from '@/components/base/AppDialog.vue'
import { pageVerifyRecords, deleteVerifyRecord } from '@/api/verify'
import { pageAssets, getAssetDetail } from '@/api/asset'
import type { AssetVO, VerifyRecordVO } from '@/api/types'
import { getComponentTypeLabel, VERDICT_TEXT, VERDICT_TONE } from '@/config/verify'
import { useToast } from '@/composables/useToast'

const route = useRoute()
const router = useRouter()
const toast = useToast()

const records = ref<VerifyRecordVO[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = 20
const loading = ref(true)
const errorMessage = ref<string | null>(null)

// 档案下拉与筛选
const assetOptions = ref<Array<{ value: string; label: string }>>([])
const selectedAssetId = ref<string>('')

function getAssetDisplayName(brand: string, model?: string | null): string {
  return `${brand} ${model || ''}`.trim()
}

function getAssetSnapshot(item: VerifyRecordVO): string {
  const brand = item.assetBrandSnapshot?.trim() || ''
  const model = item.assetModelSnapshot?.trim() || ''
  if (!brand && !model) return '—'
  return `${brand} ${model}`.trim()
}

const selectedAssetLabel = computed(() => {
  if (!selectedAssetId.value) return ''
  const found = assetOptions.value.find((opt) => opt.value === selectedAssetId.value)
  return found ? found.label : ''
})

interface FoldedRecordGroup {
  main: VerifyRecordVO
  duplicates: VerifyRecordVO[]
}

const foldedGroups = computed<FoldedRecordGroup[]>(() => {
  const result: FoldedRecordGroup[] = []
  for (const item of records.value) {
    const last = result[result.length - 1]
    // D-R2-4 (Option A): 严格按 inputFingerprint + verdictLevel 折叠；空指纹记录不折叠
    if (
      last &&
      item.inputFingerprint &&
      last.main.inputFingerprint &&
      last.main.inputFingerprint === item.inputFingerprint &&
      last.main.verdictLevel === item.verdictLevel
    ) {
      last.duplicates.push(item)
    } else {
      result.push({
        main: item,
        duplicates: [],
      })
    }
  }
  return result
})

const expandedMap = ref<Record<number, boolean>>({})

function toggleExpand(id: number) {
  expandedMap.value[id] = !expandedMap.value[id]
}

async function loadAssetsForFilter(currentAid?: number) {
  try {
    const res = await pageAssets({ size: 50 })
    const list: Array<{ value: string; label: string }> = [
      { value: '', label: '全部物品' },
      ...res.records.map((a: AssetVO) => ({
        value: String(a.id),
        label: getAssetDisplayName(a.brandName, a.modelExact),
      })),
    ]

    // 若 URL 带的 assetId 不在前 50 条中，单查补录
    if (currentAid && !list.some((item) => item.value === String(currentAid))) {
      try {
        const single = await getAssetDetail(currentAid)
        list.splice(1, 0, {
          value: String(single.id),
          label: getAssetDisplayName(single.brandName, single.modelExact),
        })
      } catch {
        // 补查失败则保持
      }
    }

    assetOptions.value = list
  } catch {
    assetOptions.value = [{ value: '', label: '全部物品' }]
  }
}

async function fetchRecords() {
  loading.value = true
  errorMessage.value = null

  try {
    const aid = selectedAssetId.value ? Number(selectedAssetId.value) : undefined
    const res = await pageVerifyRecords({
      assetId: aid,
      page: page.value,
      size: pageSize,
    })
    records.value = res.records
    total.value = res.total
  } catch (err: unknown) {
    errorMessage.value = err instanceof Error ? err.message : '获取核验记录失败'
  } finally {
    loading.value = false
  }
}

function handleFilterChange(val: string) {
  selectedAssetId.value = val
  page.value = 1

  // 同步 URL 查询参数
  if (val) {
    router.replace({ query: { ...route.query, assetId: val } })
  } else {
    const q = { ...route.query }
    delete q.assetId
    router.replace({ query: q })
  }

  fetchRecords()
}

function handleClearFilter() {
  handleFilterChange('')
}

function handlePageChange(newPage: number) {
  page.value = newPage
  fetchRecords()
}

// 记录删除
const deletingRecordId = ref<number | null>(null)
const isDeleteDialogOpen = computed(() => deletingRecordId.value !== null)
const deleting = ref(false)

function promptDeleteRecord(id: number) {
  deletingRecordId.value = id
}

async function confirmDeleteRecord() {
  if (!deletingRecordId.value) return
  deleting.value = true
  try {
    await deleteVerifyRecord(deletingRecordId.value)
    toast.success(`核验记录 #${deletingRecordId.value} 已删除`)
    deletingRecordId.value = null
    await fetchRecords()
  } catch (err: unknown) {
    const msg = err instanceof Error ? err.message : '删除失败，请稍后重试'
    toast.error(msg)
  } finally {
    deleting.value = false
  }
}

onMounted(async () => {
  const queryAssetId = route.query.assetId
  let initAid: number | undefined
  if (queryAssetId) {
    const aid = Number(queryAssetId)
    if (!Number.isNaN(aid)) {
      initAid = aid
      selectedAssetId.value = String(aid)
    }
  }

  await loadAssetsForFilter(initAid)
  await fetchRecords()
})

watch(
  () => route.query.assetId,
  (newVal) => {
    const nextVal = typeof newVal === 'string' ? newVal : ''
    if (nextVal !== selectedAssetId.value) {
      selectedAssetId.value = nextVal
      page.value = 1
      fetchRecords()
    }
  }
)
</script>

<template>
  <AppLayout>
    <div class="records-page-root">
      <!-- 8.1 页头 -->
      <header class="page-header">
        <div class="header-titles">
          <h1 class="page-title">核验记录</h1>
          <p class="page-subtitle">每次核验都会留档，结论按当时的规则版本计算，只增不改。</p>
        </div>
        <div class="header-actions">
          <AppButton to="/verify" variant="primary">
            发起核验
          </AppButton>
        </div>
      </header>

      <!-- 8.2 筛选区 -->
      <section class="filter-section">
        <div class="filter-control">
          <label class="filter-label" for="assetFilterSelect">物品</label>
          <div class="select-box">
            <AppSelect
              id="assetFilterSelect"
              :model-value="selectedAssetId"
              :options="assetOptions"
              @update:model-value="handleFilterChange"
            />
          </div>
        </div>

        <!-- 激活筛选时的 Chip 条 -->
        <div v-if="selectedAssetId" class="filter-chip-row">
          <span class="chip-prefix">已筛选：</span>
          <span class="chip-tag">{{ selectedAssetLabel }}</span>
          <button type="button" class="clear-chip-btn" @click="handleClearFilter">
            清空
          </button>
        </div>
      </section>

      <!-- 8.4 四种状态与表格展示 -->
      <!-- 加载态骨架屏 -->
      <div v-if="loading" class="skeleton-wrapper" aria-busy="true">
        <AppSkeleton variant="row" :count="6" />
      </div>

      <!-- 出错态 -->
      <div v-else-if="errorMessage" class="state-container">
        <AppState
          variant="error"
          title="核验记录加载失败"
          :description="errorMessage || '请稍后重试'"
        >
          <template #action>
            <AppButton variant="secondary" @click="fetchRecords">重新加载</AppButton>
          </template>
        </AppState>
      </div>

      <!-- 筛选无结果 -->
      <div v-else-if="records.length === 0 && selectedAssetId" class="state-container">
        <AppState
          variant="empty"
          title="该物品还没有核验记录"
          description="换一件物品，或查看全部记录"
        >
          <template #action>
            <AppButton variant="secondary" @click="handleClearFilter">查看全部记录</AppButton>
          </template>
        </AppState>
      </div>

      <!-- 空库 -->
      <div v-else-if="records.length === 0" class="state-container">
        <AppState
          variant="empty"
          title="还没有核验记录"
          description="核验结果会留档在这里，结论按当时的规则计算"
        >
          <template #action>
            <AppButton to="/verify" variant="primary">发起第一次核验</AppButton>
          </template>
        </AppState>
      </div>

      <!-- 核验记录数据表格 -->
      <div v-else class="table-root">
        <!-- 桌面表格视图 (>= 960px) -->
        <div class="table-container desktop-table">
          <table class="records-table">
            <thead>
              <tr>
                <th scope="col" class="th-verdict">结论</th>
                <th scope="col" class="th-asset">物品</th>
                <th scope="col" class="th-part">故障部件</th>
                <th scope="col" class="th-report">申报日</th>
                <th scope="col" class="th-exp">保修到期日</th>
                <th scope="col" class="th-time">核验时间</th>
                <th scope="col" class="th-op">操作</th>
              </tr>
            </thead>
            <tbody>
              <template v-for="group in foldedGroups" :key="group.main.id">
                <tr class="table-row">
                  <td class="td-verdict">
                    <div class="verdict-cell">
                      <AppBadge kind="verdict" :tone="VERDICT_TONE[group.main.verdictLevel]">
                        L{{ group.main.verdictLevel }} · {{ VERDICT_TEXT[group.main.verdictLevel] }}
                      </AppBadge>
                      <AppBadge v-if="group.duplicates.length > 0" kind="status" tone="neutral" class="reuse-badge">
                        复用
                      </AppBadge>
                    </div>
                  </td>
                  <td class="td-asset">
                    {{ getAssetSnapshot(group.main) }}
                  </td>
                  <td class="td-part">
                    <span>{{ getComponentTypeLabel(group.main.faultComponent) }}</span>
                    <span v-if="group.main.faultComponentName" class="part-sub font-mono">
                      ({{ group.main.faultComponentName }})
                    </span>
                  </td>
                  <td class="td-report tnum">
                    {{ group.main.reportDate }}
                  </td>
                  <td class="td-exp tnum">
                    {{ group.main.calcExpDate || '—' }}
                  </td>
                  <td class="td-time time-text tnum">
                    <div>{{ group.main.createdAt }}</div>
                    <button
                      v-if="group.duplicates.length > 0"
                      type="button"
                      class="fold-toggle-btn font-mono"
                      @click="toggleExpand(group.main.id)"
                    >
                      {{ expandedMap[group.main.id] ? '收起' : `已折叠 ${group.duplicates.length} 条重复核验` }}
                    </button>
                  </td>
                  <td class="td-op">
                    <div class="row-actions">
                      <RouterLink :to="'/verify/records/' + group.main.id" class="action-link">
                        查看
                      </RouterLink>
                      <button
                        type="button"
                        class="action-link btn-delete"
                        @click="promptDeleteRecord(group.main.id)"
                      >
                        删除
                      </button>
                    </div>
                  </td>
                </tr>

                <!-- 折叠展开后的重复记录行 -->
                <template v-if="expandedMap[group.main.id]">
                  <tr
                    v-for="dup in group.duplicates"
                    :key="dup.id"
                    class="table-row-duplicate"
                  >
                    <td colspan="5" class="td-dup-info">
                      <span class="dup-indent">↳</span>
                      <span class="dup-text">重复核验记录 #{{ dup.id }}</span>
                      <span class="dup-hint font-mono">（输入参数与核验结论完全相同）</span>
                    </td>
                    <td class="td-time time-text tnum">
                      {{ dup.createdAt }}
                    </td>
                    <td class="td-op">
                      <div class="row-actions">
                        <RouterLink :to="'/verify/records/' + dup.id" class="action-link">
                          查看
                        </RouterLink>
                        <button
                          type="button"
                          class="action-link btn-delete"
                          @click="promptDeleteRecord(dup.id)"
                        >
                          删除
                        </button>
                      </div>
                    </td>
                  </tr>
                </template>
              </template>
            </tbody>
          </table>
        </div>

        <!-- 移动/平板紧凑视图 (< 960px) -->
        <div class="mobile-list">
          <div v-for="group in foldedGroups" :key="group.main.id" class="mobile-row-block">
            <div class="mobile-top-line">
              <div class="mobile-verdict">
                <AppBadge kind="verdict" :tone="VERDICT_TONE[group.main.verdictLevel]">
                  L{{ group.main.verdictLevel }} · {{ VERDICT_TEXT[group.main.verdictLevel] }}
                </AppBadge>
                <AppBadge v-if="group.duplicates.length > 0" kind="status" tone="neutral">
                  复用
                </AppBadge>
                <span class="mobile-asset-name">{{ getAssetSnapshot(group.main) }}</span>
              </div>
              <div class="mobile-actions">
                <RouterLink :to="'/verify/records/' + group.main.id" class="action-link">
                  查看
                </RouterLink>
                <button
                  type="button"
                  class="action-link btn-delete"
                  @click="promptDeleteRecord(group.main.id)"
                >
                  删除
                </button>
              </div>
            </div>
            <div class="mobile-sub-line font-mono">
              <span>{{ getComponentTypeLabel(group.main.faultComponent) }}</span>
              <span class="sep" aria-hidden="true">·</span>
              <span class="tnum">{{ group.main.reportDate }}</span>
              <span class="sep" aria-hidden="true">·</span>
              <span class="tnum">到期: {{ group.main.calcExpDate || '—' }}</span>
            </div>

            <!-- 移动端重复核验折叠 -->
            <div v-if="group.duplicates.length > 0" class="mobile-fold-footer">
              <button
                type="button"
                class="fold-toggle-btn font-mono"
                @click="toggleExpand(group.main.id)"
              >
                {{ expandedMap[group.main.id] ? '收起' : `已折叠 ${group.duplicates.length} 条重复核验` }}
              </button>
              <div v-if="expandedMap[group.main.id]" class="mobile-dup-list">
                <div v-for="dup in group.duplicates" :key="dup.id" class="mobile-dup-item font-mono">
                  <span>↳ #{{ dup.id }} ({{ dup.createdAt }})</span>
                  <div class="mobile-dup-actions">
                    <RouterLink :to="'/verify/records/' + dup.id" class="action-link">
                      查看
                    </RouterLink>
                    <button
                      type="button"
                      class="action-link btn-delete"
                      @click="promptDeleteRecord(dup.id)"
                    >
                      删除
                    </button>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </div>

        <!-- 分页器（total <= 20 不渲染） -->
        <div v-if="total > pageSize" class="pagination-footer">
          <AppPagination
            :page="page"
            :page-size="pageSize"
            :total="total"
            @update:page="handlePageChange"
          />
        </div>
      </div>

      <!-- 删除确认对话框 -->
      <AppDialog
        :open="isDeleteDialogOpen"
        title="确认删除该核验记录？"
        description="删除后将永久移除此条历史核验记录及关联测算数据，无法恢复。"
        size="sm"
        @update:open="(val) => { if (!val) deletingRecordId = null }"
      >
        <template #footer>
          <AppButton
            variant="secondary"
            :disabled="deleting"
            @click="deletingRecordId = null"
          >
            取消
          </AppButton>
          <AppButton
            variant="danger"
            :loading="deleting"
            @click="confirmDeleteRecord"
          >
            确认删除
          </AppButton>
        </template>
      </AppDialog>
    </div>
  </AppLayout>
</template>

<style scoped>
.records-page-root {
  width: 100%;
}

/* 8.1 页头 */
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 24px;
  flex-wrap: wrap;
}

.page-title {
  margin: 0 0 6px 0;
  font-size: var(--text-h1);
  font-weight: 600;
  color: var(--ink-1);
}

.page-subtitle {
  margin: 0;
  font-size: var(--text-ui);
  color: var(--ink-3);
}

/* 8.2 筛选 */
.filter-section {
  margin-bottom: 24px;
}

.filter-control {
  display: flex;
  align-items: center;
  gap: 12px;
}

.filter-label {
  font-size: var(--text-ui);
  font-weight: 500;
  color: var(--ink-2);
}

.select-box {
  min-width: 240px;
  max-width: 360px;
}

.filter-chip-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 10px;
  font-size: var(--text-sm);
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
  font-weight: 500;
}

.clear-chip-btn {
  background: none;
  border: none;
  color: var(--brand);
  font-family: inherit;
  font-size: var(--text-sm);
  cursor: pointer;
  padding: 0;
  text-decoration: underline;
}

.clear-chip-btn:hover {
  color: var(--brand-hover);
}

.skeleton-wrapper {
  padding: 16px 0;
}

.state-container {
  padding: 48px 0;
}

/* 8.3 表格 */
.table-root {
  width: 100%;
}

.table-container {
  width: 100%;
  overflow-x: auto;
}

.records-table {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--text-ui);
}

.records-table th {
  height: 44px;
  background-color: var(--surface-subtle);
  color: var(--ink-3);
  font-size: var(--text-caption);
  font-weight: 500;
  text-align: left;
  padding: 0 12px;
  border-bottom: 1px solid var(--line);
}

.records-table td {
  height: 56px;
  padding: 0 12px;
  border-bottom: 1px solid var(--line);
  color: var(--ink-1);
  vertical-align: middle;
}

.table-row:hover {
  background-color: var(--surface-subtle);
}

.part-sub {
  font-size: var(--text-caption);
  color: var(--ink-4);
  margin-left: 4px;
}

.time-text {
  font-size: var(--text-sm);
  color: var(--ink-3);
}

.row-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.action-link {
  color: var(--brand);
  font-size: var(--text-ui);
  text-decoration: none;
  font-weight: 500;
  background: none;
  border: none;
  padding: 0;
  cursor: pointer;
  line-height: inherit;
  font-family: inherit;
}

.action-link:hover {
  text-decoration: underline;
}

.btn-delete {
  color: var(--c-danger-ink, #dc2626);
}

.btn-delete:hover {
  color: #b91c1c;
}

.mobile-actions,
.mobile-dup-actions {
  display: flex;
  align-items: center;
  gap: 12px;
}

.mobile-list {
  display: none;
}

.mobile-row-block {
  padding: 14px 12px;
  border-bottom: 1px solid var(--line);
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.mobile-top-line {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.mobile-verdict {
  display: flex;
  align-items: center;
  gap: 8px;
  flex-wrap: wrap;
}

.mobile-asset-name {
  font-size: var(--text-ui);
  font-weight: 500;
  color: var(--ink-1);
}

.mobile-sub-line {
  font-size: var(--text-caption);
  color: var(--ink-3);
  display: flex;
  align-items: center;
  gap: 6px;
  flex-wrap: wrap;
}

.sep {
  color: var(--ink-4);
}

.pagination-footer {
  margin-top: 24px;
  display: flex;
  justify-content: flex-end;
}

.font-mono {
  font-family: var(--font-mono);
}

.verdict-cell {
  display: flex;
  align-items: center;
  gap: 6px;
}

.reuse-badge {
  font-size: var(--text-caption);
}

.fold-toggle-btn {
  margin-top: 4px;
  background: none;
  border: 1px dashed var(--line);
  border-radius: var(--radius-sm);
  padding: 2px 6px;
  font-size: var(--text-caption);
  color: var(--ink-3);
  cursor: pointer;
  display: inline-block;
  line-height: 1.3;
}

.fold-toggle-btn:hover {
  border-color: var(--brand);
  color: var(--brand);
}

.table-row-duplicate {
  background-color: var(--surface-subtle);
}

.table-row-duplicate td {
  height: 40px;
  border-bottom: 1px dashed var(--line);
}

.td-dup-info {
  color: var(--ink-2);
  font-size: var(--text-sm);
}

.dup-indent {
  color: var(--ink-4);
  margin-right: 6px;
  font-weight: bold;
}

.dup-text {
  font-weight: 500;
  margin-right: 8px;
}

.dup-hint {
  font-size: var(--text-caption);
  color: var(--ink-4);
}

.mobile-fold-footer {
  margin-top: 6px;
  padding-top: 6px;
  border-top: 1px dashed var(--line);
}

.mobile-dup-list {
  margin-top: 6px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.mobile-dup-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: var(--text-caption);
  color: var(--ink-3);
  padding: 4px 6px;
  background-color: var(--surface-subtle);
  border-radius: var(--radius-sm);
}


@media (max-width: 959.98px) {
  .desktop-table {
    display: none;
  }

  .mobile-list {
    display: flex;
    flex-direction: column;
  }
}
</style>
