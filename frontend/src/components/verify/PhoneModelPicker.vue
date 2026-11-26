<script setup lang="ts">
import { computed, nextTick, onMounted, onUnmounted, ref, watch } from 'vue'
import { listPhoneModels, listPublicBrands } from '@/api/verify'
import type { BrandPolicyVO, PhoneModelVO } from '@/api/types'

export interface BrandConfig {
  code: string
  name: string
  subText: string
}

const DEFAULT_BRANDS: BrandConfig[] = [
  { code: 'apple', name: '苹果 Apple', subText: '含 iPhone 全系列' },
  { code: 'xiaomi', name: '小米 Xiaomi', subText: '含 Redmi / POCO' },
  { code: 'huawei', name: '华为 HUAWEI', subText: '含 Mate / Pura / Nova / 畅享' },
  { code: 'honor', name: '荣耀 HONOR', subText: '含 Magic / 数字 / X / GT 系列' },
  { code: 'vivo', name: 'vivo', subText: '含 iQOO 系列' },
  { code: 'oppo', name: 'OPPO', subText: '含 一加 OnePlus / 真我 realme' },
]

const brands = ref<BrandConfig[]>([...DEFAULT_BRANDS])

interface Props {
  modelValue?: string | null
  brand?: string | null
  subBrand?: string | null
  series?: string | null
  modelName?: string | null
  disabled?: boolean
  required?: boolean
  error?: string | null
  initialCustomText?: string | null
}

const props = withDefaults(defineProps<Props>(), {
  modelValue: '',
  brand: 'apple',
  subBrand: '',
  series: '',
  modelName: '',
  disabled: false,
  required: true,
  error: null,
  initialCustomText: null,
})

const emit = defineEmits<{
  (e: 'update:modelValue', value: string): void
  (e: 'update:brand', value: string): void
  (e: 'update:subBrand', value: string | null): void
  (e: 'update:series', value: string | null): void
  (e: 'update:modelName', value: string | null): void
  (e: 'change', model: PhoneModelVO | null): void
}>()

// 状态管理
const selectedBrand = ref<string>(props.brand || 'apple')
const selectedSeries = ref<string>('ALL')
const selectedModel = ref<PhoneModelVO | null>(null)
const searchQuery = ref<string>('')
const isDropdownOpen = ref<boolean>(false)
const loadingModels = ref<boolean>(false)

// DOM 引用
const pickerContainerRef = ref<HTMLElement | null>(null)
const searchInputRef = ref<HTMLInputElement | null>(null)

// 品牌机型内存缓存：Map<brandCode, PhoneModelVO[]>
const brandCache = new Map<string, PhoneModelVO[]>()
const currentBrandModels = ref<PhoneModelVO[]>([])

// 动态提取系列列表
const availableSeries = computed<string[]>(() => {
  const set = new Set<string>()
  for (const m of currentBrandModels.value) {
    if (m.series && m.series.trim()) {
      set.add(m.series.trim())
    }
  }
  return ['ALL', ...Array.from(set)]
})

// 根据系列与搜索关键词筛选机型列表
const filteredModels = computed<PhoneModelVO[]>(() => {
  let list = currentBrandModels.value
  if (selectedSeries.value !== 'ALL') {
    list = list.filter((m) => m.series === selectedSeries.value)
  }
  if (!searchQuery.value.trim()) {
    return list
  }
  const q = searchQuery.value.trim().toLowerCase().replaceAll(/\s+/g, '')
  return list.filter((m) => {
    const nameMatch = m.modelName?.toLowerCase().replaceAll(/\s+/g, '').includes(q)
    const idMatch = m.modelId?.toLowerCase().replaceAll(/\s+/g, '').includes(q)
    const subMatch = m.subBrand?.toLowerCase().replaceAll(/\s+/g, '').includes(q)
    const seriesMatch = m.series?.toLowerCase().replaceAll(/\s+/g, '').includes(q)
    const aliasMatch = m.aliases?.toLowerCase().replaceAll(/\s+/g, '').includes(q)
    return Boolean(nameMatch || idMatch || subMatch || seriesMatch || aliasMatch)
  })
})

