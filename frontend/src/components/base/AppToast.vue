<script setup lang="ts">
import { useToast } from '@/composables/useToast'
import AppButton from './AppButton.vue'
import AppIcon from './AppIcon.vue'

const { current, dismiss } = useToast()
</script>

<template>
  <teleport to="body">
    <transition name="toast-slide">
      <aside
        v-if="current"
        class="toast-container"
        :role="current.tone === 'error' ? 'alert' : 'status'"
        :aria-live="current.tone === 'error' ? 'assertive' : 'polite'"
      >
        <div class="toast-card" :class="`tone-${current.tone}`">
          <div class="toast-icon" aria-hidden="true">
            <AppIcon v-if="current.tone === 'success'" name="check" :size="18" />
            <AppIcon v-else-if="current.tone === 'error'" name="alert" :size="18" />
            <AppIcon v-else name="info" :size="18" />
          </div>

          <div class="toast-message">
            {{ current.message }}
          </div>

          <AppButton
            variant="ghost"
            size="sm"
            icon-only
            aria-label="关闭提示"
            class="toast-close"
            @click="dismiss"
          >
            <AppIcon name="close" :size="16" />
          </AppButton>
        </div>
      </aside>
    </transition>
  </teleport>
</template>

<style scoped>
.toast-container {
  position: fixed;
  top: 24px;
  left: 50%;
  transform: translateX(-50%);
  z-index: 200;
  pointer-events: none;
  display: flex;
  justify-content: center;
  max-width: calc(100vw - 32px);
}

.toast-card {
  pointer-events: auto;
  display: inline-flex;
  align-items: center;
  gap: 10px;
  padding: 10px 10px 10px 16px;
  background-color: var(--c-secondary);
  border: 1px solid rgba(255, 255, 255, 0.08);
  border-radius: 9px;
  box-shadow: var(--shadow-dialog);
  font-family: inherit;
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: #ffffff;
}

.toast-card.tone-success {
  border-color: rgba(156, 207, 176, 0.3);
}
.toast-card.tone-success .toast-icon {
  color: #9ccfb0;
}

.toast-card.tone-error {
  border-color: rgba(224, 162, 155, 0.35);
}
.toast-card.tone-error .toast-icon {
  color: #e0a29b;
}

.toast-card.tone-info .toast-icon {
  color: var(--c-accent);
}

.toast-icon {
  display: inline-flex;
  align-items: center;
  flex-shrink: 0;
}

.toast-message {
  flex: 1;
  word-break: break-word;
}

.toast-close {
  flex-shrink: 0;
  margin-left: 4px;
  color: rgba(255, 255, 255, 0.7);
}
.toast-close:hover {
  color: #ffffff;
  background-color: rgba(255, 255, 255, 0.1);
}

.toast-slide-enter-active,
.toast-slide-leave-active {
  transition:
    transform var(--motion-base) var(--ease-standard),
    opacity var(--motion-base) var(--ease-standard);
}

.toast-slide-enter-from,
.toast-slide-leave-to {
  opacity: 0;
  transform: translate(-50%, -12px);
}
</style>
