<script setup lang="ts">
import { LANDING_CATEGORIES } from '@/config/landing'
</script>

<template>
  <section id="categories" class="landing-categories" aria-labelledby="categories-title">
    <div class="categories-container">
      <h2 id="categories-title" class="categories-title">
        {{ LANDING_CATEGORIES.title }}
      </h2>

      <div class="categories-list">
        <span
          v-for="cat in LANDING_CATEGORIES.items"
          :key="cat"
          class="category-item"
        >
          {{ cat }}
        </span>
      </div>

      <p class="categories-disclaimer">
        {{ LANDING_CATEGORIES.disclaimer }}
      </p>
    </div>
  </section>
</template>

<style scoped>
.landing-categories {
  background-color: var(--paper);
  border-top: 1px solid var(--line);
  border-bottom: 1px solid var(--line);
  padding: 32px 24px;
  scroll-margin-top: 72px;
}

.categories-container {
  max-width: var(--landing-max);
  margin: 0 auto;
  display: flex;
  flex-direction: column;
  align-items: center;
  text-align: center;
}

.categories-title {
  font-size: var(--text-caption);
  line-height: var(--leading-caption);
  font-weight: 500;
  color: var(--ink-3);
  margin-bottom: 16px;
}

.categories-list {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  align-items: center;
  gap: 12px 32px;
}

.category-item {
  font-size: var(--text-ui);
  line-height: var(--leading-ui);
  color: var(--ink-2);
  transition: color var(--motion-fast) var(--ease-standard);
}

.category-item:hover {
  color: var(--ink-1);
}

.categories-disclaimer {
  font-size: var(--text-sm);
  line-height: var(--leading-sm);
  color: var(--ink-3);
  margin-top: 16px;
}

@media (max-width: 767px) {
  .landing-categories {
    padding: 24px 16px;
  }

  .categories-list {
    gap: 10px 20px;
  }
}
</style>
