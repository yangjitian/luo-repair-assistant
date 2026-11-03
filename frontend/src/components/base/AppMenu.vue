<script setup lang="ts">
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import AppIcon from './AppIcon.vue'
import type { IconName } from './icons'

export interface MenuItem {
  key: string
  label: string
  icon?: IconName
  danger?: boolean
  disabled?: boolean
}

const props = withDefaults(
  defineProps<{
    open?: boolean
    items: MenuItem[]
    align?: 'start' | 'end'
  }>(),
  {
    open: false,
    align: 'end',
  },
)

const emit = defineEmits<{
  (e: 'update:open', value: boolean): void
  (e: 'select', key: string): void
}>()

const rootRef = ref<HTMLElement | null>(null)
const triggerRef = ref<HTMLElement | null>(null)
const menuRef = ref<HTMLElement | null>(null)
const focusedIndex = ref<number>(-1)

const menuId = computed(() => `menu-${Math.random().toString(36).slice(2, 8)}`)

const triggerAttrs = computed(() => ({
  'aria-haspopup': 'menu' as const,
  'aria-expanded': props.open,
  'aria-controls': menuId.value,
}))

function toggleOpen() {
  const next = !props.open
  emit('update:open', next)
}

function closeMenu() {
  if (props.open) {
    emit('update:open', false)
  }
}

function focusTrigger() {
  const el =
    triggerRef.value?.querySelector<HTMLElement>(
      'button, a, [tabindex]:not([tabindex="-1"])',
    ) || triggerRef.value
  el?.focus()
}

function handleSelect(item: MenuItem) {
  if (item.disabled) return
  emit('select', item.key)
  closeMenu()
}

function getEnabledIndices(): number[] {
  return props.items
    .map((item, idx) => (item.disabled ? -1 : idx))
    .filter((idx) => idx !== -1)
}

function focusItem(index: number) {
  if (!menuRef.value) return
  focusedIndex.value = index
  const elements = menuRef.value.querySelectorAll<HTMLElement>('[role="menuitem"]')
  elements[index]?.focus()
}

function handleKeyDown(event: KeyboardEvent) {
  if (!props.open) return

  const enabled = getEnabledIndices()
  if (enabled.length === 0) return

  if (event.key === 'Escape') {
    event.preventDefault()
    closeMenu()
    focusTrigger()
  } else if (event.key === 'ArrowDown') {
    event.preventDefault()
    const currentPos = enabled.indexOf(focusedIndex.value)
    const nextIdx = currentPos === -1 || currentPos === enabled.length - 1 ? enabled[0] : enabled[currentPos + 1]
    if (nextIdx !== undefined) focusItem(nextIdx)
  } else if (event.key === 'ArrowUp') {
    event.preventDefault()
    const currentPos = enabled.indexOf(focusedIndex.value)
    const prevIdx = currentPos <= 0 ? enabled[enabled.length - 1] : enabled[currentPos - 1]
    if (prevIdx !== undefined) focusItem(prevIdx)
  }
}

function handleItemKeyDown(event: KeyboardEvent, item: MenuItem) {
  if (event.key === 'Enter' || event.key === ' ') {
    event.preventDefault()
    handleSelect(item)
  }
}

function handleClickOutside(event: MouseEvent) {
  if (rootRef.value && !rootRef.value.contains(event.target as Node)) {
    closeMenu()
  }
}

watch(
  () => props.open,
  async (isOpen) => {
    if (isOpen) {
      await nextTick()
      const enabled = getEnabledIndices()
      if (enabled.length > 0 && enabled[0] !== undefined) {
        focusItem(enabled[0])
      }
    } else {
      focusedIndex.value = -1
    }
  },
)

onMounted(() => {
  document.addEventListener('click', handleClickOutside, true)
})

onBeforeUnmount(() => {
  document.removeEventListener('click', handleClickOutside, true)
})
</script>

<template>
  <div ref="rootRef" class="app-menu-wrapper" @keydown="handleKeyDown">
    <div
      ref="triggerRef"
      class="menu-trigger"
      @click="toggleOpen"
      @keydown.enter.prevent="toggleOpen"
      @keydown.space.prevent="toggleOpen"
    >
      <slot name="trigger" :open="open" :trigger-attrs="triggerAttrs" />
    </div>

    <transition name="menu-fade">
      <div
        v-if="open"
        :id="menuId"
        ref="menuRef"
        class="menu-dropdown"
        :class="`align-${align}`"
        role="menu"
      >
        <button
          v-for="(item, idx) in items"
          :key="item.key"
          type="button"
          role="menuitem"
          tabindex="-1"
          :disabled="item.disabled"
          class="menu-item"
          :class="{
            'is-danger': item.danger,
            'is-disabled': item.disabled,
            'is-focused': focusedIndex === idx,
          }"
          @click="handleSelect(item)"
          @keydown="handleItemKeyDown($event, item)"
        >
          <AppIcon v-if="item.icon" :name="item.icon" :size="16" class="item-icon" />
          <span class="item-label">{{ item.label }}</span>
        </button>
      </div>
    </transition>
  </div>
</template>

<style scoped>
.app-menu-wrapper {
  position: relative;
  display: inline-block;
}

.menu-trigger {
  display: inline-flex;
  align-items: center;
  cursor: pointer;
  outline: none;
}

.menu-trigger:focus-visible {
  outline: 2px solid var(--brand);
  outline-offset: 2px;
}

.menu-dropdown {
  position: absolute;
  top: calc(100% + 4px);
  z-index: 50;
  min-width: 160px;
  padding: 4px;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-radius: var(--radius-md);
  box-shadow: var(--shadow-popover);
  display: flex;
  flex-direction: column;
  gap: 2px;
}

.menu-dropdown.align-end {
  right: 0;
}

.menu-dropdown.align-start {
  left: 0;
}

.menu-item {
  display: flex;
  align-items: center;
  gap: 8px;
  width: 100%;
  height: 36px;
  padding: 0 12px;
  font-family: inherit;
  font-size: var(--text-ui);
  line-height: 1;
  color: var(--ink-1);
  background-color: transparent;
  border: none;
  border-radius: var(--radius-sm);
  text-align: left;
  cursor: pointer;
  outline: none;
  transition: background-color var(--motion-fast) var(--ease-standard);
}

.menu-item:hover:not(:disabled),
.menu-item.is-focused:not(:disabled) {
  background-color: var(--surface-subtle);
}

.menu-item.is-danger {
  color: var(--feedback-danger);
}

.menu-item.is-danger:hover:not(:disabled),
.menu-item.is-danger.is-focused:not(:disabled) {
  background-color: var(--feedback-danger-bg);
}

.menu-item:disabled,
.menu-item.is-disabled {
  color: var(--ink-4);
  cursor: not-allowed;
  opacity: 0.6;
}

.item-icon {
  flex-shrink: 0;
}

.item-label {
  flex: 1;
  white-space: nowrap;
}

/* 动效 */
.menu-fade-enter-active,
.menu-fade-leave-active {
  transition:
    opacity var(--motion-fast) var(--ease-standard),
    transform var(--motion-fast) var(--ease-standard);
}

.menu-fade-enter-from,
.menu-fade-leave-to {
  opacity: 0;
  transform: translateY(-4px);
}
</style>
