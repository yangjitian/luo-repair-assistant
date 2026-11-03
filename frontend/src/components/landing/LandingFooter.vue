<script setup lang="ts">
import { BRAND_NAME } from '@/config/brand'
import BrandMark from '@/components/base/BrandMark.vue'
</script>

<template>
  <footer class="landing-footer">
    <div class="footer-container">
      <div class="footer-top">
        <div class="footer-brand">
          <BrandMark :size="20" class="brand-mark" />
          <span class="brand-name">{{ BRAND_NAME }}</span>
        </div>

        <nav class="footer-nav" aria-label="页脚导航">
          <a href="#features" class="footer-link">功能</a>
          <a href="#flow" class="footer-link">流程</a>
          <a href="#rules" class="footer-link">规则</a>
          <a href="#faq" class="footer-link">常见问题</a>
          <RouterLink to="/login" class="footer-link">登录</RouterLink>
          <RouterLink to="/register" class="footer-link">注册</RouterLink>
        </nav>
      </div>

      <div class="footer-bottom">
        <p class="copyright">© 2026 {{ BRAND_NAME }}</p>
      </div>
    </div>
  </footer>
</template>

<style scoped>
.landing-footer {
  border-top: 1px solid var(--line);
  background: var(--surface);
  padding: 48px 24px 32px;
}

.footer-container {
  max-width: var(--landing-max);
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  gap: 32px;
}

.footer-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-wrap: wrap;
  gap: 24px;
}

.footer-brand {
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
}

.footer-nav {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 24px;
}

.footer-link {
  font-size: var(--text-sm);
  color: var(--ink-2);
  text-decoration: none;
  transition: color var(--motion-fast) var(--ease-standard);
}
.footer-link:hover {
  color: var(--brand);
}
.footer-link:focus-visible {
  outline: 2px solid var(--brand);
  outline-offset: 2px;
}

.footer-bottom {
  padding-top: 24px;
  border-top: 1px solid var(--line);
  display: flex;
  justify-content: space-between;
}

.copyright {
  font-size: var(--text-caption);
  color: var(--ink-4);
}

@media (max-width: 639px) {
  .landing-footer {
    padding: 36px 16px 24px;
  }
  .footer-top {
    flex-direction: column;
    align-items: flex-start;
    gap: 20px;
  }
  .footer-nav {
    gap: 16px;
  }
}
</style>
