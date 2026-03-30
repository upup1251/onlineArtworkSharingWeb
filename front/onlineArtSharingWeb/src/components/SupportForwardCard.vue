<template>
  <div class="support-forward-card">
    <div class="support-forward-label">{{ label }}</div>
    <div class="support-forward-title">{{ title || '通知内容' }}</div>
    <div v-if="content" class="support-forward-content">
      {{ content }}
    </div>
    <button
      v-if="actionText"
      type="button"
      class="support-forward-action"
      @click="$emit('action')"
    >
      {{ actionText }}
    </button>
  </div>
</template>

<script setup>
defineProps({
  label: { type: String, default: '已转发给客服' },
  title: { type: String, default: '' },
  content: { type: String, default: '' },
  actionText: { type: String, default: '' }
})

defineEmits(['action'])
</script>

<style scoped>
.support-forward-card {
  display: flex;
  flex-direction: column;
  gap: 8px;
  min-width: 220px;
}

.support-forward-label {
  font-size: 11px;
  font-weight: 700;
  letter-spacing: 0.04em;
  text-transform: uppercase;
  opacity: 0.72;
}

.support-forward-title {
  font-size: 14px;
  font-weight: 700;
  line-height: 1.4;
}

.support-forward-content {
  font-size: 13px;
  line-height: 1.5;
  opacity: 0.88;
  white-space: pre-wrap;
  word-break: break-word;
}

.support-forward-action {
  width: fit-content;
  border: none;
  border-radius: var(--radius-pill);
  padding: 6px 12px;
  background: rgba(255, 255, 255, 0.88);
  color: var(--brand-primary);
  font-size: 12px;
  font-weight: 600;
  cursor: pointer;
}
</style>
