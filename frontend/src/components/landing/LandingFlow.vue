<script setup lang="ts">
import { LANDING_FLOW } from '@/config/landing'
import AppIcon from '@/components/base/AppIcon.vue'
import type { IconName } from '@/components/base/icons'

const stepIcons: IconName[] = ['sliders', 'verify', 'wallet', 'channel']
</script>

<template>
  <section id="flow" class="flow-section">
    <div class="flow-inner">
      <div class="section-header">
        <span class="section-eyebrow">{{ LANDING_FLOW.eyebrow }}</span>
        <h2 class="section-title">{{ LANDING_FLOW.title }}</h2>
        <p class="section-desc">{{ LANDING_FLOW.desc }}</p>
      </div>

      <div class="flow-rail">
        <div class="flow-connector" aria-hidden="true" />

        <div class="flow-grid">
          <article
            v-for="(item, idx) in LANDING_FLOW.steps"
            :key="item.step"
            class="flow-step"
          >
            <div class="flow-head">
              <span class="flow-icon-ring" aria-hidden="true">
                <AppIcon :name="stepIcons[idx] ?? 'verify'" :size="18" :stroke="1.65" />
              </span>
              <span class="flow-step-code tnum">{{ item.step }}</span>
            </div>

            <div class="flow-card">
              <h3 class="flow-title">{{ item.title }}</h3>
              <p class="flow-desc">{{ item.desc }}</p>
            </div>
          </article>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.flow-section {
  padding: 96px 24px 104px;
  background:
    radial-gradient(ellipse 68% 58% at 78% 12%, rgba(251, 241, 223, 0.54), transparent 72%),
    radial-gradient(ellipse 52% 48% at 15% 88%, rgba(234, 242, 241, 0.45), transparent 70%);
}

.flow-inner {
  max-width: var(--landing-max);
  margin: 0 auto;
}

.section-header {
  max-width: 600px;
  margin-bottom: 52px;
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
  margin: 0 0 12px;
  font-size: clamp(26px, 3vw, 36px);
  line-height: 1.22;
  letter-spacing: -0.02em;
  color: var(--c-ink);
  font-weight: 600;
}

.section-desc {
  margin: 0;
  font-size: 15px;
  line-height: 1.72;
  color: var(--c-ink-2);
}

.flow-rail {
  position: relative;
}

.flow-connector {
  position: absolute;
  top: 22px;
  left: 24px;
  right: 12%;
  height: 1px;
  background: linear-gradient(
    90deg,
    rgba(180, 81, 42, 0.42) 0%,
    rgba(211, 203, 187, 0.9) 55%,
    rgba(211, 203, 187, 0.3) 100%
  );
  pointer-events: none;
}

.flow-grid {
  position: relative;
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 20px;
  align-items: stretch;
}

.flow-step {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.flow-head {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  align-self: flex-start;
  padding-right: 12px;
  background: var(--c-canvas);
  border-radius: 999px;
}

.flow-icon-ring {
  width: 44px;
  height: 44px;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: #ffffff;
  border: 1px solid var(--c-line-2);
  color: var(--c-primary);
  box-shadow: 0 2px 8px rgba(27, 26, 22, 0.04);
  transition:
    border-color var(--e-base) var(--e-ease),
    background var(--e-base) var(--e-ease),
    transform var(--e-base) var(--e-ease);
}

.flow-step:hover .flow-icon-ring {
  background: var(--c-primary-soft);
  border-color: rgba(180, 81, 42, 0.45);
  transform: translateY(-2px);
}

.flow-step-code {
  font-family: var(--f-mono);
  font-size: 12px;
  font-weight: 600;
  color: var(--c-ink-3);
  letter-spacing: 0.06em;
}

.flow-card {
  flex: 1;
  background: rgba(255, 255, 255, 0.86);
  border: 1px solid rgba(211, 203, 187, 0.72);
  border-radius: 20px;
  padding: 24px 22px;
  transition:
    transform var(--e-base) var(--e-ease),
    box-shadow var(--e-base) var(--e-ease),
    border-color var(--e-base) var(--e-ease);
}

.flow-step:hover .flow-card {
  transform: translateY(-2px);
  border-color: var(--c-line-2);
  box-shadow: var(--sh-md);
}

.flow-title {
  margin: 0 0 10px;
  font-size: 17px;
  line-height: 1.4;
  font-weight: 600;
  color: var(--c-ink);
}

.flow-desc {
  margin: 0;
  font-size: 13.5px;
  line-height: 1.74;
  color: var(--c-ink-2);
}

@media (max-width: 1023px) {
  .flow-section {
    padding: 72px 20px;
  }

  .flow-connector {
    display: none;
  }

  .flow-grid {
    grid-template-columns: repeat(2, minmax(0, 1fr));
    gap: 18px;
  }
}

@media (max-width: 639px) {
  .flow-grid {
    grid-template-columns: 1fr;
    gap: 16px;
  }

  .flow-head {
    background: transparent;
  }

  .flow-card {
    border-radius: 16px;
    padding: 20px;
  }
}
</style>
