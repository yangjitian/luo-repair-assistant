<script setup lang="ts">
import { LANDING_HERO } from '@/config/landing'
import AppButton from '@/components/base/AppButton.vue'
import LandingNav from '@/components/landing/LandingNav.vue'
import LandingHeroShowcase from '@/components/landing/LandingHeroShowcase.vue'
import LandingFacts from '@/components/landing/LandingFacts.vue'
import LandingCategories from '@/components/landing/LandingCategories.vue'
import LandingProblems from '@/components/landing/LandingProblems.vue'
import LandingFlow from '@/components/landing/LandingFlow.vue'
import LandingFeatures from '@/components/landing/LandingFeatures.vue'
import LandingRules from '@/components/landing/LandingRules.vue'
import LandingPrivacy from '@/components/landing/LandingPrivacy.vue'
import LandingFaq from '@/components/landing/LandingFaq.vue'
import LandingCta from '@/components/landing/LandingCta.vue'
import LandingFooter from '@/components/landing/LandingFooter.vue'
</script>

<template>
  <div id="top" class="landing-page">
    <!-- 1 顶部导航 -->
    <LandingNav />

    <!-- 2 Hero 居中文案 + 3 Hero 产品主视觉 -->
    <section class="landing-hero" aria-labelledby="hero-title">
      <div class="hero-copy-container">
        <span class="hero-eyebrow">{{ LANDING_HERO.eyebrow }}</span>
        <h1 id="hero-title" class="hero-headline">
          {{ LANDING_HERO.headlinePart1 }}
          <span class="hero-line">{{ LANDING_HERO.headlinePart2 }}</span>
        </h1>
        <p class="hero-subtitle">{{ LANDING_HERO.subtitle }}</p>
        <div class="hero-actions">
          <AppButton
            to="/register"
            variant="primary"
            shape="pill"
            size="lg"
            class="cta-btn"
          >
            {{ LANDING_HERO.ctaPrimary }}
          </AppButton>
          <AppButton
            href="#flow"
            variant="secondary"
            shape="pill"
            size="lg"
            class="cta-btn"
          >
            {{ LANDING_HERO.ctaSecondary }}
          </AppButton>
        </div>
        <p class="hero-footnote">{{ LANDING_HERO.footnote }}</p>
      </div>

      <!-- 3 Hero 产品主视觉 -->
      <LandingHeroShowcase />
    </section>

    <!-- 4 真实参数带 -->
    <LandingFacts />

    <!-- 5 支持品类带 -->
    <LandingCategories />

    <!-- 6 痛点场景 -->
    <LandingProblems />

    <!-- 7 三步流程 -->
    <LandingFlow />

    <!-- 8 核心能力（左 sticky 视觉 + 右大字号手风琴） -->
    <LandingFeatures />

    <!-- 9 规则透明 -->
    <LandingRules />

    <!-- 10 数据与隐私 -->
    <LandingPrivacy />

    <!-- 11 常见问题 -->
    <LandingFaq />

    <!-- 12 收尾 CTA + 页脚 -->
    <LandingCta />
    <LandingFooter />
  </div>
</template>

<style scoped>
.landing-page {
  min-height: 100dvh;
  background-color: var(--paper);
  color: var(--ink-1);
  display: flex;
  flex-direction: column;
}

/* 2 Hero 居中文案 */
.landing-hero {
  padding: 96px 24px 0;
  background-color: var(--paper);
  background-image: var(--landing-hero-glow);
  background-repeat: no-repeat;
  background-position: top center;
  text-align: center;
  animation: fade-up var(--motion-slow) var(--ease-standard) both;
}

.hero-copy-container {
  max-width: 880px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 24px;
}

.hero-eyebrow {
  font-size: var(--text-sm);
  line-height: var(--leading-sm);
  color: var(--ink-3);
  letter-spacing: 0.04em;
}

.hero-headline {
  font-size: var(--text-hero);
  line-height: var(--leading-hero);
  font-weight: 600;
  color: var(--ink-1);
  letter-spacing: -0.01em;
}

.hero-line {
  display: block;
}

.hero-subtitle {
  font-size: var(--text-body);
  line-height: var(--leading-body);
  color: var(--ink-2);
  max-width: 620px;
}

.hero-actions {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  flex-wrap: wrap;
  margin-top: 8px;
}

.cta-btn {
  min-width: 150px;
}

.hero-footnote {
  font-size: var(--text-sm);
  line-height: var(--leading-sm);
  color: var(--ink-3);
}

/* 动效 */
@keyframes fade-up {
  from {
    opacity: 0;
    transform: translateY(8px);
  }
  to {
    opacity: 1;
    transform: translateY(0);
  }
}

@media (prefers-reduced-motion: reduce) {
  .landing-hero {
    animation: none;
  }
}

@media (max-width: 1279px) {
  .hero-headline {
    font-size: var(--text-display);
    line-height: var(--leading-display);
  }
}

@media (max-width: 1023px) {
  .landing-hero {
    padding: 64px 20px 0;
  }

  .hero-headline {
    font-size: var(--text-h1);
    line-height: var(--leading-h1);
  }

  .hero-line {
    display: inline;
  }
}

@media (max-width: 639px) {
  .landing-hero {
    padding: 48px 16px 0;
  }

  .hero-actions {
    flex-direction: column;
    width: 100%;
  }

  .cta-btn {
    width: 100%;
  }
}
</style>
