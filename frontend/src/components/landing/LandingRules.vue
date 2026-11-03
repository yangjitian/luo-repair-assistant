<script setup lang="ts">
import { LANDING_RULES } from '@/config/landing'
</script>

<template>
  <section id="rules" class="landing-section" aria-labelledby="rules-title">
    <div class="section-container">
      <div class="section-header">
        <span class="section-eyebrow">{{ LANDING_RULES.eyebrow }}</span>
        <h2 id="rules-title" class="section-title">{{ LANDING_RULES.title }}</h2>
        <p class="section-desc">{{ LANDING_RULES.desc }}</p>
      </div>

      <!-- L1–L6 表格：表头 44px、行高 56px、1px --line、无斑马纹、不包卡片 -->
      <div class="table-wrapper">
        <table class="verdict-table" aria-label="六级保修判定规范">
          <thead>
            <tr class="table-head-row">
              <th scope="col" class="th-code">等级</th>
              <th scope="col" class="th-name">触发条件与情形</th>
              <th scope="col" class="th-verdict">结论说明</th>
            </tr>
          </thead>
          <tbody>
            <tr
              v-for="item in LANDING_RULES.verdicts"
              :key="item.level"
              class="table-body-row"
              :class="`level-${item.level.toLowerCase()}`"
            >
              <td class="td-code">
                <span class="v-code tnum">{{ item.level }}</span>
              </td>
              <td class="td-name">
                <span class="v-name">{{ item.name }}</span>
              </td>
              <td class="td-verdict">
                <span class="v-verdict">{{ item.level }} · {{ item.verdict }}</span>
              </td>
            </tr>
          </tbody>
        </table>
      </div>

      <p class="table-footer-note">
        {{ LANDING_RULES.note }}
      </p>
    </div>
  </section>
</template>

<style scoped>
.landing-section {
  background-color: var(--paper);
  padding: 96px 24px;
  border-top: 1px solid var(--line);
  scroll-margin-top: 72px;
}

.section-container {
  max-width: var(--landing-max);
  margin: 0 auto;
}

.section-header {
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
  margin-bottom: 56px;
}

.section-eyebrow {
  font-size: var(--text-caption);
  line-height: var(--leading-caption);
  color: var(--ink-3);
  letter-spacing: 0.08em;
  text-transform: uppercase;
  margin-bottom: 8px;
}

.section-title {
  font-size: var(--text-section);
  line-height: var(--leading-section);
  font-weight: 600;
  color: var(--ink-1);
}

.section-desc {
  font-size: var(--text-body);
  line-height: var(--leading-body);
  color: var(--ink-2);
  max-width: 640px;
  margin-top: 16px;
}

.table-wrapper {
  width: 100%;
  overflow-x: auto;
  border-top: 1px solid var(--line);
  border-bottom: 1px solid var(--line);
}

.verdict-table {
  width: 100%;
  border-collapse: collapse;
  text-align: left;
}

.table-head-row {
  height: 44px;
  background-color: var(--surface-subtle);
  border-bottom: 1px solid var(--line);
}

.table-head-row th {
  font-size: var(--text-caption);
  font-weight: 500;
  color: var(--ink-3);
  padding: 0 16px;
}

.th-code {
  width: 100px;
}

.th-verdict {
  width: 180px;
  text-align: right;
}

.table-body-row {
  height: 56px;
  border-bottom: 1px solid var(--line);
  transition: background-color var(--motion-fast) var(--ease-standard);
}

.table-body-row:last-child {
  border-bottom: none;
}

.table-body-row:hover {
  background-color: var(--surface-subtle);
}

.table-body-row td {
  padding: 0 16px;
  vertical-align: middle;
}

.td-verdict {
  text-align: right;
}

.v-code {
  font-family: var(--font-mono);
  font-size: var(--text-ui);
  font-weight: 600;
  color: var(--ink-1);
}

.v-name {
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-1);
}

.v-verdict {
  display: inline-block;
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

.table-footer-note {
  font-size: var(--text-sm);
  line-height: var(--leading-sm);
  color: var(--ink-3);
  margin-top: 20px;
  text-align: center;
}

@media (max-width: 959px) {
  .landing-section {
    padding: 72px 20px;
  }

  .section-title {
    font-size: var(--text-h2);
    line-height: var(--leading-h2);
  }
}

@media (max-width: 639px) {
  .table-head-row th,
  .table-body-row td {
    padding: 0 12px;
  }

  .th-code {
    width: 64px;
  }
}
</style>
