<script setup lang="ts">
import { onMounted, reactive, ref } from 'vue'
import AppLayout from '@/components/AppLayout.vue'
import AppButton from '@/components/base/AppButton.vue'
import AppInput from '@/components/base/AppInput.vue'
import AppSelect from '@/components/base/AppSelect.vue'
import AppBadge from '@/components/base/AppBadge.vue'
import AppDrawer from '@/components/base/AppDrawer.vue'
import AppField from '@/components/base/AppField.vue'
import AppSkeleton from '@/components/base/AppSkeleton.vue'
import AppState from '@/components/base/AppState.vue'
import {
  createAdminBrand,
  listAdminBrands,
  toggleAdminBrandStatus,
  updateAdminBrand,
} from '@/api/admin'
import type { AdminBrandSavePayload, BrandPolicyVO } from '@/api/types'
import { useToast } from '@/composables/useToast'

const toast = useToast()

const loading = ref(true)
const brands = ref<BrandPolicyVO[]>([])
const keyword = ref('')
const statusFilter = ref('ALL')

const drawerOpen = ref(false)
const activeTab = ref<'base' | 'care' | 'links'>('base')
const editingId = ref<number | null>(null)
const saving = ref(false)
const subBrandInput = ref('')

const form = reactive<AdminBrandSavePayload>({
  brand: '',
  brandCn: '',
  subBrands: [],
  baseWarrantyDays: 365,
  warrantyStartRule: 'INVOICE_FIRST',
  allowNoInvoice: true,
  noInvoiceRule: 'MANUFACTURE_DATE_PLUS_90_DAYS',
  laborIncluded: false,
  laborFeeByPart: { screen: 50, battery: 50, back_glass: 50, motherboard: 50 },
  careServiceRules: { screen_deductible: 0, care_deductible: 0, foldable_screen_deductible: 0, note: '' },
  warrantyQueryUrl: '',
  serviceCenterUrl: '',
  sparePartPriceUrl: '',
  officialSupportPhone: '',
  status: 'ACTIVE',
})

async function fetchBrands() {
  loading.value = true
  try {
    brands.value = await listAdminBrands(keyword.value, statusFilter.value)
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '加载品牌政策失败')
  } finally {
    loading.value = false
  }
}

function openCreateDrawer() {
  editingId.value = null
  activeTab.value = 'base'
  Object.assign(form, {
    brand: '',
    brandCn: '',
    subBrands: [],
    baseWarrantyDays: 365,
    warrantyStartRule: 'INVOICE_FIRST',
    allowNoInvoice: true,
    noInvoiceRule: 'MANUFACTURE_DATE_PLUS_90_DAYS',
    laborIncluded: false,
    laborFeeByPart: { screen: 50, battery: 50, back_glass: 50, motherboard: 50 },
    careServiceRules: { screen_deductible: 0, care_deductible: 0, foldable_screen_deductible: 0, note: '' },
    warrantyQueryUrl: '',
    serviceCenterUrl: '',
    sparePartPriceUrl: '',
    officialSupportPhone: '',
    status: 'ACTIVE',
  })
  subBrandInput.value = ''
  drawerOpen.value = true
}

