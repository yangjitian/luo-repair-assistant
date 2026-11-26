<script setup lang="ts">
import { computed, onMounted, ref } from 'vue'
import { RouterLink, useRoute, useRouter } from 'vue-router'
import * as assetApi from '@/api/asset'
import type {
  AssetDetailVO,
  ComponentVO,
  ExtendedWarrantyVO,
} from '@/api/types'
import { getCategoryLabel } from '@/config/category'
import {
  COMPONENT_TYPE_LABELS,
  PURCHASE_CHANNEL_LABELS,
  SERVICE_STATUS_LABELS,
} from '@/config/asset'
import AppButton from '@/components/base/AppButton.vue'
import AppDialog from '@/components/base/AppDialog.vue'
import AppIcon from '@/components/base/AppIcon.vue'
import AppLayout from '@/components/AppLayout.vue'
import AppSkeleton from '@/components/base/AppSkeleton.vue'
import AppState from '@/components/base/AppState.vue'
import PartDrawer from '@/components/asset/PartDrawer.vue'
import WarrantyDrawer from '@/components/asset/WarrantyDrawer.vue'
import { useToast } from '@/composables/useToast'

const route = useRoute()
const router = useRouter()
const toast = useToast()

const assetId = Number(route.params.id)

const loading = ref(true)
const loadError = ref('')
const asset = ref<AssetDetailVO | null>(null)

// 抽屉状态
const isPartDrawerOpen = ref(false)
const editingPart = ref<ComponentVO | null>(null)

const isWarrantyDrawerOpen = ref(false)
const editingWarranty = ref<ExtendedWarrantyVO | null>(null)

// 弹窗二次确认状态
const isDeleteAssetDialogOpen = ref(false)
const deletingAsset = ref(false)

const deletingPartTarget = ref<ComponentVO | null>(null)
const deletingPartLoading = ref(false)

const deletingWarrantyTarget = ref<ExtendedWarrantyVO | null>(null)
const deletingWarrantyLoading = ref(false)

onMounted(() => {
  fetchDetail()
})

async function fetchDetail() {
  loading.value = true
  loadError.value = ''
  try {
    const data = await assetApi.getAssetDetail(assetId)
    asset.value = data
  } catch (err: unknown) {
    loadError.value = err instanceof Error ? err.message : '获取档案失败'
  } finally {
    loading.value = false
  }
}

function formatMoney(amount: number | null | undefined): string {
  if (amount === null || amount === undefined) return '—'
  return `¥${Number(amount).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`
}

const subTitleLine = computed(() => {
  if (!asset.value) return ''
  const parts = [
    asset.value.seriesName,
    asset.value.serialNoMask ? `SN: ${asset.value.serialNoMask}` : '',
  ].filter(Boolean)
  return parts.join(' · ')
})

const summaryItems = computed(() => {
  if (!asset.value) return []
  const items: Array<{ label: string; value: string }> = []
  if (asset.value.categoryCode) {
    items.push({
      label: '品类',
      value: getCategoryLabel(asset.value.categoryCode),
    })
  }
  if (asset.value.purchaseChannel) {
    items.push({
      label: '购买渠道',
      value:
        PURCHASE_CHANNEL_LABELS[asset.value.purchaseChannel] ||
        asset.value.purchaseChannel,
    })
  }
  if (asset.value.purchaseDate) {
    items.push({ label: '购买日期', value: asset.value.purchaseDate })
  }
  if (asset.value.receiveDate) {
    items.push({ label: '收货日期', value: asset.value.receiveDate })
  }
  if (asset.value.invoiceDate) {
    items.push({ label: '开票日期', value: asset.value.invoiceDate })
  }
  if (asset.value.activationDate) {
    items.push({ label: '激活日期', value: asset.value.activationDate })
  }
  if (asset.value.paidAmount !== null && asset.value.paidAmount !== undefined) {
    items.push({
      label: '实付金额',
      value: formatMoney(asset.value.paidAmount),
    })
  }
  if (
    asset.value.currentRefPrice !== null &&
    asset.value.currentRefPrice !== undefined
  ) {
    items.push({
      label: '当前参考价',
      value: formatMoney(asset.value.currentRefPrice),
    })
  }
  return items
})

