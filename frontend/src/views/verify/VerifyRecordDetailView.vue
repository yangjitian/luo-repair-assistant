<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import AppLayout from '@/components/AppLayout.vue'
import AppButton from '@/components/base/AppButton.vue'
import AppSkeleton from '@/components/base/AppSkeleton.vue'
import AppState from '@/components/base/AppState.vue'
import VerifyResultPanel from '@/components/verify/VerifyResultPanel.vue'
import { getVerifyRecordDetail } from '@/api/verify'
import { ApiError } from '@/api/request'
import type { FactAnswer, VerifyRecordDetailVO } from '@/api/types'
import { FACT_ANSWER_LABELS, getComponentTypeLabel } from '@/config/verify'

const route = useRoute()

const record = ref<VerifyRecordDetailVO | null>(null)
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
      <!-- 9.3 加载态 -->
      <div v-if="loading" class="skeleton-wrapper" aria-busy="true">
        <AppSkeleton variant="block" :count="3" />
      </div>

      <!-- 9.3 不存在 / 无权态 -->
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

      <!-- 9.3 其他错误态 -->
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

      <!-- 正常详情主体 -->
      <div v-else-if="record" class="detail-content">
        <!-- 9.1 页头 -->
        <header class="detail-header">
          <div class="header-back-line">
            <AppButton variant="link" to="/verify/records" class="back-link">
              ← 返回核验记录
            </AppButton>
          </div>
          <div class="header-main-line">
            <h1 class="page-title">核验记录 #{{ record.id }}</h1>
            <div class="created-time tnum">留档于 {{ record.createdAt }}</div>
          </div>
        </header>

        <!-- 9.2 主体 1：只读核验结果 -->
        <VerifyResultPanel
          :result="record"
          :read-only="true"
        />

        <!-- 9.2 主体 2：申报信息 -->
        <section class="info-section">
          <h2 class="section-title">申报信息</h2>
          <dl class="info-dl">
            <div class="info-row">
              <dt class="info-dt">物品</dt>
              <dd class="info-dd">{{ assetSnapshotName }}</dd>
            </div>
            <div class="info-row">
              <dt class="info-dt">故障部件</dt>
              <dd class="info-dd">
                <span>{{ getComponentTypeLabel(record.faultComponent) }}</span>
                <span v-if="record.faultComponentName" class="info-sub">
                  ({{ record.faultComponentName }})
                </span>
              </dd>
            </div>
            <div class="info-row">
              <dt class="info-dt">申报日</dt>
              <dd class="info-dd tnum">{{ record.reportDate }}</dd>
            </div>
          </dl>

          <!-- 故障描述 -->
          <div v-if="record.faultDesc" class="desc-box">
            <span class="desc-label">故障描述</span>
            <div class="desc-body">{{ record.faultDesc }}</div>
          </div>
        </section>

        <!-- 9.2 主体 3：事实确认原始答案 (原生 details，V4: 中性不上色) -->
        <section v-if="factAnswerEntries.length > 0" class="answers-section">
          <h2 class="section-title">事实确认原始答案</h2>
          <details class="answers-details">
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

        <!-- 9.2 主体 4：页脚动作 -->
        <footer class="detail-footer">
          <AppButton
            variant="secondary"
            :to="'/verify/' + record.assetId"
          >
            对该物品重新核验
          </AppButton>
        </footer>
      </div>
    </div>
  </AppLayout>
</template>

<style scoped>
.record-detail-root {
  width: 100%;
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
  gap: 24px;
}

/* 9.1 页头 */
.detail-header {
  margin-bottom: 4px;
}

.header-back-line {
  margin-bottom: 8px;
}

.back-link {
  padding: 0;
  font-size: var(--text-ui);
  color: var(--brand);
}

.header-main-line {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.page-title {
  margin: 0;
  font-size: var(--text-h1);
  font-weight: 600;
  color: var(--ink-1);
}

.created-time {
  font-size: var(--text-sm);
  color: var(--ink-3);
}

/* 区块样式 */
.info-section,
.answers-section {
  padding: 20px;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
}

.section-title {
  margin: 0 0 16px;
  font-size: var(--text-h2);
  font-weight: 600;
  color: var(--ink-1);
}

.info-dl {
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.info-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: var(--text-ui);
}

.info-dt {
  color: var(--ink-3);
}

.info-dd {
  margin: 0;
  color: var(--ink-1);
  font-weight: 500;
}

.info-sub {
  margin-left: 6px;
  font-size: var(--text-caption);
  color: var(--ink-3);
}

.desc-box {
  margin-top: 16px;
  padding-top: 14px;
  border-top: 1px solid var(--line);
}

.desc-label {
  display: block;
  font-size: var(--text-caption);
  color: var(--ink-3);
  margin-bottom: 6px;
}

.desc-body {
  padding: 12px 14px;
  background-color: var(--surface-subtle);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  font-size: var(--text-ui);
  color: var(--ink-1);
  white-space: pre-wrap;
  line-height: 1.5;
}

/* 事实作答折叠 */
.answers-details {
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  background-color: var(--surface-subtle);
}

.answers-summary {
  padding: 12px 16px;
  cursor: pointer;
  font-size: var(--text-ui);
  font-weight: 500;
  color: var(--ink-2);
  user-select: none;
}

.answers-summary:focus-visible {
  outline: 2px solid var(--brand);
  outline-offset: -2px;
}

.answers-list {
  padding: 12px 16px 16px;
  border-top: 1px solid var(--line);
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.answer-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8px 12px;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  font-size: var(--text-ui);
}

.answer-code {
  font-size: var(--text-caption);
  color: var(--ink-2);
}

.answer-val {
  display: flex;
  align-items: center;
  gap: 6px;
  color: var(--ink-1);
}

.val-text {
  font-weight: 500;
}

.val-raw {
  font-size: var(--text-caption);
  color: var(--ink-4);
}

/* 页脚 */
.detail-footer {
  margin-top: 8px;
  display: flex;
  justify-content: flex-end;
}

.font-mono {
  font-family: var(--font-mono);
}


@media (max-width: 639.98px) {
  .header-main-line {
    flex-direction: column;
    align-items: flex-start;
    gap: 4px;
  }

  .info-row {
    flex-direction: column;
    align-items: flex-start;
    gap: 2px;
  }

  .detail-footer {
    justify-content: stretch;
  }

  .detail-footer button,
  .detail-footer a {
    width: 100%;
  }
}
</style>
