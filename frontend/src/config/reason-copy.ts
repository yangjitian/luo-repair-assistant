/**
 * 保修核验原因码唯一文案表。
 *
 * 规范约束：
 * 1. 使用 ReasonCode 字面量联合类型与 Record<ReasonCode, string> 穷举约束；
 *    若后端新增原因码而前端未补充文案，vue-tsc 类型检查将直接编译失败。
 * 2. 占位符格式如 {months}、{days}；取不到参数时自动降级为不含占位符的通用句。
 * 3. 旧记录缺原因码时，按评定等级固定文案兜底。
 * 4. 严禁包含营销夸大与违规承诺用语。
 * 5. 经济性红线措辞严格使用「倾向」，不使用「建议」。
 */

export type ReasonCode =
  // L1: 无适用规则 (6码)
  | 'NO_RULE_FOR_BRAND'
  | 'NO_RULE_FOR_SPEC'
  | 'NO_RULE_IN_PERIOD'
  | 'RULE_NO_COVERAGE'
  | 'COMPONENT_NOT_IN_DICT'
  | 'CATEGORY_NOT_COVERED'
  // L2: 免责排除 / 不予保修 (2码)
  | 'EXCLUSION_HIT'
  | 'NOT_TRANSFERABLE'
  // L3: 待补信息 (5码)
  | 'MISSING_MODEL'
  | 'MISSING_REGION'
  | 'MISSING_CHANNEL'
  | 'MISSING_CATEGORY_DETAIL'
  | 'MISSING_START_DATE'
  // L4: 已过保 (1码)
  | 'OUT_OF_WARRANTY'
  // L5: 存疑 / 人工介入 (10码)
  | 'RULE_CONFLICT'
  | 'POLICY_VERSION_AMBIGUOUS'
  | 'OFFICIAL_MISMATCH'
  | 'OFFICIAL_NOT_FOUND'
  | 'TRANSFER_POLICY_UNKNOWN'
  | 'REFURBISHED_NOT_MODELED'
  | 'EXCLUSION_UNCERTAIN'
  | 'EXTENDED_WARRANTY_ACTIVE'
  | 'CHANNEL_PROMISE_ACTIVE'
  | 'USER_PERIOD_UNPROVEN'
  // 附带提示码 (6码)
  | 'RULE_STALE_NOTICE'
  | 'STATUTORY_FLOOR_APPLIED'
  | 'STATUTORY_ONLY'
  | 'USER_PERIOD_DIFFERS'
  | 'EXTENDED_WARRANTY_NOTE'
  | 'CHANNEL_PROMISE_NOTE'

/**
 * 30 个标准原因码文案模板表（含占位符定义）。
 */
