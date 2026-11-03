<script setup lang="ts">
import { computed } from 'vue'
import type { EvidencePackage } from '@/api/types'
import {
  FACT_ANSWER_LABELS,
  getComponentTypeLabel,
  START_DATE_SOURCE_LABELS,
  WARRANTY_SOURCE_LABELS,
} from '@/config/verify'
import AppIcon from '@/components/base/AppIcon.vue'

const props = defineProps<{
  evidence?: EvidencePackage | null
}>()

const rawJson = computed(() => {
  if (!props.evidence) return ''
  return JSON.stringify(props.evidence, null, 2)
})

function getSourceLabel(source?: string | null): string {
  if (!source) return '—'
  return (START_DATE_SOURCE_LABELS as Record<string, string>)[source] ?? source
}

function getWarrantySource(source?: string | null): string {
  if (!source) return '—'
  return (WARRANTY_SOURCE_LABELS as Record<string, string>)[source] ?? source
}
</script>

<template>
  <div v-if="evidence" class="evidence-panel-root">
    <details class="evidence-details">
      <summary class="evidence-summary">
        <span class="summary-title">证据包</span>
        <span class="summary-action">展开 / 收起</span>
      </summary>

      <div class="evidence-body">
        <!-- 01 规则选取 -->
        <section class="section-block">
          <h4 class="section-heading">01 规则选取</h4>
          <dl class="evidence-dl">
            <div class="evidence-row">
              <dt class="evidence-dt">政策适用日</dt>
              <dd class="evidence-dd">
                <span class="tnum">{{ evidence.ruleSelection?.applicableDate || '—' }}</span>
                <span v-if="evidence.ruleSelection?.applicableDateSource" class="meta-hint">
                  （{{ getSourceLabel(evidence.ruleSelection.applicableDateSource) }}）
                </span>
              </dd>
            </div>
            <div class="evidence-row">
              <dt class="evidence-dt">初筛 / 匹配</dt>
              <dd class="evidence-dd tnum">
                初筛 {{ evidence.ruleSelection?.prefilteredCount ?? 0 }} 条 / 匹配 {{ evidence.ruleSelection?.candidateCount ?? 0 }} 条
              </dd>
            </div>
            <template v-if="evidence.ruleSelection?.hit">
              <div class="evidence-row">
                <dt class="evidence-dt">命中规则</dt>
                <dd class="evidence-dd font-mono">
                  {{ evidence.ruleSelection.hit.ruleCode }} # v{{ evidence.ruleSelection.hit.versionNo }}
                </dd>
              </div>
              <div class="evidence-row">
                <dt class="evidence-dt">权威等级</dt>
                <dd class="evidence-dd">第 {{ evidence.ruleSelection.hit.authorityLevel }} 级</dd>
              </div>
              <div class="evidence-row">
                <dt class="evidence-dt">生效区间</dt>
                <dd class="evidence-dd tnum">
                  {{ evidence.ruleSelection.hit.effectiveStartDate }} ~ {{ evidence.ruleSelection.hit.effectiveEndDate || '长期有效' }}
                </dd>
              </div>
              <div v-if="evidence.ruleSelection.hit.sourceUrl" class="evidence-row">
                <dt class="evidence-dt">官网来源</dt>
                <dd class="evidence-dd">
                  <a
                    :href="evidence.ruleSelection.hit.sourceUrl"
                    target="_blank"
                    rel="noopener noreferrer"
                    class="ext-link"
                  >
                    <span>查看来源页面</span>
                    <AppIcon name="external" :size="13" />
                  </a>
                </dd>
              </div>
            </template>
          </dl>
        </section>

        <!-- 02 起算日来源 -->
        <section class="section-block">
          <h4 class="section-heading">02 起算日来源</h4>
          <dl class="evidence-dl">
            <div class="evidence-row">
              <dt class="evidence-dt">起算日</dt>
              <dd class="evidence-dd tnum">{{ evidence.startDate?.value || '—' }}</dd>
            </div>
            <div class="evidence-row">
              <dt class="evidence-dt">来源渠道</dt>
              <dd class="evidence-dd">{{ getSourceLabel(evidence.startDate?.source) }}</dd>
            </div>
          </dl>
        </section>

        <!-- 03 期限测算 -->
        <section class="section-block">
          <h4 class="section-heading">03 期限测算</h4>
          <dl class="evidence-dl">
            <div class="evidence-row">
              <dt class="evidence-dt">期限来源</dt>
              <dd class="evidence-dd">{{ getWarrantySource(evidence.warranty?.source) }}</dd>
            </div>
            <div class="evidence-row">
              <dt class="evidence-dt">核验部件</dt>
              <dd class="evidence-dd">{{ getComponentTypeLabel(evidence.warranty?.componentType) }}</dd>
            </div>
            <div class="evidence-row">
              <dt class="evidence-dt">保障月数</dt>
              <dd class="evidence-dd tnum">
                {{ evidence.warranty?.months !== null && evidence.warranty?.months !== undefined ? `${evidence.warranty.months} 个月` : '—' }}
              </dd>
            </div>
            <div class="evidence-row">
              <dt class="evidence-dt">测算到期日</dt>
              <dd class="evidence-dd tnum">{{ evidence.warranty?.expiryDate || '—' }}</dd>
            </div>
            <div v-if="evidence.warranty?.fallbackToWhole" class="evidence-row">
              <dt class="evidence-dt">判定机制</dt>
              <dd class="evidence-dd fallback-text">按整机期限判定</dd>
            </div>
          </dl>
        </section>

        <!-- 04 排除条件回执 -->
        <section class="section-block">
          <h4 class="section-heading">04 排除条件回执</h4>
          <dl v-if="evidence.exclusions && evidence.exclusions.length > 0" class="evidence-dl">
            <div
              v-for="item in evidence.exclusions"
              :key="item.code"
              class="evidence-row"
            >
              <dt class="evidence-dt">{{ item.label }}</dt>
              <dd class="evidence-dd">
                <span class="answer-text">{{ FACT_ANSWER_LABELS[item.answer] ?? item.answer }}</span>
                <span class="meta-hint">({{ item.answer }})</span>
                <span v-if="item.triggered" class="triggered-tag font-bold">已触发免责</span>
              </dd>
            </div>
          </dl>
          <div v-else class="empty-note">无排除条件记录</div>

          <div
            v-if="evidence.excludedCodes && evidence.excludedCodes.length > 0"
            class="excluded-note"
          >
            未在命中规则中定义、已忽略：{{ evidence.excludedCodes.join(', ') }}
          </div>
        </section>

        <!-- 05 延保快照 -->
        <section class="section-block">
          <h4 class="section-heading">05 延保快照</h4>
          <dl class="evidence-dl">
            <div class="evidence-row">
              <dt class="evidence-dt">已登记延保</dt>
              <dd class="evidence-dd">
                {{ evidence.extendedWarranty?.present ? `有（共 ${evidence.extendedWarranty.count} 份）` : '无' }}
              </dd>
            </div>
          </dl>
        </section>

        <!-- 二级折叠：原始 JSON -->
        <details class="json-details">
          <summary class="json-summary">原始 JSON</summary>
          <pre class="json-pre font-mono">{{ rawJson }}</pre>
        </details>
      </div>
    </details>
  </div>
