<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import AppLayout from '@/components/AppLayout.vue'
import AppButton from '@/components/base/AppButton.vue'
import AppInput from '@/components/base/AppInput.vue'
import AppSelect from '@/components/base/AppSelect.vue'
import AppSkeleton from '@/components/base/AppSkeleton.vue'
import AppState from '@/components/base/AppState.vue'
import AppPagination from '@/components/base/AppPagination.vue'
import AppDialog from '@/components/base/AppDialog.vue'
import AppIcon from '@/components/base/AppIcon.vue'
import RuleStatusBadge from '@/components/admin/RuleStatusBadge.vue'
import {
  pageAdminRules,
  publishAdminRule,
  withdrawAdminRule,
  deriveAdminRule,
} from '@/api/admin'
import type { AdminRuleVO } from '@/api/types'
import { CATEGORY_LABELS, CATEGORY_OPTIONS } from '@/config/category'
import {
  AUTHORITY_LEVEL_OPTIONS,
  getAuthorityLevelLabel,
  type RuleStatus,
} from '@/config/rule'
import { useToast } from '@/composables/useToast'

const router = useRouter()
const toast = useToast()

const rules = ref<AdminRuleVO[]>([])
const total = ref(0)
const page = ref(1)
const pageSize = 20
const loading = ref(true)
const errorMessage = ref<string | null>(null)

// 筛选字段
const keyword = ref('')
const categoryCode = ref('')
const authorityLevel = ref<string>('')
const statusFilter = ref<string>('ALL')

// 下拉选项
const categoryFilterOptions = [
  { value: '', label: '全部分类' },
  ...CATEGORY_OPTIONS,
]

const authorityFilterOptions = [
  { value: '', label: '全部权威等级' },
  ...AUTHORITY_LEVEL_OPTIONS.map((opt) => ({
    value: String(opt.value),
    label: opt.label,
  })),
]

const statusFilterOptions = [
  { value: 'ALL', label: '全部状态' },
  { value: 'DRAFT', label: '仅草稿' },
  { value: 'PUBLISHED', label: '仅已发布' },
  { value: 'WITHDRAWN', label: '仅已撤回' },
]

// 状态判断
function getRuleStatus(r: AdminRuleVO): RuleStatus {
  if (r.isPublished) return 'PUBLISHED'
  if (r.publishedAt !== null) return 'WITHDRAWN'
  return 'DRAFT'
}

// 筛选是否有生效条件
const hasActiveFilter = computed(() => {
  return Boolean(
    keyword.value.trim() ||
      categoryCode.value ||
      authorityLevel.value ||
      (statusFilter.value && statusFilter.value !== 'ALL')
  )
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
  if (authorityLevel.value) {
    const found = AUTHORITY_LEVEL_OPTIONS.find((a) => String(a.value) === authorityLevel.value)
    chips.push({
      id: 'authority',
      label: `等级: ${found ? found.label : authorityLevel.value}`,
    })
  }
  if (statusFilter.value && statusFilter.value !== 'ALL') {
    const found = statusFilterOptions.find((s) => s.value === statusFilter.value)
    chips.push({
      id: 'status',
      label: `状态: ${found ? found.label : statusFilter.value}`,
    })
  }
  return chips
})

async function fetchRules() {
  loading.value = true
  errorMessage.value = null

  try {
    const res = await pageAdminRules({
      page: page.value,
      size: pageSize,
      keyword: keyword.value.trim() || undefined,
      categoryCode: categoryCode.value || undefined,
      authorityLevel: authorityLevel.value ? Number(authorityLevel.value) : undefined,
      status: (statusFilter.value as 'ALL' | 'DRAFT' | 'PUBLISHED' | 'WITHDRAWN') || undefined,
    })
    rules.value = res.records
    total.value = res.total
  } catch (err: unknown) {
    errorMessage.value = err instanceof Error ? err.message : '加载规则列表失败'
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.value = 1
  fetchRules()
}

function handleFilterChange() {
  page.value = 1
  fetchRules()
}

function handleClearFilter() {
  keyword.value = ''
  categoryCode.value = ''
  authorityLevel.value = ''
  statusFilter.value = 'ALL'
  page.value = 1
  fetchRules()
}

function handlePageChange(newPage: number) {
  page.value = newPage
  fetchRules()
}

// 弹窗确认操作 (V2)
const actionTarget = ref<AdminRuleVO | null>(null)
const actionSubmitting = ref(false)

const publishDialogOpen = ref(false)
const withdrawDialogOpen = ref(false)
const deriveDialogOpen = ref(false)

function openPublishDialog(rule: AdminRuleVO) {
  actionTarget.value = rule
  publishDialogOpen.value = true
}

async function confirmPublish() {
  if (!actionTarget.value) return
  actionSubmitting.value = true
  try {
    await publishAdminRule(actionTarget.value.id, actionTarget.value.rowVersion)
    toast.success('规则已发布')
    publishDialogOpen.value = false
    await fetchRules()
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '发布失败')
  } finally {
    actionSubmitting.value = false
  }
}

