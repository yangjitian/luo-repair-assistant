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
const rootBreadcrumb = computed(() => {
  if (userStore.user?.role === 'ADMIN') {
    return { label: '管理', to: '/admin/rules' }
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
        <div class="shell-brand-content">
          <BrandMark :size="20" class="shell-brand-mark" />
          <span class="shell-brand-name">{{ BRAND_NAME }}</span>
        </div>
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

      <nav class="shell-nav">
        <!-- 管理员分支 -->
        <template v-if="userStore.user?.role === 'ADMIN'">
          <div class="shell-group-title">管理</div>

          <RouterLink
            to="/admin/rules"
            class="shell-nav-item"
            :class="{ 'is-active': route.path.startsWith('/admin/rules') }"
            @click="closeDrawer"
          >
            <AppIcon name="rules" :size="18" class="shell-nav-icon" />
            <span class="shell-nav-text">保修规则</span>
          </RouterLink>

          <RouterLink
            to="/admin/channels"
            class="shell-nav-item"
            :class="{ 'is-active': route.path.startsWith('/admin/channels') }"
            @click="closeDrawer"
          >
            <AppIcon name="channel" :size="18" class="shell-nav-icon" />
            <span class="shell-nav-text">官方渠道</span>
          </RouterLink>
        </template>

        <!-- 消费者分支 -->
        <template v-else>
          <div class="shell-group-title">物品与核验</div>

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

      <!-- 管理员底部链接 -->
      <div v-if="userStore.user?.role === 'ADMIN'" class="shell-aside-footer">
        <RouterLink to="/assets" class="shell-link-btn" @click="closeDrawer">
          查看消费者端 →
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
  background-color: var(--paper);
  font-family: inherit;
}

/* 侧栏 */
.shell-aside {
  width: var(--shell-sidebar);
  background-color: var(--aside);
  position: sticky;
  top: 0;
  height: 100dvh;
  display: flex;
  flex-direction: column;
  flex-shrink: 0;
  z-index: 30;
  border-right: 1px solid var(--line-inverse);
}

.shell-brand {
  height: var(--shell-topbar);
  padding: 0 20px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid var(--shell-border);
  flex-shrink: 0;
}

.shell-brand-content {
  display: flex;
  align-items: center;
  gap: 10px;
}

.shell-brand-mark {
  color: var(--accent);
}

.shell-brand-name {
  font-size: var(--text-ui);
  font-weight: 500;
  color: var(--shell-item-text-active);
  letter-spacing: -0.01em;
}

.shell-drawer-close {
  display: none;
  width: 44px;
  height: 44px;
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
  outline: 2px solid var(--accent);
  outline-offset: 2px;
  box-shadow: 0 0 0 3px var(--accent-ring);
}

/* 导航区 */
.shell-nav {
  flex: 1;
  padding: 12px;
  display: flex;
  flex-direction: column;
  gap: 4px;
  overflow-y: auto;
}

.shell-group-title {
  font-size: var(--text-caption);
  line-height: var(--leading-caption);
  color: var(--shell-group-text);
  padding: 16px 12px 8px;
  font-weight: 500;
  user-select: none;
}

.shell-nav-item {
  position: relative;
  height: 40px;
  padding: 0 12px;
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: var(--text-ui);
  font-weight: 500;
  color: var(--shell-item-text);
  text-decoration: none;
  border-radius: var(--radius-md);
  transition:
    background-color var(--motion-fast) var(--ease-standard),
    color var(--motion-fast) var(--ease-standard);
  outline: none;
}

.shell-nav-item:hover {
  background-color: var(--shell-item-bg-hover);
  color: var(--shell-item-text-hover);
}

.shell-nav-item.is-active {
  background-color: var(--shell-item-bg-active);
  color: var(--shell-item-text-active);
}

.shell-nav-item.is-active::before {
  content: '';
  position: absolute;
  left: 0;
  top: 8px;
  bottom: 8px;
  width: 3px;
  background-color: var(--accent);
  border-radius: 0 2px 2px 0;
}

.shell-nav-item:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
  box-shadow: 0 0 0 3px var(--accent-ring);
}

.shell-nav-icon {
  flex-shrink: 0;
}

.shell-nav-text {
  flex: 1;
  white-space: nowrap;
}

.shell-aside-footer {
  padding: 16px 20px;
  border-top: 1px solid var(--shell-border);
  flex-shrink: 0;
}

.shell-link-btn {
  font-size: var(--text-sm);
  line-height: var(--leading-sm);
  color: var(--shell-link-text);
  text-decoration: none;
  transition: color var(--motion-fast) var(--ease-standard);
}
.shell-link-btn:hover {
  color: var(--shell-item-text-hover);
  text-decoration: underline;
}
.shell-link-btn:focus-visible {
  outline: 2px solid var(--accent);
  outline-offset: 2px;
  box-shadow: 0 0 0 3px var(--accent-ring);
}

/* 主区域 */
.shell-main {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
}

.shell-topbar {
  height: var(--shell-topbar);
  background-color: var(--surface);
  border-bottom: 1px solid var(--line);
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
  gap: 16px;
}

.shell-drawer-trigger {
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
.shell-drawer-trigger:hover {
  background-color: var(--surface-subtle);
  border-color: var(--line-strong);
  color: var(--ink-1);
}
.shell-drawer-trigger:focus-visible {
  outline: 2px solid var(--brand);
  outline-offset: 2px;
}

.shell-breadcrumb {
  display: flex;
  align-items: center;
  gap: 8px;
  font-size: var(--text-sm);
}

.breadcrumb-root {
  color: var(--brand);
  text-decoration: none;
  font-weight: 500;
}
.breadcrumb-root:hover {
  text-decoration: underline;
}

.breadcrumb-sep {
  color: var(--ink-4);
}

.breadcrumb-current {
  color: var(--ink-1);
  font-weight: 500;
}

.shell-topbar-right {
  display: flex;
  align-items: center;
}

.shell-user-btn {
  height: 36px;
  padding: 4px 10px 4px 4px;
  display: inline-flex;
  align-items: center;
  gap: 8px;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-pill);
  color: var(--ink-1);
  cursor: pointer;
  transition:
    background-color var(--motion-fast) var(--ease-standard),
    border-color var(--motion-fast) var(--ease-standard);
  outline: none;
}
.shell-user-btn:hover,
.shell-user-btn.is-active {
  background-color: var(--surface-subtle);
  border-color: var(--line-strong);
}
.shell-user-btn:focus-visible {
  outline: 2px solid var(--brand);
  outline-offset: 2px;
}

.shell-avatar {
  width: 28px;
  height: 28px;
  border-radius: var(--radius-pill);
  background-color: var(--surface-sunken);
  color: var(--ink-2);
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: var(--text-caption);
  font-weight: 600;
  line-height: 1;
}

.shell-user-name {
  font-size: var(--text-ui);
  font-weight: 500;
  max-width: 140px;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.shell-user-chevron {
  color: var(--ink-3);
  flex-shrink: 0;
}

/* 内容区 */
.shell-content {
  flex: 1;
  padding: 32px;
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
    padding: 20px 16px;
  }
}

@media (max-width: 479px) {
  .breadcrumb-root,
  .breadcrumb-sep {
    display: none;
  }

  .breadcrumb-current {
    white-space: nowrap;
    overflow: hidden;
    text-overflow: ellipsis;
    max-width: 140px;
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
