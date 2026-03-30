<template>
  <div class="artwork-media-shell" :class="{ 'show-placeholder': !loaded }" :style="shellStyle">
    <div v-if="showPlaceholder && !loaded" class="artwork-media-placeholder" aria-hidden="true"></div>
    <slot name="badge">
      <VideoBadge
        v-if="showVideoBadge && isVideo"
        class="artwork-media-badge"
        :size="badgeSize"
        :tone="badgeTone"
      />
    </slot>
    <img
      v-if="!renderAsVideo"
      :src="currentSrc"
      :alt="alt"
      class="artwork-media"
      :class="{ 'is-visible': loaded }"
      :loading="imgLoading"
      decoding="async"
      @load="handleLoaded"
      @error="handleImageError"
    />
    <video
      v-else
      :src="currentSrc"
      :poster="posterSrc || undefined"
      class="artwork-media"
      :class="{ 'is-visible': loaded }"
      :controls="videoControls"
      muted
      playsinline
      :preload="videoPreload"
      @loadedmetadata="handleLoaded"
      @loadeddata="handleLoaded"
      @canplay="handleLoaded"
      @error="handleVideoError"
    />
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import VideoBadge from '@/components/VideoBadge.vue'
import { resolveArtworkPlaceholderUrl } from '@/utils/artworkMedia'

const props = defineProps({
  src: { type: String, required: true },
  mediaType: { type: Number, default: 0 },
  aspectRatio: { type: Number, default: 0.8 },
  alt: { type: String, default: 'cover' },
  showPlaceholder: { type: Boolean, default: true },
  showVideoBadge: { type: Boolean, default: true },
  badgeSize: { type: String, default: 'md' },
  badgeTone: { type: String, default: 'glass' },
  imgLoading: { type: String, default: 'lazy' },
  videoPreload: { type: String, default: 'metadata' },
  videoControls: { type: Boolean, default: false },
  renderVideo: { type: Boolean, default: false },
  posterSrc: { type: String, default: '' }
})

const loaded = ref(false)
const currentSrc = ref(props.src)
const fallbackApplied = ref(false)
const isVideo = computed(() => Number(props.mediaType) === 2)
const renderAsVideo = computed(() => isVideo.value && (props.videoControls || props.renderVideo) && !fallbackApplied.value)
const shellStyle = computed(() => ({
  aspectRatio: String(props.aspectRatio || 0.8)
}))

/**
 * 作用：处理handleLoaded相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function handleLoaded() {
  loaded.value = true
}

/**
 * 作用：处理handleImageError相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function handleImageError() {
  if (fallbackApplied.value) {
    handleLoaded()
    return
  }
  fallbackApplied.value = true
  currentSrc.value = resolveArtworkPlaceholderUrl()
}

/**
 * 作用：处理handleVideoError相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function handleVideoError() {
  if (fallbackApplied.value) {
    handleLoaded()
    return
  }
  fallbackApplied.value = true
  currentSrc.value = resolveArtworkPlaceholderUrl()
  loaded.value = true
}

watch(
  () => [props.src, props.mediaType],
  () => {
    loaded.value = false
    fallbackApplied.value = false
    currentSrc.value = props.src
  },
  { immediate: true }
)
</script>

<style scoped>
.artwork-media-shell {
  position: relative;
  width: 100%;
  overflow: hidden;
  background: var(--surface-muted);
}

.artwork-media {
  position: absolute;
  inset: 0;
  width: 100%;
  height: 100%;
  object-fit: cover;
  display: block;
  opacity: 0;
  transition: opacity 0.2s ease;
}

.artwork-media.is-visible {
  opacity: 1;
}

.artwork-media-placeholder {
  position: absolute;
  inset: 0;
  background:
    linear-gradient(110deg, rgba(255, 255, 255, 0) 20%, rgba(255, 255, 255, 0.58) 38%, rgba(255, 255, 255, 0) 55%),
    linear-gradient(180deg, var(--surface-muted-2) 0%, var(--surface-muted-3) 100%);
  background-size: 200% 100%, 100% 100%;
  animation: artwork-media-shimmer 1.5s linear infinite;
}

.artwork-media-badge {
  position: absolute;
  top: 12px;
  right: 12px;
  z-index: 6;
}

@keyframes artwork-media-shimmer {
  0% {
    background-position: 200% 0, 0 0;
  }
  100% {
    background-position: -20% 0, 0 0;
  }
}
</style>
