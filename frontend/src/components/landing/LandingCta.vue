<script setup lang="ts">
import { computed } from 'vue'
import { LANDING_CTA, readRoleFromToken } from '@/config/landing'
import { useUserStore } from '@/stores/user'
import AppButton from '@/components/base/AppButton.vue'

const userStore = useUserStore()
const isLoggedIn = computed(() => Boolean(userStore.token))
const primaryTo = computed(() => {
  if (!isLoggedIn.value) return '/verify'
  const role = userStore.user?.role ?? readRoleFromToken(userStore.token)
  return role === 'ADMIN' ? '/admin/dashboard' : '/verify'
})
</script>

<template>
  <section class="landing-cta" aria-labelledby="cta-title">
    <div class="cta-glow" aria-hidden="true" />
    <div class="cta-container reveal-node">
      <h2 id="cta-title" class="cta-title">{{ LANDING_CTA.title }}</h2>
      <p class="cta-desc">{{ LANDING_CTA.desc }}</p>
      <div class="cta-actions">
        <AppButton :to="primaryTo" variant="primary" shape="pill" size="lg">
          {{ isLoggedIn ? LANDING_CTA.consoleLabel : LANDING_CTA.primaryLabel }}
        </AppButton>
        <AppButton
          v-if="!isLoggedIn"
          to="/register"
          variant="secondary"
          shape="pill"
          size="lg"
        >
          {{ LANDING_CTA.secondaryLabel }}
        </AppButton>
      </div>
    </div>
  </section>
</template>

<style scoped>
.landing-cta {
  position: relative;
  overflow: hidden;
  background: linear-gradient(180deg, #fcfaf6 0%, #f6ede1 100%);
  border-bottom: 1px solid var(--c-line);
  padding: 84px 40px;
  text-align: center;
}

.cta-glow {
  position: absolute;
  left: 50%;
  top: 50%;
  transform: translate(-50%, -50%);
  width: 560px;
  height: 260px;
  background: radial-gradient(circle, rgba(217, 128, 82, 0.14) 0%, transparent 70%);
  pointer-events: none;
}

.cta-container {
  position: relative;
  z-index: 1;
  max-width: 640px;
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
}

.cta-title {
  font-family: var(--f-serif);
  font-size: 34px;
  line-height: 1.28;
  font-weight: 700;
  color: var(--c-ink);
}

.cta-desc {
  font-size: 14.5px;
  line-height: 1.8;
  color: var(--c-ink-2);
}

.cta-actions {
  margin-top: 14px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 12px;
  flex-wrap: wrap;
}

@media (max-width: 959px) {
  .landing-cta {
    padding: 64px 20px;
  }

  .cta-title {
    font-size: 28px;
  }
}

@media (max-width: 639px) {
  .landing-cta {
    padding: 52px 16px;
  }

  .cta-actions {
    width: 100%;
    flex-direction: column;
    align-items: stretch;
  }
}
</style>
