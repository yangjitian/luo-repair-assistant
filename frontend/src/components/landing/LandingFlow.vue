<script setup lang="ts">
const steps = [
  {
    num: '01',
    action: '录入档案',
    detail: '记录购买日期、渠道、部件与延保信息。',
  },
  {
    num: '02',
    action: '六级核验',
    detail: '选择故障部件，回答事实确认单。',
  },
  {
    num: '03',
    action: '看清下一步',
    detail: '查看规则依据、官方渠道与维修/换新建议。',
  },
]
</script>

<template>
  <section id="flow" class="landing-section" aria-labelledby="flow-title">
    <div class="section-container">
      <div class="section-header">
        <h2 id="flow-title" class="section-title">三步流程</h2>
        <p class="section-desc">从录入档案到看清建议的明确路径</p>
      </div>

      <div class="flow-row">
        <div v-for="step in steps" :key="step.num" class="flow-step">
          <span class="step-num tnum">{{ step.num }}</span>
          <h3 class="step-action">{{ step.action }}</h3>
          <p class="step-detail">{{ step.detail }}</p>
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

/* 一行三段，桌面段间 1px 竖线、移动端 1px 横线，无底色无描边无阴影 */
.flow-row {
  display: grid;
  grid-template-columns: repeat(3, 1fr);
  gap: 0;
}

.flow-step {
  padding: 0 36px;
  border-right: 1px solid var(--line);
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.flow-step:first-child {
  padding-left: 0;
}

.flow-step:last-child {
  padding-right: 0;
  border-right: none;
}

.step-num {
  font-family: var(--font-mono);
  font-size: var(--text-title);
  line-height: 1;
  font-weight: 600;
  color: var(--accent-strong);
}

.step-action {
  font-size: var(--text-title);
  line-height: var(--leading-title);
  font-weight: 600;
  color: var(--ink-1);
}

.step-detail {
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-3);
}

@media (max-width: 959px) {
  .landing-section {
    padding: 72px 20px;
  }

  .flow-row {
    grid-template-columns: 1fr;
    gap: 0;
  }

  .flow-step {
    padding: 24px 0;
    border-right: none;
    border-bottom: 1px solid var(--line);
  }

  .flow-step:first-child {
    padding-top: 0;
  }

  .flow-step:last-child {
    padding-bottom: 0;
    border-bottom: none;
  }
}

@media (max-width: 639px) {
  .landing-section {
    padding: 56px 16px;
  }
}
</style>
