<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import AppLayout from '@/components/AppLayout.vue'
import AppButton from '@/components/base/AppButton.vue'
import AppBadge from '@/components/base/AppBadge.vue'
import AppSkeleton from '@/components/base/AppSkeleton.vue'
import AppState from '@/components/base/AppState.vue'
import DigitizedResultCard from '@/components/verify/DigitizedResultCard.vue'
import { getAssetDetail } from '@/api/asset'
import { getVerifyRecordDetail, listPhoneModels } from '@/api/verify'
import { ApiError } from '@/api/request'
import type { FactAnswer, PhoneModelVO, VerifyRecordDetailVO } from '@/api/types'
import { FACT_ANSWER_LABELS, getComponentTypeLabel } from '@/config/verify'

const route = useRoute()

const record = ref<VerifyRecordDetailVO | null>(null)
const associatedModelObj = ref<PhoneModelVO | null>(null)
const recordWarrantyType = ref<string>('NONE')
const recordWarrantyEndDate = ref<string>('')
const recordDeductible = ref<number | undefined>(undefined)

const loading = ref(true)
const isNotFound = ref(false)
const errorMessage = ref<string | null>(null)

const recordId = computed(() => Number(route.params.id))

const assetSnapshotName = computed(() => {
  if (!record.value) return '—'
  const brand = record.value.assetBrandSnapshot?.trim() || ''
  const model = record.value.assetModelSnapshot?.trim() || ''
  if (!brand && !model) return '—'
  return `${brand} ${model}`.trim()
})

const factAnswerEntries = computed(() => {
  if (!record.value?.factAnswers) return []
  return Object.entries(record.value.factAnswers) as Array<[string, FactAnswer]>
})

async function loadRecord() {
  const id = recordId.value
  if (!id || Number.isNaN(id)) {
    isNotFound.value = true
    loading.value = false
    return
  }

  loading.value = true
  isNotFound.value = false
  errorMessage.value = null

  try {
    const data = await getVerifyRecordDetail(id)
    record.value = data

    // 1. 若有关联资产，补全附加商业保障
    if (data.assetId) {
      try {
        const asset = await getAssetDetail(data.assetId)
        if (asset.extendedWarranties && asset.extendedWarranties.length > 0) {
          const ext = asset.extendedWarranties[0]
          if (ext) {
            recordWarrantyType.value = ext.warrantyType || 'OFFICIAL_EXTENDED'
            recordWarrantyEndDate.value = ext.endDate || ''
            recordDeductible.value = ext.deductibleAmount ?? undefined
          }
        }
      } catch {
        // 忽略资产扩展读取异常
      }
    }

    // 2. 匹配机型库，补全残值、上市价格与系统生命周期
    if (data.assetBrandSnapshot) {
      try {
        const models = await listPhoneModels('', data.assetBrandSnapshot, 150)
        if (models && models.length > 0) {
          const snap = (data.assetModelSnapshot || '').toLowerCase().replaceAll(/\s+/g, '')
          const found = models.find(
            (m) =>
              m.modelName.toLowerCase().replaceAll(/\s+/g, '') === snap ||
              m.modelId.toLowerCase() === snap ||
              (m.aliases && m.aliases.toLowerCase().includes(snap)),
          )
          if (found) {
            associatedModelObj.value = found
          }
        }
      } catch {
        // 忽略机型缓存读取异常
      }
    }
  } catch (err: unknown) {
    if (err instanceof ApiError && err.code === 404) {
      isNotFound.value = true
    } else {
      errorMessage.value = err instanceof Error ? err.message : '加载记录失败'
    }
  } finally {
    loading.value = false
  }
}

onMounted(() => {
  loadRecord()
})
</script>

