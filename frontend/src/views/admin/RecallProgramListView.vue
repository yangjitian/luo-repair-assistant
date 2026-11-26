<script setup lang="ts">
import { computed, onMounted, reactive, ref, watch } from 'vue'
import AppLayout from '@/components/AppLayout.vue'
import AppButton from '@/components/base/AppButton.vue'
import AppInput from '@/components/base/AppInput.vue'
import AppSelect from '@/components/base/AppSelect.vue'
import AppBadge from '@/components/base/AppBadge.vue'
import AppDialog from '@/components/base/AppDialog.vue'
import AppField from '@/components/base/AppField.vue'
import AppSkeleton from '@/components/base/AppSkeleton.vue'
import AppState from '@/components/base/AppState.vue'
import {
  createAdminRecall,
  deleteAdminRecall,
  listAdminBrands,
  listAdminRecalls,
  pageAdminModels,
  toggleAdminRecallStatus,
  updateAdminRecall,
} from '@/api/admin'
import type {
  AdminModelVO,
  AdminRecallSavePayload,
  BrandPolicyVO,
  RecallProgramVO,
} from '@/api/types'
import { useToast } from '@/composables/useToast'

const toast = useToast()

const loading = ref(true)
const recalls = ref<RecallProgramVO[]>([])
const brands = ref<BrandPolicyVO[]>([])
const brandModels = ref<AdminModelVO[]>([])

const filterBrand = ref('')
const filterComp = ref('')
const filterKeyword = ref('')

const dialogOpen = ref(false)
const editingId = ref<number | null>(null)
const saving = ref(false)
const keywordInput = ref('')
const selectedModelCandidate = ref('')

const form = reactive<AdminRecallSavePayload>({
  programName: '',
  brand: 'apple',
  applicableModels: [],
  faultComponent: 'PANEL',
  symptomKeywords: [],
  freeUntilDays: null,
  claimCondition: '',
  announcementUrl: '',
  effectiveStartDate: null,
  effectiveEndDate: null,
  enabled: true,
})

const brandOptions = computed(() => [
  { label: '全部品牌', value: '' },
  ...brands.value.map((b) => ({ label: `${b.brandCn} (${b.brand})`, value: b.brand })),
])

const editBrandOptions = computed(() =>
  brands.value.map((b) => ({ label: `${b.brandCn} (${b.brand})`, value: b.brand })),
)

const modelSelectOptions = computed(() => [
  { label: '选择该品牌下机型加入清单（可多选）', value: '' },
  { label: '* （适用该品牌全系列通病）', value: '*' },
  ...brandModels.value.map((m) => ({ label: `${m.modelName} (${m.modelId})`, value: m.modelId })),
])

async function loadBrands() {
  try {
    brands.value = await listAdminBrands()
  } catch {
    brands.value = []
  }
}

async function loadBrandModels(brandCode: string) {
  if (!brandCode) {
    brandModels.value = []
    return
  }
  try {
    const res = await pageAdminModels({ brand: brandCode, page: 1, size: 200 })
    brandModels.value = res.records || []
  } catch {
    brandModels.value = []
  }
}

watch(
  () => form.brand,
  (val) => {
    if (dialogOpen.value && val) {
      loadBrandModels(val)
    }
  },
)

async function fetchRecalls() {
  loading.value = true
  try {
    recalls.value = await listAdminRecalls({
      brand: filterBrand.value || undefined,
      faultComponent: filterComp.value || undefined,
      keyword: filterKeyword.value || undefined,
    })
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '加载召回计划失败')
  } finally {
    loading.value = false
  }
}

function openCreateDialog() {
  editingId.value = null
  Object.assign(form, {
    programName: '',
    brand: brands.value[0]?.brand || 'apple',
    applicableModels: [],
    faultComponent: 'PANEL',
    symptomKeywords: [],
    freeUntilDays: null,
    claimCondition: '',
    announcementUrl: '',
    effectiveStartDate: null,
    effectiveEndDate: null,
    enabled: true,
  })
  keywordInput.value = ''
  selectedModelCandidate.value = ''
  dialogOpen.value = true
  loadBrandModels(form.brand)
}

