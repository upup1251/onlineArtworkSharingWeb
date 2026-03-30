<template>
  <div class="artwork-status-notice" :class="[`tone-${tone}`]">
    <div class="artwork-status-notice-text">
      <div class="artwork-status-notice-title">{{ title }}</div>
      <div class="artwork-status-notice-subtitle">{{ subtitle }}</div>
    </div>
    <slot name="action">
      <SupportAppealButton
        v-if="actionText"
        :text="actionText"
        :tone="actionTone"
        :loading="actionLoading"
        @click="$emit('action')"
      />
    </slot>
  </div>
</template>

<script setup>
import SupportAppealButton from '@/components/SupportAppealButton.vue'

defineProps({
  title: { type: String, required: true },
  subtitle: { type: String, required: true },
  tone: { type: String, default: 'danger' },
  actionText: { type: String, default: '' },
  actionTone: { type: String, default: 'danger' },
  actionLoading: { type: Boolean, default: false }
})

defineEmits(['action'])
</script>

<style scoped>
.artwork-status-notice {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  padding: 14px 16px;
  border-radius: var(--radius-md);
}

.artwork-status-notice.tone-danger {
  background: #fff5f5;
  border: 1px solid #f2d2d2;
}

.artwork-status-notice.tone-pending {
  background: #f5f9ff;
  border: 1px solid #d9e6ff;
}

.artwork-status-notice-text {
  min-width: 0;
}

.artwork-status-notice-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--text-primary);
}

.artwork-status-notice-subtitle {
  margin-top: 4px;
  font-size: 13px;
  color: var(--text-muted);
  line-height: 1.5;
}
</style>
