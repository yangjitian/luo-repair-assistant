<script setup lang="ts">
import { LANDING_FLOW } from '@/config/landing'
</script>

<template>
  <section id="flow" class="landing-section" aria-labelledby="flow-title">
    <div class="section-container">
      <div class="section-header">
        <span class="section-eyebrow">{{ LANDING_FLOW.eyebrow }}</span>
        <h2 id="flow-title" class="section-title">{{ LANDING_FLOW.title }}</h2>
        <p class="section-desc">{{ LANDING_FLOW.desc }}</p>
      </div>

      <div class="flow-grid">
        <div
          v-for="step in LANDING_FLOW.steps"
          :key="step.num"
          class="flow-card"
        >
          <span class="step-num tnum">{{ step.num }}</span>
          <h3 class="step-action">{{ step.action }}</h3>
          <p class="step-detail">{{ step.detail }}</p>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.landing-section {
  background-color: var(--paper);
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

.flow-grid {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 32px;
}

.flow-card {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.step-num {
  font-family: var(--font-mono);
  font-size: var(--text-metric);
  line-height: var(--leading-metric);
  font-weight: 600;
  color: var(--ink-4);
}

.step-action {
  font-size: var(--text-title);
  line-height: var(--leading-title);
  font-weight: 600;
  color: var(--ink-1);
}

.step-detail {
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-2);
}

@media (max-width: 959px) {
  .landing-section {
    padding: 72px 20px;
  }

  .section-title {
    font-size: var(--text-h2);
    line-height: var(--leading-h2);
  }

  .flow-grid {
    grid-template-columns: 1fr;
    gap: 36px;
  }
}
</style>