function openEditDialog(row: RecallProgramVO) {
  editingId.value = row.id
  Object.assign(form, {
    programName: row.programName,
    brand: row.brand,
    applicableModels: [...(row.applicableModels || [])],
    faultComponent: row.faultComponent,
    symptomKeywords: [...(row.symptomKeywords || [])],
    freeUntilDays: row.freeUntilDays,
    claimCondition: row.claimCondition || '',
    announcementUrl: row.announcementUrl || '',
    effectiveStartDate: row.effectiveStartDate || null,
    effectiveEndDate: row.effectiveEndDate || null,
    enabled: row.enabled,
  })
  keywordInput.value = ''
  selectedModelCandidate.value = ''
  dialogOpen.value = true
  loadBrandModels(form.brand)
}

function addModelToForm(val: string) {
  if (!val) return
  if (!form.applicableModels.includes(val)) {
    form.applicableModels.push(val)
  }
  selectedModelCandidate.value = ''
}

function addKeywordTag() {
  const k = keywordInput.value.trim()
  if (!k) return
  if (!form.symptomKeywords.includes(k)) {
    form.symptomKeywords.push(k)
  }
  keywordInput.value = ''
}

async function handleSave() {
  if (!form.programName.trim()) {
    toast.error('请填写召回计划名称')
    return
  }
  if (form.announcementUrl?.trim() && !/^https?:\/\//i.test(form.announcementUrl.trim())) {
    toast.error('官方公告链接须以 http:// 或 https:// 开头')
    return
  }
  saving.value = true
  try {
    const payload: AdminRecallSavePayload = {
      ...form,
      programName: form.programName.trim(),
      announcementUrl: form.announcementUrl?.trim() || null,
      claimCondition: form.claimCondition?.trim() || null,
      freeUntilDays: form.freeUntilDays && Number(form.freeUntilDays) > 0 ? Number(form.freeUntilDays) : null,
      effectiveStartDate: form.effectiveStartDate || null,
      effectiveEndDate: form.effectiveEndDate || null,
    }
    if (editingId.value) {
      await updateAdminRecall(editingId.value, payload)
      toast.success('召回计划已更新并实时接入用户端一级漏斗')
    } else {
      await createAdminRecall(payload)
      toast.success('召回计划已创建，用户端一级漏斗已立即生效')
    }
    dialogOpen.value = false
    await fetchRecalls()
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '保存失败')
  } finally {
    saving.value = false
  }
}

async function handleToggle(row: RecallProgramVO) {
  const next = !row.enabled
  try {
    await toggleAdminRecallStatus(row.id, next)
    toast.success(`${row.programName} 已${next ? '启用' : '停用'}，用户端判定已同步切换`)
    await fetchRecalls()
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '切换失败')
  }
}

async function handleDelete(row: RecallProgramVO) {
  try {
    await deleteAdminRecall(row.id)
    toast.success(`已删除召回计划 ${row.programName}`)
    await fetchRecalls()
  } catch (err: unknown) {
    toast.error(err instanceof Error ? err.message : '删除失败')
  }
}

onMounted(async () => {
  await loadBrands()
  await fetchRecalls()
})
</script>

