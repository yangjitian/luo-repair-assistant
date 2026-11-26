<script setup lang="ts">
import { computed, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { BRAND_NAME } from '@/config/brand'
import { useUserStore } from '@/stores/user'
import { useFocusTrap } from '@/composables/useFocusTrap'
import AppIcon from '@/components/base/AppIcon.vue'
import AppMenu, { type MenuItem } from '@/components/base/AppMenu.vue'
import BrandMark from '@/components/base/BrandMark.vue'

const userStore = useUserStore()
const router = useRouter()
const route = useRoute()

const isDrawerOpen = ref(false)
const isUserMenuOpen = ref(false)
const asideRef = ref<HTMLElement | null>(null)
const triggerBtnRef = ref<HTMLButtonElement | null>(null)

useFocusTrap(asideRef, isDrawerOpen)

const displayName = computed(() => userStore.user?.displayName || userStore.user?.userAccount || '用户')
const avatarChar = computed(() => displayName.value.charAt(0).toUpperCase())

const currentTitle = computed(() => (route.meta.title as string) || '')

const isAdmin = computed(() => userStore.user?.role === 'ADMIN')

/**
 * 管理员可临时切到消费者端查看真实消费者页面。
 * 用路径而不是额外状态机来判断"当前在哪一端"：刷新、前进后退、直接输网址都不会错位。
 */
const inAdminArea = computed(() => route.path.startsWith('/admin'))

/** 侧栏与面包屑都跟随所在端切换，避免出现「管理导航 + 我的物品页面」的割裂状态 */
const showsAdminNav = computed(() => isAdmin.value && inAdminArea.value)

const rootBreadcrumb = computed(() => {
  if (showsAdminNav.value) {
    return { label: '管理后台', to: '/admin/dashboard' }
  }
  return { label: '工作台', to: '/assets' }
})

const userMenuItems = computed<MenuItem[]>(() => [
  {
    key: 'account',
    label: userStore.user?.userAccount ? `@${userStore.user.userAccount}` : '账号',
    disabled: true,
  },
  {
    key: 'logout',
    label: '退出登录',
    icon: 'logout',
    danger: true,
  },
])

function openDrawer() {
  isDrawerOpen.value = true
}

function closeDrawer() {
  if (isDrawerOpen.value) {
    isDrawerOpen.value = false
    triggerBtnRef.value?.focus()
  }
}

function handleKeyDown(event: KeyboardEvent) {
  if (isDrawerOpen.value && event.key === 'Escape') {
    event.preventDefault()
    closeDrawer()
  }
}

watch(isDrawerOpen, (isOpen) => {
  if (isOpen) {
    document.body.style.overflow = 'hidden'
    window.addEventListener('keydown', handleKeyDown)
  } else {
    document.body.style.overflow = ''
    window.removeEventListener('keydown', handleKeyDown)
  }
})

watch(
  () => route.fullPath,
  () => {
    closeDrawer()
  },
)

async function handleUserMenuSelect(key: string) {
  if (key === 'logout') {
    await userStore.logout()
    router.push('/login')
  }
}

onMounted(async () => {
  if (!userStore.user) {
    try {
      await userStore.fetchMe()
    } catch {
      // request.ts handles 401 redirect
    }
  }
})

onBeforeUnmount(() => {
  document.body.style.overflow = ''
  window.removeEventListener('keydown', handleKeyDown)
})
</script>

<template>
  <div class="shell-layout">
    <!-- 移动端遮罩 -->
    <transition name="shell-fade">
      <div
        v-if="isDrawerOpen"
        class="shell-overlay"
        aria-hidden="true"
        @click="closeDrawer"
      />
    </transition>

    <!-- 深色侧栏 -->
    <aside
      id="shell-nav"
      ref="asideRef"
      class="shell-aside"
      :class="{ 'is-open': isDrawerOpen }"
      aria-label="主导航"
    >
      <div class="shell-brand">
        <RouterLink to="/" class="shell-brand-content" title="返回首页" @click="closeDrawer">
          <span class="shell-brand-badge" aria-hidden="true">
            <BrandMark :size="16" />
          </span>
          <span class="shell-brand-text">
            <span class="shell-brand-name">{{ BRAND_NAME }}</span>
            <span class="shell-brand-sub">保修识别与维修决策</span>
          </span>
        </RouterLink>
        <button
          v-if="isDrawerOpen"
          type="button"
          class="shell-drawer-close"
          aria-label="关闭导航"
          @click="closeDrawer"
        >
          <AppIcon name="close" :size="20" />
        </button>
      </div>

      <!-- L1–L6 六级色带：全站品牌母题 -->
      <div class="shell-grade" aria-hidden="true">
        <i /><i /><i /><i /><i /><i />
      </div>

      <nav class="shell-nav">
        <!-- 管理员分支：仅停留在 /admin/** 时显示 -->
        <template v-if="showsAdminNav">
          <div class="shell-group-title">管理工作台</div>

          <RouterLink
            to="/admin/dashboard"
            class="shell-nav-item"
            :class="{ 'is-active': route.path.startsWith('/admin/dashboard') }"
            @click="closeDrawer"
          >
            <AppIcon name="dashboard" :size="18" class="shell-nav-icon" />
            <span class="shell-nav-text">运营看板</span>
          </RouterLink>

          <RouterLink
            to="/admin/brands"
            class="shell-nav-item"
            :class="{ 'is-active': route.path.startsWith('/admin/brands') }"
            @click="closeDrawer"
          >
            <AppIcon name="brands" :size="18" class="shell-nav-icon" />
            <span class="shell-nav-text">品牌与官方通道</span>
          </RouterLink>

          <RouterLink
            to="/admin/models"
            class="shell-nav-item"
            :class="{ 'is-active': route.path.startsWith('/admin/models') }"
            @click="closeDrawer"
          >
            <AppIcon name="models" :size="18" class="shell-nav-icon" />
            <span class="shell-nav-text">机型与报价库</span>
          </RouterLink>

          <RouterLink
            to="/admin/recalls"
            class="shell-nav-item"
            :class="{ 'is-active': route.path.startsWith('/admin/recalls') }"
            @click="closeDrawer"
          >
            <AppIcon name="recall" :size="18" class="shell-nav-icon" />
            <span class="shell-nav-text">召回与特例</span>
          </RouterLink>

          <RouterLink
            to="/admin/decision-config"
            class="shell-nav-item"
            :class="{ 'is-active': route.path.startsWith('/admin/decision-config') }"
            @click="closeDrawer"
          >
            <AppIcon name="sliders" :size="18" class="shell-nav-icon" />
            <span class="shell-nav-text">决策参数配置</span>
          </RouterLink>

          <RouterLink
            to="/admin/unmatched-queue"
            class="shell-nav-item"
            :class="{ 'is-active': route.path.startsWith('/admin/unmatched-queue') }"
            @click="closeDrawer"
          >
            <AppIcon name="queue" :size="18" class="shell-nav-icon" />
            <span class="shell-nav-text">未命中机型队列</span>
          </RouterLink>

          <RouterLink
            to="/admin/audit-logs"
            class="shell-nav-item"
            :class="{ 'is-active': route.path.startsWith('/admin/audit-logs') }"
            @click="closeDrawer"
          >
            <AppIcon name="audit" :size="18" class="shell-nav-icon" />
            <span class="shell-nav-text">核验记录审计</span>
          </RouterLink>
        </template>

        <!-- 消费者分支 -->
        <template v-else>
          <div class="shell-group-title">
            物品与核验
            <span v-if="isAdmin" class="shell-group-hint">消费者端</span>
          </div>

          <RouterLink
            to="/assets"
            class="shell-nav-item"
            :class="{ 'is-active': route.path.startsWith('/assets') }"
            @click="closeDrawer"
          >
            <AppIcon name="inventory" :size="18" class="shell-nav-icon" />
            <span class="shell-nav-text">我的物品</span>
          </RouterLink>

          <RouterLink
            to="/verify"
            class="shell-nav-item"
            :class="{
              'is-active':
                route.path.startsWith('/verify') &&
                !route.path.startsWith('/verify/records'),
            }"
            @click="closeDrawer"
          >
            <AppIcon name="verify" :size="18" class="shell-nav-icon" />
            <span class="shell-nav-text">保修核验</span>
          </RouterLink>

          <RouterLink
            to="/verify/records"
            class="shell-nav-item"
            :class="{ 'is-active': route.path.startsWith('/verify/records') }"
            @click="closeDrawer"
          >
            <AppIcon name="history" :size="18" class="shell-nav-icon" />
            <span class="shell-nav-text">核验记录</span>
          </RouterLink>
        </template>
      </nav>

      <!-- 管理员底部：两端互切，落在哪一端就显示回另一端的入口 -->
      <div v-if="isAdmin" class="shell-aside-footer">
        <RouterLink v-if="inAdminArea" to="/assets" class="shell-link-btn" @click="closeDrawer">
          查看消费者端 →
        </RouterLink>
        <RouterLink v-else to="/admin/dashboard" class="shell-link-btn" @click="closeDrawer">
          ← 返回管理端
        </RouterLink>
      </div>
    </aside>

    <!-- 主工作区 -->
    <div class="shell-main">
      <header class="shell-topbar">
        <div class="shell-topbar-left">
          <button
            ref="triggerBtnRef"
            type="button"
            class="shell-drawer-trigger"
            aria-label="打开导航"
            :aria-expanded="isDrawerOpen"
            aria-controls="shell-nav"
            @click="openDrawer"
          >
            <AppIcon name="menu" :size="20" />
          </button>

          <nav class="shell-breadcrumb" aria-label="面包屑">
            <RouterLink :to="rootBreadcrumb.to" class="breadcrumb-root">
              {{ rootBreadcrumb.label }}
            </RouterLink>
            <span class="breadcrumb-sep" aria-hidden="true">/</span>
            <span class="breadcrumb-current">{{ currentTitle }}</span>
          </nav>
        </div>

        <div class="shell-topbar-right">
          <AppMenu
            v-model:open="isUserMenuOpen"
            :items="userMenuItems"
            align="end"
            @select="handleUserMenuSelect"
          >
            <template #trigger="{ open, triggerAttrs }">
              <button
                type="button"
                class="shell-user-btn"
                :class="{ 'is-active': open }"
                v-bind="triggerAttrs"
              >
                <span class="shell-avatar" aria-hidden="true">{{ avatarChar }}</span>
                <span class="shell-user-name">{{ displayName }}</span>
                <AppIcon name="chevron-down" :size="14" class="shell-user-chevron" />
              </button>
            </template>
          </AppMenu>
        </div>
      </header>

      <main id="main" class="shell-content" tabindex="-1">
        <slot />
      </main>
    </div>
  </div>
</template>

<style scoped>
.shell-layout {
  display: flex;
  min-height: 100dvh;
  background-color: var(--c-canvas);
  font-family: inherit;
}

/* 浅暖米侧栏：深色只保留在极小面积（品牌块 / Toast） */
.shell-aside {
  width: var(--shell-sidebar);
  background-color: var(--c-side-bg);
  position: sticky;
  top: 0;
  height: 100dvh;
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
  z-index: 30;
  border-right: 1px solid var(--shell-border);
}

.shell-brand {
  min-height: 64px;
  padding: 14px 16px 12px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  flex-shrink: 0;
}

.shell-brand-content {
  display: flex;
  align-items: center;
  gap: 9px;
  min-width: 0;
  color: inherit;
  text-decoration: none;
  border-radius: 8px;
  transition: opacity var(--motion-fast) var(--ease-standard);
}

.shell-brand-content:hover .shell-brand-name {
  color: var(--c-primary);
}

.shell-brand-content:focus-visible {
  outline: 2px solid var(--c-primary);
  outline-offset: 3px;
}

.shell-brand-badge {
  width: 28px;
  height: 28px;
  flex: 0 0 28px;
  border-radius: 8px;
  background-color: var(--c-primary);
  color: #ffffff;
  display: grid;
  place-items: center;
  box-shadow: 0 6px 16px -6px rgba(180, 81, 42, 0.7);
}

.shell-brand-text {
  display: flex;
  flex-direction: column;
  min-width: 0;
}

.shell-brand-name {
  font-size: var(--text-ui);
  font-weight: 700;
  color: var(--c-ink);
  letter-spacing: -0.01em;
  line-height: 1.3;
}

.shell-brand-sub {
  font-size: 10px;
  color: var(--c-ink-3);
  line-height: 1.4;
  white-space: nowrap;
}

.shell-grade {
  height: 4px;
  display: flex;
  flex-shrink: 0;
  margin: 0 16px 6px;
  border-radius: 2px;
  overflow: hidden;
}
.shell-grade i {
  flex: 1;
}
.shell-grade i:nth-child(1) {
  background: var(--c-verdict-l1);
}
.shell-grade i:nth-child(2) {
  background: var(--c-verdict-l2);
}
.shell-grade i:nth-child(3) {
  background: var(--c-verdict-l3);
}
.shell-grade i:nth-child(4) {
  background: var(--c-verdict-l4);
}
.shell-grade i:nth-child(5) {
  background: var(--c-verdict-l5);
}
.shell-grade i:nth-child(6) {
  background: var(--c-verdict-l6);
}

.shell-drawer-close {
  display: none;
  width: 40px;
  height: 40px;
  background: transparent;
  border: none;
  color: var(--shell-item-text);
  border-radius: var(--radius-sm);
  cursor: pointer;
  align-items: center;
  justify-content: center;
}
.shell-drawer-close:hover {
  color: var(--shell-item-text-hover);
  background-color: var(--shell-item-bg-hover);
}
.shell-drawer-close:focus-visible {
  outline: 2px solid var(--c-primary);
  outline-offset: 2px;
}

/* 导航区 */
.shell-nav {
  flex: 1;
  padding: 10px;
  display: flex;
  flex-direction: column;
  gap: 2px;
  overflow-y: auto;
}

.shell-group-title {
  font-size: 10px;
  line-height: 1.4;
  color: var(--shell-group-text);
  letter-spacing: 0.12em;
  padding: 10px 10px 8px;
  font-weight: 700;
  user-select: none;
}

/* 管理员借用消费者端时，标一下当前所在端 */
.shell-group-hint {
  margin-left: 6px;
  padding: 1px 5px;
  border-radius: 999px;
  background-color: var(--c-primary-soft, rgba(180, 81, 42, 0.1));
  color: var(--c-primary);
  letter-spacing: 0;
  font-weight: 600;
}

.shell-nav-item {
  position: relative;
  height: 38px;
  padding: 0 10px;
  display: flex;
  align-items: center;
  gap: 9px;
  font-size: 12.5px;
  font-weight: 500;
  color: var(--shell-item-text);
  text-decoration: none;
  border: 1px solid transparent;
  border-radius: 7px;
  transition:
    background-color var(--motion-fast) var(--ease-standard),
    color var(--motion-fast) var(--ease-standard);
  outline: none;
}

.shell-nav-item:hover {
  background-color: var(--shell-item-bg-hover);
  color: var(--shell-item-text-hover);
  text-decoration: none;
}

.shell-nav-item.is-active {
  background-color: var(--shell-item-bg-active);
  color: var(--shell-item-text-active);
  font-weight: 600;
}

.shell-nav-item.is-active::before {
  content: '';
  position: absolute;
  left: -10px;
  top: 8px;
  bottom: 8px;
  width: 3px;
  background-color: var(--c-primary);
  border-radius: 0 3px 3px 0;
}

.shell-nav-item:focus-visible {
  outline: 2px solid var(--c-primary);
  outline-offset: 2px;
}

.shell-nav-icon {
  flex-shrink: 0;
  opacity: 0.85;
}

.shell-nav-text {
  flex: 1;
  white-space: nowrap;
}

.shell-aside-footer {
  padding: 12px 14px;
  border-top: 1px solid var(--shell-border);
  flex-shrink: 0;
}

.shell-link-btn {
  font-size: 12px;
  line-height: 1.6;
  color: var(--c-primary);
  text-decoration: none;
  font-weight: 600;
  transition: color var(--motion-fast) var(--ease-standard);
}
.shell-link-btn:hover {
  color: var(--c-primary-hover);
  text-decoration: underline;
}
.shell-link-btn:focus-visible {
  outline: 2px solid var(--c-primary);
  outline-offset: 2px;
}

/* 主区域 */
.shell-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  background-color: var(--c-canvas);
}

