<script setup lang="ts">
import { computed } from 'vue'
import { RouterLink, useRoute } from 'vue-router'
import { BRAND_NAME } from '@/config/brand'
import BrandMark from '@/components/base/BrandMark.vue'
import AuthAside from './AuthAside.vue'

const route = useRoute()
const isRegister = computed(() => route.path === '/register')
</script>

<template>
  <div class="auth-viewport">
    <!-- 统一柔光背景，左右共享同一片光影与画布 -->
    <div class="viewport-glow glow-left" aria-hidden="true" />
    <div class="viewport-glow glow-right" aria-hidden="true" />

    <div class="unified-shell">
      <!-- 桌面左侧品牌氛围区 -->
      <div class="shell-aside-col">
        <AuthAside />
      </div>

      <!-- 右侧表单区：与左侧处于同一个大圆角融合容器内 -->
      <main class="shell-main-col">
        <header class="shell-top-bar">
          <!-- 移动端展示精简品牌标识；桌面端由左侧统一展示品牌并保留柔和返回首页链接 -->
          <RouterLink to="/" class="mobile-brand-link" aria-label="返回首页">
            <span class="brand-badge" aria-hidden="true">
              <BrandMark :size="15" />
            </span>
            <span class="brand-name">{{ BRAND_NAME }}</span>
          </RouterLink>

          <RouterLink to="/" class="desktop-home-link">
            ← 返回首页
          </RouterLink>

          <nav class="mode-switch" aria-label="切换登录或注册">
            <RouterLink
              to="/login"
              class="mode-tab"
              :class="{ 'is-active': !isRegister }"
            >
              登录
            </RouterLink>
            <RouterLink
              to="/register"
              class="mode-tab"
              :class="{ 'is-active': isRegister }"
            >
              注册
            </RouterLink>
          </nav>
        </header>

        <div class="shell-form-wrapper">
          <div class="auth-form-stage">
            <slot />
          </div>
        </div>
      </main>
    </div>
  </div>
</template>

<style scoped>
.auth-viewport {
  min-height: 100dvh;
  position: relative;
  overflow-x: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 28px 24px;
  background-color: #faf8f3;
}

.viewport-glow {
  position: fixed;
  border-radius: 50%;
  pointer-events: none;
  filter: blur(72px);
}

.glow-left {
  width: 520px;
  height: 520px;
  top: -120px;
  left: -80px;
  background: radial-gradient(circle, rgba(217, 128, 82, 0.14) 0%, transparent 72%);
}

.glow-right {
  width: 480px;
  height: 480px;
  right: -80px;
  bottom: -120px;
  background: radial-gradient(circle, rgba(85, 106, 91, 0.1) 0%, transparent 72%);
}

/* 一体化大圆角融合双栏容器 */
.unified-shell {
  position: relative;
  z-index: 1;
  width: 100%;
  max-width: 960px;
  min-height: 600px;
  display: grid;
  grid-template-columns: 10fr 11fr;
  background: rgba(255, 255, 255, 0.84);
  border: 1px solid rgba(211, 203, 187, 0.62);
  border-radius: 24px;
  box-shadow:
    0 2px 8px rgba(72, 56, 36, 0.03),
    0 26px 64px -30px rgba(72, 56, 36, 0.16);
  backdrop-filter: blur(18px);
  overflow: hidden;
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
  padding: 32px 44px 36px;
  background: rgba(255, 255, 255, 0.56);
}

.shell-top-bar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.mobile-brand-link {
  display: none;
  align-items: center;
  gap: 8px;
  text-decoration: none;
  color: var(--c-ink);
}

.brand-badge {
  width: 26px;
  height: 26px;
  border-radius: 7px;
  background: var(--c-primary);
  color: #ffffff;
  display: grid;
  place-items: center;
}

.brand-name {
  font-size: 14px;
  font-weight: 700;
}

.desktop-home-link {
  font-size: 12.5px;
  font-weight: 500;
  color: var(--c-ink-3);
  text-decoration: none;
  transition: color var(--e-fast) var(--e-ease);
}

.desktop-home-link:hover {
  color: var(--c-primary);
}

.mode-switch {
  display: inline-flex;
  background: rgba(239, 233, 222, 0.72);
  border: 1px solid rgba(211, 203, 187, 0.6);
  border-radius: var(--r-pill);
  padding: 3px;
  gap: 2px;
}

.mode-tab {
  padding: 5px 15px;
  border-radius: var(--r-pill);
  font-size: 12.5px;
  font-weight: 600;
  color: var(--c-ink-2);
  text-decoration: none;
  transition:
    background-color var(--e-fast) var(--e-ease),
    color var(--e-fast) var(--e-ease),
    box-shadow var(--e-fast) var(--e-ease);
}

.mode-tab:hover:not(.is-active) {
  color: var(--c-ink);
}

.mode-tab.is-active {
  background: var(--c-surface);
  color: var(--c-ink);
  box-shadow: 0 2px 6px -2px rgba(72, 56, 36, 0.14);
}

.shell-form-wrapper {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 28px 0 8px;
}

.auth-form-stage {
  width: 100%;
  max-width: 380px;
  animation: auth-form-enter 0.36s cubic-bezier(0.22, 1, 0.36, 1) both;
}

@keyframes auth-form-enter {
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
  .auth-form-stage {
    animation: none;
  }
}

@media (max-width: 919px) {
  .auth-viewport {
    padding: 20px 16px;
  }

  .unified-shell {
    max-width: 480px;
    min-height: auto;
    grid-template-columns: 1fr;
    border-radius: 20px;
  }

  .shell-aside-col {
    display: none;
  }

  .mobile-brand-link {
    display: inline-flex;
  }

  .desktop-home-link {
    display: none;
  }

  .shell-main-col {
    padding: 24px 26px 32px;
  }
}

@media (max-width: 479px) {
  .auth-viewport {
    padding: 14px 12px;
  }

  .unified-shell {
    border-radius: 18px;
  }

  .shell-main-col {
    padding: 20px 18px 26px;
  }
}
</style>
