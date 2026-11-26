<script setup lang="ts">
import { ref, computed, onMounted } from 'vue'
import { useRoute } from 'vue-router'
import AppButton from '@/components/base/AppButton.vue'
import AppState from '@/components/base/AppState.vue'
import AppSkeleton from '@/components/base/AppSkeleton.vue'
import { getVerifyRecordExport } from '@/api/verify'
import { ApiError } from '@/api/request'
import type { VerifyRecordExportVO } from '@/api/types'
import { getCategoryLabel } from '@/config/category'
import {
  FACT_ANSWER_LABELS,
  getComponentTypeLabel,
  START_DATE_SOURCE_LABELS,
  VERDICT_TEXT,
} from '@/config/verify'
import { formatReasonCopy, REVOKED_NOTICE_MAP } from '@/config/reason-copy'
import { BRAND_NAME } from '@/config/brand'

const route = useRoute()

const record = ref<VerifyRecordExportVO | null>(null)
const loading = ref(true)
const isNotFound = ref(false)
const errorMessage = ref<string | null>(null)

// 可选分区开关：默认不勾选
const includeRedline = ref(false)

const recordId = computed(() => Number(route.params.id))

const factAnswerList = computed(() => {
  if (!record.value?.factAnswers) return []
  return Object.entries(record.value.factAnswers)
})

const revokedNoticeText = computed(() => {
  if (!record.value?.revokedNoticeCode) return ''
  return REVOKED_NOTICE_MAP[record.value.revokedNoticeCode] || '依据规则状态已变更，判定仅供历史留档参考。'
})

/** 销售地区枚举 → 中文；后端在凭证单上直接存枚举原值 */
const SALES_REGION_LABEL: Record<string, string> = {
  CN_MAINLAND: '中国大陆',
  CN_HK: '中国香港',
  CN_MO: '中国澳门',
  CN_TW: '中国台湾',
  OVERSEAS: '海外',
  UNKNOWN: '暂不确定',
}

function regionLabel(v: string | null | undefined): string {
  if (!v) return '中国大陆标准'
  return SALES_REGION_LABEL[v] ?? v
}

const redlineAdviceText = computed(() => {
  if (!record.value?.hasActiveRedline) return ''
  if (record.value.redlineSourceType === 'THIRD_PARTY') {
    return '用户登记自填维修报价'
  }
  if (!record.value.redlineNewPrice || record.value.redlineRatio === null || record.value.redlineRatio === undefined) {
    return '缺少新品参考价，无法判断'
  }
  const rel = record.value.redlineRelation
  if (rel === 'ABOVE') {
    return '高于参考线，倾向考虑换新'
  }
  if (rel === 'EQUAL') {
    return '恰好持平参考线'
  }
  if (rel === 'BELOW') {
    return '在参考线以内，倾向优先维修'
  }
  return ''
})

function getStartDateSourceText(src?: string | null): string {
  if (!src) return '—'
  return (START_DATE_SOURCE_LABELS as Record<string, string>)[src] ?? src
}

async function loadExportData() {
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
    const data = await getVerifyRecordExport(id)
    record.value = data
  } catch (err: unknown) {
    if (err instanceof ApiError && err.code === 404) {
      isNotFound.value = true
    } else {
      errorMessage.value = err instanceof Error ? err.message : '加载打印数据失败'
    }
  } finally {
    loading.value = false
  }
}

function handlePrint() {
  window.print()
}

onMounted(() => {
  loadExportData()
})
</script>

