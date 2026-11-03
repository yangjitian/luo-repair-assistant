<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { BRAND_NAME } from '@/config/brand'
import { LANDING_FOOTER } from '@/config/landing'
import BrandMark from '@/components/base/BrandMark.vue'
</script>

<template>
  <footer class="landing-footer">
    <div class="footer-container">
      <div class="footer-columns">
        <!-- 列 1：品牌与定位 -->
        <div class="footer-col col-brand">
          <div class="brand-row">
            <BrandMark :size="20" class="brand-mark" />
            <span class="brand-name">{{ BRAND_NAME }}</span>
          </div>
          <p class="brand-summary">{{ LANDING_FOOTER.summary }}</p>
        </div>

        <!-- 列 2：产品锚点 -->
        <div class="footer-col col-links">
          <span class="col-title">{{ LANDING_FOOTER.productTitle }}</span>
          <nav class="nav-links-vertical" aria-label="产品导航">
            <a
              v-for="item in LANDING_FOOTER.navLinks"
              :key="item.href"
              :href="item.href"
              class="footer-link"
            >
              {{ item.label }}
            </a>
          </nav>
        </div>

        <!-- 列 3：账号与边界说明 -->
        <div class="footer-col col-account">
          <span class="col-title">{{ LANDING_FOOTER.accountTitle }}</span>
          <nav class="nav-links-vertical" aria-label="账号导航">
            <RouterLink
              v-for="item in LANDING_FOOTER.authLinks"
              :key="item.to"
              :to="item.to"
              class="footer-link"
            >
              {{ item.label }}
            </RouterLink>
          </nav>
          <p class="boundary-note">{{ LANDING_FOOTER.boundary }}</p>
        </div>
      </div>

      <div class="footer-bottom">
        <p class="copyright">
          © {{ LANDING_FOOTER.copyrightYear }} {{ BRAND_NAME }}
        </p>
      </div>
    </div>
  </footer>
</template>

<style scoped>
.landing-footer {
  background-color: var(--paper);
  border-top: 1px solid var(--line);
  padding: 48px 24px 32px;
}

.footer-container {
  max-width: var(--landing-max);
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 36px;
}

.footer-columns {
  display: grid;
  grid-template-columns: 2fr 1fr 1.5fr;
  gap: 48px;
}

.footer-col {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.brand-row {
  display: flex;
  align-items: center;
  gap: 10px;
  color: var(--ink-1);
}

.brand-mark {
  color: var(--brand);
}

.brand-name {
  font-size: var(--text-ui);
  font-weight: 600;
  letter-spacing: -0.01em;
}

.brand-summary {
  font-size: var(--text-sm);
  line-height: var(--leading-sm);
  color: var(--ink-3);
  max-width: 320px;
}

.col-title {
  font-size: var(--text-caption);
  line-height: var(--leading-caption);
  font-weight: 600;
  color: var(--ink-3);
  letter-spacing: 0.04em;
  text-transform: uppercase;
  margin-bottom: 4px;
}

.nav-links-vertical {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.footer-link {
  font-size: var(--text-sm);
  color: var(--ink-2);
  text-decoration: none;
  transition: color var(--motion-fast) var(--ease-standard);
  width: fit-content;
}

.footer-link:hover {
  color: var(--brand);
}

.footer-link:focus-visible {
  outline: 2px solid var(--brand);
  outline-offset: 2px;
}

.boundary-note {
  font-size: var(--text-caption);
  line-height: var(--leading-caption);
  color: var(--ink-3);
  margin-top: 8px;
  max-width: 300px;
}

.footer-bottom {
  padding-top: 24px;
  border-top: 1px solid var(--line);
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.copyright {
  font-size: var(--text-caption);
  color: var(--ink-4);
}

@media (max-width: 767px) {
  .landing-footer {
    padding: 36px 16px 24px;
  }

  .footer-columns {
    grid-template-columns: 1fr;
    gap: 32px;
  }

  .brand-summary,
  .boundary-note {
    max-width: none;
  }
}
</style>