<template>
  <AppLayout>
    <div class="record-detail-root">
      <!-- 加载态 -->
      <div v-if="loading" class="skeleton-wrapper" aria-busy="true">
        <AppSkeleton variant="block" :count="3" />
      </div>

      <!-- 不存在 / 无权态 -->
      <div v-else-if="isNotFound" class="state-wrapper">
        <AppState
          variant="empty"
          title="该核验记录不存在或无权查看"
          description="记录可能已被删除，或属于其他账号"
        >
          <template #action>
            <AppButton to="/verify/records" variant="primary">
              返回核验记录
            </AppButton>
          </template>
        </AppState>
      </div>

      <!-- 其他错误态 -->
      <div v-else-if="errorMessage" class="state-wrapper">
        <AppState
          variant="error"
          title="记录加载失败"
          :description="errorMessage"
        >
          <template #action>
            <AppButton variant="secondary" @click="loadRecord">
              重新加载
            </AppButton>
          </template>
        </AppState>
      </div>

      <!-- 正常详情双栏主体 -->
      <div v-else-if="record" class="detail-content">
        <!-- 页头导航 -->
        <header class="detail-header">
          <div class="header-back-line">
            <AppButton variant="link" to="/verify/records" class="back-link">
              ← 返回核验记录
            </AppButton>
          </div>
          <div class="header-main-line">
            <div class="header-title-area">
              <div class="title-with-badge">
                <h1 class="page-title">核验记录 #{{ record.id }}</h1>
                <AppBadge v-if="record.nextAction?.reused" kind="status" tone="neutral">
                  复用
                </AppBadge>
              </div>
              <div v-if="record.nextAction?.reused && record.nextAction.sourceRecordId" class="reused-hint font-mono">
                与 #{{ record.nextAction.sourceRecordId }} 输入相同，复用此前核验结果
              </div>
              <div class="created-time tnum">留档于 {{ record.createdAt }}</div>
            </div>
            <div class="header-actions">
              <AppButton
                variant="secondary"
                :to="'/verify/records/' + record.id + '/print'"
              >
                打印结论
              </AppButton>
            </div>
          </div>
        </header>

        <!-- 双栏网格：左栏申报事实，右栏数字化结果 -->
        <div class="record-dual-grid">
          <!-- 左栏：已申报事实清单 -->
          <div class="record-left-col">
            <!-- 1. 申报设备与凭证卡片 -->
            <section class="fact-card">
              <h2 class="card-title">1. 设备与凭证事实</h2>
              <dl class="info-dl">
                <div class="info-row">
                  <dt class="info-dt">申报机型</dt>
                  <dd class="info-dd font-bold">{{ assetSnapshotName }}</dd>
                </div>
                <div class="info-row">
                  <dt class="info-dt">保修起算日</dt>
                  <dd class="info-dd tnum">{{ record.calcStartDate || '—' }}</dd>
                </div>
                <div class="info-row">
                  <dt class="info-dt">法定质保期</dt>
                  <dd class="info-dd tnum">{{ record.appliedWarrantyMonths || 12 }} 个月</dd>
                </div>
                <div class="info-row">
                  <dt class="info-dt">质保到期日</dt>
                  <dd class="info-dd tnum">{{ record.calcExpDate || '已过保' }}</dd>
                </div>
                <div class="info-row">
                  <dt class="info-dt">核验基准日</dt>
                  <dd class="info-dd tnum">{{ record.reportDate }}</dd>
                </div>
                <div v-if="record.resaleAssessment" class="info-row">
                  <dt class="info-dt">机型残值快照</dt>
                  <dd class="info-dd tnum">
                    <template v-if="record.resaleAssessment.resaleAvailable">
                      ¥{{ record.resaleAssessment.currentResaleValue }}（完好基线 ¥{{ record.resaleAssessment.intactResaleValue }}）
                    </template>
                    <template v-else>
                      {{ record.resaleAssessment.resaleSourceDesc || '暂无残值数据' }}
                    </template>
                  </dd>
                </div>
              </dl>
            </section>

            <!-- 2. 故障明细处置清单 -->
            <section class="fact-card">
              <div class="card-head-between">
                <h2 class="card-title">2. 故障明细与定责</h2>
                <span class="card-sub-tag">
                  {{ record.faultDispositions?.length || 1 }} 项
                </span>
              </div>

              <!-- 多故障条目列表 -->
              <div v-if="record.faultDispositions && record.faultDispositions.length > 0" class="disps-list">
                <div
                  v-for="d in record.faultDispositions"
                  :key="d.faultCode + d.sortOrder"
                  class="disp-item-box"
                  :class="`tier-${d.hitTier}`"
                >
                  <div class="disp-item-top">
                    <span class="disp-name">{{ d.faultName }}</span>
                    <span
                      class="attr-pill"
                      :class="{
                        'is-non-human': d.faultAttribution === 'NON_HUMAN',
                        'is-human': d.faultAttribution === 'HUMAN_DAMAGE',
                        'is-pending': d.faultAttribution === 'PENDING',
                      }"
                    >
                      {{
                        d.faultAttribution === 'NON_HUMAN' ? '非人为故障' :
                        d.faultAttribution === 'HUMAN_DAMAGE' ? '人为损坏' : '责任待定'
                      }}
                    </span>
                  </div>
                  <div class="disp-item-meta">
                    <span class="tier-label">
                      {{
                        d.hitTier === 1 ? '一级 · 法定免费' :
                        d.hitTier === 2 ? '二级 · 保险理赔' : '三级 · 自费核算'
                      }}
                    </span>
                    <span class="action-desc">{{ d.actionDesc || d.actionName || d.verdictAction }}</span>
                  </div>
                  <div v-if="d.officialTotalFee && d.officialTotalFee > 0" class="fee-line font-mono">
                    官方报价: ¥{{ d.officialTotalFee }} (备件 ¥{{ d.officialPartPrice || 0 }} + 工时 ¥{{ d.officialLaborFee || 0 }})
                  </div>
                </div>
              </div>

              <!-- 传统单故障兜底 -->
              <div v-else class="single-fault-box">
                <div class="info-row">
                  <span class="info-dt">故障部件</span>
                  <span class="info-dd">
                    {{ getComponentTypeLabel(record.faultComponent) }}
                    <span v-if="record.faultComponentName">({{ record.faultComponentName }})</span>
                  </span>
                </div>
                <div v-if="record.faultDesc" class="desc-line">
                  <span class="desc-k">故障描述：</span>
                  <span class="desc-v">{{ record.faultDesc }}</span>
                </div>
              </div>
            </section>

            <!-- 3. 规则审计与原始作答 -->
            <section class="fact-card">
              <h2 class="card-title">3. 判定引擎审计</h2>
              <div class="audit-row">
                <span class="audit-k">匹配规则编码：</span>
                <span class="audit-v font-mono">{{ record.ruleCode || '通用三包规程' }} (v{{ record.ruleVersionNo || 1 }})</span>
              </div>
              <div class="audit-row">
                <span class="audit-k">置信度级别：</span>
                <span class="audit-v">{{ record.dataSourceGrade === 'LOCAL_RULE' ? '本地规则精确计算 (高置信度)' : '官方数据参考级' }}</span>
              </div>

              <!-- 事实确认原始作答折叠 -->
              <details v-if="factAnswerEntries.length > 0" class="answers-details">
                <summary class="answers-summary">
                  展开原始作答（{{ factAnswerEntries.length }} 项）
                </summary>
                <div class="answers-list">
                  <div
                    v-for="[code, val] in factAnswerEntries"
                    :key="code"
                    class="answer-item"
                  >
                    <code class="answer-code font-mono">{{ code }}</code>
                    <div class="answer-val">
                      <span class="val-text">{{ FACT_ANSWER_LABELS[val] ?? val }}</span>
                      <span class="val-raw font-mono">({{ val }})</span>
                    </div>
                  </div>
                </div>
              </details>
            </section>
          </div>

          <!-- 右栏：数字化结果面板（Sticky 粘性常驻） -->
          <div class="record-right-col">
            <div class="result-sticky-wrapper">
              <div class="result-card-header">
                <span class="result-header-title">核验数字化结果</span>
                <span class="result-header-meta font-mono">
                  记录编号 #{{ record.id }}
                </span>
              </div>

              <!-- 复用数字化结果组件 -->
              <DigitizedResultCard
                :result="record"
                :model-obj="associatedModelObj"
                :warranty-type="recordWarrantyType"
                :warranty-end-date="recordWarrantyEndDate"
                :deductible-amount="recordDeductible"
                :loading="loading"
                :error="errorMessage"
              />

              <!-- 底部操作栏 -->
              <div class="right-actions-row">
                <AppButton
                  variant="secondary"
                  class="action-btn"
                  :to="'/verify/records/' + record.id + '/print'"
                >
                  打印结论
                </AppButton>
                <AppButton
                  variant="primary"
                  class="action-btn"
                  :to="'/verify/' + record.assetId"
                >
                  对该物品重新核验
                </AppButton>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </AppLayout>
