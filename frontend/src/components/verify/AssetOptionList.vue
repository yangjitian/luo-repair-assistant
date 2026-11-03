<script setup lang="ts">
import { ref, onMounted } from 'vue'
import type { AssetDetailVO, AssetVO } from '@/api/types'
import { pageAssets } from '@/api/asset'
import { CATEGORY_LABELS } from '@/config/category'
import { SERVICE_STATUS_LABELS } from '@/config/asset'
import AppInput from '@/components/base/AppInput.vue'
import AppBadge from '@/components/base/AppBadge.vue'
import AppButton from '@/components/base/AppButton.vue'
import AppSkeleton from '@/components/base/AppSkeleton.vue'
import AppState from '@/components/base/AppState.vue'
import AppPagination from '@/components/base/AppPagination.vue'
import AppIcon from '@/components/base/AppIcon.vue'

defineProps<{
  selectedId: number | null
  blockedAsset?: AssetDetailVO | AssetVO | null
  blockedReason?: string | null
}>()

const emit = defineEmits<{
  (e: 'update:selectedId', id: number | null): void
  (e: 'select', asset: AssetVO): void
}>()

const keyword = ref('')
const page = ref(1)
const pageSize = 20
const total = ref(0)
const loading = ref(true)
const errorMessage = ref<string | null>(null)
const assetList = ref<AssetVO[]>([])

function getKeyDate(asset: AssetVO): string {
  return asset.purchaseDate || asset.receiveDate || asset.invoiceDate || '未填'
}

function getCategoryLabel(code: string): string {
  return CATEGORY_LABELS[code] ?? code
}

function isAssetDisabled(asset: AssetVO): boolean {
  return asset.serviceStatus === 'SOLD' || asset.serviceStatus === 'SCRAPPED'
}

function getDisabledReason(asset: AssetVO): string {
  if (asset.serviceStatus === 'SOLD') return '已转手，不能核验'
  if (asset.serviceStatus === 'SCRAPPED') return '已报废，不能核验'
  return ''
}

async function loadAssets() {
  loading.value = true
  errorMessage.value = null
  try {
    const res = await pageAssets({
      keyword: keyword.value.trim() || undefined,
      page: page.value,
      size: pageSize,
    })
    assetList.value = res.records
    total.value = res.total
  } catch (err: unknown) {
    if (err instanceof Error) {
      errorMessage.value = err.message
    } else {
      errorMessage.value = '加载失败，请稍后重试'
    }
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  page.value = 1
  loadAssets()
}

function handleClearSearch() {
  keyword.value = ''
  page.value = 1
  loadAssets()
}

function handlePageChange(newPage: number) {
  page.value = newPage
  loadAssets()
}

function handleSelect(asset: AssetVO) {
  if (isAssetDisabled(asset)) return
  emit('update:selectedId', asset.id)
  emit('select', asset)
}

onMounted(() => {
  loadAssets()
})
</script>

<template>
  <div class="asset-options-root">
    <!-- V5: 带 :assetId 阻断态提示 -->
    <div v-if="blockedAsset" class="blocked-banner" role="status">
      <div class="blocked-header">
        <AppIcon name="alert" :size="18" class="blocked-icon" />
        <span class="blocked-title">指定的物品档案无法继续核验</span>
      </div>
      <div class="blocked-body">
        <div class="blocked-name">
          {{ blockedAsset.brandName }} {{ blockedAsset.modelExact ?? '' }}
          <AppBadge kind="neutral" tone="default" class="blocked-badge">
            {{ SERVICE_STATUS_LABELS[blockedAsset.serviceStatus] ?? blockedAsset.serviceStatus }}
          </AppBadge>
        </div>
        <p class="blocked-reason">{{ blockedReason || getDisabledReason(blockedAsset) }}</p>
      </div>
      <div class="blocked-hint">请从下方列表选择其他可用物品进行核验：</div>
    </div>

    <!-- 搜索栏 -->
    <div class="search-toolbar">
      <AppInput
        id="assetSearchInput"
        v-model="keyword"
        placeholder="搜索品牌、系列或型号"
        @keydown.enter="handleSearch"
        @blur="handleSearch"
      />
    </div>

    <!-- 骨架屏加载 -->
    <div v-if="loading" class="skeleton-container" aria-busy="true">
      <AppSkeleton variant="row" :count="5" />
    </div>

    <!-- 加载出错 -->
    <div v-else-if="errorMessage" class="state-wrapper">
      <AppState
        variant="error"
        title="档案加载失败"
        :description="errorMessage || '请稍后重试'"
      >
        <template #action>
          <AppButton variant="secondary" @click="loadAssets">重新加载</AppButton>
        </template>
      </AppState>
    </div>

    <!-- 搜索无结果 -->
    <div v-else-if="assetList.length === 0 && keyword" class="state-wrapper">
      <AppState
        variant="empty"
        title="没有匹配的物品"
        description="换个关键字，或清空搜索"
      >
        <template #action>
          <AppButton variant="secondary" @click="handleClearSearch">清空搜索</AppButton>
        </template>
      </AppState>
    </div>

    <!-- 空库（无任何档案且无阻断档案） -->
    <div v-else-if="assetList.length === 0 && !blockedAsset" class="state-wrapper">
      <AppState
        variant="empty"
        title="还没有物品档案"
        description="先登记一件物品，核验才有日期和部件可用"
      >
        <template #action>
          <AppButton to="/assets/new">添加物品</AppButton>
        </template>
      </AppState>
    </div>

    <!-- 档案单选列表 -->
    <div v-else class="list-container">
      <fieldset class="options-fieldset">
        <legend class="sr-only">选择要核验的消费品档案</legend>
        <div class="options-group">
          <label
            v-for="asset in assetList"
            :key="asset.id"
            class="option-row"
            :class="{
              'is-disabled': isAssetDisabled(asset),
              'is-checked': selectedId === asset.id,
            }"
          >
            <input
              type="radio"
              name="assetSelection"
              class="visually-hidden-radio"
              :value="asset.id"
              :checked="selectedId === asset.id"
              :disabled="isAssetDisabled(asset)"
              @change="handleSelect(asset)"
            />
            <div class="option-content">
              <div class="option-row-main">
                <span class="asset-title">
                  {{ asset.brandName }} {{ asset.modelExact ?? '' }}
                </span>
                <AppBadge
                  kind="neutral"
                  tone="default"
                  :class="{ 'is-faulty': asset.serviceStatus === 'FAULTY' }"
                >
                  {{ SERVICE_STATUS_LABELS[asset.serviceStatus] ?? asset.serviceStatus }}
                </AppBadge>
              </div>
              <div class="option-row-meta">
                <span class="meta-item">{{ getCategoryLabel(asset.categoryCode) }}</span>
                <span class="meta-divider" aria-hidden="true">·</span>
                <span class="meta-item tnum">{{ getKeyDate(asset) }}</span>
                <span class="meta-divider" aria-hidden="true">·</span>
                <span class="meta-item">{{ asset.componentCount }} 个部件</span>
                <span v-if="isAssetDisabled(asset)" class="disabled-tag">
                  {{ getDisabledReason(asset) }}
                </span>
              </div>
            </div>
          </label>
        </div>
      </fieldset>

      <!-- 分页控件 -->
      <div v-if="total > pageSize" class="pagination-wrapper">
        <AppPagination
          :page="page"
          :page-size="pageSize"
          :total="total"
          @update:page="handlePageChange"
        />
      </div>
    </div>
  </div>
