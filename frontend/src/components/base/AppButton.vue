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
  gap: 8px;
  font-family: inherit;
  font-size: var(--text-ui);
  line-height: 1;
  font-weight: 500;
  text-decoration: none;
  border: 1px solid transparent;
  border-radius: var(--radius-md);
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
  height: 32px;
  padding: 0 12px;
  font-size: var(--text-sm);
  border-radius: var(--radius-sm);
}

.size-md {
  height: 40px;
  padding: 0 16px;
  font-size: var(--text-ui);
}

.size-lg {
  height: 48px;
  padding: 0 20px;
  font-size: var(--text-body);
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
  background-color: var(--brand);
  color: var(--brand-on);
  border-color: transparent;
}
.variant-primary:hover:not(:disabled) {
  background-color: var(--brand-hover);
}
.variant-primary:active:not(:disabled) {
  background-color: var(--brand-active);
}

.variant-secondary {
  background-color: var(--surface);
  color: var(--ink-2);
  border-color: var(--line);
}
.variant-secondary:hover:not(:disabled) {
  background-color: var(--surface-subtle);
  border-color: var(--line-strong);
  color: var(--ink-1);
}

.variant-ghost {
  background-color: transparent;
  color: var(--ink-2);
  border-color: transparent;
}
.variant-ghost:hover:not(:disabled) {
  background-color: var(--surface-subtle);
  color: var(--ink-1);
}

.variant-danger {
  background-color: transparent;
  color: var(--feedback-danger);
  border-color: var(--feedback-danger);
}
.variant-danger:hover:not(:disabled) {
  background-color: var(--feedback-danger-bg);
}

.variant-link {
  background-color: transparent;
  color: var(--brand);
  border-color: transparent;
  padding: 0;
  height: auto;
}
.variant-link:hover:not(:disabled) {
  text-decoration: underline;
}

.app-button:focus-visible {
  outline: 2px solid var(--brand);
  outline-offset: 2px;
}

.app-button:disabled,
.app-button.is-disabled {
  opacity: 0.5;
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