.shell-topbar {
  height: var(--shell-topbar);
  background-color: var(--c-surface);
  border-bottom: 1px solid var(--c-line);
  position: sticky;
  top: 0;
  z-index: 20;
  padding: 0 24px;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.shell-topbar-left {
  display: flex;
  align-items: center;
  gap: 14px;
  min-width: 0;
}

.shell-drawer-trigger {
  display: none;
  width: 32px;
  height: 32px;
  background: var(--c-surface);
  border: 1px solid var(--c-line);
  border-radius: 8px;
  color: var(--c-ink-2);
  cursor: pointer;
  align-items: center;
  justify-content: center;
  transition:
    background-color var(--motion-fast) var(--ease-standard),
    border-color var(--motion-fast) var(--ease-standard);
}
.shell-drawer-trigger:hover {
  background-color: var(--c-primary-soft);
  border-color: #d9b9a6;
  color: var(--c-primary);
}
.shell-drawer-trigger:focus-visible {
  outline: 2px solid var(--c-primary);
  outline-offset: 2px;
}

.shell-breadcrumb {
  display: flex;
  align-items: center;
  gap: 7px;
  font-size: var(--text-sm);
  min-width: 0;
}

.breadcrumb-root {
  color: var(--c-ink-3);
  text-decoration: none;
  font-weight: 500;
  white-space: nowrap;
}
.breadcrumb-root:hover {
  color: var(--c-primary);
  text-decoration: none;
}

.breadcrumb-sep {
  color: var(--c-ink-4);
}

.breadcrumb-current {
  color: var(--c-ink);
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.shell-topbar-right {
  display: flex;
  align-items: center;
}

.shell-user-btn {
  height: 34px;
  padding: 4px 9px 4px 4px;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  background-color: var(--c-surface);
  border: 1px solid var(--c-line);
  border-radius: 8px;
  color: var(--c-ink-2);
  cursor: pointer;
  transition:
    background-color var(--motion-fast) var(--ease-standard),
    border-color var(--motion-fast) var(--ease-standard);
  outline: none;
}
.shell-user-btn:hover,
.shell-user-btn.is-active {
  background-color: var(--c-surface-2);
  border-color: var(--c-line-2);
}
.shell-user-btn:focus-visible {
  outline: 2px solid var(--c-primary);
  outline-offset: 2px;
}

.shell-avatar {
  width: 24px;
  height: 24px;
  border-radius: 7px;
  background-color: var(--c-primary-soft);
  color: var(--c-primary);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 11px;
  font-weight: 700;
  line-height: 1;
}

.shell-user-name {
  font-size: var(--text-sm);
  font-weight: 500;
  max-width: 140px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.shell-user-chevron {
  color: var(--c-ink-3);
  flex-shrink: 0;
}

/* 内容区 */
.shell-content {
  flex: 1;
  padding: 26px 28px 56px;
  max-width: var(--content-max);
  width: 100%;
  margin: 0 auto;
  outline: none;
}

/* 响应式抽屉 (< 960px) */
@media (max-width: 959px) {
  .shell-drawer-trigger {
    display: inline-flex;
  }

  .shell-drawer-close {
    display: inline-flex;
  }

  .shell-aside {
    position: fixed;
    top: 0;
    left: 0;
    bottom: 0;
    z-index: 100;
    transform: translateX(-100%);
    transition: transform var(--motion-base) var(--ease-standard);
    box-shadow: var(--shadow-dialog);
  }

  .shell-aside.is-open {
    transform: translateX(0);
  }

  .shell-overlay {
    position: fixed;
    inset: 0;
    z-index: 90;
    background-color: var(--shell-overlay);
  }

  .shell-topbar {
    padding: 0 16px;
  }

  .shell-content {
    padding: 18px 16px 44px;
  }
}

@media (max-width: 479px) {
  .breadcrumb-root,
  .breadcrumb-sep {
    display: none;
  }

  .breadcrumb-current {
    max-width: 160px;
  }
}

/* 动效 */
.shell-fade-enter-active,
.shell-fade-leave-active {
  transition: opacity var(--motion-base) var(--ease-standard);
}
.shell-fade-enter-from,
.shell-fade-leave-to {
  opacity: 0;
}
</style>
