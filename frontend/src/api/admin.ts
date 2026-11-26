import { request } from './request'
import type {
  AdminAuditLogQueryPayload,
  AdminAuditLogVO,
  AdminBrandSavePayload,
  AdminDashboardOverviewVO,
  AdminModelDetailVO,
  AdminModelImportPayload,
  AdminModelImportResultVO,
  AdminModelQueryPayload,
  AdminModelSavePayload,
  AdminModelVO,
  AdminRecallSavePayload,
  BrandPolicyVO,
  DecisionConfigItem,
  PageVO,
  RecallProgramVO,
  UnmatchedQueueVO,
} from './types'

/** ======================== 1. 运营看板 ======================== */

export async function getAdminDashboardOverview(): Promise<AdminDashboardOverviewVO> {
  return request<AdminDashboardOverviewVO>('/api/admin/dashboard/overview')
}

/** ======================== 2. 品牌政策与官方通道 ======================== */

export async function listAdminBrands(keyword?: string, status?: string): Promise<BrandPolicyVO[]> {
  const query = new URLSearchParams()
  if (keyword?.trim()) query.set('keyword', keyword.trim())
  if (status && status !== 'ALL') query.set('status', status)
  const qs = query.toString()
  return request<BrandPolicyVO[]>(`/api/admin/brands${qs ? `?${qs}` : ''}`)
}

export async function createAdminBrand(payload: AdminBrandSavePayload): Promise<number> {
  return request<number>('/api/admin/brands', { method: 'POST', body: payload })
}

export async function updateAdminBrand(id: number, payload: AdminBrandSavePayload): Promise<void> {
  return request<void>(`/api/admin/brands/${id}`, { method: 'PUT', body: payload })
}

export async function toggleAdminBrandStatus(id: number, status: 'ACTIVE' | 'DISABLED'): Promise<void> {
  return request<void>(`/api/admin/brands/${id}/status`, { method: 'PATCH', body: { status } })
}

/** ======================== 3. 机型与备件报价库 ======================== */

export async function pageAdminModels(params: AdminModelQueryPayload = {}): Promise<PageVO<AdminModelVO>> {
  const query = new URLSearchParams()
  if (params.brand?.trim()) query.set('brand', params.brand.trim())
  if (params.series?.trim()) query.set('series', params.series.trim())
  if (params.keyword?.trim()) query.set('keyword', params.keyword.trim())
  if (params.tier && params.tier !== 'ALL') query.set('tier', params.tier)
  if (params.status && params.status !== 'ALL') query.set('status', params.status)
  if (params.gapType && params.gapType !== 'ALL') query.set('gapType', params.gapType)
  if (params.page !== undefined) query.set('page', String(params.page))
  if (params.size !== undefined) query.set('size', String(params.size))
  const qs = query.toString()
  return request<PageVO<AdminModelVO>>(`/api/admin/models${qs ? `?${qs}` : ''}`)
}

export async function getAdminModelDetail(modelId: string): Promise<AdminModelDetailVO> {
  return request<AdminModelDetailVO>(`/api/admin/models/${encodeURIComponent(modelId)}`)
}

export async function createAdminModel(payload: AdminModelSavePayload): Promise<string> {
  return request<string>('/api/admin/models', { method: 'POST', body: payload })
}

export async function updateAdminModel(modelId: string, payload: AdminModelSavePayload): Promise<void> {
  return request<void>(`/api/admin/models/${encodeURIComponent(modelId)}`, { method: 'PUT', body: payload })
}

export async function toggleAdminModelStatus(modelId: string, status: 'ACTIVE' | 'INACTIVE'): Promise<void> {
  return request<void>(`/api/admin/models/${encodeURIComponent(modelId)}/status`, {
    method: 'PATCH',
    body: { status },
  })
}

export async function deleteAdminModel(modelId: string): Promise<void> {
  return request<void>(`/api/admin/models/${encodeURIComponent(modelId)}`, { method: 'DELETE' })
}

export async function importAdminModels(payload: AdminModelImportPayload): Promise<AdminModelImportResultVO> {
  return request<AdminModelImportResultVO>('/api/admin/models/import', { method: 'POST', body: payload })
}

