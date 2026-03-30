<template>
  <el-button
    :class="['support-appeal-button', `tone-${tone}`]"
    :size="size"
    :round="round"
    :loading="loading"
    @click="$emit('click')"
  >
    {{ text }}
  </el-button>
</template>

<script setup>
defineProps({
  text: { type: String, default: '申诉' },
  tone: { type: String, default: 'danger' },
  size: { type: String, default: 'small' },
  round: { type: Boolean, default: true },
  loading: { type: Boolean, default: false }
})

defineEmits(['click'])
</script>

<style scoped>
.support-appeal-button.tone-danger {
  background: var(--brand-danger);
  border-color: var(--brand-danger);
  color: #fff;
}

.support-appeal-button.tone-danger:hover,
.support-appeal-button.tone-danger:focus {
  background: var(--brand-danger-hover);
  border-color: var(--brand-danger-hover);
  color: #fff;
}

.support-appeal-button.tone-info {
  background: var(--brand-primary);
  border-color: var(--brand-primary);
  color: #fff;
}

.support-appeal-button.tone-info:hover,
.support-appeal-button.tone-info:focus {
  background: var(--brand-primary-hover);
  border-color: var(--brand-primary-hover);
  color: #fff;
}
</style>