// 加载指定品牌的机型
async function loadBrandModels(brandCode: string) {
  if (brandCache.has(brandCode)) {
    currentBrandModels.value = brandCache.get(brandCode) || []
    syncSelectedModelWithCache()
    return
  }
  loadingModels.value = true
  try {
    const records = await listPhoneModels('', brandCode, 150)
    brandCache.set(brandCode, records)
    if (selectedBrand.value === brandCode) {
      currentBrandModels.value = records
      syncSelectedModelWithCache()
    }
  } catch (err) {
    console.error('加载品牌机型失败:', err)
  } finally {
    loadingModels.value = false
  }
}

// 检查传入的 modelValue 是否在当前机型列表中
function syncSelectedModelWithCache() {
  if (props.modelValue) {
    const found = currentBrandModels.value.find((m) => m.modelId === props.modelValue)
    if (found) {
      const changed = selectedModel.value?.modelId !== found.modelId
      selectedModel.value = found
      if (changed) {
        emit('update:modelName', found.modelName)
        emit('update:subBrand', found.subBrand || null)
        emit('update:series', found.series || null)
        emit('change', found)
      }
      return
    }
  }
  if (props.modelName) {
    const found = currentBrandModels.value.find(
      (m) =>
        m.modelName.toLowerCase().replaceAll(/\s+/g, '') ===
        props.modelName?.toLowerCase().replaceAll(/\s+/g, ''),
    )
    if (found) {
      const changed = selectedModel.value?.modelId !== found.modelId
      selectedModel.value = found
      emit('update:modelValue', found.modelId)
      if (changed) {
        emit('update:subBrand', found.subBrand || null)
        emit('update:series', found.series || null)
        emit('change', found)
      }
      return
    }
  }
}

// 切换品牌
function handleSelectBrand(brandCode: string) {
  if (props.disabled) return
  if (selectedBrand.value === brandCode) return

  selectedBrand.value = brandCode
  selectedSeries.value = 'ALL'
  searchQuery.value = ''
  selectedModel.value = null
  isDropdownOpen.value = false

  emit('update:brand', brandCode)
  emit('update:subBrand', null)
  emit('update:series', null)
  emit('update:modelName', null)
  emit('update:modelValue', '')
  emit('change', null)

  loadBrandModels(brandCode)
}

// 切换系列
function handleSelectSeries(seriesName: string) {
  if (props.disabled) return
  selectedSeries.value = seriesName
  searchQuery.value = ''
}

// 下拉面板开发展开/收起
function toggleDropdown() {
  if (props.disabled) return
  isDropdownOpen.value = !isDropdownOpen.value
}

// 选中某个具体机型
function handleSelectModel(model: PhoneModelVO) {
  if (props.disabled) return
  selectedModel.value = model
  isDropdownOpen.value = false
  searchQuery.value = ''

  emit('update:modelValue', model.modelId)
  emit('update:brand', model.brand)
  emit('update:subBrand', model.subBrand || null)
  emit('update:series', model.series || null)
  emit('update:modelName', model.modelName)
  emit('change', model)
}

// 清除当前机型
function handleClearModel() {
  if (props.disabled) return
  selectedModel.value = null
  isDropdownOpen.value = false
  searchQuery.value = ''
  emit('update:modelValue', '')
  emit('update:modelName', null)
  emit('change', null)
}

// 点击外部关闭下拉框
function handleClickOutside(event: PointerEvent) {
  if (!isDropdownOpen.value) return
  const target = event.target as Node | null
  if (pickerContainerRef.value && target && !pickerContainerRef.value.contains(target)) {
    isDropdownOpen.value = false
  }
}

// 按 Esc 键关闭下拉框
function handleKeyDown(event: KeyboardEvent) {
  if (event.key === 'Escape' && isDropdownOpen.value) {
    isDropdownOpen.value = false
  }
}

// 下拉展开时自动聚焦搜索输入框
watch(isDropdownOpen, (open) => {
  if (open) {
    nextTick(() => {
      searchInputRef.value?.focus()
    })
  }
})

