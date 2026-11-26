import type { FactAnswer, StartDateSource, VerdictLevel } from '@/api/types'
import { COMPONENT_TYPE_LABELS } from '@/config/asset'

export const VERDICT_TEXT: Record<VerdictLevel, string> = {
  0: '信息需核验',
  1: '法定/官方免费',
  2: '商业保障理赔',
  3: '建议自费维修',
  4: '初步不符合',
  5: '需人工核实',
  6: '初步符合',
}

export const VERDICT_TONE: Record<VerdictLevel, string> = {
  0: 'tier0',
  1: 'tier1',
  2: 'tier2',
  3: 'tier3',
  4: 'l4',
  5: 'l5',
  6: 'tier1',
}

export const FACT_ANSWER_LABELS: Record<FactAnswer, string> = {
  TRUE: '是',
  FALSE: '否',
  UNKNOWN: '未知',
  UNANSWERED: '未答',
}

export const START_DATE_SOURCE_LABELS: Record<StartDateSource, string> = {
  INVOICE: '开票日',
  RECEIVE: '签收日',
  PURCHASE: '购买日',
  ACTIVATION: '激活日',
}

/**
 * 部件展示中文名统一解析，无映射时回退原编码
 */
export function getComponentTypeLabel(code?: string | null): string {
  if (!code) return '—'
  return (COMPONENT_TYPE_LABELS as Record<string, string>)[code] ?? code
}