export const REASON_COPY_MAP: Record<ReasonCode, string> = {
  // L1: 无适用规则
  NO_RULE_FOR_BRAND: '品牌未建立任何保修政策，请联系品牌官方客服确认。',
  NO_RULE_FOR_SPEC: '未找到匹配当前型号、销售地区或渠道的保修政策。',
  NO_RULE_IN_PERIOD: '购买或适用日期处于政策版本空档期，暂无生效规则。',
  RULE_NO_COVERAGE: '命中保修规则，但政策不覆盖当前申请的故障部件。',
  COMPONENT_NOT_IN_DICT: '核验部件不在标准部件字典中，无法推算保修期。',
  CATEGORY_NOT_COVERED: '品类不在系统支持的保障范围内。',

  // L2: 免责排除 / 不予保修
  EXCLUSION_HIT: '命中了规则的免责条款，不享受免费保修服务。',
  NOT_TRANSFERABLE: '规则明确二手转让设备不享受保修权益。',

  // L3: 待补信息
  MISSING_MODEL: '缺少具体型号信息，请补充型号后重新核验。',
  MISSING_REGION: '缺少购买或销售地区信息，请补充后重新核验。',
  MISSING_CHANNEL: '缺少购买渠道信息，请补充渠道后重新核验。',
  MISSING_CATEGORY_DETAIL: '缺少品类细分类型，请补充具体分类。',
  MISSING_START_DATE: '缺少保修起算日期，无法推算保修到期日。',

  // L4: 已过保
  OUT_OF_WARRANTY: '保修期限已届满（保修期 {months} 个月，超期 {days} 天）。',

  // L5: 存疑 / 人工介入
  RULE_CONFLICT: '存在同层生效规则冲突，需要人工进一步核对。',
  POLICY_VERSION_AMBIGUOUS: '政策版本适用区间存在歧义，需要人工介入判定。',
  OFFICIAL_MISMATCH: '官方查询结果与系统规则判定不一致，需要人工核实。',
  OFFICIAL_NOT_FOUND: '官方渠道未查询到有效保修记录，建议核对序列号。',
  TRANSFER_POLICY_UNKNOWN: '二手转让保修政策未明确规定，需要咨询官方客服。',
  REFURBISHED_NOT_MODELED: '翻新或官翻设备保修规则未建模，需参考具体凭证。',
  EXCLUSION_UNCERTAIN: '存在未确认或存疑的免责条款，需要进一步核实。',
  EXTENDED_WARRANTY_ACTIVE: '厂商标准保修已届满，但登记了有效延保服务。',
  CHANNEL_PROMISE_ACTIVE: '厂商保修已届满，但购买渠道承诺的服务仍在保障期内。',
  USER_PERIOD_UNPROVEN: '用户登记的保修期限缺少有效凭证依据支持。',

  // 附带提示码 (不改变评级)
  RULE_STALE_NOTICE: '依据的保修规则已超过常规复核周期（超过 {days} 天）。',
  STATUTORY_FLOOR_APPLIED: '已适用法定三包兜底标准推算保修期限。',
  STATUTORY_ONLY: '仅享受国家法定三包基本保障，非厂商特定承诺。',
  USER_PERIOD_DIFFERS: '用户登记的保修期限与标准规则不一致，已按登记期限计算。',
  EXTENDED_WARRANTY_NOTE: '该设备附带延保保障提示，维修时可出示延保凭证。',
  CHANNEL_PROMISE_NOTE: '该设备附带购买渠道特殊服务承诺。',
}

/**
 * 降级用通用文案表（当占位符取不到对应结构化参数时使用）。
 */
export const REASON_COPY_FALLBACK_MAP: Record<ReasonCode, string> = {
  NO_RULE_FOR_BRAND: '品牌未建立任何保修政策，请联系品牌官方客服确认。',
  NO_RULE_FOR_SPEC: '未找到匹配当前型号、销售地区或渠道的保修政策。',
  NO_RULE_IN_PERIOD: '购买或适用日期处于政策版本空档期，暂无生效规则。',
  RULE_NO_COVERAGE: '命中保修规则，但政策不覆盖当前申请的故障部件。',
  COMPONENT_NOT_IN_DICT: '核验部件不在标准部件字典中，无法推算保修期。',
  CATEGORY_NOT_COVERED: '品类不在系统支持的保障范围内。',
  EXCLUSION_HIT: '命中了规则的免责条款，不享受免费保修服务。',
  NOT_TRANSFERABLE: '规则明确二手转让设备不享受保修权益。',
  MISSING_MODEL: '缺少具体型号信息，请补充型号后重新核验。',
  MISSING_REGION: '缺少购买或销售地区信息，请补充后重新核验。',
  MISSING_CHANNEL: '缺少购买渠道信息，请补充渠道后重新核验。',
  MISSING_CATEGORY_DETAIL: '缺少品类细分类型，请补充具体分类。',
  MISSING_START_DATE: '缺少保修起算日期，无法推算保修到期日。',
  OUT_OF_WARRANTY: '保修期限已届满或不在规则保障范围内。',
  RULE_CONFLICT: '存在同层生效规则冲突，需要人工进一步核对。',
  POLICY_VERSION_AMBIGUOUS: '政策版本适用区间存在歧义，需要人工介入判定。',
  OFFICIAL_MISMATCH: '官方查询结果与系统规则判定不一致，需要人工核实。',
  OFFICIAL_NOT_FOUND: '官方渠道未查询到有效保修记录，建议核对序列号。',
  TRANSFER_POLICY_UNKNOWN: '二手转让保修政策未明确规定，需要咨询官方客服。',
  REFURBISHED_NOT_MODELED: '翻新或官翻设备保修规则未建模，需参考具体凭证。',
  EXCLUSION_UNCERTAIN: '存在未确认或存疑的免责条款，需要进一步核实。',
  EXTENDED_WARRANTY_ACTIVE: '厂商标准保修已届满，但登记了有效延保服务。',
  CHANNEL_PROMISE_ACTIVE: '厂商保修已届满，但购买渠道承诺的服务仍在保障期内。',
  USER_PERIOD_UNPROVEN: '用户登记的保修期限缺少有效凭证依据支持。',
  RULE_STALE_NOTICE: '依据的保修规则已超过常规复核周期。',
  STATUTORY_FLOOR_APPLIED: '已适用法定三包兜底标准推算保修期限。',
  STATUTORY_ONLY: '仅享受国家法定三包基本保障，非厂商特定承诺。',
  USER_PERIOD_DIFFERS: '用户登记的保修期限与标准规则不一致。',
  EXTENDED_WARRANTY_NOTE: '该设备附带延保保障提示。',
  CHANNEL_PROMISE_NOTE: '该设备附带购买渠道特殊服务承诺。',
}

