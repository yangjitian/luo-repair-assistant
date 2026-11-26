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

/** 商品档案类型定义 */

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
  subBrand?: string | null
  modelId?: string | null
  seriesName: string | null
  modelExact: string | null
  serialNoMask: string | null
  purchaseChannel: PurchaseChannel | null
  /** 销售地区（后端详情 VO 目前不回传，编辑页无法回填，留空即保持原值） */
  salesRegion?: string | null
  purchaseDate: string | null
  receiveDate: string | null
  invoiceDate: string | null
  activationDate?: string | null
  unauthorizedRepair?: boolean | null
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
  warrantyType?: string | null
  deductibleAmount?: number | null
  claimLimitCount?: number | null
  claimRemainingCount?: number | null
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
  subBrand?: string | null
  modelId?: string | null
  seriesName?: string | null
  modelExact?: string | null
  serialNoMask?: string | null
  purchaseChannel?: PurchaseChannel | null
  /** 销售地区，取值受后端 @Pattern 约束；为空时引擎会判定 MISSING_REGION（L3 信息不足） */
  salesRegion?: string | null
  purchaseDate?: string | null
  receiveDate?: string | null
  invoiceDate?: string | null
  activationDate?: string | null
  unauthorizedRepair?: boolean | null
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
  warrantyType?: string | null
  deductibleAmount?: number | null
  claimLimitCount?: number | null
  claimRemainingCount?: number | null
  startDate?: string | null
  endDate?: string | null
  amount?: number | null
  remark?: string | null
}

export type ExtendedWarrantyUpdatePayload = ExtendedWarrantyCreatePayload

/** 规则展示辅助与管理端新架构类型定义 */

export type StartDateSource = 'INVOICE' | 'RECEIVE' | 'PURCHASE' | 'ACTIVATION'

export interface OfficialServiceLinksVO {
  brand: string | null
  brandCn: string | null
  warrantyQueryUrl: string | null
  serviceCenterUrl: string | null
  sparePartPriceUrl: string | null
  officialSupportPhone: string | null
  recallAnnouncementUrl: string | null
}

export interface BrandPolicyVO {
  id: number
  brand: string
  brandCn: string
  subBrands: string[]
  baseWarrantyDays: number
  warrantyStartRule: string
  allowNoInvoice: boolean
  noInvoiceRule: string
  laborIncluded: boolean
  laborFeeByPart: Record<string, number>
  careServiceRules: Record<string, unknown>
  warrantyQueryUrl: string | null
  serviceCenterUrl: string | null
  sparePartPriceUrl: string | null
  officialSupportPhone: string | null
  status: 'ACTIVE' | 'DISABLED'
  updatedBy?: number | null
  createdAt?: string
  updatedAt?: string
}

export interface AdminBrandSavePayload {
  brand: string
  brandCn: string
  subBrands: string[]
  baseWarrantyDays: number
  warrantyStartRule: string
  allowNoInvoice: boolean
  noInvoiceRule: string
  laborIncluded: boolean
  laborFeeByPart: Record<string, number>
  careServiceRules: Record<string, unknown>
  warrantyQueryUrl: string | null
  serviceCenterUrl: string | null
  sparePartPriceUrl: string | null
  officialSupportPhone: string | null
  status: 'ACTIVE' | 'DISABLED'
}

export interface AdminPartPriceDTO {
  id?: number | null
  partKey: string
  partCategory?: string | null
  partDetail?: string | null
  officialPrice: number | null
  promoPrice?: number | null
  promoCondition?: string | null
  variantLabel?: string | null
  pricingMode?: 'STANDARD' | 'BY_VARIANT' | 'OTHER_DAMAGE' | string
  laborFee?: number | null
  priceNote?: string | null
  status?: string | null
}

export interface AdminModelVO {
  modelId: string
  brand: string
  serviceBrand: string
  subBrand: string | null
  series: string | null
  modelName: string
  releaseDate: string | null
  launchPrice: number | null
  resaleValue: number | null
  resaleValueRange: number[]
  formFactor: 'bar' | 'foldable'
  osSupported: boolean
  tier: 'P0' | 'P1' | 'P2'
  verified: boolean
  status: 'ACTIVE' | 'INACTIVE'
  aliases: string[]
  priceCount: number
  missingPrice: boolean
  missingResale: boolean
  updatedAt: string | null
}

