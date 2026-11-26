<script setup lang="ts">
import { LANDING_VALUE_PILLARS } from '@/config/landing'
</script>

<template>
  <section id="philosophy" class="landing-section" aria-labelledby="philosophy-title">
    <div class="section-container">
      <div class="section-header">
        <span class="section-eyebrow">{{ LANDING_VALUE_PILLARS.eyebrow }}</span>
        <h2 id="philosophy-title" class="section-title">{{ LANDING_VALUE_PILLARS.title }}</h2>
        <p class="section-desc">{{ LANDING_VALUE_PILLARS.desc }}</p>
      </div>

      <div class="pillars-grid">
        <article
          v-for="item in LANDING_VALUE_PILLARS.items"
          :key="item.key"
          class="pillar-card"
          :data-float-speed="item.floatSpeed"
        >
          <!-- 极简抽象几何意象：非产品截图、非通用图标堆砌 -->
          <div class="pillar-artwork" aria-hidden="true">
            <svg
              v-if="item.key === 'boundary'"
              viewBox="0 0 120 76"
              fill="none"
              xmlns="http://www.w3.org/2000/svg"
              class="art-svg"
            >
              <rect x="10" y="14" width="66" height="48" rx="10" fill="#F6EDE4" stroke="#D3CBBB" stroke-width="1.2" />
              <rect x="44" y="10" width="66" height="48" rx="10" fill="#FFFFFF" stroke="#B4512A" stroke-width="1.2" />
              <circle cx="77" cy="34" r="11" fill="#FBEEE8" stroke="#B4512A" stroke-width="1.2" />
              <path d="M72.5 34L75.5 37L82 30.5" stroke="#B4512A" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" />
            </svg>

            <svg
              v-else-if="item.key === 'ledger'"
              viewBox="0 0 120 76"
              fill="none"
              xmlns="http://www.w3.org/2000/svg"
              class="art-svg"
            >
              <line x1="16" y1="54" x2="104" y2="54" stroke="#D3CBBB" stroke-width="1.2" stroke-linecap="round" />
              <path d="M22 46C40 44 54 22 98 20" stroke="#24211C" stroke-width="1.6" stroke-linecap="round" />
              <line x1="66" y1="14" x2="66" y2="60" stroke="#B4512A" stroke-width="1.2" stroke-dasharray="3 3" />
              <circle cx="66" cy="27" r="4.5" fill="#B4512A" />
              <circle cx="66" cy="27" r="10" stroke="#B4512A" stroke-width="1" opacity="0.3" />
            </svg>

            <svg
              v-else
              viewBox="0 0 120 76"
              fill="none"
              xmlns="http://www.w3.org/2000/svg"
              class="art-svg"
            >
              <circle cx="48" cy="38" r="24" fill="#EDF2EA" stroke="#C6D4C9" stroke-width="1.2" />
              <circle cx="74" cy="38" r="24" fill="#FFFFFF" fill-opacity="0.82" stroke="#D3CBBB" stroke-width="1.2" />
              <path d="M68 38H82M77 33L82 38L77 43" stroke="#24211C" stroke-width="1.5" stroke-linecap="round" stroke-linejoin="round" />
            </svg>
          </div>

          <span class="pillar-tag tnum">{{ item.tag }}</span>
          <h3 class="pillar-title">{{ item.title }}</h3>
          <p class="pillar-desc">{{ item.desc }}</p>
        </article>
      </div>
    </div>
  </section>
</template>

<style scoped>
.landing-section {
  background-color: var(--c-surface);
  padding: 104px 40px 116px;
  border-top: 1px solid var(--c-line);
  border-bottom: 1px solid var(--c-line);
  scroll-margin-top: 72px;
  position: relative;
  overflow: hidden;
}

.section-container {
  max-width: var(--landing-max);
  margin: 0 auto;
}

.section-header {
  max-width: 620px;
  margin: 0 auto 64px;
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
}

.section-eyebrow {
  font-size: 11.5px;
  font-weight: 600;
  color: var(--c-primary);
  letter-spacing: 0.08em;
  margin-bottom: 10px;
}

.section-title {
  font-family: var(--f-serif);
  font-size: 36px;
  line-height: 1.26;
  font-weight: 700;
  color: var(--c-ink);
  letter-spacing: -0.015em;
}

.section-desc {
  font-size: 14.5px;
  line-height: 1.8;
  color: var(--c-ink-2);
  margin-top: 14px;
}

.pillars-grid {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 28px;
  align-items: stretch;
}

.pillar-card {
  background: var(--c-surface-2);
  border: 1px solid var(--c-line);
  border-radius: 20px;
  padding: 30px 28px 34px;
  display: flex;
  flex-direction: column;
  gap: 10px;
  box-shadow: 0 12px 32px -26px rgba(72, 56, 36, 0.25);
  transition:
    border-color var(--e-base) var(--e-ease),
    box-shadow var(--e-base) var(--e-ease);
}

.pillar-card:hover {
  border-color: var(--c-line-2);
  box-shadow: 0 20px 44px -26px rgba(72, 56, 36, 0.28);
}

.pillar-artwork {
  height: 82px;
  display: flex;
  align-items: center;
  margin-bottom: 10px;
}

.art-svg {
  width: 120px;
  height: 76px;
}

.pillar-tag {
  font-family: var(--f-mono);
  font-size: 11px;
  font-weight: 600;
  color: var(--c-ink-3);
  letter-spacing: 0.06em;
}

.pillar-title {
  font-family: var(--f-serif);
  font-size: 22px;
  line-height: 1.35;
  font-weight: 700;
  color: var(--c-ink);
}

.pillar-desc {
  font-size: 13.5px;
  line-height: 1.8;
  color: var(--c-ink-2);
  margin-top: 2px;
}

@media (max-width: 959px) {
  .landing-section {
    padding: 72px 20px 80px;
  }

  .section-header {
    margin-bottom: 44px;
  }

  .section-title {
    font-size: 29px;
  }

  .pillars-grid {
    grid-template-columns: 1fr;
    gap: 20px;
  }
}

@media (max-width: 639px) {
  .landing-section {
    padding: 56px 16px 64px;
  }

  .pillar-card {
    padding: 24px 20px 26px;
  }
}
</style>