function getComponentSource(comp: ComponentVO): {
  label: string
  type: 'user' | 'rule'
} {
  if (comp.customExpiryDate || comp.warrantyMonths) {
    return { label: '用户手填', type: 'user' }
  }
  return { label: '规则默认', type: 'rule' }
}

function getWarrantyDateRange(w: ExtendedWarrantyVO): string {
  if (w.startDate && w.endDate) return `${w.startDate} ~ ${w.endDate}`
  if (w.startDate) return `${w.startDate} ~ —`
  if (w.endDate) return `— ~ ${w.endDate}`
  return '—'
}

// 部件抽屉
function openAddPartDrawer() {
  editingPart.value = null
  isPartDrawerOpen.value = true
}

function openEditPartDrawer(comp: ComponentVO) {
  editingPart.value = comp
  isPartDrawerOpen.value = true
}

// 延保抽屉
function openAddWarrantyDrawer() {
  editingWarranty.value = null
  isWarrantyDrawerOpen.value = true
}

function openEditWarrantyDrawer(w: ExtendedWarrantyVO) {
  editingWarranty.value = w
  isWarrantyDrawerOpen.value = true
}

// 删除部件
function triggerDeletePart(comp: ComponentVO) {
  deletingPartTarget.value = comp
}

async function executeDeletePart() {
  if (!deletingPartTarget.value) return
  deletingPartLoading.value = true
  try {
    await assetApi.deleteComponent(assetId, deletingPartTarget.value.id)
    toast.show('部件已删除', 'success')
    deletingPartTarget.value = null
    await fetchDetail()
  } catch (err: unknown) {
    const msg = err instanceof Error ? err.message : '删除部件失败'
    toast.show(msg, 'error')
  } finally {
    deletingPartLoading.value = false
  }
}

// 删除延保
function triggerDeleteWarranty(w: ExtendedWarrantyVO) {
  deletingWarrantyTarget.value = w
}

async function executeDeleteWarranty() {
  if (!deletingWarrantyTarget.value) return
  deletingWarrantyLoading.value = true
  try {
    await assetApi.deleteExtendedWarranty(assetId, deletingWarrantyTarget.value.id)
    toast.show('延保已删除', 'success')
    deletingWarrantyTarget.value = null
    await fetchDetail()
  } catch (err: unknown) {
    const msg = err instanceof Error ? err.message : '删除延保失败'
    toast.show(msg, 'error')
  } finally {
    deletingWarrantyLoading.value = false
  }
}

// 删除档案
async function executeDeleteAsset() {
  deletingAsset.value = true
  try {
    await assetApi.deleteAsset(assetId)
    isDeleteAssetDialogOpen.value = false
    toast.show('档案已删除', 'success')
    await router.replace('/assets')
  } catch (err: unknown) {
    const msg = err instanceof Error ? err.message : '删除档案失败'
    toast.show(msg, 'error')
  } finally {
    deletingAsset.value = false
  }
}
</script>

