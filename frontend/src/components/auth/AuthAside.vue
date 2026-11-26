<script setup lang="ts">
import { RouterLink } from 'vue-router'
import { BRAND_NAME } from '@/config/brand'
import BrandMark from '@/components/base/BrandMark.vue'
</script>

<template>
  <aside class="auth-aside" aria-label="品牌主张与氛围视觉">
    <!-- 1. 品牌 Logo 与名称 -->
    <RouterLink to="/" class="aside-brand" aria-label="返回产品首页">
      <span class="brand-badge" aria-hidden="true">
        <BrandMark :size="16" />
      </span>
      <span class="brand-name">{{ BRAND_NAME }}</span>
    </RouterLink>

    <!-- 2. 凝练品牌主张 + 简短副文案 -->
    <div class="aside-copy">
      <h2 class="aside-headline">修与换的分寸，<br />心里先有底。</h2>
      <p class="aside-desc">
        在每次送修之前，陪你理清官方保障边界与更合理的使用取舍。
      </p>
    </div>

    <!-- 3. 精致抽象轻盈视觉构图（呼应首页动态质感，无功能/数据剧透） -->
    <div class="aside-visual" aria-hidden="true">
      <div class="v-glow" />
      <div class="v-plate v-plate-back" />
      <div class="v-plate v-plate-front">
        <svg viewBox="0 0 240 124" fill="none" xmlns="http://www.w3.org/2000/svg" class="v-svg">
          <circle cx="120" cy="62" r="46" stroke="#DFD6C7" stroke-width="1" stroke-dasharray="4 4" />
          <circle cx="120" cy="62" r="28" stroke="#D3CBBB" stroke-width="1" />
          <path d="M56 72C86 70 104 42 184 38" stroke="#24211C" stroke-width="1.5" stroke-linecap="round" />
          <line x1="120" y1="22" x2="120" y2="102" stroke="#D3CBBB" stroke-width="1" />
          <circle cx="120" cy="54" r="5" fill="#B4512A" />
          <circle cx="120" cy="54" r="11" stroke="#B4512A" stroke-width="1" opacity="0.32" />
        </svg>
      </div>
      <div class="v-pill v-pill-a" />
      <div class="v-pill v-pill-b" />
    </div>
  </aside>
</template>

<style scoped>
.auth-aside {
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 28px;
  padding: 40px 38px;
  background: linear-gradient(
    155deg,
    rgba(251, 243, 230, 0.56) 0%,
    rgba(255, 255, 255, 0.18) 100%
  );
  border-right: 1px solid rgba(229, 223, 211, 0.55);
  color: var(--c-ink);
  position: relative;
  overflow: hidden;
}

.aside-brand {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  text-decoration: none;
  color: var(--c-ink);
  width: fit-content;
}

.aside-brand:hover .brand-name {
  color: var(--c-primary);
}

.brand-badge {
  width: 29px;
  height: 29px;
  border-radius: 8px;
  background: var(--c-primary);
  color: #ffffff;
  display: grid;
  place-items: center;
}

.brand-name {
  font-size: 14.5px;
  font-weight: 700;
  letter-spacing: -0.01em;
  transition: color var(--e-fast) var(--e-ease);
}

.aside-copy {
  margin-top: 8px;
}

.aside-headline {
  font-family: var(--f-serif);
  font-size: 30px;
  line-height: 1.32;
  font-weight: 700;
  letter-spacing: -0.015em;
  color: var(--c-ink);
}

.aside-desc {
  font-size: 13.5px;
  line-height: 1.8;
  color: var(--c-ink-2);
  margin-top: 12px;
  max-width: 310px;
}

/* 抽象轻盈浮动视觉构图 */
.aside-visual {
  position: relative;
  height: 176px;
  margin-top: auto;
  display: grid;
  place-items: center;
}

.v-glow {
  position: absolute;
  width: 220px;
  height: 140px;
  border-radius: 50%;
  background: radial-gradient(circle, rgba(217, 128, 82, 0.16) 0%, transparent 72%);
  filter: blur(22px);
  pointer-events: none;
}

.v-plate {
  border-radius: 16px;
  border: 1px solid rgba(211, 203, 187, 0.65);
  backdrop-filter: blur(10px);
}

.v-plate-back {
  position: absolute;
  width: 78%;
  height: 120px;
  transform: translate(-14px, 12px);
  background: rgba(255, 255, 255, 0.44);
}

.v-plate-front {
  position: relative;
  width: 84%;
  height: 126px;
  background: rgba(255, 255, 255, 0.8);
  box-shadow: 0 16px 36px -22px rgba(72, 56, 36, 0.22);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 10px 14px;
  animation: aside-float 6.8s ease-in-out infinite;
}

.v-svg {
  width: 100%;
  height: 100%;
}

.v-pill {
  position: absolute;
  border-radius: 999px;
  border: 1px solid rgba(211, 203, 187, 0.72);
  background: rgba(255, 255, 255, 0.86);
  backdrop-filter: blur(8px);
}

.v-pill-a {
  width: 54px;
  height: 14px;
  top: 12px;
  right: 16px;
  box-shadow: 0 6px 16px -10px rgba(72, 56, 36, 0.25);
  animation: aside-float-alt 5.8s ease-in-out 0.6s infinite;
}

.v-pill-b {
  width: 36px;
  height: 12px;
  bottom: 10px;
  left: 14px;
  background: rgba(251, 238, 232, 0.82);
  border-color: rgba(180, 81, 42, 0.22);
  animation: aside-float-alt 6.4s ease-in-out 1.2s infinite;
}

@keyframes aside-float {
  0%,
  100% {
    transform: translate3d(0, 0, 0);
  }
  50% {
    transform: translate3d(0, -5px, 0);
  }
}

@keyframes aside-float-alt {
  0%,
  100% {
    transform: translate3d(0, 0, 0);
  }
  50% {
    transform: translate3d(0, 4px, 0);
  }
}

@media (prefers-reduced-motion: reduce) {
  .v-plate-front,
  .v-pill-a,
  .v-pill-b {
    animation: none !important;
  }
}
</style>
