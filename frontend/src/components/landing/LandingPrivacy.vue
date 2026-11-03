<script setup lang="ts">
const privacyItems = [
  {
    title: '账号与凭证',
    desc: '使用邮箱注册与登录，密码仅保存 BCrypt 哈希值。',
  },
  {
    title: '联系方式与序列号',
    desc: '手机号接口返回时执行脱敏处理；设备序列号只保存录入的掩码，不保存完整明文。',
  },
  {
    title: '业务记录留档',
    desc: '购买日期、金额、部件清单与核验记录仅用于核验计算与档案查阅。',
  },
  {
    title: '功能边界',
    desc: '当前不做发票 OCR 识别、不存储上传凭证原件、不向第三方商家发送询价。',
  },
  {
    title: '会话与脚本',
    desc: '登录态采用 JWT 令牌配合后端 Redis 验证，不引入第三方统计与广告追踪脚本。',
  },
]
</script>

<template>
  <section id="privacy" class="landing-section" aria-labelledby="privacy-title">
    <div class="section-container">
      <div class="privacy-layout">
        <div class="privacy-side">
          <h2 id="privacy-title" class="section-title">数据与隐私</h2>
          <p class="section-desc">系统数据处理与存储事实</p>
        </div>

        <div class="privacy-list">
          <div v-for="item in privacyItems" :key="item.title" class="privacy-row">
            <span class="row-term">{{ item.title }}</span>
            <span class="row-desc">{{ item.desc }}</span>
          </div>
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

.privacy-layout {
  display: grid;
  grid-template-columns: 280px 1fr;
  gap: 48px;
}

.privacy-side {
  display: flex;
  flex-direction: column;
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

/* 左侧小标题 + 右侧两列键值行定义列表，行间 1px 分隔，无底色无描边无阴影 */
.privacy-list {
  display: flex;
  flex-direction: column;
  border-top: 1px solid var(--line);
}

.privacy-row {
  display: grid;
  grid-template-columns: 180px 1fr;
  gap: 24px;
  padding: 20px 0;
  border-bottom: 1px solid var(--line);
  align-items: baseline;
}

.row-term {
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  font-weight: 600;
  color: var(--ink-1);
}

.row-desc {
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-2);
}

@media (max-width: 959px) {
  .landing-section {
    padding: 72px 20px;
  }

  .privacy-layout {
    grid-template-columns: 1fr;
    gap: 32px;
  }

  .privacy-row {
    grid-template-columns: 140px 1fr;
    gap: 16px;
    padding: 16px 0;
  }
}

@media (max-width: 639px) {
  .landing-section {
    padding: 56px 16px;
  }

  .privacy-row {
    grid-template-columns: 1fr;
    gap: 6px;
  }
}
</style>
