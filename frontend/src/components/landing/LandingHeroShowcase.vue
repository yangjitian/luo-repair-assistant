<script setup lang="ts">
import AppIcon from '@/components/base/AppIcon.vue'
</script>

<template>
  <div class="lp-visual" aria-hidden="true">
    <!-- 背景柔光晕 -->
    <div class="ambient-glow glow-a" />
    <div class="ambient-glow glow-b" />

    <!-- 分层浮动抽象构图：三层轻盈几何卡片，无具象 UI 截图或数据剧透 -->
    <div class="composition-stage">
      <!-- 后层：通透网格底片 -->
      <div class="float-layer-back">
        <div class="glass-plate plate-back breath-slow">
          <svg viewBox="0 0 380 280" fill="none" xmlns="http://www.w3.org/2000/svg" class="plate-svg">
            <g stroke="#DFD6C7" stroke-width="1">
              <path d="M24 56H356M24 112H356M24 168H356M24 224H356" stroke-dasharray="3 4" />
              <path d="M96 24V256M190 24V256M284 24V256" opacity="0.55" />
            </g>
            <circle cx="190" cy="140" r="96" stroke="#D3CBBB" stroke-width="1" stroke-dasharray="5 5" />
            <circle cx="190" cy="140" r="62" stroke="#E5DFD3" stroke-width="1" />
          </svg>
        </div>
      </div>

      <!-- 中核心层：精密天平与守护几何抽象画板 -->
      <div class="float-layer-core">
        <div class="glass-plate plate-core breath-mid">
          <svg viewBox="0 0 360 260" fill="none" xmlns="http://www.w3.org/2000/svg" class="core-svg">
            <!-- 守护轮廓与同心弧线 -->
            <path
              d="M180 34C180 34 252 52 252 108C252 164 214 202 180 220C146 202 108 164 108 108C108 52 180 34 180 34Z"
              fill="#FCF9F3"
              stroke="#D3CBBB"
              stroke-width="1.4"
            />
            <!-- 天平横梁（修与换的权衡抽象符号） -->
            <line x1="94" y1="128" x2="266" y2="114" stroke="#24211C" stroke-width="2" stroke-linecap="round" />
            <circle cx="180" cy="121" r="6" fill="#B4512A" />
            <circle cx="180" cy="121" r="14" stroke="#B4512A" stroke-width="1" opacity="0.35" />

            <!-- 左盘与右盘抽象弧 -->
            <path d="M94 128L80 156C89 162 105 162 114 156L94 128Z" fill="#EAF3EE" stroke="#556A5B" stroke-width="1.2" />
            <path d="M266 114L250 144C260 150 276 150 284 144L266 114Z" fill="#FBEEE8" stroke="#B4512A" stroke-width="1.2" />

            <!-- 基线刻度 -->
            <line x1="126" y1="194" x2="234" y2="194" stroke="#D3CBBB" stroke-width="1.4" stroke-linecap="round" />
            <line x1="180" y1="127" x2="180" y2="194" stroke="#D3CBBB" stroke-width="1.4" />
          </svg>
        </div>
      </div>

      <!-- 前层轻盈浮标：仅概念标签，无数字或报表剧透 -->
      <div class="float-layer-front chip-top">
        <div class="float-chip breath-slow">
          <span class="chip-icon is-sage">
            <AppIcon name="verify" :size="14" />
          </span>
          <span class="chip-label">保障边界识别</span>
        </div>
      </div>

      <div class="float-layer-front chip-bottom">
        <div class="float-chip breath-mid">
          <span class="chip-icon is-clay">
            <AppIcon name="sliders" :size="14" />
          </span>
          <span class="chip-label">维修价值权衡</span>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.lp-visual {
  position: relative;
  width: 100%;
  max-width: 540px;
  margin: 0 auto;
  padding: 28px 18px 34px;
}

.ambient-glow {
  position: absolute;
  border-radius: 50%;
  pointer-events: none;
  filter: blur(46px);
}

.glow-a {
  width: 300px;
  height: 300px;
  top: -10px;
  right: 10px;
  background: radial-gradient(circle, rgba(217, 128, 82, 0.16) 0%, transparent 70%);
}

.glow-b {
  width: 260px;
  height: 260px;
  bottom: -10px;
  left: 0;
  background: radial-gradient(circle, rgba(85, 106, 91, 0.12) 0%, transparent 72%);
}

.composition-stage {
  position: relative;
  height: 340px;
  display: grid;
  place-items: center;
}

.float-layer-back {
  position: absolute;
  inset: 12px 36px 28px 12px;
  z-index: 1;
}

.glass-plate {
  width: 100%;
  height: 100%;
  border-radius: 22px;
  border: 1px solid rgba(211, 203, 187, 0.65);
  backdrop-filter: blur(14px);
}

.plate-back {
  background: rgba(255, 255, 255, 0.56);
  box-shadow: 0 20px 44px -28px rgba(72, 56, 36, 0.18);
  overflow: hidden;
  display: flex;
  align-items: center;
  justify-content: center;
}

.plate-svg {
  width: 100%;
  height: 100%;
  opacity: 0.9;
}

.float-layer-core {
  position: relative;
  z-index: 2;
  width: 78%;
  height: 248px;
  margin-left: 24px;
  margin-top: 16px;
}

.plate-core {
  background: rgba(255, 255, 255, 0.88);
  border-color: rgba(211, 203, 187, 0.85);
  box-shadow:
    0 2px 6px rgba(72, 56, 36, 0.04),
    0 24px 52px -24px rgba(72, 56, 36, 0.22);
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 16px;
}

.core-svg {
  width: 100%;
  height: 100%;
}

.float-layer-front {
  position: absolute;
  z-index: 3;
}

.chip-top {
  top: 22px;
  right: 8px;
}

.chip-bottom {
  bottom: 12px;
  left: 8px;
}

.float-chip {
  display: inline-flex;
  align-items: center;
  gap: 8px;
  padding: 9px 14px;
  background: rgba(255, 255, 255, 0.92);
  border: 1px solid rgba(211, 203, 187, 0.78);
  border-radius: 999px;
  box-shadow: 0 12px 28px -16px rgba(72, 56, 36, 0.28);
  backdrop-filter: blur(10px);
}

.chip-icon {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  display: grid;
  place-items: center;
}

.chip-icon.is-sage {
  background: var(--c-success-soft);
  color: var(--c-success-ink);
}

.chip-icon.is-clay {
  background: var(--c-primary-soft);
  color: var(--c-primary);
}

.chip-label {
  font-size: 12.5px;
  font-weight: 600;
  color: var(--c-ink);
  white-space: nowrap;
}

@media (max-width: 639px) {
  .lp-visual {
    padding: 12px 0 20px;
  }

  .composition-stage {
    height: 270px;
  }

  .float-layer-core {
    width: 86%;
    height: 210px;
    margin-left: 12px;
  }

  .chip-top {
    top: 6px;
    right: 4px;
  }

  .chip-bottom {
    bottom: 4px;
    left: 4px;
  }
}
</style>