function openEditDrawer(row: BrandPolicyVO) {
  editingId.value = row.id
  activeTab.value = 'base'
  Object.assign(form, {
    brand: row.brand,
    brandCn: row.brandCn,
    subBrands: [...(row.subBrands || [])],
    baseWarrantyDays: row.baseWarrantyDays ?? 365,
    warrantyStartRule: row.warrantyStartRule || 'INVOICE_FIRST',
    allowNoInvoice: row.allowNoInvoice ?? true,
    noInvoiceRule: row.noInvoiceRule || 'MANUFACTURE_DATE_PLUS_90_DAYS',
    laborIncluded: Boolean(row.laborIncluded),
    laborFeeByPart: {
      screen: Number(row.laborFeeByPart?.screen ?? 0),
      battery: Number(row.laborFeeByPart?.battery ?? 0),
      back_glass: Number(row.laborFeeByPart?.back_glass ?? 0),
      motherboard: Number(row.laborFeeByPart?.motherboard ?? 0),
    },
    careServiceRules: {
      screen_deductible: Number((row.careServiceRules?.screen_deductible as number) ?? 0),
      care_deductible: Number((row.careServiceRules?.care_deductible as number) ?? 0),
      foldable_screen_deductible: Number((row.careServiceRules?.foldable_screen_deductible as number) ?? 0),
      note: String(row.careServiceRules?.note ?? ''),
    },
    warrantyQueryUrl: row.warrantyQueryUrl || '',
    serviceCenterUrl: row.serviceCenterUrl || '',
    sparePartPriceUrl: row.sparePartPriceUrl || '',
    officialSupportPhone: row.officialSupportPhone || '',
    status: row.status || 'ACTIVE',
  })
  subBrandInput.value = ''
  drawerOpen.value = true
}

function addSubBrandTag() {
  const v = subBrandInput.value.trim()
  if (!v) return
  if (!form.subBrands.includes(v)) {
    form.subBrands.push(v)
  }
  subBrandInput.value = ''
}

function removeSubBrandTag(idx: number) {
  form.subBrands.splice(idx, 1)
}

function testOpenUrl(url?: string | null) {
  if (!url?.trim()) {
    toast.error('请先填写链接')
    return
  }
  const clean = url.trim()
  if (!/^https?:\/\//i.test(clean)) {
    toast.error('URL 必须以 http:// 或 https:// 开头')
    return
  }
  window.open(clean, '_blank', 'noopener,noreferrer')
}

async function handleSave() {
  if (!form.brand.trim() || !form.brandCn.trim()) {
    toast.error('品牌标识和中文名称不能为空')
    activeTab.value = 'base'
    return
  }
  const urls = [form.warrantyQueryUrl, form.serviceCenterUrl, form.sparePartPriceUrl]
  for (const u of urls) {
    if (u?.trim() && !/^https?:\/\//i.test(u.trim())) {
      toast.error('官方通道链接必须以 http:// 或 https:// 开头')
      activeTab.value = 'links'
      return
    }
  }
  saving.value = true
  try {
    const payload: AdminBrandSavePayload = {
      ...form,
      brand: form.brand.trim().toLowerCase(),
      brandCn: form.brandCn.trim(),
      warrantyQueryUrl: form.warrantyQueryUrl?.trim() || null,
      serviceCenterUrl: form.serviceCenterUrl?.trim() || null,
      sparePartPriceUrl: form.sparePartPriceUrl?.trim() || null,
      officialSupportPhone: form.officialSupportPhone?.trim() || null,
    }
    if (editingId.value) {
      await updateAdminBrand(editingId.value, payload)
      toast.success('品牌政策与官方通道已更新并同步生效')
    } else {
      await createAdminBrand(payload)
      toast.success('已新增品牌政策与官方通道')
    }
    drawerOpen.value = false
    await fetchBrands()
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '保存失败')
  } finally {
    saving.value = false
  }
}

async function handleToggleStatus(row: BrandPolicyVO) {
  const next = row.status === 'ACTIVE' ? 'DISABLED' : 'ACTIVE'
  try {
    await toggleAdminBrandStatus(row.id, next)
    toast.success(`已将 ${row.brandCn} 设为${next === 'ACTIVE' ? '启用' : '停用'}`)
    await fetchBrands()
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '切换失败')
  }
}

onMounted(fetchBrands)
</script>

