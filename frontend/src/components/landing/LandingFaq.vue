<script setup lang="ts">
import AppIcon from '@/components/base/AppIcon.vue'

const faqs = [
  {
    q: '支持哪些物品？',
    a: '当前支持 8 个数码家电品类：智能手机、平板电脑、笔记本电脑、智能手表 / 手环、无线耳机 / 音响、摄影摄像、家用电器、其他数码。其他类别暂不支持。',
  },
  {
    q: '没有适用规则怎么办？',
    a: '如果系统未检索到匹配的官方政策，会判定为 L1「需人工核实」。这属于正常的严谨判定逻辑，并非系统故障，建议核对官方凭据。',
  },
  {
    q: '手填保修期和规则冲突以谁为准？',
    a: '以用户手填的凭证日期为准。界面会同时展示「用户手填」与「规则默认」标签，确保特定发票凭据与延保约定得到优先采纳。',
  },
  {
    q: '延保会改变原厂保修结论吗？',
    a: '不会改变原厂法定保修的判定结果。延保属于独立保障，在档案中单独展示期限与保障说明。',
  },
  {
    q: '为什么是「初步符合 / 初步不符合」？',
    a: '系统依据预置规则与用户输入的事实进行逻辑推导，提供决策参考，最终认定以品牌官方售后网点检测为准。',
  },
  {
    q: '能上传发票自动识别吗？',
    a: '当前不支持，购买日期与金额需手动录入。',
  },
]
</script>

<template>
  <section id="faq" class="landing-section" aria-labelledby="faq-title">
    <div class="section-container">
      <div class="section-header">
        <h2 id="faq-title" class="section-title">常见问题</h2>
        <p class="section-desc">关于品类支持、规则判定与数据录入的解答</p>
      </div>

      <div class="faq-list">
        <details v-for="item in faqs" :key="item.q" class="faq-item">
          <summary class="faq-question">
            <span>{{ item.q }}</span>
            <AppIcon name="chevron-down" :size="16" class="faq-icon" />
          </summary>
          <div class="faq-answer">
            <p>{{ item.a }}</p>
          </div>
        </details>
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

.faq-list {
  display: flex;
  flex-direction: column;
  border-top: 1px solid var(--line);
}

.faq-item {
  border-bottom: 1px solid var(--line);
}

.faq-question {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 20px 0;
  font-size: var(--text-title);
  font-weight: 500;
  color: var(--ink-1);
  cursor: pointer;
  list-style: none;
  outline: none;
  user-select: none;
}
.faq-question::-webkit-details-marker {
  display: none;
}
.faq-question:hover {
  color: var(--brand);
}
.faq-question:focus-visible {
  outline: 2px solid var(--brand);
  outline-offset: 2px;
}

.faq-icon {
  color: var(--ink-3);
  transition: transform var(--motion-fast) var(--ease-standard);
  flex-shrink: 0;
}

.faq-item[open] .faq-icon {
  transform: rotate(180deg);
}

.faq-answer {
  padding-bottom: 24px;
  font-size: var(--text-body);
  line-height: var(--leading-body);
  color: var(--ink-2);
}

@media (max-width: 959px) {
  .landing-section {
    padding: 72px 20px;
  }
  .section-title {
    font-size: var(--text-h3);
    line-height: var(--leading-h3);
  }
  .faq-question {
    font-size: var(--text-ui);
    padding: 16px 0;
  }
  .faq-answer {
    font-size: var(--text-ui);
  }
}

@media (max-width: 639px) {
  .landing-section {
    padding: 56px 16px;
  }
}
</style>
