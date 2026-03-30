<template>
  <div class="admin-filter-tabs">
    <button
      v-for="item in items"
      :key="item.key"
      type="button"
      class="admin-filter-tab"
      :class="{ active: modelValue === item.key }"
      @click="$emit('update:modelValue', item.key)"
    >
      {{ item.label }}
    </button>
  </div>
</template>

<script setup>
defineProps({
  modelValue: { type: [String, Number], required: true },
  items: { type: Array, default: () => [] }
})

defineEmits(['update:modelValue'])
</script>

<style scoped>
.admin-filter-tabs {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

.admin-filter-tab {
  border: 1px solid var(--border-muted);
  background: #fff;
  color: var(--text-secondary);
  border-radius: var(--radius-pill);
  padding: 9px 16px;
  font-size: 14px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.admin-filter-tab.active {
  background: var(--brand-primary-soft);
  color: var(--brand-primary);
  border-color: var(--brand-primary-border);
}
</style>
