<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import AppLayout from '@/components/AppLayout.vue'
import AppButton from '@/components/base/AppButton.vue'
import AppInput from '@/components/base/AppInput.vue'
import AppSelect from '@/components/base/AppSelect.vue'
import AppBadge from '@/components/base/AppBadge.vue'
import AppPagination from '@/components/base/AppPagination.vue'
import AppDrawer from '@/components/base/AppDrawer.vue'
import AppSkeleton from '@/components/base/AppSkeleton.vue'
import AppState from '@/components/base/AppState.vue'
import { getAdminAuditLogDetail, listAdminBrands, pageAdminAuditLogs } from '@/api/admin'
import type { AdminAuditLogQueryPayload, AdminAuditLogVO, BrandPolicyVO } from '@/api/types'
import { useToast } from '@/composables/useToast'

const toast = useToast()

const loading = ref(true)
const records = ref<AdminAuditLogVO[]>([])
const total = ref(0)
const brands = ref<BrandPolicyVO[]>([])

const query = reactive<AdminAuditLogQueryPayload>({
  brand: '',
  model: '',
  verdictLevel: undefined,
  degradedOnly: false,
  startDate: '',
  endDate: '',
  page: 1,
  size: 20,
})

const levelSelect = ref('ALL')

const brandOptions = computed(() => [
  { label: '全部品牌', value: '' },
  ...brands.value.map((b) => ({ label: `${b.brandCn} (${b.brand})`, value: b.brand })),
])

const drawerOpen = ref(false)
const detail = ref<AdminAuditLogVO | null>(null)
const detailLoading = ref(false)

async function loadBrands() {
  try {
    brands.value = await listAdminBrands()
  } catch {
    brands.value = []
  }
}

async function fetchLogs() {
  loading.value = true
  try {
    query.verdictLevel = levelSelect.value === 'ALL' ? undefined : Number(levelSelect.value)
    const res = await pageAdminAuditLogs({
      ...query,
      startDate: query.startDate || undefined,
      endDate: query.endDate || undefined,
    })
    records.value = res.records || []
    total.value = res.total || 0
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '加载审计记录失败')
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  query.page = 1
  fetchLogs()
}

function handlePageChange(p: number) {
  query.page = p
  fetchLogs()
}

async function openDetailDrawer(id: number) {
  drawerOpen.value = true
  detailLoading.value = true
  detail.value = null
  try {
    detail.value = await getAdminAuditLogDetail(id)
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '获取详情失败')
    drawerOpen.value = false
  } finally {
    detailLoading.value = false
  }
}

function tierTone(level: number): string {
  if (level === 0) return 'warning'
  if (level === 1 || level === 6) return 'success'
  if (level === 2) return 'info'
  return 'primary'
}

onMounted(async () => {
  await loadBrands()
  await fetchLogs()
})
</script>

