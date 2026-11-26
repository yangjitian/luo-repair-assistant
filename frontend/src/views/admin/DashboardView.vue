<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import AppLayout from '@/components/AppLayout.vue'
import AppButton from '@/components/base/AppButton.vue'
import AppBadge from '@/components/base/AppBadge.vue'
import AppSkeleton from '@/components/base/AppSkeleton.vue'
import AppState from '@/components/base/AppState.vue'
import { getAdminDashboardOverview } from '@/api/admin'
import type { AdminDashboardOverviewVO } from '@/api/types'

const loading = ref(true)
const errorMsg = ref<string | null>(null)
const data = ref<AdminDashboardOverviewVO | null>(null)

const p0RateText = computed(() => {
  if (!data.value) return '0.0%'
  return `${(Number(data.value.p0CoverageRate || 0) * 100).toFixed(1)}%`
})

const maxFaultCount = computed(() => {
  if (!data.value?.topFaultComponents?.length) return 1
  return Math.max(1, ...data.value.topFaultComponents.map((f) => f.count))
})

async function loadOverview() {
  loading.value = true
  errorMsg.value = null
  try {
    data.value = await getAdminDashboardOverview()
  } catch (err: unknown) {
    errorMsg.value = err instanceof Error ? err.message : '加载看板数据失败'
  } finally {
    loading.value = false
  }
}

onMounted(loadOverview)
</script>

<template>
  <AppLayout>
    <div class="admin-page">
      <header class="admin-header">
        <div>
          <h1 class="admin-title">运营看板</h1>
          <p class="admin-subtitle">实时聚合核验规模、P0 机型报价覆盖率、三级漏斗分布与未收录机型热点。</p>
        </div>
        <div class="admin-actions">
          <AppButton to="/admin/models/new" variant="primary">+ 新增机型</AppButton>
          <AppButton to="/admin/unmatched-queue" variant="secondary">查看未命中队列</AppButton>
        </div>
      </header>

      <div v-if="loading" class="admin-card">
        <AppSkeleton variant="block" :count="3" />
      </div>

      <div v-else-if="errorMsg" class="admin-card">
        <AppState variant="error" :title="errorMsg">
          <template #action>
            <AppButton variant="primary" @click="loadOverview">重新加载</AppButton>
          </template>
        </AppState>
      </div>

      <template v-else-if="data">
        <!-- 核心指标 4 卡 -->
        <section class="kpi-grid">
          <div class="kpi-card">
            <span class="kpi-label">累计核验留档次数</span>
            <strong class="kpi-value tnum">{{ data.totalVerifyCount }}</strong>
            <span class="kpi-meta">当前启用召回计划 {{ data.activeRecallCount }} 项</span>
          </div>

          <div class="kpi-card">
            <span class="kpi-label">已上架手机机型</span>
            <strong class="kpi-value tnum">{{ data.totalModelCount }}</strong>
            <span class="kpi-meta">含官方报价 {{ data.pricedModelCount }} 款</span>
          </div>

          <div class="kpi-card">
            <span class="kpi-label">P0 核心机型覆盖率</span>
            <strong class="kpi-value tnum kpi-accent">{{ p0RateText }}</strong>
            <span class="kpi-meta">已覆盖 {{ data.p0PricedCount }} / {{ data.p0ModelCount }} 款核心机型</span>
          </div>

          <div class="kpi-card">
            <span class="kpi-label">待收录未命中机型</span>
            <strong class="kpi-value tnum" :class="{ 'kpi-warn': data.pendingUnmatchedCount > 0 }">
              {{ data.pendingUnmatchedCount }}
            </strong>
            <span class="kpi-meta">
              <RouterLink to="/admin/unmatched-queue" class="op-link">前往处理缺口 →</RouterLink>
            </span>
          </div>
        </section>

        <!-- 中部图表区：三级漏斗分布 + 高频故障 Top 5 -->
        <section class="charts-grid">
          <div class="admin-card">
            <h2 class="section-heading">三级漏斗判定分布</h2>
            <div class="bar-list">
              <div v-for="t in data.tierDistribution" :key="t.tier" class="bar-item">
                <div class="bar-head">
                  <span class="bar-name">{{ t.label }}</span>
                  <span class="bar-num tnum">
                    {{ t.count }} 次 ({{ (Number(t.ratio || 0) * 100).toFixed(1) }}%)
                  </span>
                </div>
                <div class="bar-track">
                  <div
                    class="bar-fill"
                    :class="`tier-fill-${t.tier}`"
                    :style="{ width: `${Math.min(100, Number(t.ratio || 0) * 100)}%` }"
                  />
                </div>
              </div>
            </div>
          </div>

          <div class="admin-card">
            <h2 class="section-heading">高频故障部件 Top 5</h2>
            <div v-if="data.topFaultComponents.length === 0" class="empty-hint">暂无核验故障统计数据</div>
            <div v-else class="bar-list">
              <div v-for="f in data.topFaultComponents" :key="f.componentType" class="bar-item">
                <div class="bar-head">
                  <span class="bar-name">{{ f.label }} <code class="comp-code">{{ f.componentType }}</code></span>
                  <span class="bar-num tnum">{{ f.count }} 次</span>
                </div>
                <div class="bar-track">
                  <div
                    class="bar-fill fault-fill"
                    :style="{ width: `${Math.round((f.count / maxFaultCount) * 100)}%` }"
                  />
                </div>
              </div>
            </div>
          </div>
        </section>

        <!-- 底部：高热待收录机型 Top 5 -->
        <section class="admin-card">
          <div class="section-top">
            <h2 class="section-heading">高热待收录机型 Top 5</h2>
            <RouterLink to="/admin/unmatched-queue" class="op-link">全部待收录队列 →</RouterLink>
          </div>
          <div v-if="data.topUnmatchedModels.length === 0" class="empty-hint">
            当前无待处理未命中机型，知识库覆盖良好。
          </div>
          <div v-else class="admin-table-wrap">
            <table class="admin-table">
              <thead>
                <tr>
                  <th>用户输入品牌</th>
                  <th>用户输入型号</th>
                  <th>累计查询频次</th>
                  <th>最近查询时间</th>
                  <th>状态</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="item in data.topUnmatchedModels" :key="item.id">
                  <td>{{ item.rawBrand || '未指定' }}</td>
                  <td><strong>{{ item.rawModel }}</strong></td>
                  <td class="tnum">{{ item.hitCount }}</td>
                  <td class="tnum">{{ item.lastQueriedAt }}</td>
                  <td>
                    <AppBadge kind="status" tone="warning">{{ item.status }}</AppBadge>
                  </td>
                  <td>
                    <RouterLink
                      :to="{
                        path: '/admin/models/new',
                        query: {
                          brand: item.rawBrand || '',
                          modelName: item.rawModel,
                          queueId: String(item.id),
                        },
                      }"
                      class="op-link"
                    >
                      一键建档 →
                    </RouterLink>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>
      </template>
    </div>
  </AppLayout>