<template>
  <AppLayout>
    <div class="admin-page">
      <header class="admin-header">
        <div>
          <h1 class="admin-title">召回与通病特例</h1>
          <p class="admin-subtitle">直连用户端一级漏斗，命中即击穿质保期限制提供「官方免费召回维修」。</p>
        </div>
        <div class="admin-actions">
          <AppButton variant="primary" @click="openCreateDialog">+ 新增召回计划</AppButton>
        </div>
      </header>

      <section class="admin-card admin-filter-bar">
        <div class="admin-filter-item">
          <AppSelect v-model="filterBrand" :options="brandOptions" @change="fetchRecalls" />
        </div>
        <div class="admin-filter-item">
          <AppSelect
            v-model="filterComp"
            :options="[
              { label: '全部部件', value: '' },
              { label: '屏幕 (PANEL)', value: 'PANEL' },
              { label: '摄像头 (CAMERA)', value: 'CAMERA' },
              { label: '电池 (BATTERY)', value: 'BATTERY' },
              { label: '主板 (MAINBOARD)', value: 'MAINBOARD' },
              { label: '扬声器/听筒 (SPEAKER)', value: 'SPEAKER' },
              { label: '后盖 (BACK_COVER)', value: 'BACK_COVER' },
              { label: '整机 (WHOLE)', value: 'WHOLE' },
            ]"
            @change="fetchRecalls"
          />
        </div>
        <div class="admin-filter-search">
          <AppInput v-model="filterKeyword" placeholder="搜索计划名、适用机型或故障关键词" @keyup.enter="fetchRecalls" />
        </div>
        <AppButton variant="secondary" @click="fetchRecalls">查询</AppButton>
      </section>

      <section class="admin-card">
        <AppSkeleton v-if="loading" variant="row" :count="5" />
        <AppState v-else-if="recalls.length === 0" variant="empty" title="暂无官方召回或通病特例计划" />
        <div v-else class="admin-table-wrap">
          <table class="admin-table">
            <thead>
              <tr>
                <th>计划名称 / 品牌</th>
                <th>适用机型</th>
                <th>部件与现象关键词</th>
                <th>延保期限制</th>
                <th>状态</th>
                <th>操作</th>
              </tr>
            </thead>
            <tbody>
              <tr v-for="r in recalls" :key="r.id">
                <td>
                  <strong>{{ r.programName }}</strong>
                  <div class="muted-text">品牌：{{ r.brand }}</div>
                </td>
                <td>
                  <div class="chip-list">
                    <span v-for="m in r.applicableModels" :key="m" class="chip-tag tnum">{{ m }}</span>
                  </div>
                </td>
                <td>
                  <AppBadge kind="neutral" tone="info">{{ r.faultComponent }}</AppBadge>
                  <div class="chip-list" style="margin-top: 6px">
                    <span v-for="kw in r.symptomKeywords" :key="kw" class="chip-tag">{{ kw }}</span>
                  </div>
                </td>
                <td class="tnum">
                  {{ r.freeUntilDays ? `购机 ${r.freeUntilDays} 天内` : '长期 / 不限购机年限' }}
                </td>
                <td>
                  <AppBadge kind="status" :tone="r.enabled ? 'success' : 'neutral'">
                    {{ r.enabled ? '已启用' : '已停用' }}
                  </AppBadge>
                </td>
                <td>
                  <div class="row-ops">
                    <button type="button" class="op-link" @click="openEditDialog(r)">编辑</button>
                    <button type="button" class="op-link op-link-muted" @click="handleToggle(r)">
                      {{ r.enabled ? '停用' : '启用' }}
                    </button>
                    <button type="button" class="op-link op-link-danger" @click="handleDelete(r)">删除</button>
                  </div>
                </td>
              </tr>
            </tbody>
          </table>
        </div>
      </section>

      <!-- 新增/编辑召回计划弹窗 -->
      <AppDialog v-model:open="dialogOpen" :title="editingId ? '编辑召回计划' : '新增召回与通病特例计划'" size="lg">
        <div class="admin-form-grid">
          <div class="admin-form-full">
            <AppField for-id="recall-name" label="计划名称" required>
              <AppInput id="recall-name" v-model="form.programName" placeholder="如：某旗舰机型屏幕绿线免费更换服务计划" />
            </AppField>
          </div>

          <AppField for-id="recall-brand" label="所属品牌" required>
            <AppSelect id="recall-brand" v-model="form.brand" :options="editBrandOptions" />
          </AppField>
          <AppField for-id="recall-comp" label="涉及物理部件" required>
            <AppSelect
              id="recall-comp"
              v-model="form.faultComponent"
              :options="[
                { label: '屏幕总成 (PANEL)', value: 'PANEL' },
                { label: '摄像头模组 (CAMERA)', value: 'CAMERA' },
                { label: '电池 (BATTERY)', value: 'BATTERY' },
                { label: '主板 (MAINBOARD)', value: 'MAINBOARD' },
                { label: '扬声器/听筒 (SPEAKER)', value: 'SPEAKER' },
                { label: '充电口/尾插 (CHARGING_PORT)', value: 'CHARGING_PORT' },
                { label: '后盖 (BACK_COVER)', value: 'BACK_COVER' },
                { label: '整机综合 (WHOLE)', value: 'WHOLE' },
              ]"
            />
          </AppField>

          <div class="admin-form-full">
            <AppField for-id="recall-models" label="适用机型清单（下拉多选或直接追加机型名称）">
              <AppSelect
                id="recall-models"
                :model-value="selectedModelCandidate"
                :options="modelSelectOptions"
                @update:model-value="addModelToForm"
              />
              <div class="chip-list" style="margin-top: 8px">
                <span v-for="(m, idx) in form.applicableModels" :key="m" class="chip-tag tnum">
                  {{ m }}
                  <button type="button" class="chip-tag-remove" @click="form.applicableModels.splice(idx, 1)">×</button>
                </span>
              </div>
            </AppField>
          </div>

          <div class="admin-form-full">
            <AppField for-id="recall-kw" label="故障现象关键词（回车添加，如：绿线、无故黑屏）">
              <div class="kw-row">
                <AppInput id="recall-kw" v-model="keywordInput" placeholder="输入关键词后回车" @keyup.enter.prevent="addKeywordTag" />
                <AppButton variant="secondary" @click="addKeywordTag">添加</AppButton>
              </div>
              <div class="chip-list" style="margin-top: 8px">
                <span v-for="(kw, idx) in form.symptomKeywords" :key="kw" class="chip-tag">
                  {{ kw }}
                  <button type="button" class="chip-tag-remove" @click="form.symptomKeywords.splice(idx, 1)">×</button>
                </span>
              </div>
            </AppField>
          </div>

          <AppField for-id="recall-days" label="免费延保天数上限（留空长期）">
            <AppInput
              id="recall-days"
              :model-value="form.freeUntilDays ?? ''"
              type="number"
              placeholder="如 1095 表示3年内，留空不限"
              @update:model-value="form.freeUntilDays = $event ? Number($event) : null"
            />
          </AppField>
          <AppField for-id="recall-url" label="官方公告链接">
            <AppInput id="recall-url" :model-value="form.announcementUrl ?? ''" placeholder="https://..." @update:model-value="form.announcementUrl = $event" />
          </AppField>

          <AppField for-id="recall-start" label="计划生效起始日">
            <AppInput id="recall-start" :model-value="form.effectiveStartDate ?? ''" type="date" @update:model-value="form.effectiveStartDate = $event || null" />
          </AppField>
          <AppField for-id="recall-end" label="计划截止日期（留空长期）">
            <AppInput id="recall-end" :model-value="form.effectiveEndDate ?? ''" type="date" @update:model-value="form.effectiveEndDate = $event || null" />
          </AppField>

          <div class="admin-form-full">
            <AppField for-id="recall-cond" label="官方受理条件说明">
              <AppInput id="recall-cond" :model-value="form.claimCondition ?? ''" placeholder="如：过保设备出现屏幕绿线且无外力碎裂可免费更换" @update:model-value="form.claimCondition = $event" />
            </AppField>
          </div>

          <div class="admin-form-full">
            <label class="switch-pill">
              <input v-model="form.enabled" type="checkbox" />
              <span>立即启用（直接接入用户端一级漏斗判定）</span>
            </label>
          </div>
        </div>

        <template #footer>
          <AppButton variant="secondary" @click="dialogOpen = false">取消</AppButton>
          <AppButton variant="primary" :loading="saving" @click="handleSave">保存计划</AppButton>
        </template>
      </AppDialog>
    </div>
  </AppLayout>
</template>

<style scoped>
@import '@/styles/admin.css';

.muted-text {
  font-size: 12px;
  color: var(--c-ink-3);
}

.kw-row {
  display: flex;
  gap: 8px;
}

.kw-row > :first-child {
  flex: 1;
}
</style>
