<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { BRAND_NAME } from '@/config/brand'
import { LANDING_FOOTER } from '@/config/landing'
import BrandMark from '@/components/base/BrandMark.vue'
</script>

<template>
  <footer class="landing-footer">
    <div class="footer-container">
      <div class="footer-top">
        <div class="brand-col">
          <div class="brand-row">
            <span class="brand-badge" aria-hidden="true">
              <BrandMark :size="14" />
            </span>
            <span class="brand-name">{{ BRAND_NAME }}</span>
          </div>
          <p class="brand-summary">{{ LANDING_FOOTER.summary }}</p>
        </div>

        <nav class="footer-nav" aria-label="页脚导航">
          <template v-for="item in LANDING_FOOTER.navLinks" :key="item.label">
            <a v-if="item.href" :href="item.href" class="footer-link">{{ item.label }}</a>
            <RouterLink v-else-if="item.to" :to="item.to" class="footer-link">{{ item.label }}</RouterLink>
          </template>
        </nav>
      </div>

      <div class="footer-bottom">
        <p class="boundary-note">{{ LANDING_FOOTER.boundary }}</p>
        <p class="copyright">© {{ LANDING_FOOTER.copyrightYear }} {{ BRAND_NAME }}</p>
      </div>
    </div>
  </footer>
</template>

<style scoped>
.landing-footer {
  background-color: var(--c-canvas);
  padding: 36px 40px 32px;
}

.footer-container {
  max-width: var(--landing-max);
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 24px;
}

.footer-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 24px;
  flex-wrap: wrap;
}

.brand-col {
  display: flex;
  flex-direction: column;
  gap: 6px;
}

.brand-row {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  color: var(--c-ink);
}

.brand-badge {
  width: 24px;
  height: 24px;
  border-radius: 6px;
  background: var(--c-primary);
  color: #ffffff;
  display: grid;
  place-items: center;
}

.brand-name {
  font-size: 13.5px;
  font-weight: 700;
}

.brand-summary {
  font-size: 12px;
  color: var(--c-ink-3);
}

.footer-nav {
  display: flex;
  align-items: center;
  gap: 24px;
  flex-wrap: wrap;
}

.footer-link {
  font-size: 13px;
  color: var(--c-ink-2);
  text-decoration: none;
  transition: color var(--e-fast) var(--e-ease);
}

.footer-link:hover {
  color: var(--c-primary);
}

.footer-bottom {
  padding-top: 18px;
  border-top: 1px solid var(--c-line);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  flex-wrap: wrap;
}

.boundary-note,
.copyright {
  font-size: 11.5px;
  color: var(--c-ink-3);
  line-height: 1.6;
}

@media (max-width: 959px) {
  .landing-footer {
    padding: 32px 20px 28px;
  }
}

@media (max-width: 639px) {
  .landing-footer {
    padding: 28px 16px 24px;
  }

  .footer-nav {
    gap: 16px;
  }
}
</style>