<template>
  <AppLayout>
    <div class="detail-page-container">
      <!-- 错误状态 -->
      <AppState
        v-if="loadError"
        variant="error"
        title="档案详情加载失败"
        :description="loadError"
        action-text="重新加载"
        @action="fetchDetail"
      />

      <!-- 骨架屏 -->
      <div v-else-if="loading" class="detail-skeleton" aria-busy="true">
        <AppSkeleton variant="block" height="160px" />
        <AppSkeleton variant="row" :count="4" />
      </div>

      <!-- 详情内容区 -->
      <div v-else-if="asset" class="detail-content">
        <!-- 6.1 顶部摘要卡 -->
        <section class="summary-section" aria-labelledby="asset-title">
          <div class="summary-top">
            <div class="summary-headings">
              <h1 id="asset-title" class="asset-title">
                {{ asset.brandName }} {{ asset.modelExact || '' }}
              </h1>
              <p v-if="subTitleLine" class="asset-subline">
                {{ subTitleLine }}
              </p>
            </div>

            <div class="summary-actions">
              <span
                class="status-badge"
                :class="`status-${asset.serviceStatus.toLowerCase()}`"
              >
                {{
                  SERVICE_STATUS_LABELS[asset.serviceStatus] ||
                  asset.serviceStatus
                }}
              </span>
              <AppButton
                :to="`/verify/${asset.id}`"
                variant="primary"
                size="md"
              >
                发起保修核验
              </AppButton>
              <AppButton
                :to="`/assets/${asset.id}/edit`"
                variant="secondary"
                size="md"
              >
                编辑档案
              </AppButton>
            </div>
          </div>

          <!-- 只为有值的字段渲染摘要信息 -->
          <div v-if="summaryItems.length > 0" class="summary-grid">
            <div
              v-for="item in summaryItems"
              :key="item.label"
              class="summary-field"
            >
              <span class="field-label">{{ item.label }}</span>
              <span class="field-val tnum">{{ item.value }}</span>
            </div>
          </div>

          <!-- 其它入口 (6.5) -->
          <div class="summary-footer">
            <RouterLink
              :to="`/verify/records?assetId=${asset.id}`"
              class="record-link"
            >
              查看该物品的核验记录
            </RouterLink>
          </div>
        </section>

        <!-- 6.2 核心部件 -->
        <section class="detail-section" aria-labelledby="parts-title">
          <div class="section-header">
            <h2 id="parts-title" class="section-title">核心部件</h2>
            <AppButton variant="secondary" size="sm" @click="openAddPartDrawer">
              <template #icon>
                <AppIcon name="plus" :size="14" />
              </template>
              添加部件
            </AppButton>
          </div>

          <!-- 部件表格或空态 -->
          <div v-if="asset.components.length === 0" class="empty-parts">
            <AppState
              variant="empty"
              title="还没有登记部件"
              description="补充部件保修后，核验才能按部件单独算"
            />
          </div>
          <div v-else class="table-container">
            <table class="detail-table">
              <thead>
                <tr>
                  <th scope="col" class="th-part">部件</th>
                  <th scope="col" class="th-months">手填月数</th>
                  <th scope="col" class="th-expiry">到期日</th>
                  <th scope="col" class="th-source">来源</th>
                  <th scope="col" class="th-actions">操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="comp in asset.components" :key="comp.id">
                  <td class="td-part">
                    <span class="part-name">{{ comp.componentName }}</span>
                    <span class="part-type-sub">
                      {{
                        COMPONENT_TYPE_LABELS[comp.componentType] ||
                        comp.componentType
                      }}
                      <template v-if="comp.specNote"
                        >· {{ comp.specNote }}</template
                      >
                    </span>
                  </td>
                  <td class="td-months tnum">
                    {{ comp.warrantyMonths ? `${comp.warrantyMonths} 个月` : '—' }}
                  </td>
                  <td class="td-expiry tnum">
                    {{ comp.customExpiryDate || '—' }}
                  </td>
                  <td class="td-source">
                    <span
                      class="source-badge"
                      :class="getComponentSource(comp).type"
                    >
                      {{ getComponentSource(comp).label }}
                    </span>
                  </td>
                  <td class="td-actions">
                    <button
                      type="button"
                      class="table-action-btn"
                      :aria-label="`编辑 ${comp.componentName} 部件`"
                      @click="openEditPartDrawer(comp)"
                    >
                      编辑
                    </button>
                    <button
                      type="button"
                      class="table-action-btn danger"
                      :aria-label="`删除 ${comp.componentName} 部件`"
                      @click="triggerDeletePart(comp)"
                    >
                      删除
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <!-- 6.3 延保记录 -->
        <section class="detail-section" aria-labelledby="warranty-title">
          <div class="section-header">
            <h2 id="warranty-title" class="section-title">延保记录</h2>
            <AppButton
              variant="secondary"
              size="sm"
              @click="openAddWarrantyDrawer"
            >
              <template #icon>
                <AppIcon name="plus" :size="14" />
              </template>
              添加延保
            </AppButton>
          </div>

          <p class="section-desc">
            延保不改变原厂保修结论，只作为独立保障时段展示。
          </p>

          <!-- 延保表格或空态 -->
          <div
            v-if="asset.extendedWarranties.length === 0"
            class="empty-warranty"
          >
            <AppState variant="empty" title="没有延保记录" />
          </div>
          <div v-else class="table-container">
            <table class="detail-table">
              <thead>
                <tr>
                  <th scope="col" class="th-provider">提供方</th>
                  <th scope="col" class="th-policy">保单号</th>
                  <th scope="col" class="th-range">起止</th>
                  <th scope="col" class="th-amount">金额</th>
                  <th scope="col" class="th-actions">操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="w in asset.extendedWarranties" :key="w.id">
                  <td class="td-provider">
                    <span class="provider-name">{{ w.provider }}</span>
                    <span v-if="w.remark" class="provider-remark">{{
                      w.remark
                    }}</span>
                  </td>
                  <td class="td-policy tnum">{{ w.policyNo || '—' }}</td>
                  <td class="td-range tnum">{{ getWarrantyDateRange(w) }}</td>
                  <td class="td-amount tnum">{{ formatMoney(w.amount) }}</td>
                  <td class="td-actions">
                    <button
                      type="button"
                      class="table-action-btn"
                      :aria-label="`编辑 ${w.provider} 延保`"
                      @click="openEditWarrantyDrawer(w)"
                    >
                      编辑
                    </button>
                    <button
                      type="button"
                      class="table-action-btn danger"
                      :aria-label="`删除 ${w.provider} 延保`"
                      @click="triggerDeleteWarranty(w)"
                    >
                      删除
                    </button>
                  </td>
                </tr>
              </tbody>
            </table>
          </div>
        </section>

        <!-- 6.4 危险区 (删除档案) -->
        <section class="danger-section" aria-labelledby="danger-title">
          <div class="danger-header">
            <h2 id="danger-title" class="danger-title">删除档案</h2>
            <p class="danger-desc">
              删除后不再出现在列表里；历史核验记录会保留。
            </p>
          </div>
          <div class="danger-actions">
            <AppButton
              variant="danger"
              size="md"
              @click="isDeleteAssetDialogOpen = true"
            >
              删除档案
            </AppButton>
          </div>
        </section>
      </div>

      <!-- 部件抽屉 -->
      <PartDrawer
        :open="isPartDrawerOpen"
        :asset-id="assetId"
        :component="editingPart"
        @update:open="isPartDrawerOpen = $event"
        @saved="fetchDetail"
      />

      <!-- 延保抽屉 -->
      <WarrantyDrawer
        :open="isWarrantyDrawerOpen"
        :asset-id="assetId"
        :warranty="editingWarranty"
        @update:open="isWarrantyDrawerOpen = $event"
        @saved="fetchDetail"
      />

      <!-- 二次确认弹窗：删除部件 -->
      <AppDialog
        :open="Boolean(deletingPartTarget)"
        title="确认删除该部件？"
        description="删除后，相关保修核验将不再包含该部件信息。"
        @update:open="deletingPartTarget = null"
      >
        <template #footer>
          <AppButton
            variant="secondary"
            @click="deletingPartTarget = null"
          >
            取消
          </AppButton>
          <AppButton
            variant="danger"
            :loading="deletingPartLoading"
            @click="executeDeletePart"
          >
            确认删除
          </AppButton>
        </template>
      </AppDialog>

      <!-- 二次确认弹窗：删除延保 -->
      <AppDialog
        :open="Boolean(deletingWarrantyTarget)"
        title="确认删除该延保记录？"
        description="删除后，该记录将不再参与展示。"
        @update:open="deletingWarrantyTarget = null"
      >
        <template #footer>
          <AppButton
            variant="secondary"
            @click="deletingWarrantyTarget = null"
          >
            取消
          </AppButton>
          <AppButton
            variant="danger"
            :loading="deletingWarrantyLoading"
            @click="executeDeleteWarranty"
          >
            确认删除
          </AppButton>
        </template>
      </AppDialog>

      <!-- 二次确认弹窗：删除档案 -->
      <AppDialog
        :open="isDeleteAssetDialogOpen"
        title="确认删除该物品档案？"
        description="删除后不再出现在列表里；历史核验记录会保留。"
        @update:open="isDeleteAssetDialogOpen = false"
      >
        <template #footer>
          <AppButton
            variant="secondary"
            @click="isDeleteAssetDialogOpen = false"
          >
            取消
          </AppButton>
          <AppButton
            variant="danger"
            :loading="deletingAsset"
            @click="executeDeleteAsset"
          >
            确认删除
          </AppButton>
        </template>
      </AppDialog>
    </div>
  </AppLayout>
