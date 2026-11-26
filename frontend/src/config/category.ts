/**
 * 设备品类 8 码白名单与标准映射。
 *
 * 规范红线：
 * 1. 品类 8 码唯一权威全集严格受限于：PHONE / TABLET / LAPTOP / WATCH / AUDIO / CAMERA / APPLIANCE / OTHER；
 * 2. 严禁引入第 9 个品类码（如 DESKTOP / EARPHONE / TV）；
 * 3. 动态字典接口返回的条目必须与本 8 码白名单进行严格交叉校验；
 *    白名单外未知编码降级为通用提示（'其他品类'），绝不渲染裸编码。
 */

const CATEGORY_WHITELIST = [
  'PHONE',
  'TABLET',
  'LAPTOP',
  'WATCH',
  'AUDIO',
  'CAMERA',
  'APPLIANCE',
  'OTHER',
] as const

export const CATEGORY_LABELS: Record<string, string> = {
  PHONE: '智能手机',
  TABLET: '平板电脑',
  LAPTOP: '笔记本电脑',
  WATCH: '智能手表 / 手环',
  AUDIO: '无线耳机 / 音响',
  CAMERA: '摄影摄像',
  APPLIANCE: '家用电器',
  OTHER: '其他数码',
}

export const CATEGORY_OPTIONS = Object.entries(CATEGORY_LABELS).map(([value, label]) => ({
  value,
  label,
}))

/**
 * 校验指定品类编码是否在 8 码白名单中。
 */
export function isWhitelistedCategory(code?: string | null): boolean {
  if (!code) return false
  return (CATEGORY_WHITELIST as readonly string[]).includes(code.trim().toUpperCase())
}

/**
 * 获取品类中文显示标签（严格交叉校验白名单，未知编码安全降级，绝不渲染裸编码）。
 */
export function getCategoryLabel(code?: string | null): string {
  if (!code) return '—'
  const normalized = code.trim().toUpperCase()
  if (isWhitelistedCategory(normalized)) {
    return CATEGORY_LABELS[normalized] ?? '其他数码'
  }
  return '其他数码'
}
