<script setup lang="ts">
import { computed } from 'vue'
import type {
  FactAnswer,
  VerdictLevel,
  VerifyRecordDetailVO,
  VerifyResultVO,
} from '@/api/types'
import {
  diffUtcDays,
  FACT_ANSWER_LABELS,
  getComponentTypeLabel,
  VERDICT_TEXT,
  VERDICT_TONE,
  WARRANTY_SOURCE_LABELS,
} from '@/config/verify'
import AppBadge from '@/components/base/AppBadge.vue'
import AppIcon from '@/components/base/AppIcon.vue'
import WarrantyTimeline from './WarrantyTimeline.vue'
import RepairDecisionPanel from './RepairDecisionPanel.vue'
import EvidencePanel from './EvidencePanel.vue'

const props = defineProps<{
  result: VerifyResultVO | VerifyRecordDetailVO
  assetId?: number
  categoryCode?: string
  faultComponent?: string
  faultComponentName?: string | null
  faultDesc?: string | null
  reportDate?: string
  answers?: Record<string, FactAnswer>
  readOnly?: boolean
}>()

const emit = defineEmits<{
  (e: 'evaluated', res: VerifyResultVO): void
}>()

const level = computed<VerdictLevel>(() => props.result.verdictLevel)
const verdictTone = computed(() => VERDICT_TONE[level.value] ?? 'l1')

// 结论解释文案计算
const verdictExplanation = computed(() => {
  const l = level.value
  if (l === 1) {
    return '没有检索到适用的保修规则，建议联系品牌官方客服确认。'
  }
  if (l === 2) {
    return '命中了规则的免责条件，免费保修可能不适用。'
  }
  if (l === 3) {
    return '缺少保修起算日，无法推算到期日。'
  }
  if (l === 4) {
    const months = props.result.appliedWarrantyMonths ?? props.result.evidencePackage?.warranty?.months
    if (months === 0) {
      return '该部件不在本规则的保障范围内。'
    }
    if (props.result.calcExpDate && props.result.reportDate) {
      const diff = diffUtcDays(props.result.calcExpDate, props.result.reportDate)
      if (diff < 0) {
        return `已过保，超期 ${Math.abs(diff)} 天。`
      }
    }
    return '已过保或不在规则保障范围内。'
  }
  if (l === 5) {
    return '存在未确认的免责条件或规则冲突，需要人工核实。'
  }
  if (l === 6) {
    if (props.result.evidencePackage?.warranty?.fallbackToWhole) {
      return '该部件在保修期内，可申请免费保修；该部件未单独设定保修期，按整机期限判定。'
    }
    return '该部件在保修期内，可申请免费保修。'
  }
  return ''
})

// 来源与保障月数
const warrantySource = computed(() => {
  return props.result.warrantySource ?? props.result.evidencePackage?.warranty?.source ?? null
})

const sourceTone = computed(() => {
  if (warrantySource.value === 'RULE') return 'rule'
  if (warrantySource.value === 'USER') return 'user'
  return 'rule'
})

const sourceText = computed(() => {
  if (!warrantySource.value) return ''
  return WARRANTY_SOURCE_LABELS[warrantySource.value as 'RULE' | 'USER'] ?? warrantySource.value
})

const monthsDisplay = computed(() => {
  const m = props.result.appliedWarrantyMonths ?? props.result.evidencePackage?.warranty?.months
  if (m === 0) return '0 个月（不予保障）'
  if (m !== null && m !== undefined) return `${m} 个月`
  return null
})

const resolvedFaultComponent = computed(() => {
  if (props.faultComponent) return props.faultComponent
  if ('faultComponent' in props.result && props.result.faultComponent) {
    return String(props.result.faultComponent)
  }
  return props.result.evidencePackage?.warranty?.componentType ?? 'WHOLE'
})

// 冲突说明
const conflictList = computed(() => {
  return props.result.evidencePackage?.ruleSelection?.conflict ?? []
})

// 回执清单
const exclusionsReceipt = computed(() => {
  return props.result.evidencePackage?.exclusions ?? []
})