// 监听外层传入变化
watch(
  () => props.brand,
  (newBrand) => {
    if (newBrand && newBrand !== selectedBrand.value) {
      selectedBrand.value = newBrand
      loadBrandModels(newBrand)
    }
  },
)

watch(
  () => props.modelValue,
  (newVal) => {
    if (!newVal) {
      selectedModel.value = null
    } else if (!selectedModel.value || selectedModel.value.modelId !== newVal) {
      syncSelectedModelWithCache()
    }
  },
)

async function loadDynamicBrands() {
  try {
    const policies: BrandPolicyVO[] = await listPublicBrands()
    const active = policies.filter((p) => p.status !== 'DISABLED' && p.brand?.trim())
    if (active.length === 0) return
    const defaultOrder = new Map(DEFAULT_BRANDS.map((b, idx) => [b.code, idx]))
    const mapped: BrandConfig[] = active.map((p) => {
      const code = p.brand.trim().toLowerCase()
      const def = DEFAULT_BRANDS.find((d) => d.code === code)
      const brandNameRaw = p.brand.trim()
      const brandCnRaw = (p.brandCn || '').trim()
      const name =
        brandCnRaw && brandCnRaw.toLowerCase() !== brandNameRaw.toLowerCase()
          ? `${brandCnRaw} ${brandNameRaw}`
          : def?.name || brandCnRaw || brandNameRaw
      const subText =
        Array.isArray(p.subBrands) && p.subBrands.length > 0
          ? `含 ${p.subBrands.join(' / ')}`
          : def?.subText || '官方支持品牌系列'
      return { code, name, subText }
    })
    mapped.sort((a, b) => {
      const ia = defaultOrder.get(a.code) ?? 999
      const ib = defaultOrder.get(b.code) ?? 999
      if (ia !== ib) return ia - ib
      return a.name.localeCompare(b.name)
    })
    brands.value = mapped
    if (!mapped.some((b) => b.code === selectedBrand.value) && mapped[0]) {
      handleSelectBrand(mapped[0].code)
    }
  } catch {
    // 保持默认品牌列表兜底
  }
}

onMounted(() => {
  brandCache.clear()
  loadDynamicBrands()
  loadBrandModels(selectedBrand.value)
  window.addEventListener('pointerdown', handleClickOutside)
  window.addEventListener('keydown', handleKeyDown)
})

onUnmounted(() => {
  window.removeEventListener('pointerdown', handleClickOutside)
  window.removeEventListener('keydown', handleKeyDown)
})
</script>

