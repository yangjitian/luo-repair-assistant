/**
 * Landing 页面全部静态文案与结构化数据
 * 约束：
 * 1. 严格使用规范审定文案，不改写、不增删
 * 2. 严禁出现外部链接或包含协议头的网址（零网络协议外链）
 * 3. 严禁出现未经证明的营销禁用词
 */

export const LANDING_HERO = {
  eyebrow: '个人消费品 · 保修识别与维修决策',
  headlinePart1: '先确认保修，',
  headlinePart2: '再决定修还是换。',
  subtitle: '把购买日期、部件保修、适用规则和官方维修价放在一处。每条结论都附判定依据和来源。',
  ctaPrimary: '注册账号',
  ctaSecondary: '查看核验流程',
  footnote: '邮箱即可注册。结论为初步参考，不等同于品牌官方认定。',
}

export const LANDING_SHOWCASE = {
  roleLabel: '产品界面静态示例：左侧物品列表，右侧某品牌手机的 L6 初步符合结论与部件到期日',
  address: 'app.local/assets',
  sampleTag: '示例',
  items: [
    { name: '某品牌手机', category: '智能手机', active: true },
    { name: '某品牌笔记本', category: '笔记本电脑', active: false },
    { name: '某品牌耳机', category: '无线耳机 / 音响', active: false },
  ],
}

export const LANDING_FACTS = [
  { metric: '6', label: '级核验结论，L1–L6 逐级可追溯' },
  { metric: '8', label: '类支持物品，从手机到家用电器' },
  { metric: '3', label: '步完成一次核验，无需上传凭证' },
  { metric: '65%', label: '维修 / 换新参考阈值，算式完整展示' },
]

export const LANDING_CATEGORIES = {
  title: '当前支持的物品品类',
  items: [
    '智能手机',
    '平板电脑',
    '笔记本电脑',
    '智能手表 / 手环',
    '无线耳机 / 音响',
    '摄影摄像',
    '家用电器',
    '其他数码',
  ],
  disclaimer: '支持品类不等于每个品牌都有已发布规则；没有适用规则时，结论是 L1 需人工核实。',
}

export const LANDING_PROBLEMS = {
  eyebrow: '痛点',
  title: '修之前，通常卡在这三处',
  desc: '不是不想修，是信息散在保修卡、发票和客服电话里。',
  items: [
    {
      num: '01',
      text: '保修卡和发票躺在抽屉里，到了要修的时候找不到。',
    },
    {
      num: '02',
      text: '整机过了保修，电池、屏幕这些部件可能还是单独算的。',
    },
    {
      num: '03',
      text: '官方维修报价接近新机价，却不知道值不值得修。',
    },
  ],
}

export const LANDING_FLOW = {
  eyebrow: '流程',
  title: '三步得到结论',
  desc: '录入档案，回答事实确认单，看清下一步。',
  steps: [
    {
      num: '01',
      action: '录入档案',
      detail: '记录购买日期、渠道、部件与延保信息。',
    },
    {
      num: '02',
      action: '六级核验',
      detail: '选择故障部件，回答事实确认单。',
    },
    {
      num: '03',
      action: '看清下一步',
      detail: '查看规则依据、官方渠道与维修/换新建议。',
    },
  ],
}

export const LANDING_FEATURES = {
  eyebrow: '核心能力',
  title: '把保修算到部件，把结论落到依据',
  desc: '整机与部件分开算，结论有依据，过保再算维修账。',
  items: [
    {
      id: 'feature-1',
      tag: '01 · 部件独立',
      title: '整机与部件分开算',
      body: '主要部件通常拥有独立于整机的保修期限。系统支持为电池、屏幕等单独建立日期记录。当用户录入发票或购买凭据时，手填期限将覆盖系统规则默认值，并清晰标明数据来源。',
    },
    {
      id: 'feature-2',
      tag: '02 · 规则依据',
      title: '六级结论有依据',
      body: '核验过程逐条对照排除项与事实确认单。系统输出固定规范的 L1 至 L6 结论，且每条结论都完整保留适用的规则版本与命中判定。判定属于初步参考，不等同于品牌官方最终认定。',
    },
    {
      id: 'feature-3',
      tag: '03 · 经济性参考',
      title: '过保后再算维修账',
      body: '针对已过保物品，对比官方维修参考价与同款新品参考价。当维修成本低于新品价格的 65% 阈值时建议优先维修，超出阈值时建议评估换新价值。所有数值清晰展示算式。',
    },
  ],
}

