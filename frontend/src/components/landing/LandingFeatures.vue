<script setup lang="ts">
// 纯静态展示能力区块，交替图文排版
</script>

<template>
  <section id="features" class="landing-section" aria-labelledby="features-title">
    <div class="section-container">
      <div class="section-header">
        <h2 id="features-title" class="section-title">核心能力</h2>
        <p class="section-desc">细分到部件的确定性核验逻辑</p>
      </div>

      <div class="features-list">
        <!-- 能力 1: 整机与部件分开算 -->
        <article class="feature-row">
          <div class="feature-text-col">
            <span class="feature-tag">01 · 部件独立</span>
            <h3 class="feature-heading">整机与部件分开算</h3>
            <p class="feature-body">
              主要部件通常拥有独立于整机的保修期限。系统支持为电池、屏幕等单独建立日期记录。当用户录入发票或购买凭据时，手填期限将覆盖系统规则默认值，并清晰标明数据来源。
            </p>
          </div>
          <div class="feature-preview-col" aria-label="整机与部件示例展示">
            <div class="preview-box">
              <div class="box-top">
                <span class="box-label">笔记本电脑 部件保修示例</span>
                <span class="box-sample-tag">示例</span>
              </div>
              <div class="timeline-items">
                <div class="timeline-row">
                  <div class="timeline-left">
                    <span class="item-name">整机保修</span>
                    <span class="source-chip default">规则默认</span>
                  </div>
                  <div class="timeline-right">
                    <span class="timeline-date tnum">2024-06-15</span>
                    <span class="status-chip expired">已过保</span>
                  </div>
                </div>
                <div class="timeline-row">
                  <div class="timeline-left">
                    <span class="item-name">主板部件</span>
                    <span class="source-chip user">用户手填</span>
                  </div>
                  <div class="timeline-right">
                    <span class="timeline-date tnum">2026-06-15</span>
                    <span class="status-chip active">保修中</span>
                  </div>
                </div>
              </div>
            </div>
          </div>
        </article>

        <!-- 能力 2: 六级结论有依据 -->
        <article class="feature-row reverse">
          <div class="feature-text-col">
            <span class="feature-tag">02 · 规则依据</span>
            <h3 class="feature-heading">六级结论有依据</h3>
            <p class="feature-body">
              核验过程逐条对照排除项与事实确认单。系统输出固定规范的 L1 至 L6 结论，且每条结论都完整保留适用的规则版本与命中判定。判定属于初步参考，不等同于品牌官方最终认定。
            </p>
          </div>
          <div class="feature-preview-col" aria-label="六级结论体系示例">
            <div class="preview-box">
              <div class="box-top">
                <span class="box-label">判定等级规范</span>
                <span class="box-sample-tag">示例</span>
              </div>
              <div class="verdict-list-sample">
                <div class="verdict-sample-item l6">
                  <span class="v-badge l6">L6 · 初步符合</span>
                  <span class="v-desc">在保且无排除项</span>
                </div>
                <div class="verdict-sample-item l4">
                  <span class="v-badge l4">L4 · 初步不符合</span>
                  <span class="v-desc">已过保或部件不在保障范围</span>
                </div>
                <div class="verdict-sample-item l1">
                  <span class="v-badge l1">L1 · 需人工核实</span>
                  <span class="v-desc">无适用规则</span>
                </div>
              </div>
              <p class="verdict-disclaimer">说明：初步判定结果，不等同于品牌官方结论</p>
            </div>
          </div>
        </article>

        <!-- 能力 3: 过保后再算维修账 -->
        <article class="feature-row">
          <div class="feature-text-col">
            <span class="feature-tag">03 · 经济性参考</span>
            <h3 class="feature-heading">过保后再算维修账</h3>
            <p class="feature-body">
              针对已过保物品，对比官方维修参考价与同款新品参考价。当维修成本低于新品价格的 65% 阈值时建议优先维修，超出阈值时建议评估换新价值。所有数值清晰展示算式。
            </p>
          </div>
          <div class="feature-preview-col" aria-label="经济性红线计算示例">
            <div class="preview-box">
              <div class="box-top">
                <span class="box-label">维修决策参考</span>
                <span class="box-sample-tag">示例</span>
              </div>
              <div class="redline-calc-box">
                <div class="calc-row">
                  <span class="calc-label">官方维修参考价</span>
                  <span class="calc-value tnum">¥650.00</span>
                </div>
                <div class="calc-row">
                  <span class="calc-label">同款新品参考价</span>
                  <span class="calc-value tnum">¥2,000.00</span>
                </div>
                <div class="threshold-indicator">
                  <div class="threshold-track">
                    <div class="threshold-fill" />
                    <div class="threshold-mark" />
                  </div>
                  <div class="threshold-labels">
                    <span class="tnum">比例 32.5%</span>
                    <span class="tnum">红线阈值 65%</span>
                  </div>
                </div>
                <div class="decision-pill">
                  建议：在阈值以内，可优先维修
                </div>
              </div>
            </div>
          </div>
        </article>
      </div>
    </div>
  </section>
</template>

<style scoped>
.landing-section {
  padding: 96px 24px;
  border-top: 1px solid var(--line);
  scroll-margin-top: 72px;
}

.section-container {
  max-width: var(--landing-max);
  margin: 0 auto;
}

.section-header {
  margin-bottom: 56px;
}

.section-title {
  font-size: var(--text-h2);
  line-height: var(--leading-h2);
  font-weight: 600;
  color: var(--ink-1);
}