</template>

<style scoped>
.detail-page-container {
  display: flex;
  flex-direction: column;
  gap: 32px;
}

.detail-skeleton {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.detail-content {
  display: flex;
  flex-direction: column;
  gap: 36px;
}

/* 顶部摘要区块 */
.summary-section {
  display: flex;
  flex-direction: column;
  gap: 20px;
  padding-bottom: 24px;
  border-bottom: 1px solid var(--line);
}

.summary-top {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.summary-headings {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.asset-title {
  font-size: var(--text-h1);
  line-height: var(--leading-h1);
  font-weight: 600;
  color: var(--ink-1);
}

.asset-subline {
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-3);
}

.summary-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
}

.status-badge {
  display: inline-flex;
  align-items: center;
  padding: 4px 10px;
  border-radius: var(--radius-xs);
  background-color: var(--surface-subtle);
  color: var(--ink-2);
  font-size: var(--text-caption);
  line-height: var(--leading-caption);
  white-space: nowrap;
}

.status-badge.status-faulty {
  color: var(--ink-1);
  font-weight: 600;
}

.summary-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: 16px;
  padding: 16px;
  background-color: var(--surface-sunken);
  border: 1px solid var(--line);
  border-radius: var(--radius-md);
}

.summary-field {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.field-label {
  font-size: var(--text-caption);
  color: var(--ink-3);
}

.field-val {
  font-size: var(--text-ui);
  font-weight: 500;
  color: var(--ink-1);
}

.summary-footer {
  display: flex;
}

.record-link {
  font-size: var(--text-ui);
  color: var(--brand);
  text-decoration: none;
  font-weight: 500;
}
.record-link:hover {
  text-decoration: underline;
}

/* 分组区块 */
.detail-section {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.section-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--line);
}

