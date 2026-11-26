<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import AppLayout from '@/components/AppLayout.vue'
import AppButton from '@/components/base/AppButton.vue'
import AppInput from '@/components/base/AppInput.vue'
import AppSelect from '@/components/base/AppSelect.vue'
import AppField from '@/components/base/AppField.vue'
import AppSkeleton from '@/components/base/AppSkeleton.vue'
import {
  listDecisionConfigs,
  resetDecisionConfigs,
  updateDecisionConfig,
} from '@/api/admin'
import type { DecisionConfigItem } from '@/api/types'
import { useToast } from '@/composables/useToast'

const toast = useToast()

const loading = ref(true)
const savingKey = ref<string | null>(null)
const resetting = ref(false)

const thresholds = reactive({
  strong_recommend_ratio: 0.50,
  consider_ratio: 0.35,
  exceed_damaged_resale: true,
})

const weights = reactive<Record<string, number>>({
  motherboard: 0.45,
  whole: 0.40,
  screen: 0.28,
  camera: 0.15,
  charging_port: 0.10,
  sensor: 0.10,
  back_glass: 0.08,
  housing: 0.08,
  battery: 0.06,
  speaker: 0.05,
  liquid_bonus: 0.25,
  min_salvage_ratio: 0.12,
})

interface CurveRow {
  max_months: number
  factor: number
}

const defaultCurve = ref<CurveRow[]>([])
const brandCurves = ref<Record<string, CurveRow[]>>({})
const selectedCurveScope = ref('default')

const WEIGHT_LABELS: Array<{ key: string; label: string }> = [
  { key: 'motherboard', label: '主板故障折减权重' },
  { key: 'screen', label: '屏幕损坏折减权重' },
  { key: 'back_glass', label: '后盖破损折减权重' },
  { key: 'battery', label: '电池老化折减权重' },
  { key: 'camera', label: '摄像头故障折减权重' },
  { key: 'charging_port', label: '充电口故障折减权重' },
  { key: 'speaker', label: '扬声器/听筒权重' },
  { key: 'housing', label: '中框结构权重' },
  { key: 'sensor', label: '传感器权重' },
  { key: 'whole', label: '整机综合故障权重' },
  { key: 'liquid_bonus', label: '进水/进液额外扣减' },
  { key: 'min_salvage_ratio', label: '废机回收保底残值比例' },
]

function applyConfigList(items: DecisionConfigItem[]) {
  for (const item of items) {
    const val = item.configValue || {}
    if (item.configKey === 'replacement_thresholds') {
      thresholds.strong_recommend_ratio = Number(val.strong_recommend_ratio ?? 0.50)
      thresholds.consider_ratio = Number(val.consider_ratio ?? 0.35)
      thresholds.exceed_damaged_resale = val.exceed_damaged_resale !== false
    } else if (item.configKey === 'damage_deduction_weights') {
      for (const w of WEIGHT_LABELS) {
        if (val[w.key] !== undefined) {
          weights[w.key] = Number(val[w.key])
        }
      }
    } else if (item.configKey === 'brand_depreciation_curves') {
      const def = Array.isArray(val.default) ? (val.default as CurveRow[]) : []
      defaultCurve.value = def.map((r) => ({ max_months: Number(r.max_months), factor: Number(r.factor) }))
      const bMap: Record<string, CurveRow[]> = {}
      if (val.brands && typeof val.brands === 'object') {
        for (const [bk, bv] of Object.entries(val.brands as Record<string, unknown>)) {
          if (Array.isArray(bv)) {
            bMap[bk] = (bv as CurveRow[]).map((r) => ({
              max_months: Number(r.max_months),
              factor: Number(r.factor),
            }))
          }
        }
      }
      brandCurves.value = bMap
    }
  }
}

async function fetchConfigs() {
  loading.value = true
  try {
    const list = await listDecisionConfigs()
    applyConfigList(list)
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '加载配置失败')
  } finally {
    loading.value = false
  }
}

function validateRatio(v: number, label: string): boolean {
  if (Number.isNaN(v) || v < 0 || v > 1) {
    toast.error(`${label} 必须在 0 到 1 之间`)
    return false
  }
  return true
}

