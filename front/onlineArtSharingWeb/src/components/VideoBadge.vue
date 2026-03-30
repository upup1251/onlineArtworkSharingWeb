<template>
  <div class="video-badge" :class="[`size-${size}`, `tone-${tone}`]" aria-label="视频作品">
    <span class="video-triangle"></span>
  </div>
</template>

<script setup>
defineProps({
  size: { type: String, default: 'md' },
  tone: { type: String, default: 'glass' }
})
</script>

<style scoped>
.video-badge {
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
}

.tone-glass {
  background:
    linear-gradient(180deg, rgba(255, 255, 255, 0.34) 0%, rgba(255, 255, 255, 0.16) 100%);
  backdrop-filter: blur(18px) saturate(180%);
  -webkit-backdrop-filter: blur(18px) saturate(180%);
  border: 1px solid rgba(255, 255, 255, 0.42);
  box-shadow:
    0 12px 28px rgba(15, 23, 32, 0.2),
    0 2px 6px rgba(15, 23, 32, 0.08),
    inset 0 1px 0 rgba(255, 255, 255, 0.42),
    inset 0 -1px 0 rgba(255, 255, 255, 0.08);
}

.tone-soft {
  background: rgba(238, 241, 244, 0.9);
  border: 1px solid rgba(205, 211, 218, 0.9);
  box-shadow: 0 8px 20px rgba(15, 23, 32, 0.12);
}

.size-sm {
  width: 20px;
  height: 20px;
}

.size-md {
  width: 30px;
  height: 30px;
}

.size-lg {
  width: 34px;
  height: 34px;
}

.video-triangle {
  width: 0;
  height: 0;
  border-top: 5px solid transparent;
  border-bottom: 5px solid transparent;
  border-left: 9px solid rgba(255, 255, 255, 0.99);
  margin-left: 3px;
  filter:
    drop-shadow(0 1px 2px rgba(0, 0, 0, 0.2))
    drop-shadow(0 0 4px rgba(255, 255, 255, 0.16));
}

.size-sm .video-triangle {
  border-top-width: 3px;
  border-bottom-width: 3px;
  border-left-width: 6px;
  margin-left: 2px;
}

.tone-soft .video-triangle {
  border-left-color: rgba(84, 91, 102, 0.95);
  filter: none;
}
</style>