export interface AdminModelDetailVO {
  modelId: string
  brand: string
  serviceBrand: string
  subBrand: string | null
  series: string | null
  modelName: string
  releaseDate: string | null
  launchPrice: number | null
  resaleValue: number | null
  resaleValueRange: number[]
  formFactor: 'bar' | 'foldable'
  osSupported: boolean
  tier: 'P0' | 'P1' | 'P2'
  verified: boolean
  status: 'ACTIVE' | 'INACTIVE'
  sourceUrl: string | null
  aliases: string[]
  prices: AdminPartPriceDTO[]
}

export interface AdminModelQueryPayload {
  brand?: string
  series?: string
  keyword?: string
  tier?: string
  status?: string
  gapType?: 'ALL' | 'MISSING_PRICE' | 'MISSING_RESALE' | 'UNVERIFIED' | 'ANY_GAP'
  page?: number
  size?: number
}

export interface AdminModelSavePayload {
  modelId?: string | null
  brand: string
  serviceBrand?: string | null
  subBrand?: string | null
  series?: string | null
  modelName: string
  releaseDate?: string | null
  launchPrice?: number | null
  resaleValue?: number | null
  resaleValueRange?: number[]
  formFactor: 'bar' | 'foldable'
  osSupported: boolean
  tier: 'P0' | 'P1' | 'P2'
  verified: boolean
  status: 'ACTIVE' | 'INACTIVE'
  sourceUrl?: string | null
  aliases: string[]
  prices: AdminPartPriceDTO[]
  unmatchedQueueId?: number | null
}

export interface AdminModelImportPayload {
  mode: 'UPSERT' | 'INSERT_ONLY'
  dryRun: boolean
  items: AdminModelSavePayload[]
}

export interface AdminModelImportResultVO {
  totalCount: number
  insertCount: number
  updateCount: number
  skippedCount: number
  errorCount: number
  committed: boolean
  errors: Array<{
    index: number
    modelId: string | null
    modelName: string | null
    reason: string
  }>
}

export interface RecallProgramVO {
  id: number
  programName: string
  brand: string
  modelId: string | null
  modelPattern: string | null
  applicableModels: string[]
  faultComponent: string
  faultPattern: string | null
  symptomKeywords: string[]
  freeUntilDays: number | null
  claimCondition: string | null
  announcementUrl: string | null
  effectiveStartDate: string | null
  effectiveEndDate: string | null
  enabled: boolean
  updatedAt: string | null
}

export interface AdminRecallSavePayload {
  programName: string
  brand: string
  applicableModels: string[]
  faultComponent: string
  symptomKeywords: string[]
  freeUntilDays: number | null
  claimCondition: string | null
  announcementUrl: string | null
  effectiveStartDate: string | null
  effectiveEndDate: string | null
  enabled: boolean
}

export interface DecisionConfigItem {
  id: number | null
  configKey: string
  configName: string
  configValue: Record<string, unknown>
  description: string | null
  updatedBy?: number | null
  updatedAt?: string | null
}

export interface PublicDecisionConfigVO {
  replacement_thresholds?: {
    strong_recommend_ratio: number
    consider_ratio: number
    exceed_damaged_resale: boolean
  }
  damage_deduction_weights?: Record<string, number>
  brand_depreciation_curves?: {
    default: Array<{ max_months: number; factor: number }>
    brands?: Record<string, Array<{ max_months: number; factor: number }>>
  }
}

export interface UnmatchedQueueVO {
  id: number
  rawBrand: string | null
  rawModel: string
  normalizedKey: string
  hitCount: number
  lastQueriedAt: string
  status: 'PENDING' | 'ADDED' | 'IGNORED'
  linkedModelId: string | null
}

export interface AdminDashboardOverviewVO {
  totalVerifyCount: number
  totalModelCount: number
  pricedModelCount: number
  p0ModelCount: number
  p0PricedCount: number
  p0CoverageRate: number
  pendingUnmatchedCount: number
  activeRecallCount: number
  tierDistribution: Array<{
    tier: number
    label: string
    count: number
    ratio: number
  }>
  topFaultComponents: Array<{
    componentType: string
    label: string
    count: number
  }>
  topUnmatchedModels: UnmatchedQueueVO[]
}

export interface AdminAuditLogQueryPayload {
  brand?: string
  model?: string
  verdictLevel?: number
  degradedOnly?: boolean
  startDate?: string
  endDate?: string
  page?: number
  size?: number
}

