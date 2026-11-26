<script setup lang="ts">
import { computed, ref } from 'vue'
import { LANDING_RULES } from '@/config/landing'
import AppIcon from '@/components/base/AppIcon.vue'

const activeIndex = ref(0)

const activeLayer = computed(() => {
  const item = LANDING_RULES.layers[activeIndex.value] ?? LANDING_RULES.layers[0]
  return (
    item ?? {
      code: '',
      name: '',
      summary: '',
      detail: '',
    }
  )
})

const funnelWidths = [100, 76, 54, 34]

function selectLayer(idx: number) {
  activeIndex.value = idx
}

function handleKeydown(event: KeyboardEvent, idx: number) {
  if (event.key === 'ArrowDown' || event.key === 'ArrowRight') {
    event.preventDefault()
    activeIndex.value = (idx + 1) % LANDING_RULES.layers.length
  } else if (event.key === 'ArrowUp' || event.key === 'ArrowLeft') {
    event.preventDefault()
    activeIndex.value =
      (idx - 1 + LANDING_RULES.layers.length) % LANDING_RULES.layers.length
  }
}
</script>

<template>
  <section id="rules" class="rules-section">
    <div class="rules-inner">
      <div class="section-header">
        <span class="section-eyebrow">{{ LANDING_RULES.eyebrow }}</span>
        <h2 class="section-title">{{ LANDING_RULES.title }}</h2>
        <p class="section-desc">{{ LANDING_RULES.desc }}</p>
      </div>

      <div class="rules-split">
        <div class="rules-nav" role="tablist" aria-label="逐级判定原则">
          <button
            v-for="(layer, idx) in LANDING_RULES.layers"
            :key="layer.code"
            type="button"
            role="tab"
            :aria-selected="activeIndex === idx"
            :tabindex="activeIndex === idx ? 0 : -1"
            class="rule-nav-item"
            :class="{ 'is-active': activeIndex === idx }"
            @click="selectLayer(idx)"
            @keydown="handleKeydown($event, idx)"
          >
            <div class="rule-nav-top">
              <span class="rule-code">{{ layer.code }}</span>
              <AppIcon
                name="chevron-right"
                :size="15"
                class="rule-arrow"
              />
            </div>
            <div class="rule-name">{{ layer.name }}</div>
            <div class="rule-summary">{{ layer.summary }}</div>
          </button>
        </div>

        <div class="rule-stage-wrap" data-float-speed="-6">
          <div class="rule-stage" role="tabpanel" aria-live="polite">
            <div class="funnel-meter" aria-hidden="true">
              <div
                v-for="(layer, idx) in LANDING_RULES.layers"
                :key="layer.code"
                class="funnel-bar-track"
              >
                <span
                  class="funnel-bar-fill"
                  :class="{
                    'is-current': idx === activeIndex,
                    'is-passed': idx < activeIndex,
                  }"
                  :style="{ width: `${funnelWidths[idx] ?? 40}%` }"
                />
              </div>
            </div>

            <div class="stage-meta">
              <span class="stage-code">{{ activeLayer.code }}</span>
              <span class="stage-order tnum">
                顺位 {{ activeIndex + 1 }} / {{ LANDING_RULES.layers.length }}
              </span>
            </div>

            <h3 class="stage-title">{{ activeLayer.name }}</h3>
            <p class="stage-summary">{{ activeLayer.summary }}</p>
            <p class="stage-detail">{{ activeLayer.detail }}</p>

            <div class="stage-footer">
              <div class="stage-dots" aria-hidden="true">
                <span
                  v-for="(layer, idx) in LANDING_RULES.layers"
                  :key="layer.code"
                  class="stage-dot"
                  :class="{ 'is-active': idx === activeIndex }"
                />
              </div>
              <div class="stage-nav-btns">
                <button
                  type="button"
                  class="stage-step-btn"
                  :disabled="activeIndex === 0"
                  @click="selectLayer(Math.max(0, activeIndex - 1))"
                >
                  上一关
                </button>
                <button
                  type="button"
                  class="stage-step-btn"
                  :disabled="activeIndex === LANDING_RULES.layers.length - 1"
                  @click="
                    selectLayer(
                      Math.min(LANDING_RULES.layers.length - 1, activeIndex + 1),
                    )
                  "
                >
                  下一关
                </button>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.rules-section {
  padding: 96px 24px 104px;
  background: rgba(255, 255, 255, 0.72);
  border-top: 1px solid rgba(211, 203, 187, 0.52);
  border-bottom: 1px solid rgba(211, 203, 187, 0.52);
}

.rules-inner {
  max-width: var(--landing-max);
  margin: 0 auto;
}

.section-header {
  max-width: 600px;
  margin-bottom: 44px;
}

.section-eyebrow {
  display: inline-block;
  font-size: 12px;
  font-weight: 600;
  letter-spacing: 0.1em;
  color: var(--c-primary);
  margin-bottom: 12px;
}

.section-title {
  margin: 0 0 12px;
  font-size: clamp(26px, 3vw, 36px);
  line-height: 1.22;
  letter-spacing: -0.02em;
  color: var(--c-ink);
  font-weight: 600;
}

.section-desc {
  margin: 0;
  font-size: 15px;
  line-height: 1.72;
  color: var(--c-ink-2);
}

.rules-split {
  display: grid;
  grid-template-columns: minmax(0, 0.92fr) minmax(0, 1.12fr);
  gap: 32px;
  align-items: stretch;
}