async function saveThresholds() {
  if (!validateRatio(thresholds.strong_recommend_ratio, '强烈换新阈值')) return
  if (!validateRatio(thresholds.consider_ratio, '考虑换新阈值')) return
  if (thresholds.consider_ratio > thresholds.strong_recommend_ratio) {
    toast.error('考虑换新阈值不能大于强烈推荐换新阈值')
    return
  }
  savingKey.value = 'replacement_thresholds'
  try {
    await updateDecisionConfig('replacement_thresholds', { ...thresholds })
    toast.success('换新推荐阈值已保存并即时热生效')
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '保存失败')
  } finally {
    savingKey.value = null
  }
}

async function saveWeights() {
  for (const w of WEIGHT_LABELS) {
    if (!validateRatio(weights[w.key] ?? 0, w.label)) return
  }
  savingKey.value = 'damage_deduction_weights'
  try {
    await updateDecisionConfig('damage_deduction_weights', { ...weights })
    toast.success('物损残值折减权重已保存并即时热生效')
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '保存失败')
  } finally {
    savingKey.value = null
  }
}

function getActiveCurveRows(): CurveRow[] {
  if (selectedCurveScope.value === 'default') {
    return defaultCurve.value
  }
  let rows = brandCurves.value[selectedCurveScope.value]
  if (!rows) {
    rows = defaultCurve.value.map((r) => ({ ...r }))
    brandCurves.value[selectedCurveScope.value] = rows
  }
  return rows
}

async function saveCurves() {
  for (const row of defaultCurve.value) {
    if (row.max_months <= 0 || row.factor <= 0 || row.factor > 1) {
      toast.error('默认折旧档位月数必须 > 0 且系数在 (0, 1] 之间')
      return
    }
  }
  for (const [b, list] of Object.entries(brandCurves.value)) {
    for (const row of list) {
      if (row.max_months <= 0 || row.factor <= 0 || row.factor > 1) {
        toast.error(`品牌 [${b}] 折旧系数必须在 (0, 1] 之间`)
        return
      }
    }
  }
  savingKey.value = 'brand_depreciation_curves'
  try {
    await updateDecisionConfig('brand_depreciation_curves', {
      default: defaultCurve.value,
      brands: brandCurves.value,
    })
    toast.success('品牌机龄折旧率曲线已保存并即时热生效')
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '保存失败')
  } finally {
    savingKey.value = null
  }
}

async function handleResetAll() {
  resetting.value = true
  try {
    const list = await resetDecisionConfigs()
    applyConfigList(list)
    toast.success('已恢复全部决策与折旧默认参数')
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '重置失败')
  } finally {
    resetting.value = false
  }
}

onMounted(fetchConfigs)
</script>