<template>
  <div class="print-page-root">
    <!-- 顶部操作工具栏（打印时隐藏） -->
    <header class="print-toolbar no-print">
      <div class="toolbar-content">
        <div class="toolbar-left">
          <AppButton
            variant="secondary"
            :to="'/verify/records/' + recordId"
          >
            ← 返回记录详情
          </AppButton>
          <span class="toolbar-title font-bold">打印友好凭证单</span>
        </div>

        <div class="toolbar-right">
          <label class="option-toggle">
            <input
              v-model="includeRedline"
              type="checkbox"
              class="option-checkbox"
            />
            <span class="option-text">包含维修红线与参考报价（默认不含）</span>
          </label>
          <AppButton
            variant="primary"
            @click="handlePrint"
          >
            调用浏览器打印
          </AppButton>
        </div>
      </div>
      <div class="toolbar-hint">
        提示：请使用浏览器原生打印功能（快捷键 Ctrl+P / Cmd+P）。本页面遵循最小化白名单裁剪，未声明字段一律不输出。
      </div>
    </header>

    <!-- 主体内容 -->
    <main class="print-container">
      <!-- 加载中 -->
      <div v-if="loading" class="no-print state-block" aria-busy="true">
        <AppSkeleton variant="block" :count="4" />
      </div>

      <!-- 不存在 / 404 -->
      <div v-else-if="isNotFound" class="no-print state-block">
        <AppState
          variant="empty"
          title="该核验凭证不存在或无权查看"
          description="记录可能属于其他账号或已不存在"
        >
          <template #action>
            <AppButton to="/verify/records" variant="primary">返回记录列表</AppButton>
          </template>
        </AppState>
      </div>

      <!-- 异常 -->
      <div v-else-if="errorMessage" class="no-print state-block">
        <AppState
          variant="error"
          title="加载打印数据失败"
          :description="errorMessage"
        >
          <template #action>
            <AppButton variant="secondary" @click="loadExportData">重新加载</AppButton>
          </template>
        </AppState>
      </div>

      <!-- 打印专用单据 -->
      <article v-else-if="record" class="print-sheet">
        <!-- 凭证单页眉 -->
        <header class="sheet-header">
          <div class="header-main">
            <h1 class="sheet-title">保修核验结果凭证单</h1>
            <div class="sheet-meta font-mono">
              <span>凭证编号：#{{ record.recordId }}</span>
              <span class="sep">|</span>
              <span>核验时间：{{ record.createdAt }}</span>
            </div>
          </div>
          <div class="header-badge">
            <span class="system-tag">{{ BRAND_NAME }} · 系统核验留档</span>
          </div>
        </header>

        <!-- 依据失效/变更警示（若有） -->
        <div v-if="revokedNoticeText" class="alert-box warning-box">
          <span class="alert-tag">依据状态变更提示</span>
          <span class="alert-text">{{ revokedNoticeText }}</span>
        </div>

        <!-- 核心结论区 -->
        <section class="sheet-section verdict-section">
          <h2 class="section-title">一、初步核验结论</h2>
          <div class="verdict-banner">
            <div class="verdict-grade">
              <span class="grade-label">判定等级</span>
              <span class="grade-value font-mono">L{{ record.verdictLevel }} · {{ VERDICT_TEXT[record.verdictLevel as 1|2|3|4|5|6] ?? record.verdictStatus }}</span>
            </div>
            <div class="verdict-desc">
              <span class="desc-label">判定依据文案</span>
              <p class="desc-content">
                {{ formatReasonCopy(record.primaryReasonCode) }}
              </p>
              <div v-if="record.reasonCodes && record.reasonCodes.length > 0" class="sub-codes font-mono">
                判定原因码：{{ record.reasonCodes.join(', ') }}
              </div>
            </div>
          </div>
        </section>

        <!-- 设备与申报信息 -->
        <section class="sheet-section">
          <h2 class="section-title">二、设备与申报基础信息</h2>
          <table class="sheet-table">
            <tbody>
              <tr>
                <th scope="row" class="th-label">设备品牌</th>
                <td class="td-value">{{ record.brandName }}</td>
                <th scope="row" class="th-label">设备品类</th>
                <td class="td-value">{{ getCategoryLabel(record.categoryCode) }}</td>
              </tr>
              <tr>
                <th scope="row" class="th-label">设备型号</th>
                <td class="td-value">{{ record.modelExact || '未填精确型号' }}</td>
                <th scope="row" class="th-label">销售区域</th>
                <td class="td-value">{{ regionLabel(record.salesRegion) }}</td>
              </tr>
              <tr>
                <th scope="row" class="th-label">故障部件</th>
                <td class="td-value">
                  {{ getComponentTypeLabel(record.faultComponent) }}
                  <span v-if="record.faultComponentName" class="font-mono">({{ record.faultComponentName }})</span>
                </td>
                <th scope="row" class="th-label">故障申报日</th>
                <td class="td-value tnum font-mono">{{ record.reportDate }}</td>
              </tr>
              <tr>
                <th scope="row" class="th-label">购买日期</th>
                <td class="td-value tnum font-mono">{{ record.purchaseDate || '—' }}</td>
                <th scope="row" class="th-label">签收日期</th>
                <td class="td-value tnum font-mono">{{ record.receiveDate || '—' }}</td>
              </tr>
              <tr>
                <th scope="row" class="th-label">开票日期</th>
                <td class="td-value tnum font-mono">{{ record.invoiceDate || '—' }}</td>
                <th scope="row" class="th-label">激活日期</th>
                <td class="td-value tnum font-mono">{{ record.activationDate || '—' }}</td>
              </tr>
            </tbody>
          </table>
        </section>

        <!-- 期限测算与规则依据 -->
        <section class="sheet-section">
          <h2 class="section-title">三、保修期限与规则依据</h2>
          <table class="sheet-table">
            <tbody>
              <tr>
                <th scope="row" class="th-label">测算起算日</th>
                <td class="td-value tnum font-mono">
                  {{ record.calcStartDate || '—' }}
                  <span class="hint-text">（{{ getStartDateSourceText(record.warrantySource) }}）</span>
                </td>
                <th scope="row" class="th-label">测算到期日</th>
                <td class="td-value tnum font-mono">{{ record.calcExpDate || '—' }}</td>
              </tr>
              <tr>
                <th scope="row" class="th-label">适用保障月数</th>
                <td class="td-value tnum font-mono">
                  {{ record.appliedWarrantyMonths != null ? `${record.appliedWarrantyMonths} 个月` : '—' }}
                </td>
                <th scope="row" class="th-label">权威等级</th>
                <td class="td-value font-mono">
                  {{ record.authorityLevel ? `第 ${record.authorityLevel} 级规则` : '—' }}
                </td>
              </tr>
              <tr>
                <th scope="row" class="th-label">依据规则编码</th>
                <td class="td-value font-mono">
                  {{ record.ruleCode ? `${record.ruleCode} #v${record.ruleVersionNo ?? 1}` : '—' }}
                </td>
                <th scope="row" class="th-label">官方来源域名</th>
                <td class="td-value font-mono">{{ record.officialDomain || '—' }}</td>
              </tr>
              <tr>
                <th scope="row" class="th-label">规则条款注记</th>
                <td class="td-value">
                  {{ record.clauseNo || '标准保修条款' }}
                  <span class="source-disclaimer">（系统归纳，请以官方原文为准）</span>
                </td>
                <th scope="row" class="th-label">条款核验日期</th>
                <td class="td-value font-mono tnum">{{ record.verifiedDate || '—' }}</td>
              </tr>
            </tbody>
          </table>
        </section>

        <!-- 用户自述事实与官方比对分区 -->
        <section class="sheet-section">
          <h2 class="section-title">四、用户自述作答与官方比对（未经核实）</h2>
          <div class="user-statement-block">
            <div class="block-header">
              <span class="block-title">排除排查作答记录</span>
              <span class="block-tag">用户自述 · 未经核实</span>
            </div>
            <div v-if="factAnswerList.length > 0" class="fact-grid">
              <div
                v-for="[fCode, fVal] in factAnswerList"
                :key="fCode"
                class="fact-item font-mono"
              >
                <span class="fact-code">{{ fCode }}</span>
                <span class="fact-ans">{{ (FACT_ANSWER_LABELS as Record<string, string>)[fVal] ?? fVal }}</span>
              </div>
            </div>
            <div v-else class="empty-note">无特别排除条件作答记录</div>
          </div>

          <!-- 官方回填记录比对（若有） -->
          <div v-if="record.officialBackfill" class="official-backfill-block">
            <div class="block-header">
              <span class="block-title">官方自助渠道回填比对</span>
              <span class="block-tag">用户提交凭证 · 未经核实</span>
            </div>
            <table class="sheet-table">
              <tbody>
                <tr>
                  <th scope="row" class="th-label">回填凭证号</th>
                  <td class="td-value font-mono">#{{ record.officialBackfill.recordId ?? '—' }}</td>
                  <th scope="row" class="th-label">核验渠道</th>
                  <td class="td-value">{{ record.officialBackfill.checkSource || '—' }}</td>
                </tr>
                <tr>
                  <th scope="row" class="th-label">比对结论</th>
                  <td class="td-value font-mono">{{ record.officialBackfill.comparison || '—' }}</td>
                  <th scope="row" class="th-label">官方记录到期日</th>
                  <td class="td-value font-mono tnum">{{ record.officialBackfill.officialExpiryDate || '—' }}</td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <!-- 可选分区：红线与参考报价（默认不渲染，仅勾选且有数据时展示） -->
        <section v-if="includeRedline && record.hasActiveRedline" class="sheet-section optional-section">
          <h2 class="section-title">五、经济性红线与参考报价（可选参考）</h2>
          <div class="redline-box">
            <div class="redline-content">
              <span>维修参考价: ¥{{ record.redlineRepairPrice ?? '—' }}</span>
              <span v-if="record.redlineNewPrice"> / 新品参考价: ¥{{ record.redlineNewPrice }}</span>
              <span v-if="record.redlineRatio !== null && record.redlineRatio !== undefined">
                (占比 {{ (Number(record.redlineRatio) * 100).toFixed(1) }}%)
              </span>
              <span v-if="redlineAdviceText">，{{ redlineAdviceText }}</span>
            </div>
            <div class="redline-disclaimer">
              这是本系统的参考线，不是行业标准，未计入旧机剩余价值
            </div>
          </div>
        </section>

        <!-- 凭证页脚固定声明 -->
        <footer class="sheet-footer">
          <div class="disclaimer-title font-bold">免责声明与注意事项</div>
          <p class="disclaimer-text">
            本凭证单由{{ BRAND_NAME }}基于系统收集的公开保修规则及用户申报信息生成，仅供消费者维权及售后沟通参考，<strong>为初步判断，不构成官方结论</strong>。
            若官方政策更新或设备经官方检测存在未申报之人为损坏、进水等除外责任，以品牌官方售后中心最终出具的检测报告与工单结论为准。
          </p>
          <div class="footer-meta font-mono">
            <span>{{ BRAND_NAME }}系统留档</span>
            <span class="sep">·</span>
            <span>https://repair-assistant.local</span>
          </div>
        </footer>
      </article>
    </main>
  </div>