<template>
  <AppLayout>
    <div class="admin-page">
      <header class="admin-header">
        <div>
          <h1 class="admin-title">品牌政策与官方通道</h1>
          <p class="admin-subtitle">维护质保天数、人工费口径、Care+ 免赔额及用户端核验报告透出的官网直达外链。</p>
        </div>
        <div class="admin-actions">
          <AppButton variant="primary" @click="openCreateDrawer">+ 新增品牌</AppButton>
        </div>
      </header>

      <section class="admin-card admin-filter-bar">
        <div class="admin-filter-search">
          <AppInput
            v-model="keyword"
            placeholder="搜索品牌中英文或子品牌（如 OPPO / 一加）"
            @keyup.enter="fetchBrands"
          />
        </div>
        <div class="admin-filter-item">
          <AppSelect
            v-model="statusFilter"
            :options="[
              { label: '全部状态', value: 'ALL' },
              { label: '已启用', value: 'ACTIVE' },
              { label: '已停用', value: 'DISABLED' },
            ]"
            @change="fetchBrands"
          />
        </div>
        <AppButton variant="secondary" @click="fetchBrands">查询</AppButton>
      </section>

      <section class="admin-card">
        <AppSkeleton v-if="loading" variant="row" :count="6" />
        <AppState v-else-if="brands.length === 0" variant="empty" title="暂无品牌记录" />
        <div v-else class="admin-table-wrap">
          <table class="admin-table">
            <thead>
              <tr>
                <th>品牌 / 标识</th>
                <th>归并子品牌</th>
                <th>质保天数</th>
                <th>人工费模式</th>
                <th>官方通道配置</th>
                <th>状态</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="b in brands" :key="b.id">
                <td>
                  <strong>{{ b.brandCn }}</strong>
                  <div class="tnum muted-id">{{ b.brand }}</div>
                </td>
                <td>
                  <div class="chip-list">
                    <span v-for="sub in b.subBrands" :key="sub" class="chip-tag">{{ sub }}</span>
                    <span v-if="!b.subBrands?.length" class="muted-id">—</span>
                  </div>
                </td>
                <td class="tnum">{{ b.baseWarrantyDays }} 天</td>
                <td>
                  <AppBadge kind="neutral" :tone="b.laborIncluded ? 'success' : 'info'">
                    {{ b.laborIncluded ? '报价已含工时' : '分部件加收人工' }}
                  </AppBadge>
                </td>
                <td>
                  <div class="chip-list">
                    <AppBadge kind="status" :tone="b.warrantyQueryUrl ? 'success' : 'neutral'">
                      {{ b.warrantyQueryUrl ? '保修查询✓' : '保修未配' }}
                    </AppBadge>
                    <AppBadge kind="status" :tone="b.serviceCenterUrl ? 'success' : 'neutral'">
                      {{ b.serviceCenterUrl ? '服务网点✓' : '网点未配' }}
                    </AppBadge>
                    <AppBadge kind="status" :tone="b.sparePartPriceUrl ? 'success' : 'neutral'">
                      {{ b.sparePartPriceUrl ? '备件报价✓' : '报价未配' }}
                    </AppBadge>
                  </div>
                </td>
                <td>
                  <AppBadge kind="status" :tone="b.status === 'ACTIVE' ? 'success' : 'neutral'">
                    {{ b.status === 'ACTIVE' ? '启用' : '停用' }}
                  </AppBadge>
                </td>
                <td>
                  <div class="row-ops">
                    <button type="button" class="op-link" @click="openEditDrawer(b)">编辑</button>
                    <button type="button" class="op-link op-link-muted" @click="handleToggleStatus(b)">
                      {{ b.status === 'ACTIVE' ? '停用' : '启用' }}
                    </button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <!-- 编辑抽屉：分 3 Tab 管理 -->
      <AppDrawer v-model:open="drawerOpen" :title="editingId ? `编辑品牌：${form.brandCn}` : '新增品牌政策'" :width="560">
        <div class="tab-bar">
          <button type="button" class="tab-btn" :class="{ 'is-active': activeTab === 'base' }" @click="activeTab = 'base'">
            基础三包与人工费
          </button>
          <button type="button" class="tab-btn" :class="{ 'is-active': activeTab === 'care' }" @click="activeTab = 'care'">
            商业保障自付额
          </button>
          <button type="button" class="tab-btn" :class="{ 'is-active': activeTab === 'links' }" @click="activeTab = 'links'">
            官方服务通道超链接
          </button>
        </div>

        <div v-show="activeTab === 'base'" class="admin-form-grid">
          <AppField for-id="brand-code" label="品牌英文主键" required>
            <AppInput id="brand-code" v-model="form.brand" :disabled="Boolean(editingId)" placeholder="如 huawei / samsung" />
          </AppField>
          <AppField for-id="brand-cn" label="品牌中文名称" required>
            <AppInput id="brand-cn" v-model="form.brandCn" placeholder="如 华为 HUAWEI" />
          </AppField>

          <div class="admin-form-full">
            <AppField for-id="brand-sub" label="归并子品牌（回车添加）">
              <div class="tag-input-row">
                <AppInput id="brand-sub" v-model="subBrandInput" placeholder="输入子品牌如 OnePlus / 一加" @keyup.enter.prevent="addSubBrandTag" />
                <AppButton variant="secondary" @click="addSubBrandTag">添加</AppButton>
              </div>
              <div class="chip-list" style="margin-top: 8px">
                <span v-for="(s, idx) in form.subBrands" :key="s" class="chip-tag">
                  {{ s }}
                  <button type="button" class="chip-tag-remove" @click="removeSubBrandTag(idx)">×</button>
                </span>
              </div>
            </AppField>
          </div>

          <AppField for-id="brand-warranty-days" label="整机基础质保天数">
            <AppInput
              id="brand-warranty-days"
              :model-value="String(form.baseWarrantyDays)"
              type="number"
              @update:model-value="form.baseWarrantyDays = Number($event || 365)"
            />
          </AppField>
          <AppField for-id="brand-start-rule" label="起算日优先规则">
            <AppSelect
              id="brand-start-rule"
              v-model="form.warrantyStartRule"
              :options="[
                { label: '发票日优先 (INVOICE_FIRST)', value: 'INVOICE_FIRST' },
                { label: '激活日优先 (ACTIVATION_FIRST)', value: 'ACTIVATION_FIRST' },
                { label: '购机日期 (PURCHASE_DATE)', value: 'PURCHASE_DATE' },
              ]"
            />
          </AppField>

          <AppField for-id="brand-no-invoice" label="无凭据推算口径">
            <AppSelect
              id="brand-no-invoice"
              v-model="form.noInvoiceRule"
              :options="[
                { label: '出厂/发布 + 90 天', value: 'MANUFACTURE_DATE_PLUS_90_DAYS' },
                { label: '按机型发布日', value: 'RELEASE_DATE' },
                { label: '按实际签收日', value: 'RECEIPT_DATE' },
              ]"
            />
          </AppField>
          <div style="display: flex; flex-direction: column; justify-content: flex-end; gap: 8px; padding-bottom: 6px">
            <label class="switch-pill">
              <input v-model="form.allowNoInvoice" type="checkbox" />
              <span>允许无凭据核保</span>
            </label>
            <label class="switch-pill">
              <input v-model="form.laborIncluded" type="checkbox" />
              <span>官方备件报价已含人工费</span>
            </label>
          </div>

          <AppField for-id="brand-labor-screen" label="屏幕人工费 (元)">
            <AppInput
              id="brand-labor-screen"
              :model-value="String(form.laborFeeByPart.screen ?? 0)"
              type="number"
              @update:model-value="form.laborFeeByPart.screen = Number($event || 0)"
            />
          </AppField>
          <AppField for-id="brand-labor-battery" label="电池人工费 (元)">
            <AppInput
              id="brand-labor-battery"
              :model-value="String(form.laborFeeByPart.battery ?? 0)"
              type="number"
              @update:model-value="form.laborFeeByPart.battery = Number($event || 0)"
            />
          </AppField>
          <AppField for-id="brand-labor-back" label="后盖人工费 (元)">
            <AppInput
              id="brand-labor-back"
              :model-value="String(form.laborFeeByPart.back_glass ?? 0)"
              type="number"
              @update:model-value="form.laborFeeByPart.back_glass = Number($event || 0)"
            />
          </AppField>
          <AppField for-id="brand-labor-mb" label="主板人工费 (元)">
            <AppInput
              id="brand-labor-mb"
              :model-value="String(form.laborFeeByPart.motherboard ?? 0)"
              type="number"
              @update:model-value="form.laborFeeByPart.motherboard = Number($event || 0)"
            />
          </AppField>
        </div>

        <div v-show="activeTab === 'care'" class="admin-form-grid">
          <AppField for-id="care-screen-ded" label="碎屏保默认自付额 (元)">
            <AppInput
              id="care-screen-ded"
              :model-value="String(form.careServiceRules.screen_deductible ?? 0)"
              type="number"
              @update:model-value="form.careServiceRules.screen_deductible = Number($event || 0)"
            />
          </AppField>
          <AppField for-id="care-plus-ded" label="官方 Care+ 综合自付额 (元)">
            <AppInput
              id="care-plus-ded"
              :model-value="String(form.careServiceRules.care_deductible ?? 0)"
              type="number"
              @update:model-value="form.careServiceRules.care_deductible = Number($event || 0)"
            />
          </AppField>
          <AppField for-id="care-fold-ded" label="折叠屏内屏特别自付额 (元)">
            <AppInput
              id="care-fold-ded"
              :model-value="String(form.careServiceRules.foldable_screen_deductible ?? 0)"
              type="number"
              @update:model-value="form.careServiceRules.foldable_screen_deductible = Number($event || 0)"
            />
          </AppField>
          <div class="admin-form-full">
            <AppField for-id="care-note" label="保障规则补充说明">
              <AppInput
                id="care-note"
                :model-value="String(form.careServiceRules.note ?? '')"
                placeholder="如 AppleCare+ 换屏自付 188 元"
                @update:model-value="form.careServiceRules.note = $event"
              />
            </AppField>
          </div>
        </div>

        <div v-show="activeTab === 'links'" class="links-stack">
          <AppField for-id="link-warranty" label="官方保修状态查询链接">
            <div class="url-row">
              <AppInput id="link-warranty" :model-value="form.warrantyQueryUrl ?? ''" placeholder="https://..." @update:model-value="form.warrantyQueryUrl = $event" />
              <AppButton variant="secondary" @click="testOpenUrl(form.warrantyQueryUrl)">测试打开 ↗</AppButton>
            </div>
          </AppField>

          <AppField for-id="link-center" label="官方服务中心网点链接">
            <div class="url-row">
              <AppInput id="link-center" :model-value="form.serviceCenterUrl ?? ''" placeholder="https://..." @update:model-value="form.serviceCenterUrl = $event" />
              <AppButton variant="secondary" @click="testOpenUrl(form.serviceCenterUrl)">测试打开 ↗</AppButton>
            </div>
          </AppField>

          <AppField for-id="link-part" label="官方备件公开报价链接">
            <div class="url-row">
              <AppInput id="link-part" :model-value="form.sparePartPriceUrl ?? ''" placeholder="https://..." @update:model-value="form.sparePartPriceUrl = $event" />
              <AppButton variant="secondary" @click="testOpenUrl(form.sparePartPriceUrl)">测试打开 ↗</AppButton>
            </div>
          </AppField>

          <AppField for-id="link-phone" label="官方客服热线">
            <AppInput id="link-phone" :model-value="form.officialSupportPhone ?? ''" placeholder="如 950800 / 400-666-8800" @update:model-value="form.officialSupportPhone = $event" />
          </AppField>
        </div>

        <template #footer>
          <AppButton variant="secondary" @click="drawerOpen = false">取消</AppButton>
          <AppButton variant="primary" :loading="saving" @click="handleSave">保存并立即生效</AppButton>
        </template>
      </AppDrawer>
    </div>
  </AppLayout>
</template>

<style scoped>
@import '@/styles/admin.css';

.muted-id {
  font-size: 12px;
  color: var(--c-ink-3);
}

.tag-input-row,
.url-row {
  display: flex;
  gap: 8px;
  align-items: center;
}

.tag-input-row > :first-child,
.url-row > :first-child {
  flex: 1;
}

.links-stack {
  display: flex;
  flex-direction: column;
  gap: 14px;
}
</style>
