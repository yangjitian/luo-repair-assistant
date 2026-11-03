<script setup lang="ts">
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { BRAND_NAME } from '@/config/brand'
import AppButton from '@/components/base/AppButton.vue'
import AppIcon from '@/components/base/AppIcon.vue'
import BrandMark from '@/components/base/BrandMark.vue'

const TOKEN_KEY = 'luo-repair-token'
const isScrolled = ref(false)
const isMobileMenuOpen = ref(false)
const loggedIn = ref(false)
const consoleTarget = '/assets'

function onScroll() {
  isScrolled.value = window.scrollY > 24
}

function toggleMobileMenu() {
  isMobileMenuOpen.value = !isMobileMenuOpen.value
}

function closeMobileMenu() {
  isMobileMenuOpen.value = false
}

onMounted(() => {
  try {
    loggedIn.value = Boolean(localStorage.getItem(TOKEN_KEY))
  } catch {
    loggedIn.value = false
  }
  window.addEventListener('scroll', onScroll, { passive: true })
  onScroll()
})

onBeforeUnmount(() => {
  window.removeEventListener('scroll', onScroll)
})
</script>

<template>
  <header
    class="landing-nav"
    :class="{ 'is-scrolled': isScrolled, 'is-open': isMobileMenuOpen }"
  >
    <div class="nav-container">
      <!-- 品牌 (S8: RouterLink to="/") -->
      <RouterLink to="/" class="nav-brand" @click="closeMobileMenu">
        <BrandMark :size="20" class="brand-mark" />
        <span class="brand-name">{{ BRAND_NAME }}</span>
      </RouterLink>

      <!-- 桌面锚点导航 -->
      <nav class="nav-links" aria-label="页面导航">
        <a href="#features" class="nav-link">功能</a>
        <a href="#flow" class="nav-link">流程</a>
        <a href="#rules" class="nav-link">规则</a>
        <a href="#faq" class="nav-link">常见问题</a>
      </nav>

      <!-- 右侧操作 (S4: computed loggedIn + role-based consoleTarget) -->
      <div class="nav-actions">
        <template v-if="loggedIn">
          <AppButton :to="consoleTarget" variant="primary" size="sm" shape="pill">
            进入控制台
          </AppButton>
        </template>
        <template v-else>
          <AppButton to="/login" variant="secondary" size="sm" class="action-login">
            登录
          </AppButton>
          <AppButton to="/register" variant="primary" size="sm" shape="pill">
            注册账号
          </AppButton>
        </template>

        <!-- 移动端汉堡切换 -->
        <button
          type="button"
          class="mobile-toggle"
          :aria-expanded="isMobileMenuOpen"
          aria-controls="landing-mobile-menu"
          :aria-label="isMobileMenuOpen ? '关闭菜单' : '打开菜单'"
          @click="toggleMobileMenu"
        >
          <AppIcon :name="isMobileMenuOpen ? 'close' : 'menu'" :size="20" />
        </button>
      </div>
    </div>

    <!-- 移动端展开菜单 -->
    <div
      v-if="isMobileMenuOpen"
      id="landing-mobile-menu"
      class="mobile-menu"
    >
      <nav class="mobile-nav-links" aria-label="移动端页面导航">
        <a href="#features" class="mobile-nav-link" @click="closeMobileMenu">功能</a>
        <a href="#flow" class="mobile-nav-link" @click="closeMobileMenu">流程</a>
        <a href="#rules" class="mobile-nav-link" @click="closeMobileMenu">规则</a>
        <a href="#faq" class="mobile-nav-link" @click="closeMobileMenu">常见问题</a>
      </nav>
      <div class="mobile-nav-actions">
        <template v-if="loggedIn">
          <AppButton :to="consoleTarget" variant="primary" size="md" shape="pill" block @click="closeMobileMenu">
            进入控制台
          </AppButton>
        </template>
        <template v-else>
          <AppButton to="/login" variant="secondary" size="md" shape="pill" block @click="closeMobileMenu">
            登录
          </AppButton>
          <AppButton to="/register" variant="primary" size="md" shape="pill" block @click="closeMobileMenu">
            注册账号
          </AppButton>
        </template>
      </div>
    </div>
  </header>
</template>

<style scoped>
.landing-nav {
  position: sticky;
  top: 0;
  left: 0;
  right: 0;
  height: 72px;
  z-index: 50;
  transition:
    background-color var(--motion-base) var(--ease-standard),
    border-color var(--motion-base) var(--ease-standard);
  background-color: transparent;
  border-bottom: 1px solid transparent;
}

.landing-nav.is-scrolled,
.landing-nav.is-open {
  background: var(--surface);
  border-bottom-color: var(--line);
}

.nav-container {
  max-width: var(--landing-max);
  height: 100%;
  margin: 0 auto;
  padding: 0 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.nav-brand {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  color: var(--ink-1);
  text-decoration: none;
  flex-shrink: 0;
}
.nav-brand:focus-visible {
  outline: 2px solid var(--brand);
  outline-offset: 2px;
}

.brand-mark {
  color: var(--brand);
}

.brand-name {
  font-size: var(--text-ui);
  font-weight: 600;
  letter-spacing: -0.01em;
}

.nav-links {
  display: flex;
  align-items: center;
  gap: 28px;
}

.nav-link {
  font-size: var(--text-ui);
  color: var(--ink-2);
  text-decoration: none;
  font-weight: 500;
  transition: color var(--motion-fast) var(--ease-standard);
}
.nav-link:hover {
  color: var(--brand);
}
.nav-link:focus-visible {
  outline: 2px solid var(--brand);
  outline-offset: 2px;
}

.nav-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.mobile-toggle {
  display: none;
  width: 40px;
  height: 40px;
  background: transparent;
  border: 1px solid var(--line);
  border-radius: var(--radius-sm);
  color: var(--ink-2);
  cursor: pointer;
  align-items: center;
  justify-content: center;
  transition:
    background-color var(--motion-fast) var(--ease-standard),
    border-color var(--motion-fast) var(--ease-standard);
}
.mobile-toggle:hover {
  background-color: var(--surface-subtle);
  border-color: var(--line-strong);
}
.mobile-toggle:focus-visible {
  outline: 2px solid var(--brand);
  outline-offset: 2px;
}

.mobile-menu {
  display: none;
  background: var(--surface);
  border-bottom: 1px solid var(--line);
  padding: 16px 24px 24px;
}

.mobile-nav-links {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 20px;
}

.mobile-nav-link {
  font-size: var(--text-body);
  color: var(--ink-1);
  text-decoration: none;
  padding: 8px 0;
  font-weight: 500;
}
.mobile-nav-link:hover {
  color: var(--brand);
}

.mobile-nav-actions {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

@media (max-width: 959px) {
  .nav-links {
    display: none;
  }

  .mobile-toggle {
    display: inline-flex;
  }

  .action-login {
    display: none;
  }

  .mobile-menu {
    display: block;
  }
}
</style>
