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
