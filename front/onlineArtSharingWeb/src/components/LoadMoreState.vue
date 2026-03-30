<template>
  <div v-if="loading || finished" class="load-more-state">
    {{ loading ? loadingText : finishedText }}
  </div>
</template>

<script setup>
defineProps({
  loading: { type: Boolean, default: false },
  finished: { type: Boolean, default: false },
  loadingText: { type: String, default: '正在加载更多内容...' },
  finishedText: { type: String, default: '已经到底了' }
})
</script>

<style scoped>
.load-more-state {
  display: flex;
  justify-content: center;
  margin-top: 18px;
  color: #98a2b3;
  font-size: 13px;
}
</style>
