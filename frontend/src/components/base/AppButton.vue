<script setup lang="ts">
import { RouterLink } from 'vue-router'

/**
 * @notice 当 iconOnly 为 true 时，调用方必须传入 aria-label。
 */
withDefaults(
  defineProps<{
    to?: string
    href?: string
    variant?: 'primary' | 'secondary' | 'ghost' | 'danger' | 'link'
    size?: 'sm' | 'md' | 'lg'
    shape?: 'default' | 'pill'
    type?: 'button' | 'submit' | 'reset'
    disabled?: boolean
    loading?: boolean
    block?: boolean
    iconOnly?: boolean
  }>(),
  {
    to: undefined,
    href: undefined,
    variant: 'primary',
    size: 'md',
    shape: 'default',
    type: 'button',
    disabled: false,
    loading: false,
    block: false,
    iconOnly: false,
  },
)
</script>

<template>
  <a
    v-if="href"
    :href="href"
    :aria-disabled="disabled || loading ? 'true' : undefined"
    :aria-busy="loading ? 'true' : undefined"
    class="app-button"
    :class="[
      `variant-${variant}`,
      `size-${size}`,
      {
        'is-loading': loading,
        'is-block': block,
        'is-icon-only': iconOnly,
        'is-disabled': disabled || loading,
        'is-pill': shape === 'pill',
      },
    ]"
  >
    <span v-if="loading" class="spinner" aria-hidden="true" />
    <span v-if="$slots.icon && !loading" class="icon-slot">
      <slot name="icon" />
    </span>
    <span class="label">
      <slot />
    </span>
  </a>

  <RouterLink
    v-else-if="to"
    :to="to"
    :aria-disabled="disabled || loading ? 'true' : undefined"
    :aria-busy="loading ? 'true' : undefined"
    class="app-button"
    :class="[
      `variant-${variant}`,
      `size-${size}`,
      {
        'is-loading': loading,
        'is-block': block,
        'is-icon-only': iconOnly,
        'is-disabled': disabled || loading,
        'is-pill': shape === 'pill',
      },
    ]"
  >
    <span v-if="loading" class="spinner" aria-hidden="true" />
    <span v-if="$slots.icon && !loading" class="icon-slot">
      <slot name="icon" />
    </span>
    <span class="label">
      <slot />
    </span>
  </RouterLink>

  <button
    v-else
    :type="type"
    :disabled="disabled || loading"
    :aria-busy="loading ? 'true' : undefined"
    class="app-button"
    :class="[
      `variant-${variant}`,
      `size-${size}`,
      {
        'is-loading': loading,
        'is-block': block,
        'is-icon-only': iconOnly,
        'is-pill': shape === 'pill',
      },
    ]"
  >
    <span v-if="loading" class="spinner" aria-hidden="true" />
    <span v-if="$slots.icon && !loading" class="icon-slot">
      <slot name="icon" />
    </span>
    <span class="label">
      <slot />
    </span>
  </button>
</template>

<style scoped>
.app-button {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  font-family: inherit;
  font-size: var(--text-ui);
  line-height: 1;
  font-weight: 600;
  text-decoration: none;
  border: 1px solid transparent;
  border-radius: var(--radius-sm);
  cursor: pointer;
  transition:
    background-color var(--motion-fast) var(--ease-standard),
    border-color var(--motion-fast) var(--ease-standard),
    color var(--motion-fast) var(--ease-standard),
    box-shadow var(--motion-fast) var(--ease-standard);
  user-select: none;
  white-space: nowrap;
}

.size-sm {
  height: 29px;
  padding: 0 10px;
  font-size: var(--text-sm);
  border-radius: 6px;
}

.size-md {
  height: 36px;
  padding: 0 15px;
  font-size: var(--text-ui);
}

.size-lg {
  height: 46px;
  padding: 0 22px;
  font-size: 15px;
  border-radius: 9px;
}

.app-button.is-pill {
  border-radius: var(--radius-pill);
}

.is-icon-only.size-sm {
  width: 32px;
  padding: 0;
}
.is-icon-only.size-md {
  width: 40px;
  padding: 0;
}
.is-icon-only.size-lg {
  width: 48px;
  padding: 0;
}

.is-block {
  display: flex;
  width: 100%;
}

/* 变体 */
.variant-primary {
  background-color: var(--c-primary);
  color: #ffffff;
  border-color: transparent;
  box-shadow: 0 3px 10px -4px rgba(180, 81, 42, 0.6);
}
.variant-primary:hover:not(:disabled) {
  background-color: var(--c-primary-hover);
  color: #ffffff;
  box-shadow: 0 6px 16px -6px rgba(180, 81, 42, 0.7);
}
.variant-primary:active:not(:disabled) {
  background-color: var(--c-primary-active);
  transform: translateY(1px);
}

.variant-secondary {
  background-color: var(--c-surface);
  color: var(--c-ink);
  border-color: var(--c-line-2);
}
.variant-secondary:hover:not(:disabled) {
  background-color: var(--c-primary-soft);
  border-color: #d9b9a6;
  color: var(--c-primary);
}

.variant-ghost {
  background-color: transparent;
  color: var(--c-ink-2);
  border-color: transparent;
}
.variant-ghost:hover:not(:disabled) {
  background-color: var(--c-sunken);
  color: var(--c-ink);
}

.variant-danger {
  background-color: var(--c-surface);
  color: var(--c-danger);
  border-color: #ebd0cc;
}
.variant-danger:hover:not(:disabled) {
  background-color: var(--c-danger-soft);
}

.variant-link {
  background-color: transparent;
  color: var(--c-primary);
  border-color: transparent;
  padding: 0;
  height: auto;
}
.variant-link:hover:not(:disabled) {
  color: var(--c-primary-hover);
  text-decoration: underline;
}

.app-button:focus-visible {
  outline: 2px solid var(--c-primary);
  outline-offset: 2px;
}

.app-button:disabled,
.app-button.is-disabled {
  opacity: 0.45;
  cursor: not-allowed;
  pointer-events: none;
}

.icon-slot {
  display: inline-flex;
  align-items: center;
}

.spinner {
  width: 12px;
  height: 12px;
  border: 2px solid currentColor;
  border-right-color: transparent;
  border-radius: var(--radius-pill);
  animation: spin var(--motion-slow) linear infinite;
}

@keyframes spin {
  to {
    transform: rotate(360deg);
  }
}
</style>
