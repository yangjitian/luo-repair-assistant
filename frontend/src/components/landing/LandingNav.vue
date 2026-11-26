<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { RouterLink } from 'vue-router'
import { BRAND_NAME } from '@/config/brand'
import { readRoleFromToken } from '@/config/landing'
import { useUserStore } from '@/stores/user'
import AppButton from '@/components/base/AppButton.vue'
import AppIcon from '@/components/base/AppIcon.vue'
import BrandMark from '@/components/base/BrandMark.vue'

const userStore = useUserStore()
const isScrolled = ref(false)
const isMobileMenuOpen = ref(false)

const loggedIn = computed(() => Boolean(userStore.token))
const role = computed(() => userStore.user?.role ?? readRoleFromToken(userStore.token))
const consoleTarget = computed(() => (role.value === 'ADMIN' ? '/admin/dashboard' : '/verify'))
const consoleLabel = computed(() => (role.value === 'ADMIN' ? '进入管理后台' : '进入系统'))

function onScroll() {
  isScrolled.value = window.scrollY > 18
}

function toggleMobileMenu() {
  isMobileMenuOpen.value = !isMobileMenuOpen.value
}

function closeMobileMenu() {
  isMobileMenuOpen.value = false
}

onMounted(() => {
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
      <RouterLink to="/" class="nav-brand" @click="closeMobileMenu">
        <span class="brand-badge" aria-hidden="true">
          <BrandMark :size="16" />
        </span>
        <span class="brand-name">{{ BRAND_NAME }}</span>
      </RouterLink>

      <nav class="nav-links" aria-label="页面导航">
        <a href="#philosophy" class="nav-link">核心理念</a>
        <a href="#flow" class="nav-link">核验流程</a>
        <a href="#rules" class="nav-link">判定原则</a>
        <a href="#faq" class="nav-link">常见问题</a>
      </nav>

      <div class="nav-actions">
        <template v-if="loggedIn">
          <AppButton :to="consoleTarget" variant="primary" shape="pill" size="sm">
            {{ consoleLabel }}
          </AppButton>
        </template>
        <template v-else>
          <AppButton to="/login" variant="ghost" size="sm" class="action-login">
            登录
          </AppButton>
          <AppButton to="/register" variant="primary" shape="pill" size="sm">
            开始使用
          </AppButton>
        </template>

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

    <div
      v-if="isMobileMenuOpen"
      id="landing-mobile-menu"
      class="mobile-menu"
    >
      <nav class="mobile-nav-links" aria-label="移动端页面导航">
        <a href="#philosophy" class="mobile-nav-link" @click="closeMobileMenu">核心理念</a>
        <a href="#flow" class="mobile-nav-link" @click="closeMobileMenu">核验流程</a>
        <a href="#rules" class="mobile-nav-link" @click="closeMobileMenu">判定原则</a>
        <a href="#faq" class="mobile-nav-link" @click="closeMobileMenu">常见问题</a>
      </nav>
      <div class="mobile-nav-actions">
        <template v-if="loggedIn">
          <AppButton :to="consoleTarget" variant="primary" size="md" block @click="closeMobileMenu">
            {{ consoleLabel }}
          </AppButton>
        </template>
        <template v-else>
          <AppButton to="/login" variant="secondary" size="md" block @click="closeMobileMenu">
            登录
          </AppButton>
          <AppButton to="/register" variant="primary" size="md" block @click="closeMobileMenu">
            开始使用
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
  height: 66px;
  z-index: 50;
  background-color: rgba(251, 249, 244, 0.72);
  border-bottom: 1px solid rgba(211, 203, 187, 0.35);
  backdrop-filter: blur(14px);
  transition:
    background-color var(--e-base) var(--e-ease),
    border-color var(--e-base) var(--e-ease),
    box-shadow var(--e-base) var(--e-ease);
}

.landing-nav.is-scrolled,
.landing-nav.is-open {
  background-color: rgba(255, 255, 255, 0.94);
  border-bottom-color: var(--c-line);
  box-shadow: 0 10px 30px -24px rgba(72, 56, 36, 0.35);
}

.nav-container {
  max-width: var(--landing-max);
  height: 100%;
  margin: 0 auto;
  padding: 0 40px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.nav-brand {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  color: var(--c-ink);
  text-decoration: none;
  flex-shrink: 0;
}

.brand-badge {
  width: 30px;
  height: 30px;
  border-radius: 9px;
  background: var(--c-primary);
  color: #ffffff;
  display: grid;
  place-items: center;
}

.brand-name {
  font-size: 15px;
  font-weight: 700;
  letter-spacing: -0.01em;
}

.nav-links {
  display: flex;
  align-items: center;
  gap: 32px;
}

.nav-link {
  font-size: 13.5px;
  color: var(--c-ink-2);
  font-weight: 500;
  padding: 6px 2px;
  transition: color var(--e-fast) var(--e-ease);
}

.nav-link:hover {
  color: var(--c-primary);
}

.nav-actions {
  display: flex;
  align-items: center;
  gap: 10px;
}

.mobile-toggle {
  display: none;
  width: 38px;
  height: 38px;
  background: transparent;
  border: 1px solid var(--c-line-2);
  border-radius: var(--r-sm);
  color: var(--c-ink-2);
  align-items: center;
  justify-content: center;
}

.mobile-menu {
  display: none;
  background: var(--c-surface);
  border-bottom: 1px solid var(--c-line);
  padding: 16px 20px 24px;
}

.mobile-nav-links {
  display: flex;
  flex-direction: column;
  gap: 6px;
  margin-bottom: 16px;
}

.mobile-nav-link {
  font-size: var(--t-body);
  color: var(--c-ink);
  padding: 10px 0;
  font-weight: 500;
  border-bottom: 1px solid var(--c-line);
}

.mobile-nav-link:last-child {
  border-bottom: none;
}

.mobile-nav-actions {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

@media (max-width: 959px) {
  .nav-container {
    padding: 0 20px;
  }

  .nav-links,
  .action-login {
    display: none;
  }

  .mobile-toggle {
    display: inline-flex;
  }

  .mobile-menu {
    display: block;
  }
}
</style>