export interface AdminAuditLogVO {
  id: number
  userMask: string
  assetBrandSnapshot: string | null
  assetModelSnapshot: string | null
  decisionFunnelVersion: string
  verdictLevel: number
  verdictStatus: string | null
  overallVerdict: string | null
  overallAdvice: string | null
  coreReason: string | null
  dataSourceGrade: string | null
  degraded: boolean
  faultComponent: string | null
  faultComponentName: string | null
  estimatedOfficialRepairFee: number | null
  currentResaleValue: number | null
  intactResaleValue: number | null
  replaceRecommendation: string | null
  replaceReason: string | null
  calcStartDate: string | null
  calcExpDate: string | null
  reportDate: string | null
  faultDispositions?: FaultItemDispositionVO[] | null
  factAnswers?: Record<string, string> | null
  createdAt: string
}

/** 保修核验类型定义 */

export type VerdictLevel = 0 | 1 | 2 | 3 | 4 | 5 | 6

export type VerdictStatus =
  | 'PRELIM_ELIGIBLE'
  | 'PRELIM_INELIGIBLE'
  | 'INSUFFICIENT_INFO'
  | 'MANUAL_VERIFY'

export type WarrantySource = 'RULE' | 'USER' | null

export type FactAnswer = 'TRUE' | 'FALSE' | 'UNKNOWN' | 'UNANSWERED'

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
    applicableDateSource: StartDateSource | null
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
  officialBackfill?: OfficialBackfillEvidence | null
  reasonCodes?: string[] | null
  primaryReasonCode?: string | null
  evidenceGrade?: string | null
  missingDimensions?: string[] | null
  winners?: Array<{
    authorityLevel: number
    ruleCode: string | null
    versionNo: number | null
    expireDate: string | null
    periodMonths: number | null
    isStatutory: boolean
    note: string | null
  }> | null
  params?: Record<string, unknown> | null
}

export interface OfficialBackfillEvidence {
  recordId: number | null
  checkSource: string | null
  resultStatus: string | null
  coverageScope: string | null
  officialExpiryDate: string | null
  checkedOn: string | null
  systemExpiryDate: string | null
  diffDays: number | null
  comparison: 'MATCH' | 'MISMATCH' | 'NOT_FOUND' | 'OTHER' | 'NOT_PARTICIPATED' | string | null
  isValid: boolean
  invalidReason: string | null
  participated: boolean
  downgradeLifted: boolean
  recheckSuggested: boolean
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
  reused?: boolean
  sourceRecordId?: number | null
}

export interface FaultItemPayload {
  faultCode: string
  faultName: string
  faultGroup?: string
  componentType: string
  faultAttribution?: 'NON_HUMAN' | 'HUMAN_DAMAGE' | 'PENDING' | 'SOFTWARE' | string
  severity?: 'LOW' | 'MEDIUM' | 'HIGH' | string
  customText?: string
}

export interface FaultItemDispositionVO {
  faultCode: string
  faultName: string
  faultGroup?: string
  componentType: string
  faultAttribution: string
  severity: string
  hitTier: number
  verdictAction: string
  actionName?: string
  actionDesc?: string
  officialPartPrice?: number | null
  officialLaborFee?: number | null
  officialTotalFee?: number | null
  thirdPartyEstFee?: number | null
  insuranceDeductible?: number | null
  finalRefFee?: number | null
  reasonSummary: string
  sortOrder: number
}

export interface VerifyEvaluatePayload {
  assetId?: number
  brandName?: string
  subBrand?: string
  modelExact?: string
  modelId?: string
  purchaseChannel?: string
  proofType?: string
  startDate?: string
  warrantyType?: string
  warrantyEndDate?: string
  deductibleAmount?: number
  faultComponent?: ComponentType | string
  faultComponentName?: string
  faultDesc?: string
  faultItems?: FaultItemPayload[]
  unauthorizedRepair?: boolean
  reportDate?: string
  factAnswers?: Record<string, FactAnswer>
  servicePriceId?: number
  saveRecord?: boolean
}

export interface ResaleDeductionItemVO {
  componentType: string
  componentLabel: string
  faultName: string
  deductionRatio: number
  deductionAmount: number
  reason: string
}

export interface ResaleAssessmentVO {
  modelId: string | null
  modelName: string | null
  resaleAvailable: boolean
  intactResaleValue: number | null
  currentResaleValue: number | null
  damageDeductionAmount: number | null
  damageDeductionRatio: number | null
  resaleFloorApplied: boolean
  resaleFloorValue: number | null
  launchPrice: number | null
  ageYears: number | null
  ageDepreciationFactor: number | null
  resaleSource: string | null
  resaleSourceDesc: string | null
  fromNetwork: boolean
  deductionItems: ResaleDeductionItemVO[]
}

export interface ResaleEstimatePayload {
  modelId?: string
  brandName?: string
  modelExact?: string
  startDate?: string
  reportDate?: string
  faultItems?: FaultItemPayload[]
}