</template>

<style scoped>
.print-page-root {
  min-height: 100vh;
  background-color: var(--surface-subtle);
  color: var(--ink-1);
}

/* 顶部操作工具栏 */
.print-toolbar {
  background-color: var(--surface);
  border-bottom: 1px solid var(--line);
  padding: 12px 24px;
  position: sticky;
  top: 0;
  z-index: 100;
}

.toolbar-content {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  max-width: 960px;
  margin: 0 auto;
}

.toolbar-left {
  display: flex;
  align-items: center;
  gap: 12px;
}

.toolbar-title {
  font-size: var(--text-h3);
  color: var(--ink-1);
}

.toolbar-right {
  display: flex;
  align-items: center;
  gap: 16px;
}

.option-toggle {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  font-size: var(--text-sm);
  color: var(--ink-2);
  cursor: pointer;
}

.option-checkbox {
  cursor: pointer;
}

.toolbar-hint {
  max-width: 960px;
  margin: 8px auto 0;
  font-size: var(--text-caption);
  color: var(--ink-3);
}

.state-block {
  max-width: 600px;
  margin: 48px auto;
  padding: 24px;
}

/* 打印单容器 */
.print-container {
  max-width: 960px;
  margin: 24px auto;
  padding: 0 16px 48px;
}

.print-sheet {
  background-color: #ffffff;
  color: #111111;
  border: 1px solid #d0d0d0;
  border-radius: 4px;
  padding: 36px 40px;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.05);
}

