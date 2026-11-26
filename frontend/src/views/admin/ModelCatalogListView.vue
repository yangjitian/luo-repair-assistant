<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { RouterLink } from 'vue-router'
import AppLayout from '@/components/AppLayout.vue'
import AppButton from '@/components/base/AppButton.vue'
import AppInput from '@/components/base/AppInput.vue'
import AppSelect from '@/components/base/AppSelect.vue'
import AppBadge from '@/components/base/AppBadge.vue'
import AppPagination from '@/components/base/AppPagination.vue'
import AppDialog from '@/components/base/AppDialog.vue'
import AppSkeleton from '@/components/base/AppSkeleton.vue'
import AppState from '@/components/base/AppState.vue'
import {
  deleteAdminModel,
  exportAdminModels,
  importAdminModels,
  listAdminBrands,
  pageAdminModels,
  toggleAdminModelStatus,
} from '@/api/admin'
import type {
  AdminModelImportResultVO,
  AdminModelQueryPayload,
  AdminModelSavePayload,
  AdminModelVO,
  BrandPolicyVO,
} from '@/api/types'
import { useToast } from '@/composables/useToast'

const toast = useToast()

const loading = ref(true)
const records = ref<AdminModelVO[]>([])
const total = ref(0)
const brands = ref<BrandPolicyVO[]>([])

const query = reactive<AdminModelQueryPayload>({
  brand: '',
  series: '',
  keyword: '',
  tier: 'ALL',
  status: 'ALL',
  gapType: 'ALL',
  page: 1,
  size: 20,
})

const gapOnly = computed({
  get: () => query.gapType !== 'ALL',
  set: (v: boolean) => {
    query.gapType = v ? 'ANY_GAP' : 'ALL'
    query.page = 1
    fetchModels()
  },
})

const brandOptions = computed(() => [
  { label: '全部品牌', value: '' },
  ...brands.value.map((b) => ({ label: `${b.brandCn} (${b.brand})`, value: b.brand })),
])

const importDialogOpen = ref(false)
const importMode = ref<'UPSERT' | 'INSERT_ONLY'>('UPSERT')
const importJsonText = ref('')
const importPreview = ref<AdminModelImportResultVO | null>(null)
const importing = ref(false)

const deleteTarget = ref<AdminModelVO | null>(null)

async function loadBrands() {
  try {
    brands.value = await listAdminBrands()
  } catch {
    brands.value = []
  }
}

async function fetchModels() {
  loading.value = true
  try {
    const res = await pageAdminModels(query)
    records.value = res.records || []
    total.value = res.total || 0
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '加载机型库失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.page = 1
  fetchModels()
}

function handlePageChange(p: number) {
  query.page = p
  fetchModels()
}

async function handleToggleStatus(m: AdminModelVO) {
  const next = m.status === 'ACTIVE' ? 'INACTIVE' : 'ACTIVE'
  try {
    await toggleAdminModelStatus(m.modelId, next)
    toast.success(`${m.modelName} 已${next === 'ACTIVE' ? '上架' : '下架'}，用户端已实时同步`)
    await fetchModels()
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '操作失败')
  }
}

async function confirmDelete() {
  if (!deleteTarget.value) return
  try {
    await deleteAdminModel(deleteTarget.value.modelId)
    toast.success(`已软删除机型 ${deleteTarget.value.modelName}`)
    deleteTarget.value = null
    await fetchModels()
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '删除失败')
  }
}

function openImportDialog() {
  importPreview.value = null
  importDialogOpen.value = true
}

function handleJsonFileSelect(event: Event) {
  const input = event.target as HTMLInputElement
  const file = input.files?.[0]
  if (!file) return
  const reader = new FileReader()
  reader.onload = () => {
    importJsonText.value = String(reader.result || '')
    importPreview.value = null
  }
  reader.readAsText(file, 'utf-8')
}

async function runImport(dryRun: boolean) {
  let parsed: AdminModelSavePayload[]
  try {
    const raw = JSON.parse(importJsonText.value)
    parsed = Array.isArray(raw) ? raw : (raw.items || [])
    if (!Array.isArray(parsed) || parsed.length === 0) {
      toast.error('JSON 内容须为非空机型数组')
      return
    }
  } catch {
    toast.error('JSON 解析失败，请检查语法')
    return
  }
  importing.value = true
  try {
    const res = await importAdminModels({
      mode: importMode.value,
      dryRun,
      items: parsed,
    })
    importPreview.value = res
    if (!dryRun && res.committed) {
      toast.success(`批量导入成功：新增 ${res.insertCount} 条，更新 ${res.updateCount} 条`)
      importDialogOpen.value = false
      await fetchModels()
    }
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '导入失败')
  } finally {
    importing.value = false
  }
}

