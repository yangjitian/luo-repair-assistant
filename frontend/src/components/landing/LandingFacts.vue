<script setup lang="ts">
import { LANDING_FACTS } from '@/config/landing'
</script>

<template>
  <section class="landing-facts" aria-labelledby="facts-title">
    <div class="facts-container">
      <h2 id="facts-title" class="sr-only">核心数据参数</h2>
      <div
        v-for="item in LANDING_FACTS"
        :key="item.metric"
        class="fact-item"
      >
        <span class="fact-metric tnum">{{ item.metric }}</span>
        <span class="fact-label">{{ item.label }}</span>
      </div>
    </div>
  </section>
</template>

<style scoped>
.sr-only {
  position: absolute;
  width: 1px;
  height: 1px;
  padding: 0;
  margin: -1px;
  overflow: hidden;
  clip: rect(0, 0, 0, 0);
  white-space: nowrap;
  border: 0;
}

.landing-facts {
  background-color: var(--paper);
  border-top: 1px solid var(--line);
}

.facts-container {
  max-width: var(--landing-max);
  margin: 0 auto;
  padding: 64px 24px;
  display: grid;
  grid-template-columns: repeat(4, 1fr);
  gap: 0;
}

.fact-item {
  display: flex;
  flex-direction: column;
  align-items: flex-start;
  gap: 8px;
  padding: 0 32px;
  border-left: 1px solid var(--line);
}

.fact-item:first-child {
  border-left: none;
  padding-left: 0;
}

.fact-item:last-child {
  padding-right: 0;
}

.fact-metric {
  font-family: var(--font-sans);
  font-size: var(--text-metric);
  line-height: var(--leading-metric);
  font-weight: 600;
  color: var(--brand);
}

.fact-label {
  font-size: var(--text-sm);
  line-height: var(--leading-sm);
  color: var(--ink-2);
}

@media (max-width: 959px) {
  .fact-item {
    padding: 0 20px;
  }
}

@media (max-width: 767px) {
  .facts-container {
    padding: 48px 16px;
    grid-template-columns: repeat(2, 1fr);
    gap: 32px 16px;
  }

  .fact-item {
    border-left: none;
    padding: 0;
  }
}
</style>
