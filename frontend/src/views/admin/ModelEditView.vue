<script setup lang="ts">
import { computed, onMounted, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import AppLayout from '@/components/AppLayout.vue'
import AppButton from '@/components/base/AppButton.vue'
import AppInput from '@/components/base/AppInput.vue'
import AppSelect from '@/components/base/AppSelect.vue'
import AppField from '@/components/base/AppField.vue'
import AppSkeleton from '@/components/base/AppSkeleton.vue'
import {
  createAdminModel,
  getAdminModelDetail,
  listAdminBrands,
  updateAdminModel,
} from '@/api/admin'
import type {
  AdminModelSavePayload,
  AdminPartPriceDTO,
  BrandPolicyVO,
} from '@/api/types'
import { useToast } from '@/composables/useToast'

const route = useRoute()
const router = useRouter()
const toast = useToast()

const editingModelId = computed(() => {
  const raw = route.params.modelId
  return typeof raw === 'string' && raw.length > 0 ? decodeURIComponent(raw) : null
})
const isEdit = computed(() => Boolean(editingModelId.value))

const loading = ref(false)
const saving = ref(false)
const brands = ref<BrandPolicyVO[]>([])
const aliasInput = ref('')

const form = reactive<AdminModelSavePayload>({
  modelId: '',
  brand: 'huawei',
  serviceBrand: 'huawei',
  subBrand: '',
  series: '',
  modelName: '',
  releaseDate: '',
  launchPrice: null,
  resaleValue: null,
  resaleValueRange: [],
  formFactor: 'bar',
  osSupported: true,
  tier: 'P1',
  verified: true,
  status: 'ACTIVE',
  sourceUrl: '',
  aliases: [],
  prices: [
    { partKey: 'screen', partCategory: '屏幕', partDetail: '屏幕总成', officialPrice: null, promoPrice: null, promoCondition: '', pricingMode: 'STANDARD', laborFee: 0, priceNote: '', status: '已核实' },
    { partKey: 'battery', partCategory: '电池', partDetail: '电池更换', officialPrice: null, promoPrice: null, promoCondition: '', pricingMode: 'STANDARD', laborFee: 0, priceNote: '', status: '已核实' },
    { partKey: 'back_glass', partCategory: '后盖', partDetail: '后盖组件', officialPrice: null, promoPrice: null, promoCondition: '', pricingMode: 'STANDARD', laborFee: 0, priceNote: '', status: '已核实' },
    { partKey: 'motherboard', partCategory: '主板', partDetail: '主板总成', officialPrice: null, promoPrice: null, promoCondition: '', pricingMode: 'STANDARD', laborFee: 0, priceNote: '', status: '已核实' },
  ],
  unmatchedQueueId: null,
})

const resaleMinStr = ref('')
const resaleMaxStr = ref('')

const brandOptions = computed(() =>
  brands.value.map((b) => ({ label: `${b.brandCn} (${b.brand})`, value: b.brand })),
)

function onBrandChange(val: string) {
  form.brand = val
  form.serviceBrand = val
  const found = brands.value.find((b) => b.brand === val)
  if (found) {
    form.subBrand = found.brandCn
    const laborMap = found.laborFeeByPart || {}
    for (const p of form.prices) {
      if (p.partKey in laborMap) {
        p.laborFee = Number(laborMap[p.partKey] ?? 0)
      }
    }
  }
}

function addAliasTag() {
  const clean = aliasInput.value.trim().toLowerCase()
  if (!clean) return
  if (!form.aliases.includes(clean)) {
    form.aliases.push(clean)
  }
  aliasInput.value = ''
}

function removeAliasTag(idx: number) {
  form.aliases.splice(idx, 1)
}

function addPriceRow(partKey = 'motherboard', pricingMode: 'STANDARD' | 'BY_VARIANT' | 'OTHER_DAMAGE' = 'BY_VARIANT') {
  const catMap: Record<string, string> = {
    screen: '屏幕',
    battery: '电池',
    back_glass: '后盖',
    motherboard: '主板',
    other_damage: '整机/其他',
  }
  form.prices.push({
    partKey,
    partCategory: catMap[partKey] || '整机/其他',
    partDetail: partKey === 'motherboard' ? '主板分档报价' : '整机其他损坏维修',
    officialPrice: null,
    promoPrice: null,
    promoCondition: '',
    variantLabel: pricingMode === 'BY_VARIANT' ? '256GB' : '',
    pricingMode,
    laborFee: 0,
    priceNote: '',
    status: '已核实',
  })
}

function removePriceRow(idx: number) {
  form.prices.splice(idx, 1)
}

function parseNullableNum(val: string): number | null {
  if (!val || !val.trim()) return null
  const num = Number(val)
  return Number.isNaN(num) ? null : num
}

async function loadInitial() {
  loading.value = true
  try {
    brands.value = await listAdminBrands()
    if (isEdit.value && editingModelId.value) {
      const detail = await getAdminModelDetail(editingModelId.value)
      Object.assign(form, {
        modelId: detail.modelId,
        brand: detail.brand,
        serviceBrand: detail.serviceBrand,
        subBrand: detail.subBrand || '',
        series: detail.series || '',
        modelName: detail.modelName,
        releaseDate: detail.releaseDate || '',
        launchPrice: detail.launchPrice,
        resaleValue: detail.resaleValue,
        resaleValueRange: detail.resaleValueRange || [],
        formFactor: detail.formFactor || 'bar',
        osSupported: detail.osSupported ?? true,
        tier: detail.tier || 'P1',
        verified: detail.verified ?? true,
        status: detail.status || 'ACTIVE',
        sourceUrl: detail.sourceUrl || '',
        aliases: [...(detail.aliases || [])],
        prices: detail.prices?.length ? detail.prices : form.prices,
      })
      if (detail.resaleValueRange?.length === 2) {
        resaleMinStr.value = String(detail.resaleValueRange[0] ?? '')
        resaleMaxStr.value = String(detail.resaleValueRange[1] ?? '')
      }
    } else {
      // 支持从「未命中机型队列」一键建档带参预填
      const qBrand = typeof route.query.brand === 'string' ? route.query.brand.trim().toLowerCase() : ''
      const qModel = typeof route.query.modelName === 'string' ? route.query.modelName.trim() : ''
      const qId = typeof route.query.queueId === 'string' ? Number(route.query.queueId) : null
      if (qBrand) {
        const matchedBrand = brands.value.find(
          (b) => b.brand === qBrand || b.brandCn.toLowerCase().includes(qBrand),
        )
        if (matchedBrand) onBrandChange(matchedBrand.brand)
      }
      if (qModel) {
        form.modelName = qModel
        form.aliases = [qModel.toLowerCase(), qModel.toLowerCase().replaceAll(/\s+/g, '')]
      }
      if (qId && !Number.isNaN(qId)) {
        form.unmatchedQueueId = qId
      }
    }
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '加载机型详情失败')
  } finally {
    loading.value = false
  }
}

