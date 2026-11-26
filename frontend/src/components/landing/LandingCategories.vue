<script setup lang="ts">
import { LANDING_ECOSYSTEM } from '@/config/landing'
import AppIcon from '@/components/base/AppIcon.vue'
</script>

<template>
  <section id="ecosystem" class="eco-section">
    <div class="eco-inner">
      <div class="eco-header">
        <span class="eco-eyebrow">{{ LANDING_ECOSYSTEM.eyebrow }}</span>
        <h2 class="eco-title section-title">{{ LANDING_ECOSYSTEM.title }}</h2>
        <p class="eco-desc">{{ LANDING_ECOSYSTEM.desc }}</p>
      </div>

      <div class="eco-brand-wall" aria-label="覆盖品牌示意">
        <span
          v-for="brand in LANDING_ECOSYSTEM.brands"
          :key="brand"
          class="eco-brand-chip"
        >
          {{ brand }}
        </span>
      </div>

      <div class="trust-strip">
        <div
          v-for="item in LANDING_ECOSYSTEM.commitments"
          :key="item.title"
          class="trust-item"
        >
          <div class="trust-head">
            <span class="trust-badge" aria-hidden="true">
              <AppIcon name="check" :size="13" :stroke="2.2" />
            </span>
            <h3 class="trust-title">{{ item.title }}</h3>
          </div>
          <p class="trust-desc">{{ item.desc }}</p>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.eco-section {
  padding: 96px 24px 104px;
  background: linear-gradient(
    180deg,
    rgba(251, 241, 223, 0.24) 0%,
    rgba(247, 244, 238, 0.4) 100%
  );
  border-bottom: 1px solid rgba(211, 203, 187, 0.48);
}

.eco-inner {
  max-width: var(--landing-max);
  margin: 0 auto;
}

.eco-header {
  max-width: 620px;
  margin: 0 auto 40px;
  text-align: center;
}

.eco-eyebrow {
  display: inline-block;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.1em;
  color: var(--c-primary);
  margin-bottom: 12px;
}

.eco-title {
  margin: 0 0 12px;
  font-size: clamp(24px, 2.8vw, 34px);
  line-height: 1.25;
  letter-spacing: -0.02em;
  color: var(--c-ink);
  font-weight: 600;
}

.eco-desc {
  margin: 0;
  font-size: 15px;
  line-height: 1.72;
  color: var(--c-ink-2);
}

.eco-brand-wall {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  align-items: center;
  gap: 14px 18px;
  margin-bottom: 56px;
}

.eco-brand-chip {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 118px;
  padding: 13px 22px;
  border-radius: 999px;
  background: rgba(255, 255, 255, 0.88);
  border: 1px solid rgba(211, 203, 187, 0.72);
  font-family: var(--f-sans);
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 0.04em;
  color: var(--c-ink-2);
  box-shadow: 0 1px 2px rgba(27, 26, 22, 0.03);
  transition:
    transform var(--e-base) var(--e-ease),
    border-color var(--e-base) var(--e-ease),
    color var(--e-base) var(--e-ease),
    box-shadow var(--e-base) var(--e-ease);
}

.eco-brand-chip:hover {
  transform: translateY(-2px);
  border-color: var(--c-line-2);
  color: var(--c-ink);
  box-shadow: var(--sh-sm);
}

.trust-strip {
  display: grid;
  grid-template-columns: repeat(3, minmax(0, 1fr));
  gap: 28px 36px;
  padding-top: 40px;
  border-top: 1px solid rgba(211, 203, 187, 0.72);
}

.trust-head {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.trust-badge {
  width: 24px;
  height: 24px;
  flex-shrink: 0;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: var(--c-success-soft);
  color: var(--c-success-ink);
}

.trust-title {
  margin: 0;
  font-size: 16px;
  font-weight: 600;
  color: var(--c-ink);
}

.trust-desc {
  margin: 0;
  font-size: 13.5px;
  line-height: 1.72;
  color: var(--c-ink-2);
}

@media (max-width: 900px) {
  .eco-section {
    padding: 72px 20px;
  }

  .trust-strip {
    grid-template-columns: 1fr;
    gap: 22px;
    padding-top: 32px;
  }
}

@media (max-width: 639px) {
  .eco-brand-wall {
    gap: 10px;
    margin-bottom: 40px;
  }

  .eco-brand-chip {
    min-width: 100px;
    padding: 10px 16px;
    font-size: 13px;
  }
}
</style>
