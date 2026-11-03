<script setup lang="ts">
import { ref } from 'vue'
import { LANDING_FEATURES } from '@/config/landing'

const activeIndex = ref(0)

function selectFeature(index: number) {
  activeIndex.value = index
}
</script>

<template>
  <section id="features" class="landing-section" aria-labelledby="features-title">
    <div class="section-container">
      <div class="section-header">
        <span class="section-eyebrow">{{ LANDING_FEATURES.eyebrow }}</span>
        <h2 id="features-title" class="section-title">{{ LANDING_FEATURES.title }}</h2>
        <p class="section-desc">{{ LANDING_FEATURES.desc }}</p>
      </div>

      <div class="features-body">
        <!-- 左侧 sticky 视觉容器 -->
        <div class="features-stage" aria-label="核心能力动态界面展示">
          <div class="stage-container">
            <!-- 视觉 1: 整机与部件分开算 -->
            <div v-show="activeIndex === 0" class="preview-panel" aria-label="整机与部件示例展示">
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

            <!-- 视觉 2: 六级结论有依据 -->
            <div v-show="activeIndex === 1" class="preview-panel" aria-label="六级结论体系示例">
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

            <!-- 视觉 3: 过保后再算维修账 (纯静态 DOM，不触发计算) -->
            <div v-show="activeIndex === 2" class="preview-panel" aria-label="经济性红线计算示例">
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
        </div>

        <!-- 右侧大字号手风琴列表 -->
        <div class="features-list">
          <article
            v-for="(item, index) in LANDING_FEATURES.items"
            :key="item.id"
            class="feature-item"
          >
            <button
              type="button"
              class="feature-trigger"
              :aria-expanded="activeIndex === index"
              :aria-controls="`feature-body-${item.id}`"
              @click="selectFeature(index)"
            >
              <span class="feature-tag">{{ item.tag }}</span>
              <h3
                class="feature-heading"
                :class="{ 'is-active': activeIndex === index }"
              >
                {{ item.title }}
              </h3>
            </button>
            <div
              :id="`feature-body-${item.id}`"
              class="feature-expander"
              :class="{ 'is-expanded': activeIndex === index }"
              role="region"
              :aria-label="item.title"
            >
              <div class="expander-inner">
                <p class="feature-body-text">{{ item.body }}</p>
              </div>
            </div>
          </article>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.landing-section {
  background-color: var(--surface);
  padding: 96px 24px;
  border-top: 1px solid var(--line);
  scroll-margin-top: 72px;
}

.section-container {
  max-width: var(--landing-max);
  margin: 0 auto;
}

.section-header {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  margin-bottom: 56px;
}

.section-eyebrow {
  font-size: var(--text-caption);
  line-height: var(--leading-caption);
  color: var(--ink-3);
  letter-spacing: 0.08em;
  text-transform: uppercase;
  margin-bottom: 8px;
}

.section-title {
  font-size: var(--text-section);
  line-height: var(--leading-section);
  font-weight: 600;
  color: var(--ink-1);
}

.section-desc {
  font-size: var(--text-body);
  line-height: var(--leading-body);
  color: var(--ink-2);
  max-width: 640px;
  margin-top: 16px;
}

.features-body {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 64px;
  align-items: start;
}

/* 左侧 sticky 舞台 */
.features-stage {
  position: sticky;
  top: 96px;
  align-self: start;
}

.stage-container {
  background-color: var(--surface-subtle);
  border: 1px solid var(--line);
  border-radius: var(--radius-xl);
  padding: 32px;
  min-height: 380px;
  display: flex;
  flex-direction: column;
  justify-content: center;
}

.preview-panel {
  display: flex;
  flex-direction: column;
  gap: 16px;
  transition: opacity var(--motion-base) var(--ease-standard);
}

.box-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-bottom: 12px;
  border-bottom: 1px solid var(--line);
}

.box-label {
  font-size: var(--text-ui);
  font-weight: 600;
  color: var(--ink-1);
}

.box-sample-tag {
  font-size: var(--text-caption);
  line-height: 1;
  padding: 2px 6px;
  border-radius: var(--radius-xs);
  background-color: var(--surface);
  border: 1px solid var(--line);
  color: var(--ink-3);
}

/* 视觉 1 样式 */
.timeline-items {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding-top: 4px;
}

.timeline-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 14px;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-md);
}

.timeline-left {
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
  line-height: 1.2;
}
.source-chip.default {
  color: var(--source-rule-fg);
  background-color: var(--source-rule-bg);
}
.source-chip.user {
  color: var(--source-user-fg);
  background-color: var(--source-user-bg);
}

.timeline-right {
  display: flex;
  align-items: center;
  gap: 12px;
}

.timeline-date {
  font-size: var(--text-sm);
  color: var(--ink-2);
}

