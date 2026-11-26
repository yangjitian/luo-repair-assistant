<script setup lang="ts">
import { computed } from 'vue'
import { LANDING_HERO, readRoleFromToken } from '@/config/landing'
import { useUserStore } from '@/stores/user'
import AppButton from '@/components/base/AppButton.vue'
import LandingNav from '@/components/landing/LandingNav.vue'
import LandingHeroShowcase from '@/components/landing/LandingHeroShowcase.vue'
import LandingScenarios from '@/components/landing/LandingScenarios.vue'
import LandingFeatures from '@/components/landing/LandingFeatures.vue'
import LandingFlow from '@/components/landing/LandingFlow.vue'
import LandingRules from '@/components/landing/LandingRules.vue'
import LandingCategories from '@/components/landing/LandingCategories.vue'
import LandingFaq from '@/components/landing/LandingFaq.vue'
import LandingCta from '@/components/landing/LandingCta.vue'
import LandingFooter from '@/components/landing/LandingFooter.vue'
import { useScrollReveal } from '@/composables/useScrollReveal'
import '@/styles/landing-motion.css'

useScrollReveal()

const userStore = useUserStore()
const isLoggedIn = computed(() => Boolean(userStore.token))
const entryTarget = computed(() => {
  if (!isLoggedIn.value) return '/verify'
  const role = userStore.user?.role ?? readRoleFromToken(userStore.token)
  return role === 'ADMIN' ? '/admin/dashboard' : '/verify'
})
</script>

<template>
  <div id="top" class="landing-page">
    <div class="scroll-progress" aria-hidden="true"><i /></div>

    <LandingNav />

    <!-- 1. 首屏：大留白通透画布 + 张力主标题 + 抽象轻盈主视觉 -->
    <section class="landing-hero" aria-labelledby="hero-title">
      <div class="hero-wash" aria-hidden="true" />
      <div class="hero-inner">
        <div class="hero-copy">
          <span class="hero-kicker"><i aria-hidden="true" />{{ LANDING_HERO.eyebrow }}</span>
          <h1 id="hero-title" class="hero-headline">
            {{ LANDING_HERO.headlinePart1 }}
            <em class="hero-em">{{ LANDING_HERO.headlinePart2 }}</em>
          </h1>
          <p class="hero-subtitle">{{ LANDING_HERO.subtitle }}</p>
          <div class="hero-actions">
            <AppButton :to="entryTarget" variant="primary" shape="pill" size="lg">
              {{ isLoggedIn ? LANDING_HERO.ctaConsole : LANDING_HERO.ctaPrimary }}
            </AppButton>
            <AppButton
              v-if="!isLoggedIn"
              to="/login"
              variant="secondary"
              shape="pill"
              size="lg"
            >
              登录账号
            </AppButton>
            <AppButton
              v-else
              href="#philosophy"
              variant="secondary"
              shape="pill"
              size="lg"
            >
              {{ LANDING_HERO.ctaExplore }}
            </AppButton>
          </div>
        </div>

        <LandingHeroShowcase />
      </div>
    </section>

    <!-- 2. 常见送修困局：不对称错峰卡组 -->
    <LandingScenarios />

    <!-- 3. 核心价值叙事：3 个高概括理念块 + 下滑浮动视差 -->
    <LandingFeatures />

    <!-- 4. 使用路径：四步评估轨道 -->
    <LandingFlow />

    <!-- 5. 判定原则：逐级收口交互阐释 -->
    <LandingRules />

    <!-- 6. 服务覆盖与边界承诺 -->
    <LandingCategories />

    <!-- 7. 常见问题解答 -->
    <LandingFaq />

    <!-- 8. 收尾 CTA 与极简页脚 -->
    <LandingCta />
    <LandingFooter />
  </div>
</template>

<style scoped>
.landing-page {
  min-height: 100dvh;
  background-color: var(--c-canvas);
  color: var(--c-ink);
  display: flex;
  flex-direction: column;
}

.landing-hero {
  position: relative;
  overflow: hidden;
  padding: 88px 40px 98px;
  background-color: #fbf9f4;
}

.hero-wash {
  position: absolute;
  inset: 0;
  pointer-events: none;
  background:
    radial-gradient(62% 58% at 78% 28%, rgba(217, 128, 82, 0.11) 0%, transparent 72%),
    radial-gradient(54% 54% at 18% 72%, rgba(235, 224, 206, 0.55) 0%, transparent 74%);
}

.hero-inner {
  max-width: var(--landing-max);
  margin: 0 auto;
  display: grid;
  grid-template-columns: 1.02fr 0.98fr;
  gap: 56px;
  align-items: center;
  position: relative;
  z-index: 1;
}

.hero-copy {
  min-width: 0;
}

.hero-kicker {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  font-size: 12px;
  color: var(--c-primary);
  font-weight: 600;
  letter-spacing: 0.06em;
}

.hero-kicker i {
  width: 22px;
  height: 1px;
  background: var(--c-primary);
  display: block;
}

.hero-headline {
  font-family: var(--f-serif);
  font-size: 56px;
  line-height: 1.18;
  letter-spacing: -0.02em;
  margin-top: 22px;
  color: var(--c-secondary);
  font-weight: 700;
}

.hero-em {
  font-style: normal;
  color: var(--c-primary);
  position: relative;
  display: inline-block;
}

.hero-em::after {
  content: '';
  position: absolute;
  left: 0;
  right: 0;
  bottom: 2px;
  height: 2px;
  background: var(--c-primary);
  opacity: 0.52;
}

.hero-subtitle {
  font-size: 15.5px;
  color: var(--c-ink-2);
  margin-top: 22px;
  max-width: 460px;
  line-height: 1.85;
}

.hero-actions {
  display: flex;
  align-items: center;
  gap: 12px;
  flex-wrap: wrap;
  margin-top: 32px;
}

@media (max-width: 1080px) {
  .landing-hero {
    padding: 60px 24px 72px;
  }

  .hero-inner {
    grid-template-columns: 1fr;
    gap: 40px;
  }

  .hero-headline {
    font-size: 42px;
  }

  .hero-subtitle {
    max-width: 560px;
  }
}

@media (max-width: 639px) {
  .landing-hero {
    padding: 40px 16px 52px;
  }

  .hero-headline {
    font-size: 34px;
    line-height: 1.24;
  }

  .hero-actions {
    flex-direction: column;
    align-items: stretch;
    width: 100%;
  }
}
</style>
