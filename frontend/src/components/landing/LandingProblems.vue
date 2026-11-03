<script setup lang="ts">
import { LANDING_PROBLEMS } from '@/config/landing'
</script>

<template>
  <section id="problems" class="landing-section" aria-labelledby="problems-title">
    <div class="section-container">
      <div class="section-header">
        <span class="section-eyebrow">{{ LANDING_PROBLEMS.eyebrow }}</span>
        <h2 id="problems-title" class="section-title">{{ LANDING_PROBLEMS.title }}</h2>
        <p class="section-desc">{{ LANDING_PROBLEMS.desc }}</p>
      </div>

      <div class="problems-list">
        <div
          v-for="item in LANDING_PROBLEMS.items"
          :key="item.num"
          class="problem-row"
        >
          <span class="problem-num tnum">{{ item.num }}</span>
          <p class="problem-text">{{ item.text }}</p>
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

.problems-list {
  display: flex;
  flex-direction: column;
}

.problem-row {
  display: flex;
  align-items: flex-start;
  gap: 24px;
  padding: 28px 0;
  border-top: 1px solid var(--line);
}

.problem-row:last-child {
  border-bottom: 1px solid var(--line);
}

.problem-num {
  font-family: var(--font-mono);
  font-size: var(--text-sm);
  line-height: 1;
  color: var(--ink-4);
  padding-top: 6px;
  flex-shrink: 0;
}

.problem-text {
  font-size: var(--text-h3);
  line-height: var(--leading-h3);
  font-weight: 500;
  color: var(--ink-1);
}

@media (max-width: 959px) {
  .landing-section {
    padding: 72px 20px;
  }

  .section-title {
    font-size: var(--text-h2);
    line-height: var(--leading-h2);
  }
}

@media (max-width: 767px) {
  .problem-row {
    flex-direction: column;
    gap: 8px;
    padding: 20px 0;
  }

  .problem-num {
    padding-top: 0;
  }

  .problem-text {
    font-size: var(--text-title);
    line-height: var(--leading-title);
  }
}
</style>
