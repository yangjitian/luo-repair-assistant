<script setup lang="ts">
import { LANDING_FAQ } from '@/config/landing'
import AppIcon from '@/components/base/AppIcon.vue'
</script>

<template>
  <section id="faq" class="landing-section" aria-labelledby="faq-title">
    <div class="section-container">
      <div class="section-header">
        <span class="section-eyebrow">{{ LANDING_FAQ.eyebrow }}</span>
        <h2 id="faq-title" class="section-title">{{ LANDING_FAQ.title }}</h2>
      </div>

      <div class="faq-list">
        <details
          v-for="item in LANDING_FAQ.items"
          :key="item.q"
          class="faq-item"
        >
          <summary class="faq-question">
            <span>{{ item.q }}</span>
            <AppIcon name="chevron-down" :size="18" class="faq-icon" />
          </summary>
          <div class="faq-answer">
            <p>{{ item.a }}</p>
          </div>
        </details>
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

.faq-list {
  display: flex;
  flex-direction: column;
  border-top: 1px solid var(--line);
}

.faq-item {
  border-bottom: 1px solid var(--line);
}

.faq-question {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 24px 0;
  font-size: var(--text-title);
  line-height: var(--leading-title);
  font-weight: 600;
  color: var(--ink-1);
  cursor: pointer;
  list-style: none;
  transition: color var(--motion-fast) var(--ease-standard);
}

.faq-question::-webkit-details-marker {
  display: none;
}

.faq-question:hover {
  color: var(--brand);
}

.faq-question:focus-visible {
  outline: 2px solid var(--brand);
  outline-offset: 4px;
}

.faq-icon {
  color: var(--ink-3);
  transition: transform var(--motion-fast) var(--ease-standard);
  flex-shrink: 0;
}

.faq-item[open] .faq-icon {
  transform: rotate(180deg);
}

.faq-answer {
  padding-bottom: 24px;
  font-size: var(--text-body);
  line-height: var(--leading-body);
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

  .faq-question {
    padding: 20px 0;
  }
}
</style>
