import type { ComponentType, PurchaseChannel, ServiceStatus } from '@/api/types'

export const SERVICE_STATUS_LABELS: Record<ServiceStatus, string> = {
  NORMAL: '正常服役',
  FAULTY: '故障待修',
  INQUIRING: '咨询中',
  SOLD: '已转手',
  SCRAPPED: '已报废',
}

export const SERVICE_STATUS_OPTIONS: Array<{ label: string; value: ServiceStatus }> = [
  { label: '正常服役', value: 'NORMAL' },
  { label: '故障待修', value: 'FAULTY' },
  { label: '咨询中', value: 'INQUIRING' },
  { label: '已转手', value: 'SOLD' },
  { label: '已报废', value: 'SCRAPPED' },
]

export const PURCHASE_CHANNEL_LABELS: Record<PurchaseChannel, string> = {
  OFFICIAL: '官方渠道',
  AUTH_STORE: '授权专营',
  THIRD_PARTY: '第三方平台',
  OVERSEAS: '海外代购',
  SECOND_HAND: '二手转让',
}

export const PURCHASE_CHANNEL_OPTIONS: Array<{ label: string; value: PurchaseChannel }> = [
  { label: '官方渠道', value: 'OFFICIAL' },
  { label: '授权专营', value: 'AUTH_STORE' },
  { label: '第三方平台', value: 'THIRD_PARTY' },
  { label: '海外代购', value: 'OVERSEAS' },
  { label: '二手转让', value: 'SECOND_HAND' },
]

export const COMPONENT_TYPE_LABELS: Record<ComponentType, string> = {
  WHOLE: '整机',
  MAINBOARD: '主板',
  PANEL: '屏幕面板',
  BATTERY: '电池',
  ADAPTER: '电源适配器',
  CHARGING_CASE: '充电盒',
  EARBUD_UNIT: '耳机单元',
}

export const COMPONENT_TYPE_OPTIONS: Array<{ label: string; value: ComponentType }> = [
  { label: '整机', value: 'WHOLE' },
  { label: '主板', value: 'MAINBOARD' },
  { label: '屏幕面板', value: 'PANEL' },
  { label: '电池', value: 'BATTERY' },
  { label: '电源适配器', value: 'ADAPTER' },
  { label: '充电盒', value: 'CHARGING_CASE' },
  { label: '耳机单元', value: 'EARBUD_UNIT' },
]
