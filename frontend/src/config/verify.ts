import type { ComponentType, FactAnswer, StartDateSource, VerdictLevel } from '@/api/types'
import { COMPONENT_TYPE_LABELS } from '@/config/asset'

export const VERDICT_TEXT: Record<VerdictLevel, string> = {
  1: '需人工核实',
  2: '初步不符合',
  3: '信息不足',
  4: '初步不符合',
  5: '需人工核实',
  6: '初步符合',
}

export const VERDICT_TONE: Record<VerdictLevel, string> = {
  1: 'l1',
  2: 'l2',
  3: 'l3',
  4: 'l4',
  5: 'l5',
  6: 'l6',
}

export const FAULT_COMPONENT_OPTIONS: Array<{ value: ComponentType; label: string; desc: string }> = [
  { value: 'WHOLE', label: COMPONENT_TYPE_LABELS.WHOLE, desc: '整机层面的综合故障' },
  { value: 'MAINBOARD', label: COMPONENT_TYPE_LABELS.MAINBOARD, desc: '主板与核心电路' },
  { value: 'PANEL', label: COMPONENT_TYPE_LABELS.PANEL, desc: '显示与触控模组' },
  { value: 'BATTERY', label: COMPONENT_TYPE_LABELS.BATTERY, desc: '内置电池与电芯' },
  { value: 'ADAPTER', label: COMPONENT_TYPE_LABELS.ADAPTER, desc: '原配充电头' },
  { value: 'CHARGING_CASE', label: COMPONENT_TYPE_LABELS.CHARGING_CASE, desc: '无线耳机充电盒' },
  { value: 'EARBUD_UNIT', label: COMPONENT_TYPE_LABELS.EARBUD_UNIT, desc: '左耳或右耳' },
]

export const FACT_ANSWER_LABELS: Record<FactAnswer, string> = {
  TRUE: '是',
  FALSE: '否',
  UNKNOWN: '不确定',
}

export const START_DATE_SOURCE_LABELS: Record<StartDateSource, string> = {
  INVOICE: '开票日',
  RECEIVE: '签收日',
  PURCHASE: '购买日',
}

export const WARRANTY_SOURCE_LABELS: Record<'RULE' | 'USER', string> = {
  RULE: '规则默认',
  USER: '用户手填',
}

/**
 * 部件展示中文名统一解析，无映射时回退原编码
 */
export function getComponentTypeLabel(code?: string | null): string {
  if (!code) return '—'
  return (COMPONENT_TYPE_LABELS as Record<string, string>)[code] ?? code
}

/**
 * 基于 UTC 计算两个 YYYY-MM-DD 之间相差的天数 (target - base)
 */
export function diffUtcDays(targetDateStr: string, baseDateStr: string): number {
  const targetMs = Date.parse(`${targetDateStr}T00:00:00Z`)
  const baseMs = Date.parse(`${baseDateStr}T00:00:00Z`)
  if (Number.isNaN(targetMs) || Number.isNaN(baseMs)) return 0
  return Math.floor((targetMs - baseMs) / 86400000)
}