/**
 * 历史旧记录无原因码时，按评定等级固定的兜底文案。
 */
export const LEVEL_FALLBACK_COPY: Record<number, string> = {
  1: '没有检索到适用的保修规则，请联系品牌官方客服确认。',
  2: '命中了规则的免责条件，免费保修可能不适用。',
  3: '缺少关键核验信息，无法推算保修结论。',
  4: '保修期限已届满或不在规则保障范围内。',
  5: '存在未确认的免责条件或规则冲突，需要人工核实。',
  6: '该部件在保修期内，可申请免费保修。',
}

/**
 * 格式化输出原因码文案：
 * 1. 若无原因码，走级别固定文案兜底；
 * 2. 若存在模板，替换结构化参数；参数缺失时降级为无占位符的通用句；
 * 3. 页面绝不输出 undefined、空白或裸编码。
 */
export function formatReasonCopy(
  reasonCode?: ReasonCode | string | null,
  params?: Record<string, unknown> | null,
  fallbackLevel?: number | null
): string {
  if (!reasonCode) {
    if (fallbackLevel && LEVEL_FALLBACK_COPY[fallbackLevel]) {
      return LEVEL_FALLBACK_COPY[fallbackLevel]
    }
    return '保修核验完成。'
  }

  const validCode = reasonCode as ReasonCode
  const template = REASON_COPY_MAP[validCode]
  if (!template) {
    if (fallbackLevel && LEVEL_FALLBACK_COPY[fallbackLevel]) {
      return LEVEL_FALLBACK_COPY[fallbackLevel]
    }
    return '存在核验判定依据，请查看详细证据包。'
  }

  // 检查是否包含占位符
  const placeholderRegex = /\{(\w+)\}/g
  if (!placeholderRegex.test(template)) {
    return template
  }

  // 重置正则下标
  placeholderRegex.lastIndex = 0

  if (!params) {
    return REASON_COPY_FALLBACK_MAP[validCode] || template
  }

  let hasMissingParam = false
  const replaced = template.replace(placeholderRegex, (_, key) => {
    const val = params[key]
    if (val === undefined || val === null || val === '') {
      hasMissingParam = true
      return ''
    }
    return String(val)
  })

  if (hasMissingParam) {
    return REASON_COPY_FALLBACK_MAP[validCode] || template
  }

  return replaced
}

/**
 * 依据规则状态变更提示文案字典。
 * 由前端文案表接管渲染，消除后端中文拼接。
 */
export const REVOKED_NOTICE_MAP: Record<string, string> = {
  RULE_WITHDRAWN: '依据规则已于留档后撤回，判定仅供历史留档参考。',
  RULE_CORRECTED: '依据规则已于留档后发布更正案，判定仅供历史留档参考。',
}
