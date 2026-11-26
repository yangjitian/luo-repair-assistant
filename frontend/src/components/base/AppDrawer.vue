<script setup lang="ts">
import { computed, onBeforeUnmount, ref, toRef, watch } from 'vue'
import { useFocusTrap } from '@/composables/useFocusTrap'
import AppButton from './AppButton.vue'
import AppIcon from './AppIcon.vue'

const props = withDefaults(
  defineProps<{
    open: boolean
    title: string
    side?: 'right'
    width?: number
  }>(),
  {
    side: 'right',
    width: 480,
  },
)

const emit = defineEmits<{
  (e: 'update:open', value: boolean): void
}>()

const drawerRef = ref<HTMLElement | null>(null)
const openRef = toRef(props, 'open')
useFocusTrap(drawerRef, openRef)

const titleId = computed(() => `drawer-title-${Math.random().toString(36).slice(2, 8)}`)

function close() {
  emit('update:open', false)
}

function handleKeyDown(event: KeyboardEvent) {
  if (props.open && event.key === 'Escape') {
    event.preventDefault()
    close()
  }
}

watch(
  () => props.open,
  (isOpen) => {
    if (isOpen) {
      document.body.style.overflow = 'hidden'
      window.addEventListener('keydown', handleKeyDown)
    } else {
      document.body.style.overflow = ''
      window.removeEventListener('keydown', handleKeyDown)
    }
  },
  { immediate: true },
)

onBeforeUnmount(() => {
  document.body.style.overflow = ''
  window.removeEventListener('keydown', handleKeyDown)
})
</script>

<template>
  <teleport to="body">
    <transition name="drawer-fade">
      <div v-if="open" class="drawer-overlay" @click.self="close">
        <div
          ref="drawerRef"
          class="drawer-panel"
          :style="{ maxWidth: `${width}px` }"
          role="dialog"
          aria-modal="true"
          :aria-labelledby="titleId"
        >
          <div class="drawer-header">
            <h2 :id="titleId" class="drawer-title">{{ title }}</h2>
            <AppButton
              variant="ghost"
              size="sm"
              icon-only
              aria-label="关闭"
              @click="close"
            >
              <AppIcon name="close" :size="18" />
            </AppButton>
          </div>

          <div class="drawer-body">
            <slot />
          </div>

          <div v-if="$slots.footer" class="drawer-footer">
            <slot name="footer" />
          </div>
        </div>
      </div>
    </transition>
  </teleport>
</template>

<style scoped>
.drawer-overlay {
  position: fixed;
  inset: 0;
  z-index: 100;
  background-color: var(--scrim);
  display: flex;
  justify-content: flex-end;
}

.drawer-panel {
  width: 100%;
  height: 100dvh;
  display: flex;
  flex-direction: column;
  background-color: var(--c-surface);
  box-shadow: -14px 0 40px -18px rgba(72, 56, 36, 0.35);
  overflow: hidden;
}

.drawer-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 18px 20px;
  border-bottom: 1px solid var(--c-line);
  flex-shrink: 0;
}

.drawer-title {
  font-size: var(--text-title);
  line-height: 1.4;
  font-weight: 700;
  color: var(--ink-1);
}

.drawer-body {
  flex: 1;
  padding: 20px;
  overflow-y: auto;
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-2);
}

.drawer-footer {
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 9px;
  padding: 14px 20px;
  border-top: 1px solid var(--c-line);
  background-color: var(--c-surface-2);
}

@media (max-width: 639px) {
  .drawer-panel {
    max-width: 100% !important;
  }
}

.drawer-fade-enter-active,
.drawer-fade-leave-active {
  transition: opacity var(--motion-base) var(--ease-standard);
}

.drawer-fade-enter-active .drawer-panel,
.drawer-fade-leave-active .drawer-panel {
  transition: transform var(--motion-base) var(--ease-standard);
}

.drawer-fade-enter-from,
.drawer-fade-leave-to {
  opacity: 0;
}

.drawer-fade-enter-from .drawer-panel,
.drawer-fade-leave-to .drawer-panel {
  transform: translateX(100%);
}
</style>