.status-chip {
  font-size: var(--text-caption);
  padding: 2px 8px;
  border-radius: var(--radius-pill);
  font-weight: 500;
}
.status-chip.expired {
  color: var(--status-expired-fg);
  background-color: var(--status-expired-bg);
}
.status-chip.active {
  color: var(--status-active-fg);
  background-color: var(--status-active-bg);
}

/* 视觉 2 样式 */
.verdict-list-sample {
  display: flex;
  flex-direction: column;
  gap: 10px;
  padding-top: 4px;
}

.verdict-sample-item {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 12px 14px;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-md);
}

.v-badge {
  font-size: var(--text-caption);
  font-weight: 600;
  padding: 2px 8px;
  border-radius: var(--radius-pill);
  white-space: nowrap;
}
.v-badge.l6 {
  color: var(--verdict-l6-fg);
  background-color: var(--verdict-l6-bg);
}
.v-badge.l4 {
  color: var(--verdict-l4-fg);
  background-color: var(--verdict-l4-bg);
}
.v-badge.l1 {
  color: var(--verdict-l1-fg);
  background-color: var(--verdict-l1-bg);
}

.v-desc {
  font-size: var(--text-sm);
  color: var(--ink-2);
}

.verdict-disclaimer {
  font-size: var(--text-caption);
  color: var(--ink-3);
  margin-top: 8px;
}

/* 视觉 3 样式 */
.redline-calc-box {
  display: flex;
  flex-direction: column;
  gap: 12px;
  padding-top: 4px;
}

.calc-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 10px 14px;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-md);
}

.calc-label {
  font-size: var(--text-sm);
  color: var(--ink-2);
}

.calc-value {
  font-size: var(--text-ui);
  font-weight: 600;
  color: var(--ink-1);
}

.threshold-indicator {
  padding: 12px 14px;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-md);
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.threshold-track {
  height: 8px;
  background-color: var(--redline-track);
  border-radius: var(--radius-pill);
  position: relative;
  overflow: visible;
}

.threshold-fill {
  width: 32.5%;
  height: 100%;
  background-color: var(--redline-fill);
  border-radius: var(--radius-pill);
}

.threshold-mark {
  position: absolute;
  left: 65%;
  top: -3px;
  bottom: -3px;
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
  padding: 10px 14px;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-md);
  font-size: var(--text-sm);
  font-weight: 500;
  color: var(--brand);
}

/* 右侧大字号手风琴 */
.features-list {
  display: flex;
  flex-direction: column;
}

.feature-item {
  border-top: 1px solid var(--line);
}

.feature-item:last-child {
  border-bottom: 1px solid var(--line);
}

.feature-trigger {
  width: 100%;
  text-align: left;
  padding: 24px 0 16px;
  background: transparent;
  border: none;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 8px;
}

.feature-trigger:focus-visible {
  outline: 2px solid var(--brand);
  outline-offset: 4px;
  border-radius: var(--radius-xs);
}

.feature-tag {
  font-size: var(--text-caption);
  line-height: var(--leading-caption);
  color: var(--ink-3);
  font-weight: 500;
}

.feature-heading {
  font-size: var(--text-feature-item);
  line-height: var(--leading-feature-item);
  font-weight: 500;
  color: var(--ink-4);
  transition: color var(--motion-fast) var(--ease-standard);
}

.feature-trigger:hover .feature-heading:not(.is-active) {
  color: var(--ink-2);
}

.feature-heading.is-active {
  color: var(--ink-1);
}

/* 手风琴折叠展开容器（CSS Grid 0fr -> 1fr 顺滑过渡） */
.feature-expander {
  display: grid;
  grid-template-rows: 0fr;
  transition: grid-template-rows var(--motion-base) var(--ease-standard);
  overflow: hidden;
}

.feature-expander.is-expanded {
  grid-template-rows: 1fr;
}

.expander-inner {
  min-height: 0;
  overflow: hidden;
  padding-bottom: 24px;
}

.feature-body-text {
  font-size: var(--text-body);
  line-height: var(--leading-body);
  color: var(--ink-2);
}

@media (prefers-reduced-motion: reduce) {
  .preview-panel,
  .feature-expander,
  .feature-heading {
    transition: none !important;
  }
}

@media (max-width: 959px) {
  .landing-section {
    padding: 72px 20px;
  }

  .section-title {
    font-size: var(--text-h2);
    line-height: var(--leading-h2);
  }

  .features-body {
    grid-template-columns: 1fr;
    gap: 40px;
  }

  .features-stage {
    position: static;
    top: auto;
  }

  .stage-container {
    min-height: auto;
    padding: 24px;
  }

  .feature-heading {
    font-size: 24px;
    line-height: 32px;
  }
}
</style>
