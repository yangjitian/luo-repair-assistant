import { request } from './request'
import type {
  AdminChannelDetailVO,
  AdminChannelQueryPayload,
  AdminChannelSavePayload,
  AdminChannelVO,
  AdminRuleDetailVO,
  AdminRuleQueryPayload,
  AdminRuleSavePayload,
  AdminRuleVO,
  PageVO,
} from './types'

/* ============================================================================
 * 保修规则库接口 (Admin)
 * ========================================================================== */

/**
 * 分页查询保修规则列表
 */
export async function pageAdminRules(params: AdminRuleQueryPayload = {}): Promise<PageVO<AdminRuleVO>> {
  const query = new URLSearchParams()
  if (params.page !== undefined) query.set('page', String(params.page))
  if (params.size !== undefined) query.set('size', String(params.size))
  if (params.keyword?.trim()) query.set('keyword', params.keyword.trim())
  if (params.categoryCode?.trim()) query.set('categoryCode', params.categoryCode.trim())
  if (params.authorityLevel !== undefined) query.set('authorityLevel', String(params.authorityLevel))
  if (params.status?.trim() && params.status !== 'ALL') query.set('status', params.status.trim())

  const queryString = query.toString()
  return request<PageVO<AdminRuleVO>>(`/api/v1/admin/rules${queryString ? `?${queryString}` : ''}`)
}

/**
 * 查询保修规则详情（含部件与排除条件列表）
 */
export async function getAdminRuleDetail(id: number): Promise<AdminRuleDetailVO> {
  return request<AdminRuleDetailVO>(`/api/v1/admin/rules/${id}`)
}

/**
 * 新建保修规则草稿
 */
export async function createAdminRuleDraft(payload: AdminRuleSavePayload): Promise<number> {
  return request<number>('/api/v1/admin/rules', {
    method: 'POST',
    body: payload,
  })
}

/**
 * 编辑保修规则草稿（带 rowVersion 乐观锁）
 */
export async function updateAdminRuleDraft(id: number, payload: AdminRuleSavePayload): Promise<void> {
  return request<void>(`/api/v1/admin/rules/${id}`, {
    method: 'PUT',
    body: payload,
  })
}

/**
 * 发布规则版本（执行 RULES §5.5 三项前置校验，带 rowVersion 乐观锁）
 */
export async function publishAdminRule(id: number, rowVersion?: number): Promise<void> {
  return request<void>(`/api/v1/admin/rules/${id}/publish`, {
    method: 'POST',
    body: rowVersion !== undefined ? { rowVersion } : {},
  })
}

/**
 * 撤回规则版本（带 rowVersion 乐观锁）
 */
export async function withdrawAdminRule(id: number, rowVersion?: number): Promise<void> {
  return request<void>(`/api/v1/admin/rules/${id}/withdraw`, {
    method: 'POST',
    body: rowVersion !== undefined ? { rowVersion } : {},
  })
}

/**
 * 由已发布/已撤回规则派生新版本草稿（同事务闭合上一版本区间）
 */
export async function deriveAdminRule(id: number, rowVersion?: number): Promise<number> {
  return request<number>(`/api/v1/admin/rules/${id}/derive`, {
    method: 'POST',
    body: rowVersion !== undefined ? { rowVersion } : {},
  })
}

/**
 * 物理删除未发布的纯草稿（同事务删除子表）
 */
export async function deleteAdminRuleDraft(id: number): Promise<void> {
  return request<void>(`/api/v1/admin/rules/${id}`, {
    method: 'DELETE',
  })
}

/* ============================================================================
 * 官方渠道与保外价目接口 (Admin)
 * ========================================================================== */

/**
 * 分页查询官方渠道列表
 */
export async function pageAdminChannels(params: AdminChannelQueryPayload = {}): Promise<PageVO<AdminChannelVO>> {
  const query = new URLSearchParams()
  if (params.page !== undefined) query.set('page', String(params.page))
  if (params.size !== undefined) query.set('size', String(params.size))
  if (params.keyword?.trim()) query.set('keyword', params.keyword.trim())
  if (params.categoryCode?.trim()) query.set('categoryCode', params.categoryCode.trim())

  const queryString = query.toString()
  return request<PageVO<AdminChannelVO>>(`/api/v1/admin/official-channels${queryString ? `?${queryString}` : ''}`)
}

/**
 * 查询渠道详情（含保外价目列表）
 */
export async function getAdminChannelDetail(id: number): Promise<AdminChannelDetailVO> {
  return request<AdminChannelDetailVO>(`/api/v1/admin/official-channels/${id}`)
}

/**
 * 新建官方渠道与保外价目
 */
export async function createAdminChannel(payload: AdminChannelSavePayload): Promise<number> {
  return request<number>('/api/v1/admin/official-channels', {
    method: 'POST',
    body: payload,
  })
}

/**
 * 编辑官方渠道与全量替换价目
 */
export async function updateAdminChannel(id: number, payload: AdminChannelSavePayload): Promise<void> {
  return request<void>(`/api/v1/admin/official-channels/${id}`, {
    method: 'PUT',
    body: payload,
  })
}

/**
 * 物理删除官方渠道（同事务级联删除价目）
 */
export async function deleteAdminChannel(id: number): Promise<void> {
  return request<void>(`/api/v1/admin/official-channels/${id}`, {
    method: 'DELETE',
  })
}