</template>

<style scoped>
.record-detail-root {
  width: 100%;
  max-width: 1240px;
  margin: 0 auto;
  padding: 24px 16px 80px;
  color: var(--c-ink, #1b1a16);
  font-family: var(--f-sans, system-ui, sans-serif);
}

.skeleton-wrapper {
  padding: 32px 0;
}

.state-wrapper {
  padding: 64px 0;
}

.detail-content {
  display: flex;
  flex-direction: column;
  gap: 20px;
}

/* 页头 */
.detail-header {
  margin-bottom: 8px;
}

.header-back-line {
  margin-bottom: 8px;
}

.back-link {
  padding: 0;
  font-size: 13px;
  color: var(--c-primary, #b4512a);
}

.header-main-line {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.header-title-area {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.title-with-badge {
  display: flex;
  align-items: center;
  gap: 10px;
}

.page-title {
  margin: 0;
  font-family: var(--f-serif, serif);
  font-size: 24px;
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
}

.reused-hint {
  font-size: 12px;
  color: var(--c-ink-3, #8a8377);
}

.created-time {
  font-size: 12px;
  color: var(--c-ink-3, #8a8377);
}

/* 双栏网格布局 */
.record-dual-grid {
  display: grid;
  grid-template-columns: 560px 1fr;
  gap: 24px;
  align-items: start;
}

@media (max-width: 1024px) {
  .record-dual-grid {
    grid-template-columns: 1fr;
  }
}

/* 左栏卡片 */
.record-left-col {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.fact-card {
  background: var(--c-surface, #ffffff);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-lg, 12px);
  padding: 20px;
  box-shadow: 0 1px 4px rgba(27, 26, 22, 0.03);
}

.card-title {
  font-family: var(--f-serif, serif);
  font-size: 16px;
  font-weight: 700;
  margin: 0 0 12px;
  color: var(--c-ink, #1b1a16);
}

.card-head-between {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 12px;
}

.card-sub-tag {
  font-size: 11px;
  font-weight: 600;
  padding: 2px 7px;
  background: var(--c-sunken, #efe9de);
  border-radius: var(--r-pill, 9999px);
  color: var(--c-ink-2, #4e4a42);
}

.info-dl {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin: 0;
}

.info-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  font-size: 13px;
  border-bottom: 1px dashed var(--c-line, #e5dfd3);
  padding-bottom: 6px;
}

.info-row:last-child {
  border-bottom: none;
  padding-bottom: 0;
}

.info-dt {
  color: var(--c-ink-3, #8a8377);
}

.info-dd {
  color: var(--c-ink, #1b1a16);
  margin: 0;
}

.font-bold {
  font-weight: 700;
}

/* 故障条目列表 */
.disps-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.disp-item-box {
  background: var(--c-surface-2, #fcfaf6);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-md, 8px);
  padding: 10px 12px;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.disp-item-box.tier-1 {
  border-left: 3px solid var(--c-success, #556a5b);
}

.disp-item-box.tier-2 {
  border-left: 3px solid var(--c-info, #4e7a78);
}

.disp-item-box.tier-3 {
  border-left: 3px solid var(--c-primary, #b4512a);
}

.disp-item-top {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.disp-name {
  font-size: 13px;
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
}

.attr-pill {
  font-size: 10px;
  font-weight: 700;
  padding: 1px 6px;
  border-radius: 4px;
}

.attr-pill.is-non-human {
  background: var(--c-success-soft, #eaf3ee);
  color: var(--c-success-ink, #2f6249);
}

.attr-pill.is-human {
  background: var(--c-danger-soft, #f8ecea);
  color: var(--c-danger-ink, #8c3a33);
}

.attr-pill.is-pending {
  background: var(--c-warning-soft, #faf0dc);
  color: var(--c-warning-ink, #7a5a18);
}

.disp-item-meta {
  display: flex;
  gap: 8px;
  align-items: baseline;
  font-size: 11px;
}

.tier-label {
  font-weight: 700;
  color: var(--c-ink-2, #4e4a42);
}

.action-desc {
  color: var(--c-ink-3, #8a8377);
}

.fee-line {
  font-size: 11px;
  color: var(--c-primary, #b4512a);
  margin-top: 2px;
}

.single-fault-box {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.desc-line {
  font-size: 12px;
  color: var(--c-ink-2, #4e4a42);
}

/* 引擎审计 */
.audit-row {
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  margin-bottom: 6px;
}

.audit-k {
  color: var(--c-ink-3, #8a8377);
}

.audit-v {
  color: var(--c-ink, #1b1a16);
  font-weight: 600;
}

.answers-details {
  margin-top: 10px;
  border-top: 1px solid var(--c-line, #e5dfd3);
  padding-top: 8px;
}

.answers-summary {
  font-size: 12px;
  color: var(--c-ink-3, #8a8377);
  cursor: pointer;
  user-select: none;
}

.answers-summary:hover {
  color: var(--c-primary, #b4512a);
}

.answers-list {
  display: flex;
  flex-direction: column;
  gap: 4px;
  margin-top: 8px;
}

.answer-item {
  display: flex;
  justify-content: space-between;
  font-size: 11px;
  padding: 3px 6px;
  background: var(--c-surface-2, #fcfaf6);
  border-radius: var(--r-sm, 6px);
}

.answer-code {
  color: var(--c-ink-3, #8a8377);
}

.val-text {
  font-weight: 600;
  color: var(--c-ink, #1b1a16);
}

.val-raw {
  color: var(--c-ink-4, #b8b1a4);
  margin-left: 4px;
}

/* 右栏：Sticky 粘性定位 */
.record-right-col {
  position: sticky;
  top: 24px;
}

.result-sticky-wrapper {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.result-card-header {
  display: flex;
  justify-content: space-between;
  align-items: baseline;
  padding: 0 4px;
}

.result-header-title {
  font-family: var(--f-serif, serif);
  font-size: 16px;
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
}

.result-header-meta {
  font-size: 11px;
  color: var(--c-ink-3, #8a8377);
}

.right-actions-row {
  display: flex;
  gap: 10px;
  margin-top: 4px;
}

.action-btn {
  flex: 1;
  text-align: center;
}
</style>