</template>

<style scoped>
.evidence-panel-root {
  width: 100%;
}

.evidence-details {
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  background-color: var(--surface);
  overflow: hidden;
}

.evidence-summary {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14px 20px;
  cursor: pointer;
  background-color: var(--surface-subtle);
  user-select: none;
}

.evidence-summary:focus-visible {
  outline: 2px solid var(--brand);
  outline-offset: -2px;
}

.summary-title {
  font-size: var(--text-h3);
  font-weight: 600;
  color: var(--ink-1);
}

.summary-action {
  font-size: var(--text-sm);
  color: var(--ink-3);
}

.evidence-body {
  padding: 20px;
  display: flex;
  flex-direction: column;
  gap: 20px;
}

.section-block {
  border-bottom: 1px solid var(--line);
  padding-bottom: 16px;
}

.section-block:last-of-type {
  border-bottom: none;
  padding-bottom: 0;
}

.section-heading {
  margin: 0 0 10px;
  font-size: var(--text-ui);
  font-weight: 600;
  color: var(--ink-2);
}

.evidence-dl {
  margin: 0;
  padding: 0;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.evidence-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  font-size: var(--text-ui);
}

.evidence-dt {
  color: var(--ink-3);
}

.evidence-dd {
  margin: 0;
  color: var(--ink-1);
  display: flex;
  align-items: center;
  gap: 6px;
}

.meta-hint {
  font-size: var(--text-caption);
  color: var(--ink-4);
}

.font-mono {
  font-family: var(--font-mono);
}

.font-bold {
  font-weight: 600;
}

.fallback-text {
  color: var(--ink-2);
}

.ext-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  font-size: var(--text-sm);
  color: var(--brand);
  text-decoration: none;
}

.ext-link:hover {
  text-decoration: underline;
}

.triggered-tag {
  color: var(--ink-1);
  font-size: var(--text-caption);
  margin-left: 6px;
}

.empty-note {
  font-size: var(--text-sm);
  color: var(--ink-4);
}

.excluded-note {
  margin-top: 8px;
  font-size: var(--text-caption);
  color: var(--ink-3);
  font-family: var(--font-mono);
}

.json-details {
  margin-top: 8px;
  border-top: 1px solid var(--line);
  padding-top: 12px;
}

.json-summary {
  cursor: pointer;
  font-size: var(--text-sm);
  font-weight: 500;
  color: var(--ink-2);
  margin-bottom: 8px;
}

.json-pre {
  margin: 0;
  padding: 12px;
  background-color: var(--surface-subtle);
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  font-size: var(--text-caption);
  color: var(--ink-2);
  max-height: 320px;
  overflow: auto;
  white-space: pre-wrap;
  word-break: break-all;
}


@media (max-width: 639.98px) {
  .evidence-row {
    flex-direction: column;
    align-items: flex-start;
    gap: 2px;
  }
}
</style>