function getReceiptResult(item: { answer: FactAnswer; triggered: boolean }): {
  text: string
  triggered: boolean
} {
  if (item.triggered) {
    return { text: '已触发免责', triggered: true }
  }
  if (item.answer === 'UNKNOWN') {
    return { text: '不确定', triggered: false }
  }
  return { text: '未触发', triggered: false }
}
</script>

<template>
  <div class="result-panel-root">
    <!-- 1. 结论头 -->
    <header class="verdict-banner">
      <div class="verdict-main-row">
        <div class="verdict-badge-box">
          <AppBadge kind="verdict" :tone="verdictTone">
            L{{ level }} · {{ VERDICT_TEXT[level] }}
          </AppBadge>
          <span class="verdict-desc">{{ verdictExplanation }}</span>
        </div>
        <div
          v-if="result.ruleCode && result.ruleVersionNo"
          class="rule-tag font-mono"
        >
          {{ result.ruleCode }} # v{{ result.ruleVersionNo }}
        </div>
      </div>

      <div v-if="result.nextAction?.hint" class="hint-row">
        {{ result.nextAction.hint }}
      </div>
    </header>

    <!-- 2. 日期结构 (WarrantyTimeline) -->
    <section class="panel-section timeline-box">
      <h3 class="panel-section-title">保修时间结构</h3>
      <WarrantyTimeline
        :start-date="result.calcStartDate"
        :start-source="result.evidencePackage?.startDate?.source ?? null"
        :expiry-date="result.calcExpDate"
        :report-date="result.reportDate"
      />
    </section>

    <!-- 3. 来源行 -->
    <section class="panel-section meta-box">
      <dl class="meta-dl">
        <div v-if="warrantySource" class="meta-row">
          <dt class="meta-dt">期限来源</dt>
          <dd class="meta-dd">
            <AppBadge kind="source" :tone="sourceTone">
              {{ sourceText }}
            </AppBadge>
          </dd>
        </div>
        <div v-if="monthsDisplay" class="meta-row">
          <dt class="meta-dt">保障月数</dt>
          <dd class="meta-dd tnum">{{ monthsDisplay }}</dd>
        </div>
        <div class="meta-row">
          <dt class="meta-dt">核验部件</dt>
          <dd class="meta-dd">
            {{ getComponentTypeLabel(resolvedFaultComponent) }}
            <span v-if="faultComponentName" class="meta-sub">({{ faultComponentName }})</span>
          </dd>
        </div>
      </dl>
    </section>

    <!-- 4. 排除项回执 -->
    <section
      v-if="exclusionsReceipt.length > 0"
      class="panel-section receipt-box"
    >
      <h3 class="panel-section-title">排除条件回执</h3>
      <div class="table-container">
        <table class="receipt-table">
          <thead>
            <tr>
              <th scope="col" class="th-cond">条件</th>
              <th scope="col" class="th-answer">回答</th>
              <th scope="col" class="th-result">结果</th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="item in exclusionsReceipt"
              :key="item.code"
              :class="{ 'is-triggered': item.triggered }"
            >
              <td class="td-cond">
                <span class="cond-label">{{ item.label }}</span>
                <span class="cond-code font-mono">{{ item.code }}</span>
              </td>
              <td class="td-answer">
                {{ FACT_ANSWER_LABELS[item.answer] ?? item.answer }}
              </td>
              <td class="td-result">
                <span
                  :class="{ 'triggered-text': getReceiptResult(item).triggered }"
                >
                  {{ getReceiptResult(item).text }}
                </span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>
    </section>

    <!-- 冲突说明（仅在冲突存在时渲染） -->
    <section
      v-if="conflictList.length > 0"
      class="conflict-box"
      role="alert"
    >
      <div class="conflict-header">
        <AppIcon name="alert" :size="18" class="conflict-icon" />
        <span class="conflict-title">存在同级规则重叠，无法自动判定。</span>
      </div>
      <ul class="conflict-list font-mono">
        <li v-for="(c, idx) in conflictList" :key="idx" class="conflict-item">
          {{ c.ruleCode }} # v{{ c.versionNo }}（{{ c.start ?? '—' }} ~ {{ c.end || '长期有效' }}）
        </li>
      </ul>
    </section>

    <!-- 5. 官方售后渠道与红线对比 -->
    <RepairDecisionPanel
      :level="level"
      :brandName="result.assetBrandSnapshot || ''"
      :categoryCode="categoryCode || ''"
      :componentType="resolvedFaultComponent"
      :assetId="assetId"
      :reportDate="result.reportDate"
      :faultComponentName="faultComponentName"
      :faultDesc="faultDesc"
      :answers="answers"
      :redline="result.nextAction?.redline ?? null"
      :readOnly="readOnly"
      @evaluated="emit('evaluated', $event)"
    />

    <!-- 6. 证据包原生折叠 -->
    <EvidencePanel :evidence="result.evidencePackage" />
  </div>
