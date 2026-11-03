import { request } from './request'
import type {
  ExclusionOptionVO,
  OfficialChannelLookupVO,
  PageVO,
  VerifyEvaluatePayload,
  VerifyRecordDetailVO,
  VerifyRecordQueryPayload,
  VerifyRecordVO,
  VerifyResultVO,
} from './types'

/**
 * 执行六级保修核验（POST /api/v1/verify/evaluate）
 */
export async function evaluateWarranty(payload: VerifyEvaluatePayload): Promise<VerifyResultVO> {
  return request<VerifyResultVO>('/api/v1/verify/evaluate', {
    method: 'POST',
    body: payload,
  })
}

/**
 * 官方渠道及保外价目查询（GET /api/v1/official-channels/lookup）
 */
export async function lookupOfficialChannel(
  brandName: string,
  categoryCode: string,
  componentType?: string | null
): Promise<OfficialChannelLookupVO> {
  const query = new URLSearchParams({
    brandName: brandName.trim(),
    categoryCode: categoryCode.trim(),
  })
  if (componentType && componentType.trim()) {
    query.set('componentType', componentType.trim())
  }
  return request<OfficialChannelLookupVO>(`/api/v1/official-channels/lookup?${query.toString()}`)
}

/**
 * 根据档案与故障部件获取事实确认单题目（GET /api/v1/verify/exclusions）
 */
export async function listExclusions(
  assetId: number,
  faultComponent: string
): Promise<ExclusionOptionVO[]> {
  const query = new URLSearchParams({
    assetId: String(assetId),
    faultComponent: faultComponent.trim(),
  })
  return request<ExclusionOptionVO[]>(`/api/v1/verify/exclusions?${query.toString()}`)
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
