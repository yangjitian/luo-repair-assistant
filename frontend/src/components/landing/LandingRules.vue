<script setup lang="ts">
const verdictLevels = [
  { level: 'L1', name: '无适用规则', verdict: '需人工核实' },
  { level: 'L2', name: '命中排除条件', verdict: '初步不符合' },
  { level: 'L3', name: '起算日缺失', verdict: '信息不足' },
  { level: 'L4', name: '已过保或部件不在保障范围', verdict: '初步不符合' },
  { level: 'L5', name: '存在 UNKNOWN 或规则冲突', verdict: '需人工核实' },
  { level: 'L6', name: '在保且无排除项', verdict: '初步符合' },
]

const categories = [
  '智能手机',
  '平板电脑',
  '笔记本电脑',
  '智能手表 / 手环',
  '无线耳机 / 音响',
  '摄影摄像',
  '家用电器',
  '其他数码',
]
</script>

<template>
  <section id="rules" class="landing-section" aria-labelledby="rules-title">
    <div class="section-container">
      <div class="section-header">
        <h2 id="rules-title" class="section-title">规则透明与判定体系</h2>
        <p class="section-desc">规则匹配机制与六级结论标准</p>
      </div>

      <!-- 匹配机制与两种来源 -->
      <div class="rules-dimensions-grid">
        <div class="dimension-block">
          <h3 class="dim-title">选取维度</h3>
          <p class="dim-desc">
            系统根据物品的品牌、品类、购买日期、具体型号与销售渠道，检索相符的保修政策。
          </p>
          <div class="category-tags">
            <span v-for="cat in categories" :key="cat" class="cat-pill">
              {{ cat }}
            </span>
          </div>
        </div>

        <div class="dimension-block">
          <h3 class="dim-title">双来源优先级</h3>
          <p class="dim-desc">
            每条保修记录区分「规则默认」与「用户手填」两种来源。当用户提供发票凭据录入手填期限时，手填值优先于通用标准。
          </p>
          <div class="source-demo-row">
            <div class="source-demo-item">
              <span class="source-pill rule">规则默认</span>
              <span class="source-demo-text">官方通用政策，作为基础参考</span>
            </div>
            <div class="source-demo-item">
              <span class="source-pill user">用户手填</span>
              <span class="source-demo-text">用户发票凭证，享受优先判定</span>
            </div>
          </div>
        </div>
      </div>

      <!-- L1–L6 规范表格 (S2: 6 行表格，行间 1px 分隔，保留淡底胶囊，不铺大面积底色) -->
      <div class="verdict-table-section">
        <h3 class="table-heading">六级判定结论</h3>
        <p class="table-sub">
          当物品暂无适用的官方政策时，系统输出 L1「需人工核实」，这属于正常的严谨判定，不是系统故障。
        </p>

        <div class="verdict-table">
          <div
            v-for="item in verdictLevels"
            :key="item.level"
            class="verdict-table-row"
            :class="`level-${item.level.toLowerCase()}`"
          >
            <span class="v-code tnum">{{ item.level }}</span>
            <span class="v-name">{{ item.name }}</span>
            <span class="v-verdict-wrapper">
              <span class="v-verdict">{{ item.verdict }}</span>
            </span>
          </div>
        </div>

        <p class="coverage-note">
          说明：规则优先覆盖主流品类与常见型号，未声称覆盖所有品牌或全部小众规格。
        </p>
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
  margin-bottom: 56px;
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

.rules-dimensions-grid {
  display: grid;
  grid-template-columns: 1fr 1fr;
  gap: 32px;
  margin-bottom: 56px;
  padding-bottom: 48px;
  border-bottom: 1px solid var(--line);
}

.dimension-block {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.dim-title {
  font-size: var(--text-title);
  line-height: var(--leading-title);
  font-weight: 600;
  color: var(--ink-1);
}

.dim-desc {
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-2);
}

.category-tags {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.cat-pill {
  font-size: var(--text-caption);
  padding: 4px 10px;
  background-color: var(--surface-subtle);
  border: 1px solid var(--line);
  border-radius: var(--radius-pill);
  color: var(--ink-2);
}

.source-demo-row {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.source-demo-item {
  display: flex;
  align-items: center;
  gap: 12px;
}

.source-pill {
  font-size: var(--text-caption);
  padding: 2px 8px;
  border-radius: var(--radius-xs);
  font-weight: 500;
  flex-shrink: 0;
}
.source-pill.rule {
  color: var(--source-rule-fg);
  background-color: var(--source-rule-bg);
}
.source-pill.user {
  color: var(--source-user-fg);
  background-color: var(--source-user-bg);
}

.source-demo-text {
  font-size: var(--text-sm);
  color: var(--ink-3);
}

/* 六级判定表格：行间 1px 分隔，保留淡底胶囊，不铺大面积底色 */
.verdict-table-section {
  display: flex;
  flex-direction: column;
}

.table-heading {
  font-size: var(--text-title);
  line-height: var(--leading-title);
  font-weight: 600;
  color: var(--ink-1);
}

.table-sub {
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-3);
  margin: 8px 0 24px;
}

.verdict-table {
  display: flex;
  flex-direction: column;
  border-top: 1px solid var(--line);
}

.verdict-table-row {
  display: grid;
  grid-template-columns: 80px 1fr auto;
  align-items: center;
  gap: 16px;
  padding: 16px 0;
  border-bottom: 1px solid var(--line);
}

.v-code {
  font-family: var(--font-mono);
  font-size: var(--text-ui);
  font-weight: 700;
  color: var(--ink-1);
}

.v-name {
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-2);
}

.v-verdict-wrapper {
  display: flex;
  justify-content: flex-end;
}

.v-verdict {
  font-size: var(--text-caption);
  font-weight: 600;
  padding: 3px 10px;
  border-radius: var(--radius-pill);
  white-space: nowrap;
}

.level-l1 .v-verdict {
  color: var(--verdict-l1-fg);
  background-color: var(--verdict-l1-bg);
}
.level-l2 .v-verdict {
  color: var(--verdict-l2-fg);
  background-color: var(--verdict-l2-bg);
}
.level-l3 .v-verdict {
  color: var(--verdict-l3-fg);
  background-color: var(--verdict-l3-bg);
}
.level-l4 .v-verdict {
  color: var(--verdict-l4-fg);
  background-color: var(--verdict-l4-bg);
}
.level-l5 .v-verdict {
  color: var(--verdict-l5-fg);
  background-color: var(--verdict-l5-bg);
}
.level-l6 .v-verdict {
  color: var(--verdict-l6-fg);
  background-color: var(--verdict-l6-bg);
}

.coverage-note {
  font-size: var(--text-caption);
  color: var(--ink-3);
  margin-top: 24px;
}

@media (max-width: 959px) {
  .landing-section {
    padding: 72px 20px;
  }
  .rules-dimensions-grid {
    grid-template-columns: 1fr;
    gap: 32px;
  }
}

@media (max-width: 639px) {
  .landing-section {
    padding: 56px 16px;
  }
  .verdict-table-row {
    grid-template-columns: 48px 1fr auto;
    gap: 10px;
    padding: 12px 0;
  }
}
</style>
