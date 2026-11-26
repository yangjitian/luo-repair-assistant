import { ref, computed } from 'vue'
import { listCategoryDicts } from '@/api/verify'
import type { CategoryVO } from '@/api/types'
import {
  CATEGORY_LABELS,
  CATEGORY_OPTIONS,
  isWhitelistedCategory,
  getCategoryLabel as resolveLabel,
} from '@/config/category'

// 全局单例缓存，避免不同组件挂载时重复发起网络请求
const cachedCategories = ref<CategoryVO[]>([])
const isLoaded = ref(false)
const loading = ref(false)
const error = ref<string | null>(null)

export function useCategoryDict() {
  /**
   * 异步从后端只读端点加载启用品类
   */
  async function loadCategories(force = false): Promise<void> {
    if (isLoaded.value && !force && cachedCategories.value.length > 0) {
      return
    }

    loading.value = true
    error.value = null

    try {
      const data = await listCategoryDicts()
      // 严格与 8 码白名单交叉校验，丢弃任何不在白名单内的未知非法品类
      const validItems = (data || []).filter((item) => isWhitelistedCategory(item.code))

      if (validItems.length > 0) {
        cachedCategories.value = validItems
      } else {
        // 若后端返回空或无合法条目，标记空态并以标准 8 码保底
        cachedCategories.value = CATEGORY_OPTIONS.map((opt) => ({
          code: opt.value,
          name: opt.label,
        }))
      }
      isLoaded.value = true
    } catch (err: unknown) {
      error.value = err instanceof Error ? err.message : '加载品类字典失败'
      // 失败降级，保证界面不白屏
      if (cachedCategories.value.length === 0) {
        cachedCategories.value = CATEGORY_OPTIONS.map((opt) => ({
          code: opt.value,
          name: opt.label,
        }))
      }
    } finally {
      loading.value = false
    }
  }

  /**
   * 下拉选择项列表
   */
  const categoryOptions = computed(() => {
    if (cachedCategories.value.length > 0) {
      return cachedCategories.value.map((c) => ({
        value: c.code,
        label: c.name,
      }))
    }
    return CATEGORY_OPTIONS
  })

  /**
   * 品类编码到名称的映射表
   */
  const categoryLabels = computed<Record<string, string>>(() => {
    const map: Record<string, string> = { ...CATEGORY_LABELS }
    for (const c of cachedCategories.value) {
      map[c.code] = c.name
    }
    return map
  })

  /**
   * 获取品类显示名（严格交叉校验白名单，未知编码降级）
   */
  function getLabel(code?: string | null): string {
    if (!code) return '—'
    const fromMap = categoryLabels.value[code.trim().toUpperCase()]
    if (fromMap) return fromMap
    return resolveLabel(code)
  }

  return {
    categories: cachedCategories,
    categoryOptions,
    categoryLabels,
    loading,
    error,
    isLoaded,
    loadCategories,
    getLabel,
  }
}