function openWithdrawDialog(rule: AdminRuleVO) {
  actionTarget.value = rule
  withdrawDialogOpen.value = true
}

async function confirmWithdraw() {
  if (!actionTarget.value) return
  actionSubmitting.value = true
  try {
    await withdrawAdminRule(actionTarget.value.id, actionTarget.value.rowVersion)
    toast.success('规则已撤回')
    withdrawDialogOpen.value = false
    await fetchRules()
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '撤回失败')
  } finally {
    actionSubmitting.value = false
  }
}

function openDeriveDialog(rule: AdminRuleVO) {
  actionTarget.value = rule
  deriveDialogOpen.value = true
}

async function confirmDerive() {
  if (!actionTarget.value) return
  actionSubmitting.value = true
  try {
    const newId = await deriveAdminRule(actionTarget.value.id, actionTarget.value.rowVersion)
    toast.success('已派生新版本草稿')
    deriveDialogOpen.value = false
    router.push(`/admin/rules/${newId}`)
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '派生新版本失败')
  } finally {
    actionSubmitting.value = false
  }
}

onMounted(() => {
  fetchRules()
})
</script>

<template>
  <AppLayout>
    <div class="rule-list-root">
      <!-- 5.1 页头 -->
      <header class="page-header">
        <div class="header-titles">
          <h1 class="page-title">保修规则</h1>
          <p class="page-subtitle">按品牌与品类维护版本化条款，发布后只能派生新版本。</p>
        </div>
        <div class="header-actions">
          <AppButton to="/admin/rules/new" variant="primary">
            <template #icon>
              <AppIcon name="plus" :size="16" />
            </template>
            新建规则
          </AppButton>
        </div>
      </header>

      <!-- 5.2 筛选区 -->
      <section class="toolbar-section">
        <div class="filter-controls-grid">
          <div class="filter-item search-item">
            <AppInput
              id="ruleSearchInput"
              v-model="keyword"
              placeholder="搜索规则编码或品牌"
              @keydown.enter="handleSearch"
              @blur="handleSearch"
            />
          </div>
          <div class="filter-item">
            <AppSelect
              v-model="categoryCode"
              :options="categoryFilterOptions"
              @update:model-value="handleFilterChange"
            />
          </div>
          <div class="filter-item">
            <AppSelect
              v-model="authorityLevel"
              :options="authorityFilterOptions"
              @update:model-value="handleFilterChange"
            />
          </div>
          <div class="filter-item">
            <AppSelect
              v-model="statusFilter"
              :options="statusFilterOptions"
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

      <!-- 5.4 四种状态与表格展示 -->
      <!-- 加载态骨架屏 -->
      <div v-if="loading" class="skeleton-wrapper" aria-busy="true">
        <AppSkeleton variant="row" :count="6" />
      </div>

      <!-- 出错态 -->
      <div v-else-if="errorMessage" class="state-container">
        <AppState
          variant="error"
          title="规则列表加载失败"
          :description="errorMessage || '请稍后重试'"
        >
          <template #action>
            <AppButton variant="secondary" @click="fetchRules">重新加载</AppButton>
          </template>
        </AppState>
      </div>

      <!-- 筛选无结果 -->
      <div v-else-if="rules.length === 0 && hasActiveFilter" class="state-container">
        <AppState
          variant="empty"
          title="没有符合条件的规则"
          description="换个关键字，或清空筛选条件"
        >
          <template #action>
            <AppButton variant="secondary" @click="handleClearFilter">清空筛选</AppButton>
          </template>
        </AppState>
      </div>

      <!-- 空库 -->
      <div v-else-if="rules.length === 0" class="state-container">
        <AppState
          variant="empty"
          title="还没有保修规则"
          description="先建一条草稿，补齐部件与来源链接后再发布"
        >
          <template #action>
            <AppButton to="/admin/rules/new" variant="primary">新建第一条规则</AppButton>
          </template>
        </AppState>
      </div>

      <!-- 数据表格：严格按 §5.3 与 §4 规范 -->
      <div v-else class="table-root">
        <div class="table-container">
          <table class="rules-table">
            <thead>
              <tr>
                <th scope="col" class="th-rule sticky-col">规则</th>
                <th scope="col" class="th-brand">品牌 / 品类</th>
                <th scope="col" class="th-auth">权威等级</th>
                <th scope="col" class="th-range">生效区间</th>
                <th scope="col" class="th-status">状态</th>
                <th scope="col" class="th-updated">更新时间</th>
                <th scope="col" class="th-actions">操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="r in rules" :key="r.id" class="table-row">
                <!-- 首列吸附 -->
                <td class="td-rule sticky-col">
                  <div class="rule-code-box">
                    <span class="rule-code font-mono">{{ r.ruleCode }}</span>
                    <span class="version-tag font-mono"># v{{ r.versionNo }}</span>
                  </div>
                </td>
                <td class="td-brand">
                  <div class="brand-name">{{ r.brandName }}</div>
                  <div class="category-name">{{ CATEGORY_LABELS[r.categoryCode] ?? r.categoryCode }}</div>
                </td>
                <td class="td-auth">
                  {{ getAuthorityLevelLabel(r.authorityLevel) }}
                </td>
                <td class="td-range tnum">
                  {{ r.effectiveStartDate }} ~ {{ r.effectiveEndDate || '长期有效' }}
                </td>
                <td class="td-status">
                  <RuleStatusBadge :status="getRuleStatus(r)" />
                </td>
                <td class="td-updated tnum">
                  {{ r.updatedAt }}
                </td>
                <!-- 操作列：根据状态精确保留最多 2 个入口 (V3) -->
                <td class="td-actions">
                  <div class="actions-cell">
                    <!-- 草稿：编辑 + 发布 -->
                    <template v-if="getRuleStatus(r) === 'DRAFT'">
                      <AppButton
                        variant="ghost"
                        size="sm"
                        :to="`/admin/rules/${r.id}`"
                      >
                        编辑
                      </AppButton>
                      <AppButton
                        variant="secondary"
                        size="sm"
                        :aria-label="`发布 ${r.ruleCode}#v${r.versionNo}`"
                        @click="openPublishDialog(r)"
                      >
                        发布
                      </AppButton>
                    </template>

                    <!-- 已发布：查看 + 撤回 -->
                    <template v-else-if="getRuleStatus(r) === 'PUBLISHED'">
                      <AppButton
                        variant="ghost"
                        size="sm"
                        :to="`/admin/rules/${r.id}`"
                      >
                        查看
                      </AppButton>
                      <AppButton
                        variant="secondary"
                        size="sm"
                        :aria-label="`撤回 ${r.ruleCode}#v${r.versionNo}`"
                        @click="openWithdrawDialog(r)"
                      >
                        撤回
                      </AppButton>
                    </template>

                    <!-- 已撤回：查看 + 派生新版本 -->
                    <template v-else-if="getRuleStatus(r) === 'WITHDRAWN'">
                      <AppButton
                        variant="ghost"
                        size="sm"
                        :to="`/admin/rules/${r.id}`"
                      >
                        查看
                      </AppButton>
                      <AppButton
                        variant="secondary"
                        size="sm"
                        :aria-label="`由此派生新版本 ${r.ruleCode}#v${r.versionNo}`"
                        @click="openDeriveDialog(r)"
                      >
                        派生新版本
                      </AppButton>
                    </template>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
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

      <!-- V2 弹窗交互：发布确认 -->
      <AppDialog
        v-model:open="publishDialogOpen"
        :title="`确认发布规则 ${actionTarget?.ruleCode}#v${actionTarget?.versionNo}？`"
        description="发布后该版本将生效并参与保修核验，且不可原地修改。"
      >
        <template #footer>
          <AppButton
            variant="secondary"
            :disabled="actionSubmitting"
            @click="publishDialogOpen = false"
          >
            取消
          </AppButton>
          <AppButton
            variant="primary"
            :loading="actionSubmitting"
            @click="confirmPublish"
          >
            发布规则
          </AppButton>
        </template>
      </AppDialog>

      <!-- V2 弹窗交互：撤回确认 -->
      <AppDialog
        v-model:open="withdrawDialogOpen"
        :title="`确认撤回规则 ${actionTarget?.ruleCode}#v${actionTarget?.versionNo}？`"
        description="撤回后该版本不再参与核验，已产生的核验记录不受影响。"
      >
        <template #footer>
          <AppButton
            variant="secondary"
            :disabled="actionSubmitting"
            @click="withdrawDialogOpen = false"
          >
            取消
          </AppButton>
          <AppButton
            variant="danger"
            :loading="actionSubmitting"
            @click="confirmWithdraw"
          >
            撤回规则
          </AppButton>
        </template>
      </AppDialog>

      <!-- V2 弹窗交互：派生确认 -->
      <AppDialog
        v-model:open="deriveDialogOpen"
        title="确认派生新版本？"
        :description="`将基于 ${actionTarget?.ruleCode}#v${actionTarget?.versionNo} 派生新版本草稿，上一版本生效区间会自动收口。`"
      >
        <template #footer>
          <AppButton
            variant="secondary"
            :disabled="actionSubmitting"
            @click="deriveDialogOpen = false"
          >
            取消
          </AppButton>
          <AppButton
            variant="primary"
            :loading="actionSubmitting"
            @click="confirmDerive"
          >
            派生新版本
          </AppButton>
        </template>
      </AppDialog>
    </div>
  </AppLayout>
