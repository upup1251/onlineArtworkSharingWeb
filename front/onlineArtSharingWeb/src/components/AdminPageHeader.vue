<template>
  <div class="admin-page-header">
    <div class="admin-page-heading">
      <h2 class="admin-page-title">{{ title }}</h2>
      <p v-if="subtitle" class="admin-page-subtitle">{{ subtitle }}</p>
    </div>
    <slot name="actions">
      <el-button v-if="actionText" round @click="$emit('action')">{{ actionText }}</el-button>
    </slot>
  </div>
</template>

<script setup>
defineProps({
  title: { type: String, required: true },
  subtitle: { type: String, default: '' },
  actionText: { type: String, default: '' }
})

defineEmits(['action'])
</script>

<style scoped>
.admin-page-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
}

.admin-page-heading {
  border-left: 5px solid var(--brand-primary);
  padding-left: 20px;
}

.admin-page-title {
  margin: 0;
  font-size: 26px;
  font-weight: 700;
  line-height: 1.2;
  color: var(--text-primary);
}

.admin-page-subtitle {
  margin: 6px 0 0;
  font-size: 14px;
  line-height: 1.6;
  color: var(--text-secondary);
}
</style>
