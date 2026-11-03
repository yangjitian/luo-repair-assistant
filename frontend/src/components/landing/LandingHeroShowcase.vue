<script setup lang="ts">
import { LANDING_SHOWCASE } from '@/config/landing'
import LandingHeroPreview from '@/components/landing/LandingHeroPreview.vue'
</script>

<template>
  <div
    class="hero-stage"
    role="img"
    :aria-label="LANDING_SHOWCASE.roleLabel"
  >
    <!-- 内部纯展示，对辅助技术隐藏内部细节，由外层统一播报 -->
    <div class="window-shell" aria-hidden="true">
      <!-- 窗框标题栏 -->
      <div class="window-chrome">
        <div class="chrome-dots">
          <span class="dot" />
          <span class="dot" />
          <span class="dot" />
        </div>
        <div class="chrome-address">
          {{ LANDING_SHOWCASE.address }}
        </div>
        <div class="chrome-tag">
          {{ LANDING_SHOWCASE.sampleTag }}
        </div>
      </div>

      <!-- 窗体主体：左侧列表 + 右侧卡片 -->
      <div class="window-body">
        <div class="asset-list-col">
          <div
            v-for="item in LANDING_SHOWCASE.items"
            :key="item.name"
            class="mock-asset-row"
            :class="{ 'is-active': item.active }"
          >
            <span class="asset-row-name">{{ item.name }}</span>
            <span class="asset-row-cat">{{ item.category }}</span>
          </div>
        </div>

        <div class="preview-col">
          <LandingHeroPreview density="compact" />
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.hero-stage {
  width: 100%;
  max-width: var(--landing-max);
  margin: 64px auto 0;
  padding: 48px 48px 0;
  background-color: var(--surface-subtle);
  border: 1px solid var(--line);
  border-bottom: none;
  border-radius: var(--radius-xl) var(--radius-xl) 0 0;
  max-height: var(--landing-stage-height);
  overflow: hidden;
  pointer-events: none;
  user-select: none;
}

.window-shell {
  width: 100%;
  max-width: var(--landing-stage-max);
  margin: 0 auto;
  background-color: var(--surface);
  border: 1px solid var(--line);
  border-bottom: none;
  border-radius: var(--radius-lg) var(--radius-lg) 0 0;
  box-shadow: 0 -1px 0 0 var(--line);
  display: flex;
  flex-direction: column;
}

.window-chrome {
  height: 40px;
  padding: 0 16px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  border-bottom: 1px solid var(--line);
  background-color: var(--surface);
  border-radius: var(--radius-lg) var(--radius-lg) 0 0;
}

.chrome-dots {
  display: flex;
  align-items: center;
  gap: 6px;
}

.dot {
  width: 8px;
  height: 8px;
  border-radius: var(--radius-pill);
  background-color: var(--line-strong);
}

.chrome-address {
  font-family: var(--font-mono);
  font-size: var(--text-caption);
  line-height: 1;
  color: var(--ink-4);
  background-color: var(--surface-subtle);
  border-radius: var(--radius-xs);
  padding: 4px 12px;
  border: 1px solid var(--line);
}

.chrome-tag {
  font-size: var(--text-caption);
  color: var(--ink-3);
  font-weight: 500;
}

.window-body {
  display: grid;
  grid-template-columns: 220px 1fr;
  min-height: 360px;
  background-color: var(--surface);
}

.asset-list-col {
  border-right: 1px solid var(--line);
  display: flex;
  flex-direction: column;
  background-color: var(--surface);
}

.mock-asset-row {
  display: flex;
  flex-direction: column;
  gap: 4px;
  padding: 14px 16px;
  border-bottom: 1px solid var(--line);
  position: relative;
}

.mock-asset-row.is-active {
  background-color: var(--surface-subtle);
}

.mock-asset-row.is-active::before {
  content: '';
  position: absolute;
  left: 0;
  top: 0;
  bottom: 0;
  width: 2px;
  background-color: var(--brand);
}

.asset-row-name {
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  font-weight: 500;
  color: var(--ink-1);
}

.asset-row-cat {
  font-size: var(--text-caption);
  line-height: var(--leading-caption);
  color: var(--ink-3);
}

.preview-col {
  padding: 24px;
  display: flex;
  align-items: flex-start;
  justify-content: center;
  background-color: var(--surface);
}

@media (max-width: 1023px) {
  .hero-stage {
    padding: 32px 24px 0;
    max-height: none;
    margin-top: 48px;
  }

  .window-body {
    grid-template-columns: 180px 1fr;
  }
}

@media (max-width: 767px) {
  .hero-stage {
    padding: 24px 16px 0;
    margin-top: 36px;
  }

  .chrome-address {
    display: none;
  }

  .window-body {
    grid-template-columns: 1fr;
  }

  .asset-list-col {
    display: none;
  }

  .preview-col {
    padding: 16px;
  }
}
</style>