</template>

<style scoped>
.rule-list-root {
  width: 100%;
}

/* 5.1 页头 */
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

/* 5.2 筛选区 */
.toolbar-section {
  margin-bottom: 24px;
}

.filter-controls-grid {
  display: grid;
  grid-template-columns: repeat(auto-fit, minmax(200px, 1fr));
  gap: 12px;
}

.search-item {
  min-width: 240px;
}

.filter-chip-row {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-top: 12px;
  font-size: var(--text-sm);
  flex-wrap: wrap;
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

/* 5.3 表格 */
.table-root {
  width: 100%;
}

.table-container {
  width: 100%;
  overflow-x: auto;
}

.rules-table {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--text-ui);
  min-width: 860px;
}

.rules-table th {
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

.rules-table td {
  height: 56px;
  padding: 0 12px;
  border-bottom: 1px solid var(--line);
  color: var(--ink-1);
  vertical-align: middle;
}

.table-row:hover {
  background-color: var(--surface-subtle);
}

/* 粘性首列 (仅在滚动时固定) */
.sticky-col {
  position: sticky;
  left: 0;
  background-color: var(--surface);
  z-index: 2;
}

.table-row:hover .sticky-col {
  background-color: var(--surface-subtle);
}

.rules-table th.sticky-col {
  background-color: var(--surface-subtle);
  z-index: 3;
}

.rule-code-box {
  display: flex;
  align-items: center;
  gap: 6px;
  white-space: nowrap;
}

.rule-code {
  font-weight: 600;
  color: var(--ink-1);
}

.version-tag {
  font-size: var(--text-caption);
  color: var(--ink-3);
}

.brand-name {
  font-weight: 500;
  color: var(--ink-1);
}

.category-name {
  font-size: var(--text-caption);
  color: var(--ink-3);
}

.td-auth {
  white-space: nowrap;
}

.td-range {
  white-space: nowrap;
}

.td-updated {
  font-size: var(--text-sm);
  color: var(--ink-3);
  white-space: nowrap;
}

.th-actions,
.td-actions {
  text-align: right;
  white-space: nowrap;
}

.actions-cell {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  justify-content: flex-end;
}

.pagination-footer {
  margin-top: 24px;
  display: flex;
  justify-content: flex-end;
}

.font-mono {
  font-family: var(--font-mono);
}

</style>
