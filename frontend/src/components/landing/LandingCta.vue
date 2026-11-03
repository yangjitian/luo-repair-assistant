<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { LANDING_CTA } from '@/config/landing'
import AppButton from '@/components/base/AppButton.vue'
</script>

<template>
  <section class="landing-cta" aria-labelledby="cta-title">
    <div class="cta-container">
      <h2 id="cta-title" class="cta-title">{{ LANDING_CTA.title }}</h2>
      <p class="cta-desc">{{ LANDING_CTA.desc }}</p>
      <div class="cta-action">
        <AppButton
          to="/register"
          variant="secondary"
          shape="pill"
          size="lg"
          class="cta-btn"
        >
          {{ LANDING_CTA.buttonText }}
        </AppButton>
      </div>
      <p class="cta-login-row">
        <span>{{ LANDING_CTA.loginPrompt }}</span>
        <RouterLink to="/login" class="login-link">
          {{ LANDING_CTA.loginText }}
        </RouterLink>
      </p>
    </div>
  </section>
</template>

<style scoped>
.landing-cta {
  background-color: var(--brand);
  padding: 96px 24px;
  text-align: center;
}

.cta-container {
  max-width: var(--landing-max);
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 20px;
}

.cta-title {
  font-size: var(--text-section);
  line-height: var(--leading-section);
  font-weight: 600;
  color: var(--brand-on);
}

.cta-desc {
  font-size: var(--text-body);
  line-height: var(--leading-body);
  color: var(--brand-on);
  opacity: 0.75;
  max-width: 520px;
}

.cta-action {
  margin-top: 12px;
}

.cta-btn {
  min-width: 160px;
}

.cta-login-row {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: var(--text-sm);
  color: var(--brand-on);
  opacity: 0.85;
  margin-top: 4px;
}

.login-link {
  color: var(--brand-on);
  text-decoration: underline;
  font-weight: 500;
  transition: opacity var(--motion-fast) var(--ease-standard);
}

.login-link:hover {
  opacity: 1;
}

.login-link:focus-visible {
  outline: 2px solid var(--brand-on);
  outline-offset: 2px;
}

@media (max-width: 959px) {
  .landing-cta {
    padding: 72px 20px;
  }

  .cta-title {
    font-size: var(--text-h2);
    line-height: var(--leading-h2);
  }
}

@media (max-width: 639px) {
  .landing-cta {
    padding: 64px 16px;
  }

  .cta-btn {
    width: 100%;
  }
}
</style>