async function handleSubmit() {
  if (!form.brand.trim() || !form.modelName.trim()) {
    toast.error('请填写品牌与标准型号名称')
    return
  }
  for (const p of form.prices) {
    if (p.promoPrice !== null && p.promoPrice !== undefined) {
      if (p.officialPrice === null || p.officialPrice === undefined || Number(p.promoPrice) >= Number(p.officialPrice)) {
        toast.error(`部件 [${p.partDetail || p.partKey}] 的优惠价必须严格小于官方正价`)
        return
      }
    }
  }

  const minVal = parseNullableNum(resaleMinStr.value)
  const maxVal = parseNullableNum(resaleMaxStr.value)
  const range = minVal !== null && maxVal !== null ? [minVal, maxVal] : []

  const cleanPrices: AdminPartPriceDTO[] = form.prices.map((p) => ({
    ...p,
    officialPrice: p.officialPrice === null || String(p.officialPrice) === '' ? null : Number(p.officialPrice),
    promoPrice: p.promoPrice === null || String(p.promoPrice) === '' ? null : Number(p.promoPrice),
    laborFee: p.laborFee === null || String(p.laborFee) === '' ? 0 : Number(p.laborFee),
    status: p.officialPrice === null || String(p.officialPrice) === '' ? '官方未列出' : (p.status || '已核实'),
  }))

  saving.value = true
  try {
    const payload: AdminModelSavePayload = {
      ...form,
      modelId: form.modelId?.trim() || null,
      releaseDate: form.releaseDate || null,
      resaleValueRange: range,
      prices: cleanPrices,
    }
    if (isEdit.value && editingModelId.value) {
      await updateAdminModel(editingModelId.value, payload)
      toast.success('机型档案与备件报价已保存，用户端缓存已刷新')
    } else {
      await createAdminModel(payload)
      toast.success('新建机型成功，用户端现已可直接命中该机型及别名')
    }
    router.push('/admin/models')
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '保存失败')
  } finally {
    saving.value = false
  }
}

onMounted(loadInitial)
</script>