.section-title {
  font-size: var(--text-title);
  line-height: var(--leading-title);
  font-weight: 600;
  color: var(--ink-1);
}

.section-desc {
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-3);
  margin: 0;
}

/* 表格通用 (56px 行高 / 44px 表头高) */
.table-container {
  display: flex;
  flex-direction: column;
}

.detail-table {
  width: 100%;
  border-collapse: collapse;
  text-align: left;
}

.detail-table thead tr {
  height: 44px;
  border-bottom: 1px solid var(--line);
}

.detail-table th {
  padding: 0 12px;
  font-size: var(--text-caption);
  line-height: var(--leading-caption);
  font-weight: 500;
  color: var(--ink-3);
  white-space: nowrap;
}

.detail-table tbody tr {
  height: 56px;
  border-bottom: 1px solid var(--line);
}
.detail-table tbody tr:hover {
  background-color: var(--surface-subtle);
}

.detail-table td {
  padding: 0 12px;
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-2);
}

.part-name,
.provider-name {
  font-weight: 500;
  color: var(--ink-1);
  display: block;
}

.part-type-sub,
.provider-remark {
  font-size: var(--text-caption);
  color: var(--ink-3);
  display: block;
}

/* 来源徽标 (--source-rule-* / --source-user-*) */
.source-badge {
  font-size: var(--text-caption);
  padding: 2px 6px;
  border-radius: var(--radius-xs);
  font-weight: 500;
  white-space: nowrap;
}
.source-badge.rule {
  color: var(--source-rule-fg);
  background-color: var(--source-rule-bg);
}
.source-badge.user {
  color: var(--source-user-fg);
  background-color: var(--source-user-bg);
}

.td-actions {
  white-space: nowrap;
}

.table-action-btn {
  background: transparent;
  border: none;
  padding: 0 6px;
  font-size: var(--text-ui);
  color: var(--brand);
  cursor: pointer;
}
.table-action-btn:hover {
  text-decoration: underline;
}
.table-action-btn.danger {
  color: var(--feedback-danger);
}

/* 危险区 */
.danger-section {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20px;
  border: 1px solid var(--line);
  border-radius: var(--radius-md);
  margin-top: 16px;
  gap: 16px;
  flex-wrap: wrap;
}

.danger-header {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.danger-title {
  font-size: var(--text-title);
  line-height: var(--leading-title);
  font-weight: 600;
  color: var(--feedback-danger);
}

.danger-desc {
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-3);
  margin: 0;
}

@media (max-width: 959px) {
  .detail-table thead {
    display: none;
  }
  .detail-table,
  .detail-table tbody,
  .detail-table tr,
  .detail-table td {
    display: block;
    width: 100%;
  }
  .detail-table tbody tr {
    height: auto;
    padding: 14px 0;
  }
  .detail-table td {
    padding: 2px 0;
  }
}
</style>
