<template>
  <div
    class="admin-moderation-card"
    :class="{ 'is-focused': focused }"
    :data-artwork-id="artworkIdAttr"
    :data-report-id="reportIdAttr"
  >
    <div class="admin-moderation-preview">
      <slot name="preview" />
    </div>

    <div class="admin-moderation-body">
      <slot />

      <div v-if="$slots.actions" class="admin-moderation-actions" @click.stop>
        <slot name="actions" />
      </div>
    </div>
  </div>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  focused: { type: Boolean, default: false },
  focusId: { type: [String, Number], default: null },
  focusType: { type: String, default: '' }
})

const artworkIdAttr = computed(() => (props.focusType === 'artwork' ? props.focusId : null))
const reportIdAttr = computed(() => (props.focusType === 'report' ? props.focusId : null))
</script>

<style scoped>
.admin-moderation-card {
  display: grid;
  grid-template-columns: 172px minmax(0, 1fr);
  gap: 18px;
  padding: 16px;
  border-radius: var(--radius-lg);
  background: var(--surface-card);
  border: 1px solid var(--border-soft);
  box-shadow: var(--shadow-soft);
  transition: box-shadow 0.2s ease, border-color 0.2s ease, transform 0.2s ease;
}

.admin-moderation-card.is-focused {
  border-color: #9fc2ff;
  box-shadow: var(--shadow-focus);
}

.admin-moderation-preview {
  min-width: 0;
}

.admin-moderation-body {
  min-width: 0;
  display: flex;
  flex-direction: column;
  gap: 14px;
}

.admin-moderation-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
}

@media (max-width: 780px) {
  .admin-moderation-card {
    grid-template-columns: 1fr;
  }
}
</style>