<template>
  <AppLayout>
    <div class="admin-page">
      <header class="admin-header">
        <div>
          <h1 class="admin-title">核验记录审计（只读脱敏）</h1>
          <p class="admin-subtitle">排查规则命中情况、降级触发原因与账目对比，所有账号与序列号敏感信息已严格脱敏。</p>
        </div>
      </header>

      <section class="admin-card admin-filter-bar">
        <div class="admin-filter-item">
          <AppSelect v-model="query.brand" :options="brandOptions" @change="handleSearch" />
        </div>
        <div class="admin-filter-search">
          <AppInput v-model="query.model" placeholder="型号关键字搜索" @keyup.enter="handleSearch" />
        </div>
        <div class="admin-filter-item">
          <AppSelect
            v-model="levelSelect"
            :options="[
              { label: '全部层级', value: 'ALL' },
              { label: 'Tier 0 · 信息冲突拦截', value: '0' },
              { label: 'Tier 1 · 法定/召回免费', value: '1' },
              { label: 'Tier 2 · 商业保障理赔', value: '2' },
              { label: 'Tier 3 · 自费维修/换新', value: '3' },
            ]"
            @change="handleSearch"
          />
        </div>
        <AppInput v-model="query.startDate" type="date" style="width: 150px" />
        <AppInput v-model="query.endDate" type="date" style="width: 150px" />
        <label class="switch-pill">
          <input v-model="query.degradedOnly" type="checkbox" @change="handleSearch" />
          <span>仅看降级样本</span>
        </label>
        <AppButton variant="primary" @click="handleSearch">筛选</AppButton>
      </section>

      <section class="admin-card">
        <AppSkeleton v-if="loading" variant="row" :count="8" />
        <AppState v-else-if="records.length === 0" variant="empty" title="未检索到核验记录" />
        <div v-else class="admin-table-wrap">
          <table class="admin-table">
            <thead>
              <tr>
                <th>ID / 脱敏用户</th>
                <th>设备快照</th>
                <th>命中层级与结论</th>
                <th>估价 / 残值 / 换新</th>
                <th>来源与降级</th>
                <th>核验时间</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="r in records" :key="r.id">
                <td class="tnum">
                  <strong>#{{ r.id }}</strong>
                  <div class="muted-text">{{ r.userMask }}</div>
                </td>
                <td>
                  <strong>{{ r.assetBrandSnapshot || '—' }}</strong>
                  <div>{{ r.assetModelSnapshot || '—' }}</div>
                </td>
                <td>
                  <AppBadge kind="verdict" :tone="tierTone(r.verdictLevel)">
                    Tier {{ r.verdictLevel }} · {{ r.overallVerdict || r.verdictStatus }}
                  </AppBadge>
                  <div class="muted-text" style="margin-top: 4px; max-width: 240px">
                    {{ r.coreReason || '—' }}
                  </div>
                </td>
                <td class="tnum">
                  <div>修: {{ r.estimatedOfficialRepairFee !== null ? `¥${r.estimatedOfficialRepairFee}` : '—' }}</div>
                  <div>残: {{ r.currentResaleValue !== null ? `¥${r.currentResaleValue}` : '暂无' }}</div>
                  <AppBadge v-if="r.replaceRecommendation && r.replaceRecommendation !== 'NONE'" kind="status" tone="warning">
                    {{ r.replaceRecommendation }}
                  </AppBadge>
                </td>
                <td>
                  <AppBadge kind="source" :tone="r.degraded ? 'warning' : 'success'">
                    {{ r.degraded ? '触发降级' : (r.dataSourceGrade || 'LOCAL_RULE') }}
                  </AppBadge>
                </td>
                <td class="tnum">{{ r.createdAt }}</td>
                <td>
                  <button type="button" class="op-link" @click="openDetailDrawer(r.id)">查看快照</button>
                </td>
              </tr>
            </tbody>
          </table>
        </div>

        <div v-if="total > (query.size || 20)" style="margin-top: 16px">
          <AppPagination :page="query.page || 1" :page-size="query.size || 20" :total="total" @update:page="handlePageChange" />
        </div>
      </section>

      <!-- 只读审计快照详情抽屉 -->
      <AppDrawer v-model:open="drawerOpen" :title="detail ? `审计快照 #${detail.id}` : '审计快照详情'" :width="540">
        <AppSkeleton v-if="detailLoading" variant="block" :count="2" />
        <div v-else-if="detail" class="audit-detail">
          <div class="detail-box">
            <div><strong>脱敏主体：</strong>{{ detail.userMask }}</div>
            <div><strong>设备快照：</strong>{{ detail.assetBrandSnapshot }} · {{ detail.assetModelSnapshot }}</div>
            <div><strong>起算 / 到期：</strong>{{ detail.calcStartDate || '—' }} 至 {{ detail.calcExpDate || '—' }}</div>
            <div><strong>综合结论：</strong>Tier {{ detail.verdictLevel }} · {{ detail.overallVerdict }}</div>
            <div><strong>核心理由：</strong>{{ detail.coreReason || '—' }}</div>
            <div><strong>行动建议：</strong>{{ detail.overallAdvice || '—' }}</div>
            <div v-if="detail.replaceReason"><strong>换新算账：</strong>{{ detail.replaceReason }}</div>
          </div>

          <div v-if="detail.faultDispositions?.length" class="detail-box">
            <h3 class="detail-sub">逐项故障判定</h3>
            <div v-for="(d, i) in detail.faultDispositions" :key="i" class="disp-item">
              <div class="disp-top">
                <strong>{{ d.faultName }}</strong>
                <span class="tnum">Tier {{ d.hitTier }} · {{ d.verdictAction }}</span>
              </div>
              <div class="muted-text">{{ d.reasonSummary }}</div>
            </div>
          </div>
        </div>
      </AppDrawer>
    </div>
  </AppLayout>
</template>

<style scoped>
@import '@/styles/admin.css';

.muted-text {
  font-size: 12px;
  color: var(--c-ink-3);
}

.audit-detail {
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.detail-box {
  background: var(--c-surface-2);
  border: 1px solid var(--c-line);
  border-radius: 10px;
  padding: 12px 14px;
  font-size: var(--t-ui);
  line-height: 1.7;
}

.detail-sub {
  margin: 0 0 8px;
  font-size: 14px;
  font-weight: 700;
}

.disp-item {
  padding: 8px 0;
  border-bottom: 1px dashed var(--c-line);
}

.disp-item:last-child {
  border-bottom: none;
}

.disp-top {
  display: flex;
  justify-content: space-between;
  gap: 8px;
}
</style>
