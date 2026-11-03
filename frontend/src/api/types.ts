/**
 * 后端统一响应体，对应 com.yudi.backend.common.BaseResponse。
 */
export interface BaseResponse<T> {
  code: number
  message: string
  data: T
}

export interface UserVO {
  id: number
  userAccount: string
  displayName: string | null
  /** 已由后端脱敏，形如 138****8000 */
  phone: string
  role: 'CONSUMER' | 'ADMIN'
  status: 'ACTIVE' | 'DISABLED'
}

export interface LoginVO {
  token: string
  /** 令牌剩余有效秒数 */
  expiresIn: number
  user: UserVO
}

export interface RegisterPayload {
  userAccount: string
  password: string
  displayName: string
  /** 邮箱验证码，由 POST /api/v1/auth/email-code 发到邮箱 */
  code: string
}

export interface LoginPayload {
  userAccount: string
  password: string
}

/* ============================================================================
 * 商品档案 (P2) 类型定义
 * ========================================================================== */

export type ServiceStatus = 'NORMAL' | 'FAULTY' | 'INQUIRING' | 'SOLD' | 'SCRAPPED'

export type PurchaseChannel = 'OFFICIAL' | 'AUTH_STORE' | 'THIRD_PARTY' | 'OVERSEAS' | 'SECOND_HAND'

export type ComponentType =
  | 'WHOLE'
  | 'MAINBOARD'
  | 'PANEL'
  | 'BATTERY'
  | 'ADAPTER'
  | 'CHARGING_CASE'
  | 'EARBUD_UNIT'

export interface PageVO<T> {
  records: T[]
  total: number
  page: number
  size: number
}

export interface AssetStatsVO {
  total: number
  normal: number
  faulty: number
  inquiring: number
  sold: number
  scrapped: number
}

export interface AssetVO {
  id: number
  categoryCode: string
  brandName: string
  seriesName: string | null
  modelExact: string | null
  serialNoMask: string | null
  purchaseChannel: PurchaseChannel | null
  purchaseDate: string | null
  receiveDate: string | null
  invoiceDate: string | null
  paidAmount: number | null
  currentRefPrice: number | null
  serviceStatus: ServiceStatus
  remark: string | null
  createdAt: string
  updatedAt: string
  componentCount: number
}

export interface ComponentVO {
  id: number
  assetId: number
  componentType: ComponentType
  componentName: string
  specNote: string | null
  warrantyMonths: number | null
  customExpiryDate: string | null
  createdAt: string
  updatedAt: string
}

export interface ExtendedWarrantyVO {
  id: number
  assetId: number
  provider: string
  policyNo: string | null
  startDate: string | null
  endDate: string | null
  amount: number | null
  remark: string | null
  createdAt: string
  updatedAt: string
}

export interface AssetDetailVO extends AssetVO {
  components: ComponentVO[]
  extendedWarranties: ExtendedWarrantyVO[]
}

export interface AssetQueryPayload {
  page?: number
  size?: number
  keyword?: string
  categoryCode?: string
  serviceStatus?: string
}

export interface AssetCreatePayload {
  categoryCode: string
  brandName: string
  seriesName?: string | null
  modelExact?: string | null
  serialNoMask?: string | null
  purchaseChannel?: PurchaseChannel | null
  purchaseDate?: string | null
  receiveDate?: string | null
  invoiceDate?: string | null
  paidAmount?: number | null
  currentRefPrice?: number | null
  serviceStatus?: ServiceStatus
  remark?: string | null
}

export type AssetUpdatePayload = AssetCreatePayload

export interface ComponentCreatePayload {
  componentType: ComponentType
  componentName: string
  specNote?: string | null
  warrantyMonths?: number | null
  customExpiryDate?: string | null
}

export type ComponentUpdatePayload = ComponentCreatePayload

export interface ExtendedWarrantyCreatePayload {
  provider: string
  policyNo?: string | null
  startDate?: string | null
  endDate?: string | null
  amount?: number | null
  remark?: string | null
}

export type ExtendedWarrantyUpdatePayload = ExtendedWarrantyCreatePayload