async function handleExport() {
  try {
    const data = await exportAdminModels(query)
    const blob = new Blob([JSON.stringify(data, null, 2)], { type: 'application/json;charset=utf-8' })
    const url = URL.createObjectURL(blob)
    const a = document.createElement('a')
    a.href = url
    a.download = `models-export-${new Date().toISOString().slice(0, 10)}.json`
    a.click()
    URL.revokeObjectURL(url)
    toast.success(`已导出 ${data.length} 条机型与报价 JSON`)
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '导出失败')
  }
}

onMounted(async () => {
  await loadBrands()
  await fetchModels()
})
</script>

<template>
  <AppLayout>
    <div class="admin-page">
      <header class="admin-header">
        <div>
          <h1 class="admin-title">机型与备件报价库</h1>
          <p class="admin-subtitle">维护机型档案、型号别名与官方备件报价，修改保存后立即刷新用户端归一化匹配缓存。</p>
        </div>
        <div class="admin-actions">
          <AppButton variant="secondary" @click="openImportDialog">批量导入 JSON</AppButton>
          <AppButton variant="secondary" @click="handleExport">导出 JSON</AppButton>
          <AppButton to="/admin/models/new" variant="primary">+ 新增机型</AppButton>
        </div>
      </header>

      <section class="admin-card admin-filter-bar">
        <div class="admin-filter-item">
          <AppSelect v-model="query.brand" :options="brandOptions" @change="handleSearch" />
        </div>
        <div class="admin-filter-item">
          <AppInput v-model="query.series" placeholder="系列筛选 (如 Mate)" @keyup.enter="handleSearch" />
        </div>
        <div class="admin-filter-search">
          <AppInput v-model="query.keyword" placeholder="型号名称 / modelId / 别名 (如 16p)" @keyup.enter="handleSearch" />
        </div>
        <div class="admin-filter-item">
          <AppSelect
            v-model="query.tier"
            :options="[
              { label: '全部置信度', value: 'ALL' },
              { label: 'P0 核心旗舰', value: 'P0' },
              { label: 'P1 常规机型', value: 'P1' },
              { label: 'P2 长尾机型', value: 'P2' },
            ]"
            @change="handleSearch"
          />
        </div>
        <div class="admin-filter-item">
          <AppSelect
            v-model="query.gapType"
            :options="[
              { label: '全部数据', value: 'ALL' },
              { label: '任意数据缺口', value: 'ANY_GAP' },
              { label: '缺官方报价', value: 'MISSING_PRICE' },
              { label: '缺残值数据', value: 'MISSING_RESALE' },
              { label: '待管理员核实', value: 'UNVERIFIED' },
            ]"
            @change="handleSearch"
          />
        </div>
        <label class="switch-pill">
          <input v-model="gapOnly" type="checkbox" />
          <span>仅看数据缺口</span>
        </label>
        <AppButton variant="primary" @click="handleSearch">搜索</AppButton>
      </section>

      <section class="admin-card">
        <AppSkeleton v-if="loading" variant="row" :count="8" />
        <AppState v-else-if="records.length === 0" variant="empty" title="未找到匹配的机型记录" />
        <div v-else class="admin-table-wrap">
          <table class="admin-table">
            <thead>
              <tr>
                <th>品牌 / 系列</th>
                <th>型号名称与编码</th>
                <th>发布日</th>
                <th>置信度 / 形态</th>
                <th>备件报价</th>
                <th>残值基线</th>
                <th>状态</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="m in records" :key="m.modelId">
                <td>
                  <div><strong>{{ m.brand }}</strong> <span class="muted-text">{{ m.subBrand }}</span></div>
                  <div class="muted-text">{{ m.series || '未分系列' }}</div>
                </td>
                <td>
                  <strong>{{ m.modelName }}</strong>
                  <div class="tnum muted-text">{{ m.modelId }}</div>
                </td>
                <td class="tnum">{{ m.releaseDate || '—' }}</td>
                <td>
                  <div class="chip-list">
                    <AppBadge kind="neutral" :tone="m.tier === 'P0' ? 'primary' : 'neutral'">{{ m.tier }}</AppBadge>
                    <AppBadge kind="neutral" tone="neutral">{{ m.formFactor === 'foldable' ? '折叠屏' : '直板' }}</AppBadge>
                    <AppBadge kind="status" :tone="m.verified ? 'success' : 'warning'">
                      {{ m.verified ? '已核实' : '未核实' }}
                    </AppBadge>
                  </div>
                </td>
                <td>
                  <AppBadge kind="status" :tone="m.missingPrice ? 'warning' : 'success'">
                    {{ m.missingPrice ? '缺报价' : `${m.priceCount} 项报价` }}
                  </AppBadge>
                </td>
                <td>
                  <span v-if="!m.missingResale" class="tnum">
                    {{ m.resaleValue ? `¥${m.resaleValue}` : (m.launchPrice ? `指导 ¥${m.launchPrice}` : '内置估算') }}
                  </span>
                  <AppBadge v-else kind="status" tone="warning">缺残值</AppBadge>
                </td>
                <td>
                  <AppBadge kind="status" :tone="m.status === 'ACTIVE' ? 'success' : 'neutral'">
                    {{ m.status === 'ACTIVE' ? '上架' : '下架' }}
                  </AppBadge>
                </td>
                <td>
                  <div class="row-ops">
                    <RouterLink :to="`/admin/models/${encodeURIComponent(m.modelId)}`" class="op-link">编辑</RouterLink>
                    <button type="button" class="op-link op-link-muted" @click="handleToggleStatus(m)">
                      {{ m.status === 'ACTIVE' ? '下架' : '上架' }}
                    </button>
                    <button type="button" class="op-link op-link-danger" @click="deleteTarget = m">删除</button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div v-if="total > (query.size || 20)" style="margin-top: 16px">
          <AppPagination :page="query.page || 1" :page-size="query.size || 20" :total="total" @update:page="handlePageChange" />
        </div>
      </section>

      <!-- 批量导入 JSON 弹窗 -->
      <AppDialog v-model:open="importDialogOpen" title="批量导入机型与报价 (JSON)" size="lg">
        <div class="import-body">
          <div class="import-controls">
            <AppSelect
              v-model="importMode"
              :options="[
                { label: '覆盖更新并新增 (UPSERT)', value: 'UPSERT' },
                { label: '仅新增跳过已存在 (INSERT_ONLY)', value: 'INSERT_ONLY' },
              ]"
            />
            <input type="file" accept=".json,application/json" @change="handleJsonFileSelect" />
          </div>

          <textarea
            v-model="importJsonText"
            class="json-textarea"
            rows="10"
            placeholder='[{"brand":"huawei","modelName":"Mate X6 Pro","series":"Mate","releaseDate":"2025-10-01","aliases":["matex6p"],"prices":[{"partKey":"screen","officialPrice":3999}]}]'
          />

          <div v-if="importPreview" class="preview-summary">
            <div>
              <strong>预校验摘要：</strong>
              总计 {{ importPreview.totalCount }} 条 · 预计新增 {{ importPreview.insertCount }} ·
              更新 {{ importPreview.updateCount }} · 跳过 {{ importPreview.skippedCount }} ·
              拦截错误 {{ importPreview.errorCount }} 条
            </div>
            <ul v-if="importPreview.errors?.length" class="error-list">
              <li v-for="e in importPreview.errors" :key="e.index">
                第 {{ e.index + 1 }} 行 [{{ e.modelName || e.modelId }}]：{{ e.reason }}
              </li>
            </ul>
          </div>
        </div>

        <template #footer>
          <AppButton variant="secondary" @click="importDialogOpen = false">关闭</AppButton>
          <AppButton variant="secondary" :loading="importing" @click="runImport(true)">预校验摘要</AppButton>
          <AppButton
            variant="primary"
            :loading="importing"
            :disabled="Boolean(importPreview && importPreview.errorCount > 0)"
            @click="runImport(false)"
          >
            确认入库
          </AppButton>
        </template>
      </AppDialog>

      <!-- 删除确认弹窗 -->
      <AppDialog
        :open="Boolean(deleteTarget)"
        title="确认删除机型"
        :description="`软删除 ${deleteTarget?.modelName || ''} 后将不再出现在用户端检索中，已留档的消费者历史核验报告不受影响。`"
        size="sm"
        @update:open="!$event && (deleteTarget = null)"
      >
        <template #footer>
          <AppButton variant="secondary" @click="deleteTarget = null">取消</AppButton>
          <AppButton variant="danger" @click="confirmDelete">确认软删除</AppButton>
        </template>
      </AppDialog>
    </div>
  </AppLayout>
</template>

<style scoped>
@import '@/styles/admin.css';

.muted-text {
  font-size: 12px;
  color: var(--c-ink-3);
}

.import-body {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.import-controls {
  display: flex;
  gap: 12px;
  align-items: center;
  flex-wrap: wrap;
}

.json-textarea {
  width: 100%;
  padding: 10px 12px;
  font-family: var(--f-mono);
  font-size: 12px;
  border: 1px solid var(--c-line);
  border-radius: 10px;
  background: var(--c-surface-2);
  color: var(--c-ink);
  resize: vertical;
}

.preview-summary {
  padding: 12px;
  border-radius: 10px;
  background: var(--c-surface-2);
  border: 1px solid var(--c-line);
  font-size: var(--t-ui);
}

.error-list {
  margin: 8px 0 0;
  padding-left: 18px;
  color: var(--c-danger);
  font-size: 12px;
}
</style>
