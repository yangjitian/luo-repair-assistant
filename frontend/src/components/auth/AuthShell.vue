<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { BRAND_NAME } from '@/config/brand'
import BrandMark from '@/components/base/BrandMark.vue'
import AuthAside from './AuthAside.vue'
</script>

<template>
  <div class="auth-shell">
    <!-- 桌面左侧 5 份展示区 (>= 960px) -->
    <div class="shell-aside-col">
      <AuthAside />
    </div>

    <!-- 右侧 7 份主表单区 -->
    <main class="shell-main-col">
      <!-- 顶部品牌导航 (点击回 /) -->
      <header class="shell-brand-header">
        <RouterLink to="/" class="brand-link" aria-label="返回首页">
          <BrandMark :size="20" class="brand-icon" />
          <span class="brand-name">{{ BRAND_NAME }}</span>
        </RouterLink>
      </header>

      <!-- 表单承载容器 -->
      <div class="shell-form-wrapper">
        <slot />
      </div>
    </main>
  </div>
</template>

<style scoped>
.auth-shell {
  min-height: 100vh;
  display: grid;
  grid-template-columns: 5fr 7fr;
  background-color: var(--paper);
}

.shell-aside-col {
  display: flex;
}

.shell-aside-col > :deep(.auth-aside) {
  flex: 1;
}

.shell-main-col {
  display: flex;
  flex-direction: column;
  min-height: 100vh;
  padding: 32px 48px;
  background-color: var(--paper);
}

.shell-brand-header {
  display: flex;
  align-items: center;
  margin-bottom: 32px;
}

.brand-link {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  text-decoration: none;
  color: var(--ink-1);
}
.brand-link:hover {
  color: var(--brand);
}
.brand-link:focus-visible {
  outline: 2px solid var(--brand);
  outline-offset: 2px;
}

.brand-icon {
  color: var(--brand);
}

.brand-name {
  font-size: var(--text-ui);
  font-weight: 600;
  letter-spacing: -0.01em;
}

.shell-form-wrapper {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px 0 48px;
}

@media (max-width: 959px) {
  .auth-shell {
    grid-template-columns: 1fr;
  }

  .shell-aside-col {
    display: none;
  }

  .shell-main-col {
    padding: 24px 20px 48px;
  }

  .shell-brand-header {
    margin-bottom: 24px;
  }
}

@media (max-width: 479px) {
  .shell-main-col {
    padding: 16px 16px 36px;
  }
}
</style>