export async function exportAdminModels(params: AdminModelQueryPayload = {}): Promise<AdminModelDetailVO[]> {
  const query = new URLSearchParams()
  if (params.brand?.trim()) query.set('brand', params.brand.trim())
  if (params.series?.trim()) query.set('series', params.series.trim())
  if (params.keyword?.trim()) query.set('keyword', params.keyword.trim())
  if (params.tier && params.tier !== 'ALL') query.set('tier', params.tier)
  if (params.status && params.status !== 'ALL') query.set('status', params.status)
  if (params.gapType && params.gapType !== 'ALL') query.set('gapType', params.gapType)
  const qs = query.toString()
  return request<AdminModelDetailVO[]>(`/api/admin/models/export${qs ? `?${qs}` : ''}`)
}

/** ======================== 4. 召回与通病特例 ======================== */

export async function listAdminRecalls(params: {
  brand?: string
  faultComponent?: string
  enabled?: boolean
  keyword?: string
} = {}): Promise<RecallProgramVO[]> {
  const query = new URLSearchParams()
  if (params.brand?.trim()) query.set('brand', params.brand.trim())
  if (params.faultComponent?.trim()) query.set('faultComponent', params.faultComponent.trim())
  if (params.enabled !== undefined) query.set('enabled', String(params.enabled))
  if (params.keyword?.trim()) query.set('keyword', params.keyword.trim())
  const qs = query.toString()
  return request<RecallProgramVO[]>(`/api/admin/recalls${qs ? `?${qs}` : ''}`)
}

export async function createAdminRecall(payload: AdminRecallSavePayload): Promise<number> {
  return request<number>('/api/admin/recalls', { method: 'POST', body: payload })
}

export async function updateAdminRecall(id: number, payload: AdminRecallSavePayload): Promise<void> {
  return request<void>(`/api/admin/recalls/${id}`, { method: 'PUT', body: payload })
}

export async function toggleAdminRecallStatus(id: number, enabled: boolean): Promise<void> {
  return request<void>(`/api/admin/recalls/${id}/status`, { method: 'PATCH', body: { enabled } })
}

export async function deleteAdminRecall(id: number): Promise<void> {
  return request<void>(`/api/admin/recalls/${id}`, { method: 'DELETE' })
}

/** ======================== 5. 决策与折旧参数配置 ======================== */

export async function listDecisionConfigs(): Promise<DecisionConfigItem[]> {
  return request<DecisionConfigItem[]>('/api/admin/decision-config')
}

export async function updateDecisionConfig(
  configKey: string,
  configValue: Record<string, unknown>
): Promise<DecisionConfigItem> {
  return request<DecisionConfigItem>(`/api/admin/decision-config/${encodeURIComponent(configKey)}`, {
    method: 'PUT',
    body: configValue,
  })
}

export async function resetDecisionConfigs(): Promise<DecisionConfigItem[]> {
  return request<DecisionConfigItem[]>('/api/admin/decision-config/reset', { method: 'POST' })
}

/** ======================== 6. 未命中机型队列 ======================== */

export async function pageUnmatchedQueue(
  status = 'PENDING',
  page = 1,
  size = 20
): Promise<PageVO<UnmatchedQueueVO>> {
  const query = new URLSearchParams()
  if (status) query.set('status', status)
  query.set('page', String(page))
  query.set('size', String(size))
  return request<PageVO<UnmatchedQueueVO>>(`/api/admin/unmatched-queue?${query.toString()}`)
}

export async function ignoreUnmatchedQueueItem(id: number): Promise<void> {
  return request<void>(`/api/admin/unmatched-queue/${id}/ignore`, { method: 'PATCH' })
}

/** ======================== 7. 核验记录审计 ======================== */

export async function pageAdminAuditLogs(params: AdminAuditLogQueryPayload = {}): Promise<PageVO<AdminAuditLogVO>> {
  const query = new URLSearchParams()
  if (params.brand?.trim()) query.set('brand', params.brand.trim())
  if (params.model?.trim()) query.set('model', params.model.trim())
  if (params.verdictLevel !== undefined) query.set('verdictLevel', String(params.verdictLevel))
  if (params.degradedOnly) query.set('degradedOnly', 'true')
  if (params.startDate) query.set('startDate', params.startDate)
  if (params.endDate) query.set('endDate', params.endDate)
  if (params.page !== undefined) query.set('page', String(params.page))
  if (params.size !== undefined) query.set('size', String(params.size))
  const qs = query.toString()
  return request<PageVO<AdminAuditLogVO>>(`/api/admin/audit-logs${qs ? `?${qs}` : ''}`)
}

export async function getAdminAuditLogDetail(id: number): Promise<AdminAuditLogVO> {
  return request<AdminAuditLogVO>(`/api/admin/audit-logs/${id}`)
}
