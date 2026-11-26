<script setup lang="ts">
/**
 * 高亮条（HighlightBand）：仅用于 H1/H2 的关键短语，每屏最多 1 处。
 * 设计系统 §1.4.7。用内阴影覆盖文字下 42%，不改变字色与行高，避免基线抖动。
 */
</script>

<template>
  <span class="app-highlight"><slot /></span>
</template>

<style scoped>
.app-highlight {
  background-image: linear-gradient(
    to top,
    var(--highlight-band) 0%,
    var(--highlight-band) 42%,
    transparent 42%
  );
  padding: 0 2px;
  box-decoration-break: clone;
  -webkit-box-decoration-break: clone;
}
</style>