.section-desc {
  font-size: var(--text-body);
  line-height: var(--leading-body);
  color: var(--ink-3);
  margin-top: 8px;
}

.features-list {
  display: flex;
  flex-direction: column;
  gap: 80px;
}

.feature-row {
  display: grid;
  grid-template-columns: 1fr 1fr;
  align-items: center;
  gap: 48px;
}

.feature-row.reverse {
  direction: rtl;
}
.feature-row.reverse > * {
  direction: ltr;
}

.feature-text-col {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.feature-tag {
  font-size: var(--text-caption);
  line-height: 1;
  font-weight: 600;
  color: var(--accent-strong);
  letter-spacing: 0.04em;
  text-transform: uppercase;
}

.feature-heading {
  font-size: var(--text-h3);
  line-height: var(--leading-h3);
  font-weight: 600;
  color: var(--ink-1);
}

.feature-body {
  font-size: var(--text-body);
  line-height: var(--leading-body);
  color: var(--ink-2);
}

/* 示意卡片通用样式 (S2: 底色改 --surface-sunken，S1: 去阴影) */
.preview-box {
  background-color: var(--surface-sunken);
  border: 1px solid var(--line);
  border-radius: var(--radius-lg);
  padding: 24px;
}

.box-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 16px;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--line);
}

.box-label {
  font-size: var(--text-sm);
  font-weight: 500;
  color: var(--ink-1);
}

.box-sample-tag {
  font-size: var(--text-caption);
  color: var(--ink-3);
}

/* 示意 1 列表 */
.timeline-items {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.timeline-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 10px 12px;
  background-color: var(--surface-subtle);
  border-radius: var(--radius-sm);
}

.timeline-left,
.timeline-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

.item-name {
  font-size: var(--text-ui);
  font-weight: 500;
  color: var(--ink-1);
}

.source-chip {
  font-size: var(--text-caption);
  padding: 2px 6px;
  border-radius: var(--radius-xs);
  font-weight: 500;
}
.source-chip.default {
  color: var(--source-rule-fg);
  background-color: var(--source-rule-bg);
}
.source-chip.user {
  color: var(--source-user-fg);
  background-color: var(--source-user-bg);
}

.timeline-date {
  font-size: var(--text-sm);
  color: var(--ink-3);
}

.status-chip {
  font-size: var(--text-caption);
  padding: 2px 8px;
  border-radius: var(--radius-pill);
  font-weight: 500;
}
.status-chip.active {
  color: var(--status-active-fg);
  background-color: var(--status-active-bg);
}
.status-chip.expired {
  color: var(--status-expired-fg);
  background-color: var(--status-expired-bg);
}

/* 示意 2 结论 */
.verdict-list-sample {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.verdict-sample-item {
  display: flex;
  align-items: center;
  gap: 12px;
}

.v-badge {
  font-size: var(--text-caption);
  font-weight: 600;
  padding: 3px 8px;
  border-radius: var(--radius-pill);
  border: 1px solid transparent;
}
.v-badge.l6 {
  color: var(--verdict-l6-fg);
  background-color: var(--verdict-l6-bg);
  border-color: var(--verdict-l6-border);
}
.v-badge.l4 {
  color: var(--verdict-l4-fg);
  background-color: var(--verdict-l4-bg);
  border-color: var(--verdict-l4-border);
}
.v-badge.l1 {
  color: var(--verdict-l1-fg);
  background-color: var(--verdict-l1-bg);
  border-color: var(--verdict-l1-border);
}

.v-desc {
  font-size: var(--text-sm);
  color: var(--ink-2);
}

.verdict-disclaimer {
  margin-top: 14px;
  font-size: var(--text-caption);
  color: var(--ink-3);
}

/* 示意 3 红线 */
.redline-calc-box {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.calc-row {
  display: flex;
  justify-content: space-between;
  font-size: var(--text-ui);
}

.calc-label {
  color: var(--ink-3);
}

.calc-value {
  color: var(--ink-1);
  font-weight: 500;
}

.threshold-indicator {
  margin: 8px 0;
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.threshold-track {
  position: relative;
  height: 8px;
  background-color: var(--redline-track);
  border-radius: var(--radius-pill);
  overflow: hidden;
}

.threshold-fill {
  width: 32.5%;
  height: 100%;
  background-color: var(--redline-fill);
  border-radius: var(--radius-pill);
}

.threshold-mark {
  position: absolute;
  top: 0;
  bottom: 0;
  left: 65%;
  width: 2px;
  background-color: var(--redline-threshold);
}

.threshold-labels {
  display: flex;
  justify-content: space-between;
  font-size: var(--text-caption);
  color: var(--ink-3);
}

.decision-pill {
  padding: 8px 12px;
  border-radius: var(--radius-sm);
  background-color: var(--surface-sunken);
  color: var(--ink-1);
  font-size: var(--text-sm);
  font-weight: 500;
}

@media (max-width: 959px) {
  .landing-section {
    padding: 72px 20px;
  }
  .section-title {
    font-size: var(--text-h3);
    line-height: var(--leading-h3);
  }
  .features-list {
    gap: 56px;
  }
  .feature-row {
    grid-template-columns: 1fr;
    gap: 28px;
  }
  .feature-row.reverse {
    direction: ltr;
  }
}

@media (max-width: 639px) {
  .landing-section {
    padding: 56px 16px;
  }
  .preview-box {
    padding: 16px;
  }
}
</style>
