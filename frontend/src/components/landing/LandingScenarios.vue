<script setup lang="ts">
import { LANDING_SCENARIOS } from '@/config/landing'
</script>

<template>
  <section id="scenarios" class="scenarios-section">
    <div class="scenarios-inner">
      <div class="scenarios-aside">
        <span class="section-eyebrow">{{ LANDING_SCENARIOS.eyebrow }}</span>
        <h2 class="section-title">{{ LANDING_SCENARIOS.title }}</h2>
        <p class="section-desc">{{ LANDING_SCENARIOS.desc }}</p>

        <div class="scenarios-motif" aria-hidden="true">
          <svg viewBox="0 0 220 92" fill="none" class="motif-svg">
            <rect
              x="1"
              y="1"
              width="218"
              height="90"
              rx="18"
              fill="#FFFFFF"
              fill-opacity="0.72"
              stroke="#E5DFD3"
            />
            <circle cx="52" cy="46" r="22" fill="#FBF1DF" stroke="#D3CBBB" />
            <circle cx="82" cy="46" r="22" fill="#FBEEE8" fill-opacity="0.88" stroke="#B4512A" stroke-opacity="0.35" />
            <circle cx="112" cy="46" r="22" fill="#EAF2F1" fill-opacity="0.85" stroke="#3A625F" stroke-opacity="0.28" />
            <line x1="146" y1="36" x2="196" y2="36" stroke="#D3CBBB" stroke-width="2" stroke-linecap="round" />
            <line x1="146" y1="48" x2="184" y2="48" stroke="#B4512A" stroke-opacity="0.55" stroke-width="2" stroke-linecap="round" />
            <line x1="146" y1="60" x2="172" y2="60" stroke="#E5DFD3" stroke-width="2" stroke-linecap="round" />
          </svg>
        </div>
      </div>

      <div class="scenarios-grid">
        <div
          v-for="(item, idx) in LANDING_SCENARIOS.items"
          :key="item.index"
          class="scenario-slot"
          :class="{ 'is-offset': idx % 2 === 1 }"
          :data-float-speed="idx % 2 === 0 ? -5 : 6"
        >
          <article class="scenario-card">
            <div class="scenario-meta">
              <span class="scenario-index tnum">{{ item.index }}</span>
              <span class="scenario-tag">{{ item.tag }}</span>
            </div>
            <h3 class="scenario-title">{{ item.title }}</h3>
            <p class="scenario-desc">{{ item.desc }}</p>
          </article>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.scenarios-section {
  padding: 88px 24px 96px;
  background: rgba(255, 255, 255, 0.44);
  border-top: 1px solid rgba(211, 203, 187, 0.52);
  border-bottom: 1px solid rgba(211, 203, 187, 0.52);
}

.scenarios-inner {
  max-width: var(--landing-max);
  margin: 0 auto;
  display: grid;
  grid-template-columns: minmax(0, 0.88fr) minmax(0, 1.32fr);
  gap: 56px;
  align-items: start;
}

.scenarios-aside {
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

.section-desc {
  margin: 0;
  font-size: 15px;
  line-height: 1.75;
  color: var(--c-ink-2);
}

.scenarios-motif {
  margin-top: 28px;
  max-width: 220px;
}

.motif-svg {
  width: 100%;
  height: auto;
  display: block;
}

.scenarios-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 20px;
  align-items: start;
}

.scenario-slot.is-offset {
  padding-top: 22px;
}

.scenario-card {
  height: 100%;
  background: rgba(255, 255, 255, 0.92);
  border: 1px solid rgba(211, 203, 187, 0.72);
  border-radius: 20px;
  padding: 26px 24px 24px;
  box-shadow: 0 1px 2px rgba(27, 26, 22, 0.03);
  transition:
    transform var(--e-base) var(--e-ease),
    box-shadow var(--e-base) var(--e-ease),
    border-color var(--e-base) var(--e-ease);
}

.scenario-card:hover {
  transform: translateY(-2px);
  border-color: var(--c-line-2);
  box-shadow: var(--sh-md);
}

.scenario-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 16px;
}

.scenario-index {
  font-family: var(--f-mono);
  font-size: 12px;
  font-weight: 600;
  color: var(--c-primary);
  letter-spacing: 0.06em;
}

.scenario-tag {
  display: inline-flex;
  align-items: center;
  padding: 4px 10px;
  border-radius: 999px;
  background: var(--c-surface-2);
  border: 1px solid var(--c-line);
  font-size: 12px;
  font-weight: 500;
  color: var(--c-ink-2);
}

.scenario-title {
  margin: 0 0 10px;
  font-size: 16.5px;
  line-height: 1.48;
  font-weight: 600;
  color: var(--c-ink);
}

.scenario-desc {
  margin: 0;
  font-size: 13.5px;
  line-height: 1.72;
  color: var(--c-ink-2);
}

@media (max-width: 1023px) {
  .scenarios-section {
    padding: 68px 20px;
  }

  .scenarios-inner {
    grid-template-columns: 1fr;
    gap: 32px;
  }

  .scenarios-aside {
    position: static;
  }

  .scenarios-motif {
    display: none;
  }

  .scenario-slot.is-offset {
    padding-top: 0;
  }
}

@media (max-width: 639px) {
  .scenarios-grid {
    grid-template-columns: 1fr;
    gap: 14px;
  }

  .scenario-card {
    padding: 22px 20px;
    border-radius: 16px;
  }
}
</style>