/* ============================================================================
 * 管理员规则库与官方渠道 (P3) 类型定义
 * ========================================================================== */

export type AuthorityLevel = 1 | 2 | 3 | 4

export type FulfillmentMode = 'REPLACE' | 'REPAIR' | 'ONSITE'

export type StartDateSource = 'INVOICE' | 'RECEIVE' | 'PURCHASE'

export interface RuleComponentVO {
  componentType: ComponentType
  warrantyMonths: number
}

export interface RuleExclusionVO {
  exclusionCode: string
  exclusionLabel: string
}

export interface AdminRuleVO {
  id: number
  ruleCode: string
  versionNo: number
  brandName: string
  categoryCode: string
  authorityLevel: AuthorityLevel
  fulfillmentMode: FulfillmentMode
  effectiveStartDate: string
  effectiveEndDate: string | null
  isPublished: boolean
  publishedAt: string | null
  rowVersion: number
  legacy: boolean
  updatedAt: string
}

export interface AdminRuleDetailVO extends AdminRuleVO {
  applicableModels: string[]
  applicableChannels: PurchaseChannel[]
  startDatePriority: StartDateSource[]
  policySnapshotText: string | null
  sourceUrl: string | null
  components: RuleComponentVO[]
  exclusions: RuleExclusionVO[]
  createdAt: string
}

export interface AdminRuleQueryPayload {
  page?: number
  size?: number
  keyword?: string
  categoryCode?: string
  authorityLevel?: number
  status?: 'ALL' | 'DRAFT' | 'PUBLISHED' | 'WITHDRAWN'
}

export interface AdminRuleSavePayload {
  ruleCode: string
  brandName: string
  categoryCode: string
  authorityLevel: AuthorityLevel
  fulfillmentMode: FulfillmentMode
  applicableModels: string[]
  applicableChannels: string[]
  effectiveStartDate: string
  effectiveEndDate: string | null
  startDatePriority: StartDateSource[]
  policySnapshotText: string | null
  sourceUrl: string | null
  rowVersion?: number
  components: {
    componentType: string
    warrantyMonths: number
  }[]
  exclusions: {
    exclusionCode: string
    exclusionLabel: string
  }[]
}

export interface ChannelPriceVO {
  serviceItemName: string
  componentType: ComponentType | null
  referencePrice: number
  priceNote: string | null
}

export interface AdminChannelVO {
  id: number
  brandName: string
  categoryCode: string
  officialHotline: string | null
  warrantyQueryUrl: string | null
  serviceMapUrl: string | null
  onlineRepairUrl: string | null
  priceCount: number
  updatedAt: string
}

export interface AdminChannelDetailVO extends AdminChannelVO {
  mailRepairGuide: string | null
  remark: string | null
  prices: ChannelPriceVO[]
  createdAt: string
}

export interface AdminChannelQueryPayload {
  page?: number
  size?: number
  keyword?: string
  categoryCode?: string
}

export interface AdminChannelSavePayload {
  brandName: string
  categoryCode: string
  officialHotline: string | null
  warrantyQueryUrl: string | null
  serviceMapUrl: string | null
  onlineRepairUrl: string | null
  mailRepairGuide: string | null
  remark: string | null
  prices: {
    serviceItemName: string
    componentType?: string | null
    referencePrice: number
    priceNote?: string | null
  }[]
}

/* ============================================================================
 * 保修核验 (P4) 类型定义
 * ========================================================================== */

export type VerdictLevel = 1 | 2 | 3 | 4 | 5 | 6

export type VerdictStatus =
  | 'PRELIM_ELIGIBLE'
  | 'PRELIM_INELIGIBLE'
  | 'INSUFFICIENT_INFO'
  | 'MANUAL_VERIFY'

export type WarrantySource = 'RULE' | 'USER' | null

export type FactAnswer = 'TRUE' | 'FALSE' | 'UNKNOWN'

export interface RuleSelectionHit {
  ruleCode: string
  versionNo: number
  authorityLevel: number
  effectiveStartDate: string
  effectiveEndDate: string | null
  sourceUrl: string | null
}

export interface RuleSelectionConflict {
  ruleCode: string
  versionNo: number
  start: string | null
  end: string | null
}