<template>
  <AppLayout>
    <div class="admin-page">
      <header class="admin-header">
        <div>
          <h1 class="admin-title">决策与折旧参数配置</h1>
          <p class="admin-subtitle">动态配置换新推荐触发比例、物损残值扣减权重与品牌机龄折旧率曲线，保存后即时驱动用户端决策。</p>
        </div>
        <div class="admin-actions">
          <AppButton variant="secondary" :loading="resetting" @click="handleResetAll">恢复默认值</AppButton>
        </div>
      </header>

      <div v-if="loading" class="admin-card">
        <AppSkeleton variant="block" :count="3" />
      </div>

      <template v-else>
        <!-- 1. 换新推荐触发阈值 -->
        <section class="admin-card">
          <div class="cfg-head">
            <div>
              <h2 class="cfg-title">一、换新推荐触发阈值 (`replacement_thresholds`)</h2>
              <p class="cfg-desc">仅三级自费维修场景触发，比例须位于 0–1 之间（例如 0.50 代表 50%）。</p>
            </div>
            <AppButton variant="primary" :loading="savingKey === 'replacement_thresholds'" @click="saveThresholds">
              保存阈值
            </AppButton>
          </div>
          <div class="admin-form-grid">
            <AppField for-id="cfg-strong-ratio" label="强烈建议换新阈值 (占完好基线残值比例)">
              <AppInput
                id="cfg-strong-ratio"
                :model-value="String(thresholds.strong_recommend_ratio)"
                type="number"
                @update:model-value="thresholds.strong_recommend_ratio = Number($event)"
              />
            </AppField>
            <AppField for-id="cfg-consider-ratio" label="性价比偏低考虑换新阈值">
              <AppInput
                id="cfg-consider-ratio"
                :model-value="String(thresholds.consider_ratio)"
                type="number"
                @update:model-value="thresholds.consider_ratio = Number($event)"
              />
            </AppField>
            <div class="admin-form-full">
              <label class="switch-pill">
                <input v-model="thresholds.exceed_damaged_resale" type="checkbox" />
                <span>当「预修官方估价 > 物损折减后当前残值」时同步触发强烈建议换新</span>
              </label>
            </div>
          </div>
        </section>

        <!-- 2. 物损残值折减权重 -->
        <section class="admin-card">
          <div class="cfg-head">
            <div>
              <h2 class="cfg-title">二、物损残值折减权重与废机保底 (`damage_deduction_weights`)</h2>
              <p class="cfg-desc">所有比例均在 0–1 之间；保底残值比例保证多故障叠加不出现负数或过低残值。</p>
            </div>
            <AppButton variant="primary" :loading="savingKey === 'damage_deduction_weights'" @click="saveWeights">
              保存权重
            </AppButton>
          </div>
          <div class="weights-grid">
            <AppField v-for="w in WEIGHT_LABELS" :key="w.key" :for-id="`weight-${w.key}`" :label="w.label">
              <AppInput
                :id="`weight-${w.key}`"
                :model-value="String(weights[w.key] ?? 0)"
                type="number"
                @update:model-value="weights[w.key] = Number($event)"
              />
            </AppField>
          </div>
        </section>

        <!-- 3. 品牌机龄折旧率曲线 -->
        <section class="admin-card">
          <div class="cfg-head">
            <div>
              <h2 class="cfg-title">三、品牌机龄折旧率曲线 (`brand_depreciation_curves`)</h2>
              <p class="cfg-desc">按最大机龄月数对应剩余残值系数（如 12 个月系数 0.68）。</p>
            </div>
            <div class="admin-actions">
              <AppSelect
                v-model="selectedCurveScope"
                :options="[
                  { label: '全局默认曲线 (default)', value: 'default' },
                  { label: '苹果定制 (apple)', value: 'apple' },
                  { label: '华为定制 (huawei)', value: 'huawei' },
                  { label: '小米定制 (xiaomi)', value: 'xiaomi' },
                  { label: 'OPPO 定制 (oppo)', value: 'oppo' },
                  { label: 'vivo 定制 (vivo)', value: 'vivo' },
                  { label: '荣耀定制 (honor)', value: 'honor' },
                ]"
              />
              <AppButton variant="primary" :loading="savingKey === 'brand_depreciation_curves'" @click="saveCurves">
                保存曲线
              </AppButton>
            </div>
          </div>

          <div class="admin-table-wrap">
            <table class="admin-table">
              <thead>
                <tr>
                  <th>档位序号</th>
                  <th>机龄上限 (月)</th>
                  <th>完好残值保留系数 (0–1)</th>
                  <th>可视比例条</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="(row, idx) in getActiveCurveRows()" :key="idx">
                  <td class="tnum">#{{ idx + 1 }}</td>
                  <td>
                    <AppInput
                      :model-value="String(row.max_months)"
                      type="number"
                      @update:model-value="row.max_months = Number($event)"
                    />
                  </td>
                  <td>
                    <AppInput
                      :model-value="String(row.factor)"
                      type="number"
                      @update:model-value="row.factor = Number($event)"
                    />
                  </td>
                  <td style="width: 220px">
                    <div class="curve-bar-wrap">
                      <div class="curve-bar" :style="{ width: `${Math.min(100, Math.max(0, row.factor * 100))}%` }" />
                    </div>
                    <span class="tnum curve-pct">{{ (row.factor * 100).toFixed(0) }}%</span>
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

.cfg-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 16px;
  flex-wrap: wrap;
}

.cfg-title {
  margin: 0 0 4px;
  font-size: 16px;
  font-weight: 700;
  color: var(--c-ink);
}

.cfg-desc {
  margin: 0;
  font-size: 12px;
  color: var(--c-ink-3);
}

.weights-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 14px;
}

.curve-bar-wrap {
  display: inline-block;
  width: 140px;
  height: 8px;
  border-radius: 999px;
  background: var(--c-sunken);
  overflow: hidden;
  vertical-align: middle;
  margin-right: 8px;
}

.curve-bar {
  height: 100%;
  background: var(--c-primary);
}

.curve-pct {
  font-size: 12px;
  color: var(--c-ink-2);
}

@media (max-width: 900px) {
  .weights-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
  }
}
</style>