export interface VerifyResultVO {
  recordId?: number | null
  assetId?: number | null
  decisionFunnelVersion?: string | null
  overallVerdict?: string | null
  overallAdvice?: string | null
  coreReason?: string | null
  dataSourceGrade?: string | null
  faultDispositions?: FaultItemDispositionVO[] | null
  estimatedOfficialRepairFee?: number | null
  resaleAssessment?: ResaleAssessmentVO | null
  repairToIntactRatio?: number | null
  repairToCurrentRatio?: number | null
  replaceRecommendation?: 'NONE' | 'CONSIDER' | 'STRONG_RECOMMEND' | string | null
  replaceReason?: string | null
  replaceConsiderRatio?: number | null
  replaceRecommendRatio?: number | null
  officialServiceLinks?: OfficialServiceLinksVO | null
  verdictLevel: VerdictLevel
  verdictStatus: string
  ruleCode: string | null
  ruleVersionNo: number | null
  matchedRuleId: number | null
  matchedRuleIds: string[] | null
  primaryReasonCode: string | null
  reasonCodes: string[] | null
  evidenceGrade: string | null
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
  decisionFunnelVersion?: string | null
  overallVerdict?: string | null
  overallAdvice?: string | null
  faultComponent: ComponentType | string
  faultComponentName: string | null
  reportDate: string
  verdictLevel: VerdictLevel
  verdictStatus: string
  primaryReasonCode: string | null
  ruleCode: string | null
  ruleVersionNo: number | null
  matchedRuleIds: string[] | null
  calcStartDate: string | null
  calcExpDate: string | null
  inputFingerprint: string | null
  createdAt: string
}

export interface VerifyRecordDetailVO {
  id: number
  assetId: number
  userId: number
  assetBrandSnapshot: string | null
  assetModelSnapshot: string | null
  decisionFunnelVersion?: string | null
  overallVerdict?: string | null
  overallAdvice?: string | null
  coreReason?: string | null
  dataSourceGrade?: string | null
  faultDispositions?: FaultItemDispositionVO[] | null
  estimatedOfficialRepairFee?: number | null
  resaleAssessment?: ResaleAssessmentVO | null
  repairToIntactRatio?: number | null
  repairToCurrentRatio?: number | null
  replaceRecommendation?: 'NONE' | 'CONSIDER' | 'STRONG_RECOMMEND' | string | null
  replaceReason?: string | null
  replaceConsiderRatio?: number | null
  replaceRecommendRatio?: number | null
  officialServiceLinks?: OfficialServiceLinksVO | null
  faultComponent: ComponentType | string
  faultComponentName: string | null
  faultDesc: string | null
  primaryReasonCode: string | null
  reportDate: string
  factAnswers: Record<string, FactAnswer>
  factAnswerMeta: Record<string, unknown> | null
  matchedRuleId: number | null
  matchedRuleIds: string[] | null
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

export interface CategoryVO {
  code: string
  name: string
}

export interface VerifyRecordExportVO {
  recordId: number
  brandName: string
  categoryCode: string
  modelExact: string | null
  salesRegion: string | null
  sourceType: string | null
  purchaseDate: string | null
  receiveDate: string | null
  invoiceDate: string | null
  activationDate: string | null
  reportDate: string
  verdictLevel: VerdictLevel
  verdictStatus: string
  primaryReasonCode: string | null
  reasonCodes: string[]
  calcStartDate: string | null
  calcExpDate: string | null
  appliedWarrantyMonths: number | null
  warrantySource: string | null
  faultComponent: string
  faultComponentName: string | null
  ruleCode: string | null
  ruleVersionNo: number | null
  matchedRuleIds: string[]
  officialDomain: string | null
  clauseNo: string | null
  verifiedDate: string | null
  authorityLevel: number | null
  factAnswers: Record<string, string>
  officialBackfill?: OfficialBackfillEvidence | null
  revokedNoticeCode?: string | null
  hasActiveRedline?: boolean
  redlineRelation?: string | null
  redlineRepairPrice?: number | null
  redlineNewPrice?: number | null
  redlineRatio?: number | null
  redlineSourceType?: string | null
  createdAt: string
}

export interface PhoneModelVO {
  modelId: string
  brand: string
  subBrand?: string | null
  series?: string | null
  modelName: string
  releaseDate?: string | null
  launchPrice?: number | null
  resaleValue?: number | null
  osSupported?: boolean | null
  isFoldable?: boolean | null
  sourceUrl?: string | null
  queriedDate?: string | null
  aliases?: string | null
}




