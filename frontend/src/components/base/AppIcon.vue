<script setup lang="ts">
import { computed } from 'vue'
import { type IconName, icons } from './icons'

const props = withDefaults(
  defineProps<{
    name: IconName
    size?: number
    title?: string
  }>(),
  {
    size: 18,
    title: undefined,
  },
)

const svgPath = computed(() => icons[props.name] ?? '')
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
    :role="title ? 'img' : undefined"
    :aria-hidden="title ? undefined : 'true'"
    class="app-icon"
  >
    <title v-if="title">{{ title }}</title>
    <!-- eslint-disable-next-line vue/no-v-html -->
    <g v-html="svgPath" />
  </svg>
</template>

<style scoped>
.app-icon {
  display: inline-block;
  vertical-align: middle;
  flex-shrink: 0;
}
</style>
