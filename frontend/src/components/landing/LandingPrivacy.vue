<script setup lang="ts">
import { LANDING_PRIVACY } from '@/config/landing'
</script>

<template>
  <section id="privacy" class="landing-section" aria-labelledby="privacy-title">
    <div class="section-container">
      <div class="section-header">
        <span class="section-eyebrow">{{ LANDING_PRIVACY.eyebrow }}</span>
        <h2 id="privacy-title" class="section-title">{{ LANDING_PRIVACY.title }}</h2>
        <p class="section-desc">{{ LANDING_PRIVACY.desc }}</p>
      </div>

      <!-- 两列定义列表，行间 1px --line -->
      <dl class="privacy-grid">
        <div
          v-for="item in LANDING_PRIVACY.items"
          :key="item.title"
          class="privacy-item"
        >
          <dt class="privacy-term">{{ item.title }}</dt>
          <dd class="privacy-desc">{{ item.desc }}</dd>
        </div>
      </dl>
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

.privacy-grid {
  display: grid;
  grid-template-columns: repeat(2, 1fr);
  gap: 0 48px;
}

.privacy-item {
  display: flex;
  flex-direction: column;
  gap: 8px;
  padding: 24px 0;
  border-bottom: 1px solid var(--line);
}

.privacy-term {
  font-size: var(--text-title);
  line-height: var(--leading-title);
  font-weight: 600;
  color: var(--ink-1);
}

.privacy-desc {
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-2);
  margin: 0;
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
  .privacy-grid {
    grid-template-columns: 1fr;
    gap: 0;
  }

  .privacy-item {
    padding: 20px 0;
  }
}
</style>
