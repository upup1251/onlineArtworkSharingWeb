<template>
  <div class="content-target-card" :class="{ clickable }" @click="$emit('click')">
    <div class="content-target-cover-shell">
      <ArtworkMedia
        class="content-target-cover"
        :src="coverSrc"
        :media-type="mediaType"
        :aspect-ratio="aspectRatio"
        :badge-size="badgeSize"
        :badge-tone="badgeTone"
      />
    </div>
    <div v-if="title" class="content-target-title">
      {{ title }}
    </div>
  </div>
</template>

<script setup>
import ArtworkMedia from '@/components/ArtworkMedia.vue'

defineProps({
  coverSrc: { type: String, required: true },
  mediaType: { type: Number, default: 0 },
  aspectRatio: { type: Number, default: 1 },
  title: { type: String, default: '' },
  clickable: { type: Boolean, default: false },
  badgeSize: { type: String, default: 'sm' },
  badgeTone: { type: String, default: 'glass' }
})

defineEmits(['click'])
</script>

<style scoped>
.content-target-card {
  display: flex;
  flex-direction: column;
  align-items: center;
}

.content-target-card.clickable {
  cursor: pointer;
}

.content-target-cover-shell {
  width: 60px;
}

.content-target-cover {
  width: 60px;
  border-radius: var(--radius-xs);
}

.content-target-title {
  font-size: 12px;
  color: #606266;
  margin-top: 4px;
  text-align: center;
}

.content-target-card.clickable:hover .content-target-title {
  color: var(--brand-primary);
}
</style>