/* 页眉 */
.sheet-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  border-bottom: 2px solid #111111;
  padding-bottom: 16px;
  margin-bottom: 20px;
}

.sheet-title {
  margin: 0 0 6px;
  font-size: 22px;
  font-weight: 700;
  color: #111111;
}

.sheet-meta {
  font-size: 13px;
  color: #555555;
  display: flex;
  gap: 10px;
}

.system-tag {
  display: inline-block;
  font-size: 12px;
  font-weight: 600;
  border: 1px solid #555555;
  padding: 2px 8px;
  border-radius: 2px;
  color: #333333;
}

/* 警示条 */
.alert-box {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 14px;
  margin-bottom: 20px;
  border: 1px solid #c00000;
  background-color: #fff8f8;
  border-radius: 3px;
}

.alert-tag {
  font-size: 12px;
  font-weight: 700;
  color: #c00000;
}

.alert-text {
  font-size: 13px;
  color: #333333;
}

/* 分区通用 */
.sheet-section {
  margin-bottom: 22px;
  page-break-inside: avoid;
}

.section-title {
  margin: 0 0 10px;
  font-size: 15px;
  font-weight: 700;
  color: #111111;
  border-left: 3px solid #111111;
  padding-left: 8px;
}

/* 结论区 */
.verdict-banner {
  border: 1px solid #333333;
  padding: 14px 18px;
  background-color: #fafafa;
  border-radius: 3px;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.verdict-grade {
  display: flex;
  align-items: center;
  gap: 12px;
}

.grade-label {
  font-size: 13px;
  color: #555555;
}

.grade-value {
  font-size: 17px;
  font-weight: 700;
  color: #111111;
}

.verdict-desc {
  border-top: 1px dashed #d0d0d0;
  padding-top: 8px;
}

.desc-label {
  font-size: 12px;
  color: #666666;
  display: block;
  margin-bottom: 4px;
}

.desc-content {
  margin: 0;
  font-size: 14px;
  line-height: 1.5;
  color: #111111;
  font-weight: 500;
}

.sub-codes {
  margin-top: 6px;
  font-size: 12px;
  color: #666666;
}

/* 凭证表格 */
.sheet-table {
  width: 100%;
  border-collapse: collapse;
  font-size: 13px;
}

.sheet-table th,
.sheet-table td {
  border: 1px solid #d0d0d0;
  padding: 8px 12px;
  text-align: left;
  vertical-align: middle;
}

.sheet-table .th-label {
  width: 18%;
  background-color: #f7f7f7;
  color: #444444;
  font-weight: 600;
}

.sheet-table .td-value {
  width: 32%;
  color: #111111;
}

.hint-text {
  font-size: 12px;
  color: #666666;
}

.source-disclaimer {
  font-size: 12px;
  color: #666666;
}

/* 用户自述块 */
.user-statement-block,
.official-backfill-block {
  border: 1px dashed #cccccc;
  border-radius: 3px;
  padding: 12px;
  margin-bottom: 12px;
  background-color: #fafafa;
}

.block-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 8px;
}

