import { request } from './request'
import type {
  AssetCreatePayload,
  AssetDetailVO,
  AssetQueryPayload,
  AssetStatsVO,
  AssetUpdatePayload,
  AssetVO,
  ComponentCreatePayload,
  ComponentUpdatePayload,
  ComponentVO,
  ExtendedWarrantyCreatePayload,
  ExtendedWarrantyUpdatePayload,
  ExtendedWarrantyVO,
  PageVO,
} from './types'

/**
 * 分页查询当前用户的商品档案
 */
export async function pageAssets(params: AssetQueryPayload = {}): Promise<PageVO<AssetVO>> {
  const query = new URLSearchParams()
  if (params.page !== undefined) query.set('page', String(params.page))
  if (params.size !== undefined) query.set('size', String(params.size))
  if (params.keyword?.trim()) query.set('keyword', params.keyword.trim())
  if (params.categoryCode?.trim()) query.set('categoryCode', params.categoryCode.trim())
  if (params.serviceStatus?.trim()) query.set('serviceStatus', params.serviceStatus.trim())

  const queryString = query.toString()
  const path = `/api/v1/assets${queryString ? `?${queryString}` : ''}`
  return request<PageVO<AssetVO>>(path)
}

/**
 * 统计当前用户的档案状态数量
 */
export async function getAssetStats(): Promise<AssetStatsVO> {
  return request<AssetStatsVO>('/api/v1/assets/stats')
}

/**
 * 查询档案详情（含核心部件与延保列表）
 */
export async function getAssetDetail(id: number): Promise<AssetDetailVO> {
  return request<AssetDetailVO>(`/api/v1/assets/${id}`)
}

/**
 * 新建档案
 */
export async function createAsset(payload: AssetCreatePayload): Promise<number> {
  return request<number>('/api/v1/assets', {
    method: 'POST',
    body: payload,
  })
}

/**
 * 修改档案
 */
export async function updateAsset(id: number, payload: AssetUpdatePayload): Promise<void> {
  return request<void>(`/api/v1/assets/${id}`, {
    method: 'PUT',
    body: payload,
  })
}

/**
 * 逻辑删除档案
 */
export async function deleteAsset(id: number): Promise<void> {
  return request<void>(`/api/v1/assets/${id}`, {
    method: 'DELETE',
  })
}

/* ============================================================================
 * 部件相关
 * ========================================================================== */

export async function listComponents(assetId: number): Promise<ComponentVO[]> {
  return request<ComponentVO[]>(`/api/v1/assets/${assetId}/components`)
}

export async function createComponent(
  assetId: number,
  payload: ComponentCreatePayload
): Promise<number> {
  return request<number>(`/api/v1/assets/${assetId}/components`, {
    method: 'POST',
    body: payload,
  })
}

export async function updateComponent(
  assetId: number,
  componentId: number,
  payload: ComponentUpdatePayload
): Promise<void> {
  return request<void>(`/api/v1/assets/${assetId}/components/${componentId}`, {
    method: 'PUT',
    body: payload,
  })
}

export async function deleteComponent(assetId: number, componentId: number): Promise<void> {
  return request<void>(`/api/v1/assets/${assetId}/components/${componentId}`, {
    method: 'DELETE',
  })
}

/* ============================================================================
 * 延保记录相关
 * ========================================================================== */

export async function listExtendedWarranties(assetId: number): Promise<ExtendedWarrantyVO[]> {
  return request<ExtendedWarrantyVO[]>(`/api/v1/assets/${assetId}/extended-warranties`)
}

export async function createExtendedWarranty(
  assetId: number,
  payload: ExtendedWarrantyCreatePayload
): Promise<number> {
  return request<number>(`/api/v1/assets/${assetId}/extended-warranties`, {
    method: 'POST',
    body: payload,
  })
}

export async function updateExtendedWarranty(
  assetId: number,
  warrantyId: number,
  payload: ExtendedWarrantyUpdatePayload
): Promise<void> {
  return request<void>(`/api/v1/assets/${assetId}/extended-warranties/${warrantyId}`, {
    method: 'PUT',
    body: payload,
  })
}

export async function deleteExtendedWarranty(assetId: number, warrantyId: number): Promise<void> {
  return request<void>(`/api/v1/assets/${assetId}/extended-warranties/${warrantyId}`, {
    method: 'DELETE',
  })
}