</template>

<style scoped>
@import '@/styles/admin.css';

.kpi-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.kpi-card {
  background: var(--c-surface);
  border: 1px solid var(--c-line);
  border-radius: 14px;
  padding: 18px 20px;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.kpi-label {
  font-size: var(--t-sm);
  color: var(--c-ink-3);
  font-weight: 600;
}

.kpi-value {
  font-size: 30px;
  line-height: 1.15;
  color: var(--c-ink);
}

.kpi-accent {
  color: var(--c-primary);
}

.kpi-warn {
  color: var(--c-warning-ink);
}

.kpi-meta {
  font-size: var(--t-sm);
  color: var(--c-ink-3);
}

.charts-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.section-heading {
  margin: 0 0 14px;
  font-size: 16px;
  font-weight: 700;
  color: var(--c-ink);
}

.section-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 12px;
}

.section-top .section-heading {
  margin-bottom: 0;
}

.bar-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.bar-head {
  display: flex;
  justify-content: space-between;
  font-size: var(--t-ui);
  margin-bottom: 5px;
}

.bar-name {
  color: var(--c-ink-2);
  font-weight: 600;
}

.bar-num {
  color: var(--c-ink-3);
}

.comp-code {
  font-family: var(--f-mono);
  font-size: 11px;
  background: var(--c-deep-soft);
  padding: 1px 5px;
  border-radius: 4px;
  margin-left: 4px;
}

.bar-track {
  height: 8px;
  border-radius: 999px;
  background: var(--c-sunken);
  overflow: hidden;
}

.bar-fill {
  height: 100%;
  border-radius: 999px;
  transition: width 0.3s ease;
}

.tier-fill-0 { background: var(--c-warning); }
.tier-fill-1 { background: var(--c-success); }
.tier-fill-2 { background: var(--c-info); }
.tier-fill-3 { background: var(--c-primary); }
.fault-fill { background: var(--c-accent); }

.empty-hint {
  padding: 20px 0;
  text-align: center;
  color: var(--c-ink-3);
  font-size: var(--t-ui);
}

@media (max-width: 1024px) {
  .kpi-grid { grid-template-columns: repeat(2, minmax(0, 1fr)); }
  .charts-grid { grid-template-columns: 1fr; }
}
</style>
