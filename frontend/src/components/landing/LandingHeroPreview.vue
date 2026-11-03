<script setup lang="ts">
withDefaults(
  defineProps<{
    density?: 'default' | 'compact'
  }>(),
  {
    density: 'default',
  },
)
</script>

<template>
  <div
    class="hero-preview-card"
    :class="`density-${density}`"
    role="region"
    aria-label="产品界面静态示例"
  >
    <!-- 头部档案 -->
    <div class="preview-header">
      <div class="header-left">
        <div class="asset-title-row">
          <span class="asset-name">某品牌手机</span>
          <span class="preview-badge" aria-label="提示：该区块为静态示例">示例</span>
        </div>
        <p class="asset-subtitle">示例档案 · 非真实政策</p>
      </div>
    </div>

    <!-- 结论卡条目 -->
    <div class="preview-verdict-box">
      <div class="verdict-bar">
        <span class="verdict-badge">
          <span class="verdict-dot" aria-hidden="true" />
          <span class="verdict-text">L6 · 初步符合</span>
        </span>
        <div class="source-tags">
          <span class="source-badge rule">规则默认</span>
          <span class="source-badge user">用户手填</span>
        </div>
      </div>
      <p class="evidence-text">证据包：3 条排除项均未命中 · 规则版本 v1</p>
    </div>

    <!-- 日期网格 -->
    <div class="preview-dates-grid">
      <div class="date-item">
        <span class="date-label">购买日期</span>
        <span class="date-value tnum">2025-03-12</span>
      </div>
      <div class="date-item">
        <span class="date-label">整机到期</span>
        <span class="date-value tnum">2026-03-12</span>
      </div>
      <div class="date-item highlight">
        <span class="date-label">电池到期</span>
        <span class="date-value tnum">2025-09-12</span>
      </div>
    </div>
  </div>
</template>

<style scoped>
.hero-preview-card {
  width: 100%;
  max-width: 500px;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  padding: 24px;
  font-family: inherit;
  user-select: none;
}

.hero-preview-card.density-compact {
  padding: 16px;
  max-width: 440px;
}
.hero-preview-card.density-compact .preview-header {
  padding-bottom: 12px;
}
.hero-preview-card.density-compact .preview-verdict-box {
  margin: 12px 0;
  padding: 12px;
  gap: 8px;
}
.hero-preview-card.density-compact .preview-dates-grid {
  padding-top: 10px;
  gap: 8px;
}

.preview-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding-bottom: 16px;
  border-bottom: 1px solid var(--line);
}

.header-left {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.asset-title-row {
  display: flex;
  align-items: center;
  gap: 10px;
}

.asset-name {
  font-size: var(--text-title);
  line-height: var(--leading-title);
  font-weight: 600;
  color: var(--ink-1);
}

.preview-badge {
  font-size: var(--text-caption);
  line-height: 1;
  color: var(--ink-3);
  font-weight: normal;
}

.asset-subtitle {
  font-size: var(--text-sm);
  line-height: var(--leading-sm);
  color: var(--ink-3);
}

/* 结论区块 */
.preview-verdict-box {
  margin: 18px 0;
  padding: 16px;
  background-color: var(--surface-subtle);
  border: 1px solid var(--line);
  border-left: 3px solid var(--verdict-l6-fg);
  border-radius: var(--radius-sm);
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.verdict-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 8px;
}

.verdict-badge {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  height: 22px;
  padding: 0 8px;
  border-radius: var(--radius-pill);
  font-size: var(--text-caption);
  font-weight: 600;
  color: var(--verdict-l6-fg);
  background-color: var(--verdict-l6-bg);
  border: 1px solid var(--verdict-l6-border);
}

.verdict-dot {
  width: 6px;
  height: 6px;
  border-radius: var(--radius-pill);
  background-color: currentColor;
}

.source-tags {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.source-badge {
  font-size: var(--text-caption);
  line-height: 1;
  height: 20px;
  padding: 0 6px;
  display: inline-flex;
  align-items: center;
  border-radius: var(--radius-xs);
  font-weight: 500;
}

.source-badge.rule {
  color: var(--source-rule-fg);
  background-color: var(--source-rule-bg);
}

.source-badge.user {
  color: var(--source-user-fg);
  background-color: var(--source-user-bg);
}

.evidence-text {
  font-size: var(--text-sm);
  line-height: var(--leading-sm);
  color: var(--ink-2);
}

/* 日期三列 */
.preview-dates-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 12px;
  padding-top: 14px;
  border-top: 1px solid var(--line);
}

.date-item {
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.date-label {
  font-size: var(--text-caption);
  color: var(--ink-3);
}

.date-value {
  font-size: var(--text-sm);
  font-weight: 500;
  color: var(--ink-1);
}

/* S6: 中性强调，不许用琥珀色 */
.date-item.highlight .date-value {
  color: var(--ink-1);
  font-weight: 600;
}

@media (max-width: 639px) {
  .hero-preview-card {
    padding: 18px 16px;
  }

  .preview-dates-grid {
    grid-template-columns: 1fr;
    gap: 8px;
  }

  .date-item {
    flex-direction: row;
    justify-content: space-between;
    align-items: center;
  }
}
</style>