export interface EvidencePackage {
  ruleSelection: {
    applicableDate: string | null
    applicableDateSource: 'PURCHASE' | 'RECEIVE' | 'INVOICE' | null
    prefilteredCount: number
    candidateCount: number
    conflict: RuleSelectionConflict[] | null
    hit: RuleSelectionHit | null
  }
  startDate: {
    value: string | null
    source: string | null
  }
  warranty: {
    source: 'RULE' | 'USER' | null
    componentType: ComponentType | string | null
    months: number | null
    expiryDate: string | null
    fallbackToWhole: boolean
  }
  exclusions: Array<{
    code: string
    label: string
    answer: FactAnswer
    triggered: boolean
  }>
  excludedCodes: string[]
  extendedWarranty: {
    present: boolean
    count: number
  }
}

export interface RedlineVO {
  evaluated: boolean
  reason: 'OK' | 'MISSING_NEW_PRICE' | string
  serviceItemName: string
  repairPrice: number
  newPrice: number | null
  ratio: number | null
  threshold: number
  suggestReplace: boolean
}

export interface NextAction {
  type: 'OFFICIAL_LINK' | string
  hint: string | null
  extendedWarranty?: {
    present: boolean
    count: number
  }
  redline?: RedlineVO
}

export interface VerifyEvaluatePayload {
  assetId: number
  faultComponent: ComponentType
  faultComponentName?: string
  faultDesc?: string
  reportDate: string
  factAnswers?: Record<string, FactAnswer>
  servicePriceId?: number
}

export interface VerifyResultVO {
  recordId: number
  verdictLevel: VerdictLevel
  verdictStatus: VerdictStatus
  ruleCode: string | null
  ruleVersionNo: number | null
  matchedRuleId: number | null
  calcStartDate: string | null
  calcExpDate: string | null
  appliedWarrantyMonths: number | null
  warrantySource: WarrantySource
  reportDate: string
  assetBrandSnapshot: string | null
  assetModelSnapshot: string | null
  evidencePackage: EvidencePackage
  nextAction: NextAction
  createdAt: string
}

export interface ExclusionOptionVO {
  code: string
  label: string
  description?: string | null
}

export interface VerifyRecordQueryPayload {
  assetId?: number
  page?: number
  size?: number
}

export interface VerifyRecordVO {
  id: number
  assetId: number
  assetBrandSnapshot: string | null
  assetModelSnapshot: string | null
  faultComponent: ComponentType | string
  faultComponentName: string | null
  reportDate: string
  verdictLevel: VerdictLevel
  verdictStatus: VerdictStatus
  ruleCode: string | null
  ruleVersionNo: number | null
  calcStartDate: string | null
  calcExpDate: string | null
  createdAt: string
}

export interface VerifyRecordDetailVO {
  id: number
  assetId: number
  userId: number
  assetBrandSnapshot: string | null
  assetModelSnapshot: string | null
  faultComponent: ComponentType | string
  faultComponentName: string | null
  faultDesc: string | null
  reportDate: string
  factAnswers: Record<string, FactAnswer>
  matchedRuleId: number | null
  ruleCode: string | null
  ruleVersionNo: number | null
  calcStartDate: string | null
  calcExpDate: string | null
  appliedWarrantyMonths: number | null
  warrantySource: WarrantySource
  verdictLevel: VerdictLevel
  verdictStatus: VerdictStatus
  evidencePackage: EvidencePackage
  nextAction: NextAction
  createdAt: string
  updatedAt: string
}

export interface OfficialChannelLookupChannelVO {
  id: number
  brandName: string
  categoryCode: string
  officialHotline: string | null
  warrantyQueryUrl: string | null
  serviceMapUrl: string | null
  onlineRepairUrl: string | null
  mailRepairGuide: string | null
}

export interface OfficialChannelLookupPriceVO {
  id: number
  serviceItemName: string
  componentType: ComponentType | null
  referencePrice: number
  priceNote: string | null
}

export interface OfficialChannelLookupVO {
  channel: OfficialChannelLookupChannelVO | null
  prices: OfficialChannelLookupPriceVO[]
}


