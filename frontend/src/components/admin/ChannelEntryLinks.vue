<script setup lang="ts">
import { computed } from 'vue'
import AppIcon from '@/components/base/AppIcon.vue'
import { CHANNEL_ENTRY_LINKS } from '@/config/channel'

const props = defineProps<{
  brandName?: string
  warrantyQueryUrl?: string | null
  serviceMapUrl?: string | null
  onlineRepairUrl?: string | null
}>()

interface ActiveLink {
  key: string
  label: string
  url: string
  ariaLabel: string
}

const activeLinks = computed<ActiveLink[]>(() => {
  const brand = props.brandName ? `${props.brandName} ` : ''
  const list: ActiveLink[] = []

  for (const def of CHANNEL_ENTRY_LINKS) {
    const rawUrl = props[def.key]
    if (rawUrl && rawUrl.trim() !== '') {
      list.push({
        key: def.key,
        label: def.shortLabel,
        url: rawUrl.trim(),
        ariaLabel: `${brand}${def.shortLabel}（在新窗口打开）`,
      })
    }
  }

  return list
})
</script>

<template>
  <div class="channel-entry-links">
    <template v-if="activeLinks.length > 0">
      <a
        v-for="link in activeLinks"
        :key="link.key"
        :href="link.url"
        target="_blank"
        rel="noopener noreferrer"
        class="entry-link"
        :aria-label="link.ariaLabel"
      >
        <span class="link-text">{{ link.label }}</span>
        <AppIcon name="external" :size="12" class="link-icon" aria-hidden="true" />
      </a>
    </template>
    <span v-else class="empty-mark" aria-hidden="true">—</span>
  </div>
</template>

<style scoped>
.channel-entry-links {
  display: inline-flex;
  flex-wrap: wrap;
  align-items: center;
  gap: 8px;
}

.entry-link {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  padding: 2px 6px;
  border-radius: var(--radius-sm);
  background-color: var(--surface-subtle);
  color: var(--brand);
  font-size: var(--text-caption);
  line-height: 1.4;
  text-decoration: none;
  transition: background-color var(--motion-fast) var(--ease-standard),
              color var(--motion-fast) var(--ease-standard);
}

.entry-link:hover {
  background-color: var(--surface-sunken);
  text-decoration: underline;
}

.entry-link:focus-visible {
  outline: 2px solid var(--brand);
  outline-offset: 1px;
}

.link-icon {
  flex-shrink: 0;
  opacity: 0.8;
}

.empty-mark {
  color: var(--ink-4);
  font-size: var(--text-ui);
}
</style>
