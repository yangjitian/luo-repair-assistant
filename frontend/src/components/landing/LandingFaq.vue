<script setup lang="ts">
import { LANDING_FAQ } from '@/config/landing'
import AppIcon from '@/components/base/AppIcon.vue'
</script>

<template>
  <section id="faq" class="faq-section">
    <div class="faq-inner">
      <div class="faq-aside">
        <span class="section-eyebrow">{{ LANDING_FAQ.eyebrow }}</span>
        <h2 class="section-title">{{ LANDING_FAQ.title }}</h2>
        <p class="faq-note">
          核验流程保持轻量直观；如果你手头暂时缺少完整发票或遇到冷门机型，系统也会保留清晰的边界说明。
        </p>
      </div>

      <div class="faq-list">
        <details
          v-for="(item, idx) in LANDING_FAQ.items"
          :key="item.q"
          class="faq-item"
          :open="idx === 0"
        >
          <summary class="faq-question">
            <span class="faq-q-text">{{ item.q }}</span>
            <span class="faq-chevron" aria-hidden="true">
              <AppIcon name="chevron-down" :size="16" />
            </span>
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
.faq-section {
  padding: 96px 24px 104px;
}

.faq-inner {
  max-width: var(--landing-max);
  margin: 0 auto;
  display: grid;
  grid-template-columns: minmax(0, 0.82fr) minmax(0, 1.18fr);
  gap: 56px;
  align-items: start;
}

.faq-aside {
  position: sticky;
  top: 100px;
}

.section-eyebrow {
  display: inline-block;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.1em;
  color: var(--c-primary);
  margin-bottom: 12px;
}

.section-title {
  margin: 0 0 14px;
  font-size: clamp(26px, 3vw, 35px);
  line-height: 1.24;
  letter-spacing: -0.02em;
  color: var(--c-ink);
  font-weight: 600;
}

.faq-note {
  margin: 0;
  font-size: 14.5px;
  line-height: 1.75;
  color: var(--c-ink-2);
}

.faq-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.faq-item {
  background: rgba(255, 255, 255, 0.9);
  border: 1px solid rgba(211, 203, 187, 0.72);
  border-radius: 18px;
  transition:
    border-color var(--e-base) var(--e-ease),
    box-shadow var(--e-base) var(--e-ease);
}

.faq-item[open] {
  background: #ffffff;
  border-color: var(--c-line-2);
  box-shadow: var(--sh-sm);
}

.faq-question {
  list-style: none;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 20px 24px;
  cursor: pointer;
  user-select: none;
}

.faq-question::-webkit-details-marker {
  display: none;
}

.faq-q-text {
  font-size: 16px;
  font-weight: 600;
  line-height: 1.48;
  color: var(--c-ink);
}

.faq-chevron {
  width: 28px;
  height: 28px;
  flex-shrink: 0;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--c-surface-2);
  border: 1px solid var(--c-line);
  color: var(--c-ink-2);
  transition:
    transform var(--e-base) var(--e-ease),
    background var(--e-base) var(--e-ease),
    color var(--e-base) var(--e-ease);
}

.faq-item[open] .faq-chevron {
  transform: rotate(180deg);
  background: var(--c-primary-soft);
  border-color: rgba(180, 81, 42, 0.35);
  color: var(--c-primary);
}

.faq-answer {
  padding: 0 24px 20px;
}

.faq-answer p {
  margin: 0;
  padding-top: 12px;
  border-top: 1px solid var(--c-line);
  font-size: 14px;
  line-height: 1.78;
  color: var(--c-ink-2);
}

@media (max-width: 1023px) {
  .faq-section {
    padding: 72px 20px;
  }

  .faq-inner {
    grid-template-columns: 1fr;
    gap: 28px;
  }

  .faq-aside {
    position: static;
  }
}

@media (max-width: 639px) {
  .faq-question {
    padding: 18px;
  }

  .faq-answer {
    padding: 0 18px 18px;
  }
}
</style>