<template>
  <AppLayout>
    <div class="admin-page">
      <header class="admin-header">
        <div>
          <h1 class="admin-title">{{ isEdit ? `编辑机型 · ${form.modelName}` : '新增手机机型（含备件报价）' }}</h1>
          <p class="admin-subtitle">
            {{ form.unmatchedQueueId ? `正关联未命中队列 #${form.unmatchedQueueId} 进行一键建档` : '未知价格请留空，严禁用 0 冒充未知金额。' }}
          </p>
        </div>
        <div class="admin-actions">
          <AppButton to="/admin/models" variant="secondary">← 返回列表</AppButton>
          <AppButton variant="primary" :loading="saving" @click="handleSubmit">保存并立即同步</AppButton>
        </div>
      </header>

      <div v-if="loading" class="admin-card">
        <AppSkeleton variant="block" :count="2" />
      </div>

      <template v-else>
        <!-- 基础信息区 -->
        <section class="admin-card">
          <h2 class="block-title">基础档案与残值基线</h2>
          <div class="admin-form-grid">
            <AppField for-id="m-brand" label="所属品牌" required>
              <AppSelect id="m-brand" :model-value="form.brand" :options="brandOptions" @update:model-value="onBrandChange" />
            </AppField>
            <AppField for-id="m-service-brand" label="归属服务主体品牌">
              <AppSelect id="m-service-brand" :model-value="form.serviceBrand || ''" :options="brandOptions" @update:model-value="form.serviceBrand = $event" />
            </AppField>

            <AppField for-id="m-series" label="系列名称">
              <AppInput id="m-series" :model-value="form.series || ''" placeholder="如 Mate / iPhone 16 / Find X" @update:model-value="form.series = $event" />
            </AppField>
            <AppField for-id="m-name" label="标准型号名称" required>
              <AppInput id="m-name" v-model="form.modelName" placeholder="如 HUAWEI Mate 70 Pro" />
            </AppField>

            <AppField for-id="m-id" label="机型唯一编码 (留空自动生成)">
              <AppInput id="m-id" :model-value="form.modelId || ''" :disabled="isEdit" placeholder="如 huawei_mate70pro" @update:model-value="form.modelId = $event" />
            </AppField>
            <AppField for-id="m-release" label="国内官方发布日">
              <AppInput id="m-release" :model-value="form.releaseDate || ''" type="date" @update:model-value="form.releaseDate = $event" />
            </AppField>

            <AppField for-id="m-factor" label="机身形态">
              <AppSelect
                id="m-factor"
                :model-value="form.formFactor || 'bar'"
                :options="[
                  { label: '直板机 (bar)', value: 'bar' },
                  { label: '折叠屏 (foldable)', value: 'foldable' },
                ]"
                @update:model-value="form.formFactor = $event as 'bar' | 'foldable'"
              />
            </AppField>
            <AppField for-id="m-tier" label="置信等级 (Tier)">
              <AppSelect
                id="m-tier"
                :model-value="form.tier || 'P1'"
                :options="[
                  { label: 'P0 · 核心旗舰', value: 'P0' },
                  { label: 'P1 · 常规机型', value: 'P1' },
                  { label: 'P2 · 长尾机型', value: 'P2' },
                ]"
                @update:model-value="form.tier = $event as 'P0' | 'P1' | 'P2'"
              />
            </AppField>

            <AppField for-id="m-launch-price" label="首发指导价 (元，选填)">
              <AppInput
                id="m-launch-price"
                :model-value="form.launchPrice ?? ''"
                type="number"
                placeholder="未知请留空"
                @update:model-value="form.launchPrice = parseNullableNum($event)"
              />
            </AppField>
            <AppField for-id="m-resale" label="二手参考残值 (元，选填)">
              <AppInput
                id="m-resale"
                :model-value="form.resaleValue ?? ''"
                type="number"
                placeholder="未知请留空"
                @update:model-value="form.resaleValue = parseNullableNum($event)"
              />
            </AppField>

            <AppField for-id="m-resale-min" label="残值区间下限 (元，选填)">
              <AppInput id="m-resale-min" v-model="resaleMinStr" type="number" placeholder="min" />
            </AppField>
            <AppField for-id="m-resale-max" label="残值区间上限 (元，选填)">
              <AppInput id="m-resale-max" v-model="resaleMaxStr" type="number" placeholder="max" />
            </AppField>

            <div class="admin-form-full toggles-row">
              <label class="switch-pill">
                <input v-model="form.osSupported" type="checkbox" />
                <span>大版本系统仍在官方维护</span>
              </label>
              <label class="switch-pill">
                <input v-model="form.verified" type="checkbox" />
                <span>已人工核实</span>
              </label>
              <label class="switch-pill">
                <input
                  :checked="form.status === 'ACTIVE'"
                  type="checkbox"
                  @change="form.status = ($event.target as HTMLInputElement).checked ? 'ACTIVE' : 'INACTIVE'"
                />
                <span>用户端上架可见</span>
              </label>
            </div>

            <div class="admin-form-full">
              <AppField for-id="m-alias-input" label="检索别名标签（支持小写简称如 16p、mate70pro，回车添加）">
                <div class="alias-row">
                  <AppInput id="m-alias-input" v-model="aliasInput" placeholder="输入别名后回车" @keyup.enter.prevent="addAliasTag" />
                  <AppButton variant="secondary" @click="addAliasTag">添加别名</AppButton>
                </div>
                <div class="chip-list" style="margin-top: 8px">
                  <span v-for="(a, idx) in form.aliases" :key="a" class="chip-tag tnum">
                    {{ a }}
                    <button type="button" class="chip-tag-remove" @click="removeAliasTag(idx)">×</button>
                  </span>
                </div>
              </AppField>
            </div>
          </div>
        </section>

        <!-- 备件报价区 -->
        <section class="admin-card">
          <div class="price-head">
            <div>
              <h2 class="block-title" style="margin-bottom: 2px">官方备件报价配置</h2>
              <p class="muted-hint">优惠价若填写必须严格小于官方正价；主板支持按存储版本分档（BY_VARIANT）。</p>
            </div>
            <div class="admin-actions">
              <AppButton variant="secondary" size="sm" @click="addPriceRow('motherboard', 'BY_VARIANT')">+ 主板分档报价</AppButton>
              <AppButton variant="secondary" size="sm" @click="addPriceRow('other_damage', 'OTHER_DAMAGE')">+ 其他损坏报价</AppButton>
            </div>
          </div>

          <div class="admin-table-wrap">
            <table class="admin-table">
              <thead>
                <tr>
                  <th>部件键</th>
                  <th>细项名称 / 版本分档</th>
                  <th>模式</th>
                  <th>官方正价 (元)</th>
                  <th>优惠价 (元)</th>
                  <th>人工费 (元)</th>
                  <th>优惠条件 / 备注</th>
                  <th>操作</th>
                </tr>
              </thead>
              <tbody>
                <tr v-for="(p, idx) in form.prices" :key="idx">
                  <td>
                    <AppSelect
                      v-model="p.partKey"
                      :options="[
                        { label: '屏幕 (screen)', value: 'screen' },
                        { label: '电池 (battery)', value: 'battery' },
                        { label: '后盖 (back_glass)', value: 'back_glass' },
                        { label: '主板 (motherboard)', value: 'motherboard' },
                        { label: '其他损坏 (other)', value: 'other_damage' },
                      ]"
                    />
                  </td>
                  <td>
                    <AppInput :model-value="p.partDetail || ''" placeholder="备件细项名称" @update:model-value="p.partDetail = $event" />
                    <AppInput
                      v-if="p.pricingMode === 'BY_VARIANT'"
                      :model-value="p.variantLabel || ''"
                      placeholder="版本如 256GB / 512GB"
                      style="margin-top: 6px"
                      @update:model-value="p.variantLabel = $event"
                    />
                  </td>
                  <td>
                    <AppSelect
                      :model-value="p.pricingMode || 'STANDARD'"
                      :options="[
                        { label: '标准单价', value: 'STANDARD' },
                        { label: '按版本分档', value: 'BY_VARIANT' },
                        { label: '整机其他损坏', value: 'OTHER_DAMAGE' },
                      ]"
                      @update:model-value="p.pricingMode = $event"
                    />
                  </td>
                  <td>
                    <AppInput
                      :model-value="p.officialPrice ?? ''"
                      type="number"
                      placeholder="未知留空"
                      @update:model-value="p.officialPrice = parseNullableNum($event)"
                    />
                  </td>
                  <td>
                    <AppInput
                      :model-value="p.promoPrice ?? ''"
                      type="number"
                      placeholder="选填 < 正价"
                      @update:model-value="p.promoPrice = parseNullableNum($event)"
                    />
                  </td>
                  <td>
                    <AppInput
                      :model-value="p.laborFee ?? 0"
                      type="number"
                      @update:model-value="p.laborFee = parseNullableNum($event) ?? 0"
                    />
                  </td>
                  <td>
                    <AppInput :model-value="p.promoCondition || ''" placeholder="优惠条件 / 备注" @update:model-value="p.promoCondition = $event" />
                  </td>
                  <td>
                    <button type="button" class="op-link op-link-danger" @click="removePriceRow(idx)">移除</button>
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

.block-title {
  margin: 0 0 14px;
  font-size: 16px;
  font-weight: 700;
  color: var(--c-ink);
}

.muted-hint {
  margin: 0;
  font-size: 12px;
  color: var(--c-ink-3);
}

.toggles-row {
  display: flex;
  gap: 20px;
  flex-wrap: wrap;
  padding: 6px 0;
}

.alias-row {
  display: flex;
  gap: 8px;
}

.alias-row > :first-child {
  flex: 1;
}

.price-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 12px;
  margin-bottom: 14px;
  flex-wrap: wrap;
}
</style>