.block-title {
  font-size: 13px;
  font-weight: 600;
  color: #333333;
}

.block-tag {
  font-size: 11px;
  color: #666666;
  border: 1px solid #cccccc;
  padding: 1px 6px;
  border-radius: 2px;
}

.fact-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(200px, 1fr));
  gap: 6px;
}

.fact-item {
  display: flex;
  justify-content: space-between;
  padding: 4px 8px;
  background-color: #ffffff;
  border: 1px solid #e0e0e0;
  font-size: 12px;
}

.fact-code {
  color: #444444;
}

.fact-ans {
  font-weight: 600;
  color: #111111;
}

.empty-note {
  font-size: 12px;
  color: #888888;
}

/* 可选红线区 */
.redline-box {
  padding: 12px 14px;
  border: 1px solid #999999;
  border-radius: 3px;
  background-color: #fafafa;
}

.redline-content {
  font-size: 13px;
  line-height: 1.5;
  color: #222222;
}

.redline-disclaimer {
  margin-top: 6px;
  font-size: 11px;
  color: #666666;
}

/* 页脚固定免责声明 */
.sheet-footer {
  margin-top: 32px;
  border-top: 1px solid #222222;
  padding-top: 14px;
  page-break-inside: avoid;
}

.disclaimer-title {
  font-size: 12px;
  color: #222222;
  margin-bottom: 4px;
}

.disclaimer-text {
  margin: 0 0 10px;
  font-size: 11px;
  line-height: 1.5;
  color: #555555;
}

.footer-meta {
  display: flex;
  gap: 8px;
  font-size: 11px;
  color: #777777;
}

.sep {
  color: #aaaaaa;
}

.font-mono {
  font-family: var(--font-mono);
}

.font-bold {
  font-weight: 700;
}

.tnum {
  font-variant-numeric: tabular-nums;
}

/* 打印媒体查询 */
@media print {
  .no-print {
    display: none !important;
  }

  .print-page-root {
    background-color: #ffffff !important;
    padding: 0 !important;
  }

  .print-container {
    max-width: 100% !important;
    margin: 0 !important;
    padding: 0 !important;
  }

  .print-sheet {
    border: none !important;
    box-shadow: none !important;
    padding: 10mm 12mm !important;
  }

  body {
    background-color: #ffffff !important;
    color: #000000 !important;
  }
}
</style>
