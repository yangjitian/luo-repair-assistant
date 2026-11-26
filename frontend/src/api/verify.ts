import { request } from './request'
import type {
  BrandPolicyVO,
  CategoryVO,
  PageVO,
  PhoneModelVO,
  PublicDecisionConfigVO,
  ResaleAssessmentVO,
  ResaleEstimatePayload,
  VerifyEvaluatePayload,
  VerifyRecordDetailVO,
  VerifyRecordExportVO,
  VerifyRecordQueryPayload,
  VerifyRecordVO,
  VerifyResultVO,
} from './types'

/**
 * 执行保修与三级漏斗决策核验（POST /api/v1/verify/evaluate）
 */
export async function evaluateWarranty(payload: VerifyEvaluatePayload): Promise<VerifyResultVO> {
  return request<VerifyResultVO>('/api/v1/verify/evaluate', {
    method: 'POST',
    body: payload,
  })
}

/**
 * 实时机型残值与物损折减预估（POST /api/v1/verify/resale/estimate，只读不落库）
 */
export async function estimateResale(payload: ResaleEstimatePayload): Promise<ResaleAssessmentVO> {
  return request<ResaleAssessmentVO>('/api/v1/verify/resale/estimate', {
    method: 'POST',
    body: payload,
  })
}

/**
 * 分页查询核验历史记录（GET /api/v1/verify/records）
 */
export async function pageVerifyRecords(
  params: VerifyRecordQueryPayload = {}
): Promise<PageVO<VerifyRecordVO>> {
  const query = new URLSearchParams()
  if (params.assetId !== undefined) query.set('assetId', String(params.assetId))
  if (params.page !== undefined) query.set('page', String(params.page))
  if (params.size !== undefined) query.set('size', String(params.size))

  const queryString = query.toString()
  const path = `/api/v1/verify/records${queryString ? `?${queryString}` : ''}`
  return request<PageVO<VerifyRecordVO>>(path)
}

/**
 * 查询核验记录详情审计快照（GET /api/v1/verify/records/{id}）
 */
export async function getVerifyRecordDetail(id: number): Promise<VerifyRecordDetailVO> {
  return request<VerifyRecordDetailVO>(`/api/v1/verify/records/${id}`)
}

/**
 * 删除核验记录（DELETE /api/v1/verify/records/{id}）
 */
export async function deleteVerifyRecord(id: number): Promise<boolean> {
  return request<boolean>(`/api/v1/verify/records/${id}`, {
    method: 'DELETE',
  })
}

/**
 * 消费者查询启用品类字典（GET /api/v1/dicts/categories）
 */
export async function listCategoryDicts(): Promise<CategoryVO[]> {
  return request<CategoryVO[]>('/api/v1/dicts/categories')
}

/**
 * 导出核验记录白名单裁剪快照（GET /api/v1/verify/records/:id/export）
 */
export async function getVerifyRecordExport(id: number): Promise<VerifyRecordExportVO> {
  return request<VerifyRecordExportVO>(`/api/v1/verify/records/${id}/export`)
}

/**
 * 检索官方机型库（GET /api/v1/models）
 */
export async function listPhoneModels(keyword?: string, brand?: string, size = 120): Promise<PhoneModelVO[]> {
  const query = new URLSearchParams()
  if (keyword && keyword.trim()) query.set('keyword', keyword.trim())
  if (brand && brand.trim()) query.set('brand', brand.trim())
  query.set('size', String(size))
  const qs = query.toString()
  const res = await request<PageVO<PhoneModelVO>>(`/api/v1/models${qs ? `?${qs}` : ''}`)
  return res?.records ?? []
}

/**
 * 获取公共只读决策与折旧配置（GET /api/public/decision-config）
 */
export async function getPublicDecisionConfig(): Promise<PublicDecisionConfigVO> {
  return request<PublicDecisionConfigVO>('/api/public/decision-config', { auth: false })
}

/**
 * 获取公共已启用品牌与官方服务通道（GET /api/public/brands）
 */
export async function listPublicBrands(): Promise<BrandPolicyVO[]> {
  return request<BrandPolicyVO[]>('/api/public/brands', { auth: false })
}