.rules-nav {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.rule-nav-item {
  position: relative;
  text-align: left;
  width: 100%;
  padding: 18px 20px 18px 22px;
  border-radius: 16px;
  border: 1px solid rgba(211, 203, 187, 0.7);
  background: rgba(252, 250, 246, 0.75);
  cursor: pointer;
  font-family: inherit;
  transition:
    background var(--e-base) var(--e-ease),
    border-color var(--e-base) var(--e-ease),
    box-shadow var(--e-base) var(--e-ease),
    transform var(--e-base) var(--e-ease);
}

.rule-nav-item::before {
  content: '';
  position: absolute;
  left: 0;
  top: 16px;
  bottom: 16px;
  width: 3px;
  border-radius: 0 3px 3px 0;
  background: var(--c-primary);
  opacity: 0;
  transform: scaleY(0.5);
  transition:
    opacity var(--e-base) var(--e-ease),
    transform var(--e-base) var(--e-ease);
}

.rule-nav-item:hover {
  background: #ffffff;
  border-color: var(--c-line-2);
}

.rule-nav-item.is-active {
  background: #ffffff;
  border-color: rgba(180, 81, 42, 0.42);
  box-shadow: var(--sh-sm);
}

.rule-nav-item.is-active::before {
  opacity: 1;
  transform: scaleY(1);
}

.rule-nav-top {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 6px;
}

.rule-code {
  font-size: 11.5px;
  font-weight: 600;
  letter-spacing: 0.06em;
  color: var(--c-ink-3);
}

.rule-nav-item.is-active .rule-code {
  color: var(--c-primary);
}

.rule-arrow {
  color: var(--c-ink-3);
  transition: transform var(--e-base) var(--e-ease), color var(--e-base) var(--e-ease);
}

.rule-nav-item.is-active .rule-arrow {
  color: var(--c-primary);
  transform: translateX(2px);
}

.rule-name {
  font-size: 16px;
  font-weight: 600;
  color: var(--c-ink);
  margin-bottom: 4px;
}

.rule-summary {
  font-size: 13px;
  line-height: 1.55;
  color: var(--c-ink-2);
}

.rule-stage-wrap {
  display: flex;
}

.rule-stage {
  flex: 1;
  display: flex;
  flex-direction: column;
  background: linear-gradient(155deg, #ffffff 0%, #fcfaf6 100%);
  border: 1px solid rgba(211, 203, 187, 0.85);
  border-radius: 24px;
  padding: 34px 32px 28px;
  box-shadow: var(--sh-md);
}

.funnel-meter {
  display: flex;
  flex-direction: column;
  gap: 7px;
  margin-bottom: 28px;
  padding: 16px 18px;
  border-radius: 14px;
  background: var(--c-canvas);
  border: 1px solid rgba(211, 203, 187, 0.55);
}

.funnel-bar-track {
  height: 7px;
  display: flex;
  align-items: center;
}

.funnel-bar-fill {
  display: block;
  height: 100%;
  border-radius: 999px;
  background: rgba(211, 203, 187, 0.65);
  transition:
    background var(--e-base) var(--e-ease),
    opacity var(--e-base) var(--e-ease);
}

.funnel-bar-fill.is-passed {
  background: rgba(47, 98, 73, 0.35);
}

.funnel-bar-fill.is-current {
  background: var(--c-primary);
}

.stage-meta {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  margin-bottom: 14px;
}

.stage-code {
  display: inline-flex;
  align-items: center;
  padding: 4px 12px;
  border-radius: 999px;
  background: var(--c-primary-soft);
  color: var(--c-primary);
  font-size: 12px;
  font-weight: 600;
}

.stage-order {
  font-family: var(--f-mono);
  font-size: 12px;
  color: var(--c-ink-3);
}

.stage-title {
  margin: 0 0 10px;
  font-family: var(--f-serif);
  font-size: clamp(22px, 2.2vw, 28px);
  line-height: 1.3;
  color: var(--c-ink);
  font-weight: 600;
}

.stage-summary {
  margin: 0 0 14px;
  font-size: 15.5px;
  font-weight: 500;
  line-height: 1.6;
  color: var(--c-primary);
}

.stage-detail {
  margin: 0;
  font-size: 15px;
  line-height: 1.82;
  color: var(--c-ink-2);
  flex: 1;
}

.stage-footer {
  margin-top: 28px;
  padding-top: 18px;
  border-top: 1px solid var(--c-line);
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
}

.stage-dots {
  display: inline-flex;
  align-items: center;
  gap: 6px;
}

.stage-dot {
  width: 6px;
  height: 6px;
  border-radius: 50%;
  background: var(--c-line-2);
  transition: width var(--e-base) var(--e-ease), background var(--e-base) var(--e-ease);
}

.stage-dot.is-active {
  width: 18px;
  border-radius: 999px;
  background: var(--c-primary);
}

.stage-nav-btns {
  display: inline-flex;
  gap: 8px;
}

.stage-step-btn {
  padding: 7px 14px;
  border-radius: 999px;
  border: 1px solid var(--c-line-2);
  background: #ffffff;
  color: var(--c-ink-2);
  font-family: inherit;
  font-size: 12.5px;
  font-weight: 500;
  cursor: pointer;
  transition:
    border-color var(--e-fast) var(--e-ease),
    color var(--e-fast) var(--e-ease),
    background var(--e-fast) var(--e-ease);
}

.stage-step-btn:hover:not(:disabled) {
  border-color: var(--c-primary);
  color: var(--c-primary);
  background: var(--c-primary-soft);
}

.stage-step-btn:disabled {
  opacity: 0.42;
  cursor: not-allowed;
}

@media (max-width: 1023px) {
  .rules-section {
    padding: 72px 20px;
  }

  .rules-split {
    grid-template-columns: 1fr;
    gap: 20px;
  }

  .rule-stage {
    padding: 26px 22px 22px;
    border-radius: 20px;
  }
}
</style>
