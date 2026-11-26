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
    return { label: '前往管理看板', to: '/admin/dashboard' }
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
        <span class="brand-badge" aria-hidden="true">
          <BrandMark :size="16" />
        </span>
        <span class="brand-name">{{ BRAND_NAME }}</span>
      </RouterLink>
    </header>

    <main class="not-found-main">
      <div class="not-found-code" aria-hidden="true">40<span>4</span></div>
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
  background-color: var(--c-canvas);
  color: var(--c-ink);
  font-family: inherit;
}

.not-found-header {
  height: 56px;
  padding: 0 24px;
  display: flex;
  align-items: center;
  border-bottom: 1px solid var(--c-line);
  background-color: var(--c-surface);
}

.brand-link {
  display: inline-flex;
  align-items: center;
  gap: 9px;
  color: var(--c-secondary);
  text-decoration: none;
}
.brand-link:focus-visible {
  outline: 2px solid var(--c-primary);
  outline-offset: 2px;
}

.brand-badge {
  width: 28px;
  height: 28px;
  border-radius: 8px;
  background: var(--c-primary);
  color: #ffffff;
  display: grid;
  place-items: center;
}

.brand-name {
  font-size: var(--text-ui);
  font-weight: 700;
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
  background:
    radial-gradient(600px 300px at 50% 18%, #fdf1e8, transparent 70%),
    var(--c-canvas);
}

.not-found-code {
  font-family: var(--f-serif);
  font-size: 120px;
  line-height: 1;
  font-weight: 700;
  letter-spacing: -0.04em;
  color: var(--c-secondary);
  margin-bottom: 18px;
  user-select: none;
}

.not-found-code span {
  color: var(--c-accent);
}

.not-found-title {
  font-family: var(--f-serif);
  font-size: var(--t-h2);
  line-height: 1.35;
  font-weight: 700;
  color: var(--c-ink);
  margin-bottom: 10px;
}

.not-found-desc {
  font-size: var(--text-ui);
  line-height: 1.7;
  color: var(--c-ink-3);
  max-width: 440px;
  margin-bottom: 28px;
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

  .not-found-code {
    font-size: 84px;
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
