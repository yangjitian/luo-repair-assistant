<script setup lang="ts">
import AppButton from '@/components/base/AppButton.vue'
</script>

<template>
  <section class="landing-cta" aria-labelledby="cta-title">
    <div class="section-container">
      <div class="cta-card">
        <h2 id="cta-title" class="cta-title">先把手里的物品记清楚。</h2>
        <p class="cta-desc">记录部件保修期、对照官方规则、看清维修账目。</p>
        <div class="cta-action">
          <AppButton to="/register" variant="primary" size="lg">
            注册账号
          </AppButton>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.landing-cta {
  padding: 96px 24px;
  border-top: 1px solid var(--line);
}

.section-container {
  max-width: var(--landing-max);
  margin: 0 auto;
}

.cta-card {
  padding: 64px 32px;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-xl);
  text-align: center;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 16px;
}

.cta-title {
  font-size: var(--text-h2);
  line-height: var(--leading-h2);
  font-weight: 600;
  color: var(--ink-1);
}

.cta-desc {
  font-size: var(--text-body);
  line-height: var(--leading-body);
  color: var(--ink-3);
  max-width: 480px;
}

.cta-action {
  margin-top: 16px;
}

@media (max-width: 959px) {
  .landing-cta {
    padding: 72px 20px;
  }
  .cta-card {
    padding: 48px 24px;
  }
  .cta-title {
    font-size: var(--text-h3);
    line-height: var(--leading-h3);
  }
}

@media (max-width: 639px) {
  .landing-cta {
    padding: 56px 16px;
  }
  .cta-card {
    padding: 36px 16px;
  }
}
</style>