<template>
  <div ref="pickerContainerRef" class="phone-model-picker" :class="{ 'is-disabled': disabled }">
    <!-- 1. 历史非标准机型警示（编辑态） -->
    <div
      v-if="initialCustomText && (!selectedModel || selectedModel.modelName !== initialCustomText)"
      class="legacy-nonstandard-alert"
      role="alert"
    >
      <span class="alert-icon">⚠</span>
      <div class="alert-content">
        <span class="alert-title">当前为历史非标准机型：{{ initialCustomText }}</span>
        <span class="alert-tip">
          为确保三包核验与备件估价的准确性，请在下方官方机型库中重新选择标准机型。
        </span>
      </div>
    </div>

    <!-- 2. 品牌选择卡片群（主品牌 + 涵盖子品牌提示） -->
    <div class="picker-section">
      <div class="section-label">
        <span class="num-badge">1</span>
        <span>选择所属品牌</span>
        <span class="label-sub">（覆盖 {{ brands.length }} 大主流品牌及所属子品牌）</span>
      </div>
      <div class="brand-grid">
        <button
          v-for="b in brands"
          :key="b.code"
          type="button"
          class="brand-card"
          :class="{ 'is-active': selectedBrand === b.code }"
          :disabled="disabled"
          @click="handleSelectBrand(b.code)"
        >
          <div class="brand-name">{{ b.name }}</div>
          <div class="brand-sub">{{ b.subText }}</div>
        </button>
      </div>
    </div>

    <!-- 3. 系列联动选择标签 -->
    <div v-if="availableSeries.length > 1" class="picker-section">
      <div class="section-label">
        <span class="num-badge">2</span>
        <span>联动产品系列</span>
        <span class="label-sub">（快捷定位机型）</span>
      </div>
      <div class="series-chip-group">
        <button
          v-for="s in availableSeries"
          :key="s"
          type="button"
          class="series-chip"
          :class="{ 'is-active': selectedSeries === s }"
          :disabled="disabled"
          @click="handleSelectSeries(s)"
        >
          {{ s === 'ALL' ? '全部系列' : s }}
        </button>
      </div>
    </div>

    <!-- 4. 机型精准选择与下拉搜索（禁止自由手填） -->
    <div class="picker-section">
      <div class="section-label">
        <span class="num-badge">3</span>
        <span>选择标准机型</span>
        <span class="label-sub">（发售时间倒序，支持输入别名过滤）</span>
        <span v-if="loadingModels" class="loading-tag">加载中…</span>
      </div>

      <!-- A. 已选中机型：展示标准卡片，可点击更换 -->
      <div v-if="selectedModel" class="selected-model-card">
        <div class="model-badge-col">
          <div class="model-hero-name">{{ selectedModel.modelName }}</div>
          <div class="model-meta-row">
            <span v-if="selectedModel.subBrand" class="meta-tag subbrand-tag">
              {{ selectedModel.subBrand }}
            </span>
            <span v-if="selectedModel.series" class="meta-tag series-tag">
              {{ selectedModel.series }}
            </span>
            <span v-if="selectedModel.releaseDate" class="meta-tag date-tag">
              发售：{{ selectedModel.releaseDate }}
            </span>
            <span v-if="selectedModel.launchPrice" class="meta-tag price-tag">
              指导价：¥{{ selectedModel.launchPrice }}
            </span>
            <span
              class="meta-tag os-tag"
              :class="selectedModel.osSupported !== false ? 'os-supported' : 'os-ended'"
            >
              {{ selectedModel.osSupported !== false ? '系统支持中' : '大版本已停更' }}
            </span>
          </div>
        </div>
        <div class="model-actions">
          <button
            type="button"
            class="change-model-btn"
            :disabled="disabled"
            @click="toggleDropdown"
          >
            {{ isDropdownOpen ? '收起' : '更换机型' }}
          </button>
          <button
            type="button"
            class="clear-model-btn"
            :disabled="disabled"
            title="清除当前机型"
            @click="handleClearModel"
          >
            ✕
          </button>
        </div>
      </div>

      <!-- B. 未选中机型：下拉选择触发入口 -->
      <div
        v-else
        class="model-dropdown-trigger"
        :class="{ 'is-open': isDropdownOpen }"
        role="button"
        tabindex="0"
        aria-haspopup="listbox"
        :aria-expanded="isDropdownOpen"
        @click="toggleDropdown"
        @keydown.enter.prevent="toggleDropdown"
        @keydown.space.prevent="toggleDropdown"
      >
        <span class="trigger-placeholder">
          {{ isDropdownOpen ? '搜索或从列表中点击选择机型…' : `点击展开选择机型（当前收录 ${currentBrandModels.length} 款）` }}
        </span>
        <span class="trigger-arrow">{{ isDropdownOpen ? '▲' : '▼' }}</span>
      </div>

      <!-- C. 下拉选项列表容器（严格受控于 isDropdownOpen） -->
      <div v-if="isDropdownOpen" class="model-dropdown-panel" role="listbox">
        <div class="search-box-row">
          <input
            ref="searchInputRef"
            v-model="searchQuery"
            type="text"
            class="dropdown-search-input"
            placeholder="搜索型号名称、别名或系列（例如 16 Pro、Mate 70、K80）..."
            :disabled="disabled"
            autofocus
          />
          <button
            v-if="searchQuery"
            type="button"
            class="clear-search-btn"
            @click="searchQuery = ''"
          >
            清除
          </button>
        </div>

        <div class="models-scroll-list">
          <!-- 命中机型列表 -->
          <div
            v-for="m in filteredModels"
            :key="m.modelId"
            class="model-option-item"
            :class="{ 'is-selected': selectedModel?.modelId === m.modelId }"
            @click="handleSelectModel(m)"
          >
            <div class="opt-name-col">
              <div class="opt-model-name">{{ m.modelName }}</div>
              <div class="opt-sub-row">
                <span class="opt-sub-pill">{{ m.subBrand || m.brand }}</span>
                <span v-if="m.series" class="opt-series-pill">{{ m.series }}</span>
                <span v-if="m.releaseDate" class="opt-date">发布于 {{ m.releaseDate }}</span>
              </div>
            </div>
            <div class="opt-price-col">
              <span v-if="m.launchPrice" class="opt-launch-price">¥{{ m.launchPrice }}</span>
              <span class="opt-check-mark">{{ selectedModel?.modelId === m.modelId ? '✓' : '' }}</span>
            </div>
          </div>

          <!-- 无匹配时：严格拦截提示，不放开手动输入 -->
          <div v-if="filteredModels.length === 0" class="no-models-unsupported">
            <div class="unsupported-icon">⚠</div>
            <div class="unsupported-title">暂不支持该机型</div>
            <div class="unsupported-desc">
              系统当前仅支持已核验官方策略与备件价格的 363 款主流机型（除苹果外涵盖近三年发布设备）。
              不支持手动录入未收录机型，以防得出不可信的伪决策结论。
            </div>
          </div>
        </div>
      </div>

      <!-- 错误提示 -->
      <p v-if="error" class="picker-error-msg" role="alert">
        {{ error }}
      </p>
    </div>
  </div>