</template>

<style scoped>
.result-panel-root {
  width: 100%;
  display: flex;
  flex-direction: column;
  gap: 24px;
}

/* 结论头 */
.verdict-banner {
  padding: 18px 20px;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
}

.verdict-main-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.verdict-badge-box {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.verdict-desc {
  font-size: var(--text-ui);
  color: var(--ink-1);
  font-weight: 500;
}

.rule-tag {
  font-size: var(--text-sm);
  color: var(--ink-3);
}

.hint-row {
  margin-top: 10px;
  font-size: var(--text-ui);
  color: var(--ink-2);
}

/* 分区通用卡片 */
.panel-section {
  padding: 18px 20px;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
}

.panel-section-title {
  margin: 0 0 14px;
  font-size: var(--text-h3);
  font-weight: 600;
  color: var(--ink-1);
}

/* 来源行 */
.meta-dl {
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.meta-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: var(--text-ui);
}

.meta-dt {
  color: var(--ink-3);
}

.meta-dd {
  margin: 0;
  color: var(--ink-1);
  font-weight: 500;
  display: flex;
  align-items: center;
  gap: 6px;
}

.meta-sub {
  font-size: var(--text-caption);
  color: var(--ink-3);
}

/* 回执表格：遵循 §4 共用规则 行高 56px、表头 44px、表头 --text-caption --ink-3、行间 1px solid var(--line)、单元格左右内边距 12px、无斑马纹、无卡片包裹、无圆角 */
.table-container {
  overflow-x: auto;
}

.receipt-table {
  width: 100%;
  border-collapse: collapse;
  font-size: var(--text-ui);
}

.receipt-table th {
  height: 44px;
  background-color: var(--surface-subtle);
  color: var(--ink-3);
  font-size: var(--text-caption);
  font-weight: 500;
  text-align: left;
  padding: 0 12px;
  border-bottom: 1px solid var(--line);
}

.receipt-table td {
  height: 56px;
  padding: 0 12px;
  border-bottom: 1px solid var(--line);
  color: var(--ink-1);
  vertical-align: middle;
}

.receipt-table tr:last-child td {
  border-bottom: none;
}

.td-cond {
  display: flex;
  align-items: center;
  gap: 8px;
  height: 56px;
}

.cond-label {
  font-weight: 400;
}

.cond-code {
  font-size: var(--text-caption);
  color: var(--ink-4);
}

.triggered-text {
  font-weight: 600;
  color: var(--ink-1);
}

/* 冲突说明 */
.conflict-box {
  padding: 14px 18px;
  background-color: var(--surface-subtle);
  border: 1px solid var(--line);
  border-left: 3px solid var(--accent);
  border-radius: var(--radius-sm);
}

.conflict-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 8px;
}

.conflict-icon {
  color: var(--accent);
}

.conflict-title {
  font-size: var(--text-ui);
  font-weight: 600;
  color: var(--ink-1);
}

.conflict-list {
  margin: 0;
  padding-left: 20px;
  font-size: var(--text-sm);
  color: var(--ink-2);
}

.conflict-item {
  margin-bottom: 4px;
}

.font-mono {
  font-family: var(--font-mono);
}


@media (max-width: 639.98px) {
  .verdict-main-row {
    flex-direction: column;
    align-items: flex-start;
  }
}
</style>
