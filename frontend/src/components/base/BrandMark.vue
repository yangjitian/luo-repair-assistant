<script setup lang="ts">
withDefaults(
  defineProps<{
    size?: number
  }>(),
  {
    size: 24,
  },
)
</script>

<template>
  <svg
    :width="size"
    :height="size"
    viewBox="0 0 24 24"
    fill="none"
    stroke="currentColor"
    stroke-width="1.5"
    stroke-linecap="round"
    stroke-linejoin="round"
    aria-hidden="true"
    class="brand-mark"
  >
    <path d="M4 6.75V19a2.25 2.25 0 0 0 2.25 2.25H17" />
    <rect x="7.75" y="2.75" width="11.5" height="15" rx="2" />
    <path d="M10.75 10.5l2 2 4-4" />
  </svg>
</template>

<style scoped>
.brand-mark {
  display: inline-block;
  vertical-align: middle;
  flex-shrink: 0;
}
</style>
