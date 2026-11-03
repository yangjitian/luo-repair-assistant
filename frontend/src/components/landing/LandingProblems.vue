<script setup lang="ts">
const problems = [
  {
    num: '01',
    text: '保修卡和发票躺在抽屉里，到了要修的时候找不到。',
  },
  {
    num: '02',
    text: '整机过了保修，电池、屏幕这些部件可能还是单独算的。',
  },
  {
    num: '03',
    text: '官方维修报价接近新机价，却不知道值不值得修。',
  },
]
</script>

<template>
  <section id="problems" class="landing-section" aria-labelledby="problems-title">
    <div class="section-container">
      <div class="section-header">
        <h2 id="problems-title" class="section-title">常见困扰</h2>
        <p class="section-desc">日常生活中的保修与维修问题</p>
      </div>

      <div class="problems-list">
        <div v-for="item in problems" :key="item.num" class="problem-row">
          <span class="problem-num tnum">{{ item.num }}</span>
          <p class="problem-text">{{ item.text }}</p>
        </div>
      </div>
    </div>
  </section>
</template>

<style scoped>
.landing-section {
  padding: 96px 24px;
  border-top: 1px solid var(--line);
  scroll-margin-top: 72px;
}

.section-container {
  max-width: var(--landing-max);
  margin: 0 auto;
}

.section-header {
  margin-bottom: 48px;
}

.section-title {
  font-size: var(--text-h2);
  line-height: var(--leading-h2);
  font-weight: 600;
  color: var(--ink-1);
}

.section-desc {
  font-size: var(--text-body);
  line-height: var(--leading-body);
  color: var(--ink-3);
  margin-top: 8px;
}

.problems-list {
  display: flex;
  flex-direction: column;
  border-top: 1px solid var(--line);
}

.problem-row {
  display: flex;
  align-items: baseline;
  gap: 32px;
  padding: 24px 0;
  border-bottom: 1px solid var(--line);
}

.problem-num {
  font-family: var(--font-mono);
  font-size: var(--text-title);
  line-height: 1;
  font-weight: 600;
  color: var(--ink-4);
  flex-shrink: 0;
}

.problem-text {
  font-size: var(--text-body);
  line-height: var(--leading-body);
  color: var(--ink-1);
}

@media (max-width: 959px) {
  .landing-section {
    padding: 72px 20px;
  }
  .section-title {
    font-size: var(--text-h3);
    line-height: var(--leading-h3);
  }
  .problem-row {
    gap: 20px;
    padding: 20px 0;
  }
}

@media (max-width: 639px) {
  .landing-section {
    padding: 56px 16px;
  }
  .problem-row {
    flex-direction: column;
    gap: 8px;
  }
}
</style>