</template>

<style scoped>
.phone-model-picker {
  display: flex;
  flex-direction: column;
  gap: var(--sp-4, 16px);
}

.is-disabled {
  opacity: 0.65;
  pointer-events: none;
}

/* 历史非标机型预警 */
.legacy-nonstandard-alert {
  display: flex;
  align-items: flex-start;
  gap: var(--sp-3, 12px);
  padding: var(--sp-3, 12px) var(--sp-4, 16px);
  background: var(--c-warning-soft, #faf0dc);
  border: 1px solid var(--c-warning, #b7861f);
  border-radius: var(--r-md, 11px);
  color: var(--c-warning-ink, #7a5a18);
  font-size: var(--t-ui, 13px);
  line-height: var(--l-ui, 1.62);
}

.alert-icon {
  font-size: 16px;
  line-height: 1.2;
}

.alert-content {
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.alert-title {
  font-weight: 700;
}

.alert-tip {
  font-size: var(--t-sm, 12px);
  color: var(--c-ink-2, #4e4a42);
}

/* 小节标题 */
.picker-section {
  display: flex;
  flex-direction: column;
  gap: var(--sp-2, 8px);
}

.section-label {
  display: flex;
  align-items: center;
  gap: var(--sp-2, 8px);
  font-size: var(--t-ui, 13px);
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
}

.num-badge {
  display: inline-grid;
  place-items: center;
  width: 18px;
  height: 18px;
  border-radius: var(--r-pill, 999px);
  background: var(--c-primary, #b4512a);
  color: #ffffff;
  font-size: 11px;
  font-weight: 700;
}

.label-sub {
  font-size: var(--t-sm, 12px);
  font-weight: 400;
  color: var(--c-ink-3, #8a8377);
}

.loading-tag {
  margin-left: auto;
  font-size: var(--t-sm, 12px);
  color: var(--c-accent, #d98052);
}

/* 品牌选择卡片网格 */
.brand-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: var(--sp-2, 8px);
}

.brand-card {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  justify-content: center;
  padding: 10px 14px;
  background: var(--c-surface, #ffffff);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-md, 11px);
  cursor: pointer;
  transition: all var(--e-fast, 120ms) var(--e-ease, cubic-bezier(0.2, 0, 0, 1));
  text-align: left;
}

.brand-card:hover {
  border-color: var(--c-accent, #d98052);
  background: var(--c-surface-2, #fcfaf6);
}

.brand-card.is-active {
  border-color: var(--c-primary, #b4512a);
  background: var(--c-primary-soft, #fbeee8);
  box-shadow: 0 0 0 2px var(--c-primary-ring, rgba(180, 81, 42, 0.18));
}

.brand-name {
  font-size: var(--t-ui, 13px);
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
}

.brand-card.is-active .brand-name {
  color: var(--c-primary, #b4512a);
}

.brand-sub {
  font-size: 11px;
  color: var(--c-ink-3, #8a8377);
  margin-top: 2px;
}

/* 系列 Chip 群 */
.series-chip-group {
  display: flex;
  flex-wrap: wrap;
  gap: var(--sp-2, 8px);
}

.series-chip {
  padding: 4px 12px;
  background: var(--c-sunken, #efe9de);
  border: 1px solid transparent;
  border-radius: var(--r-pill, 999px);
  font-size: var(--t-sm, 12px);
  color: var(--c-ink-2, #4e4a42);
  cursor: pointer;
  transition: all var(--e-fast, 120ms) ease;
}

.series-chip:hover {
  background: var(--c-line, #e5dfd3);
  color: var(--c-ink, #1b1a16);
}

.series-chip.is-active {
  background: var(--c-primary, #b4512a);
  color: #ffffff;
  font-weight: 700;
}

/* 已选机型卡片 */
.selected-model-card {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: var(--sp-3, 12px) var(--sp-4, 16px);
  background: var(--c-surface, #ffffff);
  border: 1px solid var(--c-line-2, #d3cbbb);
  border-left: 4px solid var(--c-primary, #b4512a);
  border-radius: var(--r-md, 11px);
  gap: var(--sp-3, 12px);
}

.model-badge-col {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.model-hero-name {
  font-size: 15px;
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
}

.model-meta-row {
  display: flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 6px;
}

.meta-tag {
  font-size: 11px;
  padding: 2px 7px;
  border-radius: var(--r-xs, 4px);
  line-height: 1.4;
  font-variant-numeric: tabular-nums;
}

.subbrand-tag {
  background: var(--c-primary-soft, #fbeee8);
  color: var(--c-primary, #b4512a);
  font-weight: 700;
}

.series-tag {
  background: var(--c-sunken, #efe9de);
  color: var(--c-ink-2, #4e4a42);
}

.date-tag,
.price-tag {
  background: var(--c-surface-2, #fcfaf6);
  border: 1px solid var(--c-line, #e5dfd3);
  color: var(--c-ink-2, #4e4a42);
}

.os-tag.os-supported {
  background: var(--c-success-soft, #eaf3ee);
  color: var(--c-success-ink, #2f6249);
}

.os-tag.os-ended {
  background: var(--c-danger-soft, #f8ecea);
  color: var(--c-danger-ink, #8c3a33);
}

.model-actions {
  display: flex;
  align-items: center;
  gap: var(--sp-2, 8px);
}

.change-model-btn {
  padding: 5px 12px;
  background: var(--c-surface-2, #fcfaf6);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-sm, 7px);
  font-size: var(--t-sm, 12px);
  color: var(--c-ink-2, #4e4a42);
  cursor: pointer;
  transition: all var(--e-fast, 120ms);
}

.change-model-btn:hover {
  background: var(--c-primary-soft, #fbeee8);
  border-color: var(--c-primary, #b4512a);
  color: var(--c-primary, #b4512a);
}

.clear-model-btn {
  width: 26px;
  height: 26px;
  display: grid;
  place-items: center;
  background: transparent;
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-sm, 7px);
  color: var(--c-ink-3, #8a8377);
  cursor: pointer;
}

.clear-model-btn:hover {
  background: var(--c-danger-soft, #f8ecea);
  color: var(--c-danger, #a8433b);
  border-color: var(--c-danger, #a8433b);
}

/* 下拉未选触发框 */
.model-dropdown-trigger {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 14px;
  background: var(--c-surface, #ffffff);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-md, 11px);
  cursor: pointer;
  transition: border-color var(--e-fast, 120ms);
}

.model-dropdown-trigger:hover {
  border-color: var(--c-accent, #d98052);
}

.trigger-placeholder {
  font-size: var(--t-ui, 13px);
  color: var(--c-ink-3, #8a8377);
}

.trigger-arrow {
  font-size: 11px;
  color: var(--c-ink-3, #8a8377);
}

/* 下拉选项面板 */
.model-dropdown-panel {
  display: flex;
  flex-direction: column;
  background: var(--c-surface, #ffffff);
  border: 1px solid var(--c-line, #e5dfd3);
  border-radius: var(--r-md, 11px);
  box-shadow: var(--c-shadow-2);
  overflow: hidden;
  max-height: 380px;
}

.search-box-row {
  display: flex;
  align-items: center;
  gap: var(--sp-2, 8px);
  padding: 10px 14px;
  background: var(--c-surface-2, #fcfaf6);
  border-bottom: 1px solid var(--c-line, #e5dfd3);
}

.dropdown-search-input {
  flex: 1;
  border: 1px solid var(--c-line, #e5dfd3);
  background: #ffffff;
  border-radius: var(--r-sm, 7px);
  padding: 6px 10px;
  font-size: var(--t-ui, 13px);
  color: var(--c-ink, #1b1a16);
  outline: none;
}

.dropdown-search-input:focus {
  border-color: var(--c-primary, #b4512a);
  box-shadow: 0 0 0 2px var(--c-primary-ring, rgba(180, 81, 42, 0.18));
}

.clear-search-btn {
  padding: 4px 8px;
  background: transparent;
  border: none;
  font-size: 11px;
  color: var(--c-ink-3, #8a8377);
  cursor: pointer;
}

.clear-search-btn:hover {
  color: var(--c-ink, #1b1a16);
}

.models-scroll-list {
  flex: 1;
  overflow-y: auto;
  padding: 6px 0;
}

.model-option-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 9px 14px;
  cursor: pointer;
  transition: background var(--e-fast, 120ms);
  border-bottom: 1px solid rgba(229, 223, 211, 0.4);
}

.model-option-item:hover {
  background: var(--c-surface-2, #fcfaf6);
}

.model-option-item.is-selected {
  background: var(--c-primary-soft, #fbeee8);
}

.opt-name-col {
  display: flex;
  flex-direction: column;
  gap: 3px;
}

.opt-model-name {
  font-size: var(--t-ui, 13px);
  font-weight: 600;
  color: var(--c-ink, #1b1a16);
}

.model-option-item.is-selected .opt-model-name {
  color: var(--c-primary, #b4512a);
}

.opt-sub-row {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 11px;
}

.opt-sub-pill {
  padding: 1px 5px;
  border-radius: var(--r-xs, 4px);
  background: var(--c-sunken, #efe9de);
  color: var(--c-ink-2, #4e4a42);
}

.opt-series-pill {
  padding: 1px 5px;
  border-radius: var(--r-xs, 4px);
  background: rgba(180, 81, 42, 0.08);
  color: var(--c-primary, #b4512a);
}

.opt-date {
  color: var(--c-ink-3, #8a8377);
  font-variant-numeric: tabular-nums;
}

.opt-price-col {
  display: flex;
  align-items: center;
  gap: 8px;
}

.opt-launch-price {
  font-size: var(--t-sm, 12px);
  font-weight: 600;
  color: var(--c-ink-2, #4e4a42);
  font-variant-numeric: tabular-nums;
}

.opt-check-mark {
  font-size: 14px;
  font-weight: 700;
  color: var(--c-primary, #b4512a);
  width: 14px;
}

/* 不支持机型提示态 */
.no-models-unsupported {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: var(--sp-6, 24px) var(--sp-4, 16px);
  text-align: center;
  gap: var(--sp-2, 8px);
}

.unsupported-icon {
  font-size: 24px;
  color: var(--c-warning, #b7861f);
}

.unsupported-title {
  font-size: var(--t-title, 14px);
  font-weight: 700;
  color: var(--c-ink, #1b1a16);
}

.unsupported-desc {
  max-width: 420px;
  font-size: var(--t-sm, 12px);
  color: var(--c-ink-3, #8a8377);
  line-height: var(--l-body, 1.72);
}

.picker-error-msg {
  font-size: var(--t-sm, 12px);
  color: var(--c-danger, #a8433b);
  margin-top: 2px;
}

@media (max-width: 640px) {
  .brand-grid {
    grid-template-columns: repeat(2, 1fr);
  }
}
</style>
