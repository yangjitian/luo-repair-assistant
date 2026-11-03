import { COMPONENT_TYPE_LABELS, COMPONENT_TYPE_OPTIONS } from '@/config/asset'
import type { ComponentType } from '@/api/types'

/** 字段上限常量（与后端建表约束严格对齐） */
export const CHANNEL_FIELD_LIMITS = {
  BRAND_NAME: 64,
  CATEGORY_CODE: 32,
  HOTLINE: 32,
  URL: 512,
  REMARK: 255,
  SERVICE_ITEM_NAME: 64,
  PRICE_NOTE: 255,
  REFERENCE_PRICE_INTEGER_MAX: 10,
} as const

/** 外部入口链接定义 */
export interface ChannelEntryLinkDef {
  key: 'warrantyQueryUrl' | 'serviceMapUrl' | 'onlineRepairUrl'
  shortLabel: string
  longLabel: string
  placeholder: string
  hint: string
}

export const CHANNEL_ENTRY_LINKS: ChannelEntryLinkDef[] = [
  {
    key: 'warrantyQueryUrl',
    shortLabel: '保修查询',
    longLabel: '保修状态查询链接',
    placeholder: '例如：https://checkcoverage.apple.com/cn/zh/',
    hint: '以 http:// 或 https:// 开头，最长 512 字符',
  },
  {
    key: 'serviceMapUrl',
    shortLabel: '服务网点',
    longLabel: '服务网点与直营店链接',
    placeholder: '例如：https://www.apple.com.cn/retail/',
    hint: '以 http:// 或 https:// 开头，最长 512 字符',
  },
  {
    key: 'onlineRepairUrl',
    shortLabel: '在线报修',
    longLabel: '在线预约报修链接',
    placeholder: '例如：https://getsupport.apple.com/',
    hint: '以 http:// 或 https:// 开头，最长 512 字符',
  },
]

/** 价目部件选择项：首项为「不限部件」，其余 7 项纯中文标签（禁止裸露英文枚举） */
export interface ChannelComponentOption {
  label: string
  value: ComponentType | ''
}

export const CHANNEL_COMPONENT_OPTIONS: ChannelComponentOption[] = [
  { label: '不限部件', value: '' },
  ...COMPONENT_TYPE_OPTIONS.map((opt) => ({
    label: COMPONENT_TYPE_LABELS[opt.value] ?? opt.label,
    value: opt.value,
  })),
]

/** 价目表说明文案（真实反映经济性红线联动） */
export const PRICE_SECTION_COPY = {
  SECTION_DESC: '维护各部件与维修项目的官方保外指导价格，核验时作为经济性红线判定的基准。',
  EMPTY_DESC: '还没有价格条目。保外维修价目是核验时经济性红线的唯一价格来源，建议至少录入一条。',
  REPLACE_NOTICE: '保存时会整表替换该渠道下的全部价目。',
} as const
