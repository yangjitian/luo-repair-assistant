<script setup lang="ts">
import AppButton from '@/components/base/AppButton.vue'
import LandingCta from '@/components/landing/LandingCta.vue'
import LandingFaq from '@/components/landing/LandingFaq.vue'
import LandingFeatures from '@/components/landing/LandingFeatures.vue'
import LandingFlow from '@/components/landing/LandingFlow.vue'
import LandingFooter from '@/components/landing/LandingFooter.vue'
import LandingHeroPreview from '@/components/landing/LandingHeroPreview.vue'
import LandingNav from '@/components/landing/LandingNav.vue'
import LandingPrivacy from '@/components/landing/LandingPrivacy.vue'
import LandingProblems from '@/components/landing/LandingProblems.vue'
import LandingRules from '@/components/landing/LandingRules.vue'
</script>

<template>
  <div class="landing-page">
    <!-- 1 顶部导航 -->
    <LandingNav />

    <!-- 2 Hero 主视觉区 -->
    <section class="landing-hero" aria-labelledby="hero-title">
      <div class="hero-container">
        <!-- 左侧文案 -->
        <div class="hero-content">
          <h1 id="hero-title" class="hero-headline">
            先确认保修，再决定修还是换。
          </h1>
          <p class="hero-subtitle">
            把购买日期、部件保修、适用规则和官方维修价放在一处。每条结论都附判定依据和来源。
          </p>
          <div class="hero-actions">
            <AppButton to="/register" variant="primary" size="lg" class="cta-btn">
              注册账号
            </AppButton>
            <AppButton href="#flow" variant="secondary" size="lg" class="cta-btn">
              查看核验流程
            </AppButton>
          </div>
        </div>

        <!-- 右侧产品静态展示 -->
        <div class="hero-preview-wrapper">
          <LandingHeroPreview />
        </div>
      </div>
    </section>

    <!-- 3 痛点场景 -->
    <LandingProblems />

    <!-- 4 三步流程 -->
    <LandingFlow />

    <!-- 5 核心能力 -->
    <LandingFeatures />

    <!-- 6 规则透明 -->
    <LandingRules />

    <!-- 7 数据与隐私 -->
    <LandingPrivacy />

    <!-- 8 常见问题 -->
    <LandingFaq />

    <!-- 9 收尾 CTA -->
    <LandingCta />

    <!-- 10 页脚 -->
    <LandingFooter />
  </div>
</template>

<style scoped>
.landing-page {
  min-height: 100dvh;
  background-color: var(--paper);
  color: var(--ink-1);
  font-family: inherit;
  display: flex;
  flex-direction: column;
}

/* Hero 布局 */
.landing-hero {
  padding: 80px 24px 96px;
  animation: fade-up var(--motion-slow) var(--ease-standard) both;
}

.hero-container {
  max-width: var(--landing-max);
  margin: 0 auto;
  display: grid;
  grid-template-columns: 1fr 1fr;
  align-items: center;
  gap: 56px;
}

.hero-content {
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.hero-headline {
  font-size: var(--text-display);
  line-height: var(--leading-display);
  font-weight: 700;
  color: var(--ink-1);
  letter-spacing: -0.02em;
}

.hero-subtitle {
  font-size: var(--text-body);
  line-height: var(--leading-body);
  color: var(--ink-2);
  max-width: 520px;
}

.hero-actions {
  display: flex;
  align-items: center;
  gap: 16px;
  flex-wrap: wrap;
  margin-top: 8px;
}

.cta-btn {
  min-width: 140px;
}

.hero-preview-wrapper {
  display: flex;
  justify-content: center;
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

@media (max-width: 1023px) {
  .landing-hero {
    padding: 56px 20px 72px;
  }

  .hero-container {
    grid-template-columns: 1fr;
    gap: 40px;
  }

  .hero-headline {
    font-size: var(--text-h1);
    line-height: var(--leading-h1);
  }

  .hero-preview-wrapper {
    justify-content: flex-start;
  }
}

@media (max-width: 639px) {
  .landing-hero {
    padding: 40px 16px 56px;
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
