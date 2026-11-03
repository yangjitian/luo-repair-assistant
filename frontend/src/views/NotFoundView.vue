<script setup lang="ts">
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { BRAND_NAME } from '@/config/brand'
import { useUserStore } from '@/stores/user'
import { isLoggedIn } from '@/api/request'
import AppButton from '@/components/base/AppButton.vue'
import BrandMark from '@/components/base/BrandMark.vue'

const router = useRouter()
const userStore = useUserStore()

const primaryTarget = computed(() => {
  if (!isLoggedIn()) {
    return { label: '返回首页', to: '/' }
  }
  if (userStore.user?.role === 'ADMIN') {
    return { label: '前往保修规则库', to: '/admin/rules' }
  }
  return { label: '前往我的物品', to: '/assets' }
})

function handleBack() {
  if (window.history.length > 1) {
    router.back()
  } else {
    router.push('/')
  }
}
</script>

<template>
  <div class="not-found-layout">
    <header class="not-found-header">
      <RouterLink to="/" class="brand-link">
        <BrandMark :size="20" class="brand-mark" />
        <span class="brand-name">{{ BRAND_NAME }}</span>
      </RouterLink>
    </header>

    <main class="not-found-main">
      <div class="not-found-code" aria-hidden="true">404</div>
      <h1 class="not-found-title">这个归档页不存在，或已经移动。</h1>
      <p class="not-found-desc">检查地址是否拼错，或从下面的入口重新开始。</p>

      <div class="not-found-actions">
        <AppButton
          :to="primaryTarget.to"
          variant="primary"
          size="md"
          class="action-btn"
        >
          {{ primaryTarget.label }}
        </AppButton>
        <AppButton
          variant="secondary"
          size="md"
          class="action-btn"
          @click="handleBack"
        >
          返回上一页
        </AppButton>
      </div>
    </main>
  </div>
</template>

<style scoped>
.not-found-layout {
  min-height: 100dvh;
  display: flex;
  flex-direction: column;
  background-color: var(--paper);
  color: var(--ink-1);
  font-family: inherit;
}

.not-found-header {
  height: var(--shell-topbar);
  padding: 0 24px;
  display: flex;
  align-items: center;
  border-bottom: 1px solid var(--line);
  background-color: var(--surface);
}

.brand-link {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  color: var(--ink-1);
  text-decoration: none;
}
.brand-link:focus-visible {
  outline: 2px solid var(--brand);
  outline-offset: 2px;
}

.brand-mark {
  color: var(--brand);
}

.brand-name {
  font-size: var(--text-ui);
  font-weight: 500;
  letter-spacing: -0.01em;
}

.not-found-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 48px 24px;
  text-align: center;
}

.not-found-code {
  font-size: var(--text-display);
  line-height: var(--leading-display);
  font-family: var(--font-mono);
  font-weight: 700;
  color: var(--ink-4);
  margin-bottom: 16px;
  user-select: none;
}

.not-found-title {
  font-size: var(--text-h3);
  line-height: var(--leading-h3);
  font-weight: 600;
  color: var(--ink-1);
  margin-bottom: 12px;
}

.not-found-desc {
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-3);
  max-width: 440px;
  margin-bottom: 32px;
}

.not-found-actions {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  flex-wrap: wrap;
}

.action-btn {
  min-width: 140px;
}

@media (max-width: 639px) {
  .not-found-main {
    padding: 32px 20px;
  }

  .not-found-actions {
    flex-direction: column;
    width: 100%;
    max-width: 320px;
    gap: 12px;
  }

  .action-btn {
    width: 100%;
  }
}
</style>
