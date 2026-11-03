import type { AuthorityLevel, FulfillmentMode } from '@/api/types'

export type RuleStatus = 'DRAFT' | 'PUBLISHED' | 'WITHDRAWN'

export const AUTHORITY_LEVEL_MAP: Record<AuthorityLevel, { label: string; desc: string }> = {
  1: { label: '国家法定三包', desc: '法律法规强行标准，具有最高判定权威' },
  2: { label: '品牌官方政策', desc: '厂商公开政策，全渠道官方售后标准' },
  3: { label: '销售渠道政策', desc: '指定授权专营或自营平台承诺标准' },
  4: { label: '第三方保修协议', desc: '第三方平台或延保服务商条款' },
}

export const AUTHORITY_LEVEL_OPTIONS = [
  { value: 1, label: '1 国家法定三包', desc: AUTHORITY_LEVEL_MAP[1].desc },
  { value: 2, label: '2 品牌官方政策', desc: AUTHORITY_LEVEL_MAP[2].desc },
  { value: 3, label: '3 销售渠道政策', desc: AUTHORITY_LEVEL_MAP[3].desc },
  { value: 4, label: '4 第三方保修协议', desc: AUTHORITY_LEVEL_MAP[4].desc },
]

export const RULE_STATUS_LABELS: Record<RuleStatus, string> = {
  DRAFT: '草稿',
  PUBLISHED: '已发布',
  WITHDRAWN: '已撤回',
}

export const FULFILLMENT_MODE_LABELS: Record<FulfillmentMode, string> = {
  REPAIR: '免费维修',
  REPLACE: '整机换新',
  ONSITE: '上门维修',
}

export const FULFILLMENT_MODE_OPTIONS: Array<{ value: FulfillmentMode; label: string }> = [
  { value: 'REPAIR', label: '免费维修' },
  { value: 'REPLACE', label: '整机换新' },
  { value: 'ONSITE', label: '上门维修' },
]

export const PUBLISH_CHECK_ITEMS = [
  {
    id: 'source_url',
    text: '政策来源链接已填写，且以 http:// 或 https:// 开头',
  },
  {
    id: 'version_interval',
    text: '同一规则编码的上一版本已收口，本版起始日晚于上一版',
  },
  {
    id: 'non_overlapping',
    text: '同品牌、同品类、同权威等级的其他已发布规则，生效区间不重叠',
  },
] as const

export const RULE_CODE_REGEX = /^[A-Z][A-Z0-9_]{1,31}$/
export const EXCLUSION_CODE_REGEX = /^[A-Z0-9_]{1,32}$/

export const WARRANTY_MONTHS_MIN = 0
export const WARRANTY_MONTHS_MAX = 600

export function getAuthorityLevelLabel(level: AuthorityLevel): string {
  const item = AUTHORITY_LEVEL_MAP[level]
  return item ? `${level} ${item.label}` : String(level)
}
