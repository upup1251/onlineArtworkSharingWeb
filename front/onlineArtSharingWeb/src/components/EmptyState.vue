<template>
  <div class="empty-state" :class="[`tone-${tone}`]">
    {{ text }}
  </div>
</template>

<script setup>
defineProps({
  text: { type: String, required: true },
  tone: { type: String, default: 'default' }
})
</script>

<style scoped>
.empty-state {
  display: flex;
  justify-content: center;
  align-items: center;
  text-align: center;
  color: #98a2b3;
  font-size: 14px;
  line-height: 1.6;
}

.empty-state.tone-card {
  min-height: 180px;
  border-radius: var(--radius-lg);
  background: #fafbfd;
  border: 1px dashed var(--border-soft);
}
</style>
