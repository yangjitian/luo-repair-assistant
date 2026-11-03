<script setup lang="ts">
import { computed, onBeforeUnmount, ref, toRef, watch } from 'vue'
import { useFocusTrap } from '@/composables/useFocusTrap'
import AppButton from './AppButton.vue'
import AppIcon from './AppIcon.vue'

const props = withDefaults(
  defineProps<{
    open: boolean
    title: string
    description?: string
    size?: 'sm' | 'md' | 'lg'
  }>(),
  {
    description: undefined,
    size: 'md',
  },
)

const emit = defineEmits<{
  (e: 'update:open', value: boolean): void
}>()

const dialogRef = ref<HTMLElement | null>(null)
const openRef = toRef(props, 'open')
useFocusTrap(dialogRef, openRef)

const titleId = computed(() => `dialog-title-${Math.random().toString(36).slice(2, 8)}`)
const descId = computed(() => `dialog-desc-${Math.random().toString(36).slice(2, 8)}`)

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
    <transition name="dialog-fade">
      <div v-if="open" class="dialog-overlay" @click.self="close">
        <div
          ref="dialogRef"
          class="dialog-panel"
          :class="`size-${size}`"
          role="dialog"
          aria-modal="true"
          :aria-labelledby="titleId"
          :aria-describedby="description ? descId : undefined"
        >
          <div class="dialog-header">
            <div>
              <h2 :id="titleId" class="dialog-title">{{ title }}</h2>
              <p v-if="description" :id="descId" class="dialog-desc">{{ description }}</p>
            </div>
            <AppButton
              variant="ghost"
              size="sm"
              icon-only
              aria-label="关闭"
              class="close-button"
              @click="close"
            >
              <AppIcon name="close" :size="18" />
            </AppButton>
          </div>

          <div class="dialog-body">
            <slot />
          </div>

          <div v-if="$slots.footer" class="dialog-footer">
            <slot name="footer" />
          </div>
        </div>
      </div>
    </transition>
  </teleport>
</template>

<style scoped>
.dialog-overlay {
  position: fixed;
  inset: 0;
  z-index: 100;
  background-color: var(--scrim);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px;
}

.dialog-panel {
  position: relative;
  width: 100%;
  max-height: calc(100dvh - 32px);
  display: flex;
  flex-direction: column;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-xl);
  box-shadow: var(--shadow-dialog);
  overflow: hidden;
}

.size-sm {
  max-width: 400px;
}
.size-md {
  max-width: 540px;
}
.size-lg {
  max-width: 720px;
}

.dialog-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  padding: 24px 24px 16px;
  border-bottom: 1px solid var(--line);
}

.dialog-title {
  font-size: var(--text-title);
  line-height: var(--leading-title);
  font-weight: 600;
  color: var(--ink-1);
}

.dialog-desc {
  font-size: var(--text-sm);
  line-height: var(--leading-sm);
  color: var(--ink-3);
  margin-top: 4px;
}

.close-button {
  margin-left: 12px;
  flex-shrink: 0;
}

.dialog-body {
  padding: 24px;
  overflow-y: auto;
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-2);
}

.dialog-footer {
  display: flex;
  align-items: center;
  justify-content: flex-end;
  gap: 12px;
  padding: 16px 24px;
  border-top: 1px solid var(--line);
  background-color: var(--surface-subtle);
}

.dialog-fade-enter-active,
.dialog-fade-leave-active {
  transition: opacity var(--motion-base) var(--ease-standard);
}

.dialog-fade-enter-active .dialog-panel,
.dialog-fade-leave-active .dialog-panel {
  transition:
    transform var(--motion-base) var(--ease-standard),
    opacity var(--motion-base) var(--ease-standard);
}

.dialog-fade-enter-from,
.dialog-fade-leave-to {
  opacity: 0;
}

.dialog-fade-enter-from .dialog-panel,
.dialog-fade-leave-to .dialog-panel {
  opacity: 0;
  transform: scale(0.96);
}
</style>