export const LANDING_RULES = {
  eyebrow: '规则',
  title: '每条结论都能追到规则',
  desc: '按品牌、品类、购买日期、型号与渠道选取适用规则；用户手填优先于规则默认。',
  verdicts: [
    { level: 'L1', name: '无适用规则', verdict: '需人工核实' },
    { level: 'L2', name: '命中排除条件', verdict: '初步不符合' },
    { level: 'L3', name: '起算日缺失', verdict: '信息不足' },
    { level: 'L4', name: '已过保或部件不在保障范围', verdict: '初步不符合' },
    { level: 'L5', name: '存在 UNKNOWN 或规则冲突', verdict: '需人工核实' },
    { level: 'L6', name: '在保且无排除项', verdict: '初步符合' },
  ],
  note: '没有适用规则时输出 L1 需人工核实，这是正常结果，不是系统故障。',
  coverageNote: '说明：规则优先覆盖主流品类与常见型号，未声称覆盖所有品牌或全部小众规格。',
}

export const LANDING_PRIVACY = {
  eyebrow: '数据',
  title: '你的数据怎么用',
  desc: '只写能实现的事实，不写无法证明的承诺。',
  items: [
    {
      title: '账号与凭证',
      desc: '使用邮箱注册与登录，密码仅保存 BCrypt 哈希值。',
    },
    {
      title: '手机号脱敏',
      desc: '手机号接口返回时执行脱敏处理。',
    },
    {
      title: '序列号掩码',
      desc: '设备序列号只保存录入的掩码，不保存完整明文。',
    },
    {
      title: '业务记录留档',
      desc: '购买日期、金额、部件清单与核验记录仅用于核验计算与档案查阅。',
    },
    {
      title: '功能边界',
      desc: '当前不做发票 OCR 识别、不存储上传凭证原件、不向第三方商家发送询价。',
    },
    {
      title: '会话与脚本',
      desc: '登录态采用 JWT 令牌配合后端 Redis 验证，不引入第三方统计与广告追踪脚本。',
    },
  ],
}

export const LANDING_FAQ = {
  eyebrow: 'FAQ',
  title: '常见问题',
  items: [
    {
      q: '支持哪些物品？',
      a: '当前支持 8 个数码家电品类：智能手机、平板电脑、笔记本电脑、智能手表 / 手环、无线耳机 / 音响、摄影摄像、家用电器、其他数码。其他类别暂不支持。',
    },
    {
      q: '没有适用规则怎么办？',
      a: '如果系统未检索到匹配的官方政策，会判定为 L1「需人工核实」。这属于正常的严谨判定逻辑，并非系统故障，建议核对官方凭据。',
    },
    {
      q: '手填保修期和规则冲突以谁为准？',
      a: '以用户手填的凭证日期为准。界面会同时展示「用户手填」与「规则默认」标签，确保特定发票凭据与延保约定得到优先采纳。',
    },
    {
      q: '延保会改变原厂保修结论吗？',
      a: '不会改变原厂法定保修的判定结果。延保属于独立保障，在档案中单独展示期限与保障说明。',
    },
    {
      q: '为什么是「初步符合 / 初步不符合」？',
      a: '系统依据预置规则与用户输入的事实进行逻辑推导，提供决策参考，最终认定以品牌官方售后网点检测为准。',
    },
    {
      q: '能上传发票自动识别吗？',
      a: '当前不支持发票 OCR，需手动录入。',
    },
  ],
}

export const LANDING_CTA = {
  title: '先把手里的物品记清楚。',
  desc: '从手边一台设备开始，跑通一次完整核验。',
  buttonText: '注册账号',
  loginPrompt: '已有账号？',
  loginText: '登录',
}

export const LANDING_FOOTER = {
  summary: '个人消费品保修识别与维修决策系统',
  productTitle: '产品',
  navLinks: [
    { label: '功能', href: '#features' },
    { label: '流程', href: '#flow' },
    { label: '规则', href: '#rules' },
    { label: '常见问题', href: '#faq' },
  ],
  accountTitle: '账号',
  authLinks: [
    { label: '登录', to: '/login' },
    { label: '注册', to: '/register' },
  ],
  boundary: '结论为初步参考，不等同于品牌官方认定；不支持发票 OCR。',
  copyrightYear: '2026',
}
