<script setup lang="ts">
import LandingHeroPreview from '@/components/landing/LandingHeroPreview.vue'
</script>

<template>
  <aside class="auth-aside" aria-label="保修决策原则与示例">
    <div class="aside-content">
      <div class="aside-hero-card">
        <LandingHeroPreview density="compact" />
      </div>

      <div class="aside-copy">
        <h2 class="aside-headline">先确认保修，再决定修还是换。</h2>
        <p class="aside-desc">
          同一件物品，整机和部件的保修期限可能不同。录清购买日期与部件，再对照规则看结论。
        </p>
      </div>
    </div>
  </aside>
</template>

<style scoped>
.auth-aside {
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 48px 32px;
  background-color: var(--surface-sunken);
  border-right: 1px solid var(--line);
}

.aside-content {
  width: 100%;
  max-width: 440px;
  display: flex;
  flex-direction: column;
  gap: 36px;
}

.aside-hero-card {
  display: flex;
  justify-content: center;
}

.aside-copy {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.aside-headline {
  font-size: var(--text-h3);
  line-height: var(--leading-h3);
  font-weight: 600;
  color: var(--ink-1);
}

.aside-desc {
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-2);
}
</style>