</template>

<style scoped>
.asset-options-root {
  width: 100%;
}

.blocked-banner {
  margin-bottom: 20px;
  padding: 14px 16px;
  background-color: var(--surface-subtle);
  border: 1px solid var(--line-strong);
  border-left: 3px solid var(--accent);
  border-radius: var(--radius-sm);
}

.blocked-header {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 6px;
  color: var(--ink-1);
}

.blocked-icon {
  color: var(--accent);
  flex-shrink: 0;
}

.blocked-title {
  font-weight: 600;
  font-size: var(--text-ui);
}

.blocked-body {
  margin-bottom: 8px;
}

.blocked-name {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--text-ui);
  color: var(--ink-2);
}

.blocked-badge {
  flex-shrink: 0;
}

.blocked-reason {
  margin: 4px 0 0;
  font-size: var(--text-sm);
  color: var(--ink-3);
}

.blocked-hint {
  font-size: var(--text-caption);
  color: var(--ink-3);
}

.search-toolbar {
  margin-bottom: 16px;
  max-width: 360px;
}

.skeleton-container {
  padding: 8px 0;
}

.state-wrapper {
  padding: 32px 0;
}

.options-fieldset {
  border: none;
  padding: 0;
  margin: 0;
}

.sr-only {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}

.options-group {
  display: flex;
  flex-direction: column;
}

.option-row {
  display: block;
  position: relative;
  cursor: pointer;
  border-bottom: 1px solid var(--line);
  transition: background-color 0.15s ease;
}

.option-row:hover:not(.is-disabled) {
  background-color: var(--surface-subtle);
}

.option-row.is-checked {
  background-color: var(--surface-subtle);
}

.option-row.is-disabled {
  cursor: not-allowed;
  opacity: 0.65;
}

.visually-hidden-radio {
  position: absolute;
  opacity: 0;
  width: 0;
  height: 0;
  pointer-events: none;
}

.option-content {
  padding: 14px 12px;
  border-radius: var(--radius-sm);
}

.visually-hidden-radio:focus-visible + .option-content {
  outline: 2px solid var(--brand);
  outline-offset: -2px;
}

.option-row-main {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 6px;
}

.asset-title {
  font-size: var(--text-ui);
  font-weight: 500;
  color: var(--ink-1);
}

.option-row.is-checked .asset-title {
  font-weight: 600;
  color: var(--brand);
}

.is-faulty {
  font-weight: 600;
}

.option-row-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 6px;
  font-size: var(--text-caption);
  color: var(--ink-3);
}

.meta-divider {
  color: var(--ink-4);
}


.disabled-tag {
  margin-left: auto;
  color: var(--ink-3);
  font-size: var(--text-caption);
}

.pagination-wrapper {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

@media (max-width: 639.98px) {
  .option-row-main {
    flex-direction: column;
    align-items: flex-start;
    gap: 4px;
  }

  .disabled-tag {
    margin-left: 0;
    width: 100%;
    margin-top: 2px;
  }
}
</style>
