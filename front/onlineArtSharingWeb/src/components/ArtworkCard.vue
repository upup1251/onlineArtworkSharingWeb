<template>
  <el-card class="artwork-card" shadow="never" @click="handleClick">
    <ArtworkMedia
      :src="coverUrl"
      :media-type="mediaType"
      :aspect-ratio="coverAspectRatio"
      class="cover-shell"
    />

    <!-- 作品标题 -->
    <div class="title-row">
      <h3 class="title">{{ title }}</h3>
      <span v-if="showAuditStatus" class="status-pill" :class="statusClass">{{ statusText }}</span>
    </div>

    <div v-if="showAuditStatus && rejectReason" class="reject-reason">
      {{ rejectReasonLabel }}：{{ rejectReason }}
    </div>

    <div v-if="showRecommendReason && recommendReason" class="recommend-reason">
      {{ recommendReason }}
    </div>

    <!-- 作者信息 + 点赞 -->
    <div class="info-row">
      <div class="author-info">
        <img :src="authorAvatar" class="author-avatar" @error="applyDefaultAvatar" />
        <div class="author-text">
          <span class="author-name">{{ authorName }}</span>
          <span class="author-date">{{ formatDate(createTime) }}</span>
        </div>
      </div>

      <el-button type="text" class="action-btn" @click.stop="toggleLike">
        <el-icon :class="{ liked: liked }">
          <HeartFilled v-if="liked" style="color:red;" />
          <HeartNoFill v-else />
        </el-icon>
        <span> {{ likeCount }}</span>
      </el-button>
    </div>
  </el-card>
</template>

<script setup>
import { computed, defineProps, defineEmits } from 'vue'
import HeartFilled from '@/icons/heartFilled.vue'
import HeartNoFill from '@/icons/heartNoFill.vue'
import { applyDefaultAvatar } from '@/utils/avatar'
import { formatRelativeDateTime as formatDate } from '@/utils/date'
import { getArtworkOwnerStatusMeta } from '@/utils/artworkStatus'
import ArtworkMedia from '@/components/ArtworkMedia.vue'

const props = defineProps({
  id: { type: Number, required: true },
  title: { type: String, required: true },
  coverUrl: { type: String, required: true },
  coverAspectRatio: { type: Number, default: 0.8 },
  mediaType: { type: Number, default: 0 },
  authorName: { type: String, required: true },
  authorAvatar: { type: String, required: true },
  liked: { type: Boolean, default: false },
  likeCount: { type: Number, default: 0 },
  createTime: { type: String, default: '' },
  status: { type: [Number, String, Object], default: null },
  reportRemoved: { type: Boolean, default: false },
  rejectReason: { type: String, default: '' },
  showAuditStatus: { type: Boolean, default: false },
  recommendReason: { type: String, default: '' },
  showRecommendReason: { type: Boolean, default: false }
})

const emit = defineEmits(['click', 'toggleLike'])

const statusMeta = computed(() => getArtworkOwnerStatusMeta({
  status: props.status,
  reportRemoved: props.reportRemoved,
  reason: props.rejectReason
}))

const statusText = computed(() => statusMeta.value.text)
const rejectReasonLabel = computed(() => statusMeta.value.reasonLabel)
const statusClass = computed(() => statusMeta.value.className)

/**
 * 作用：处理handleClick相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function handleClick() {
  emit('click', props.id)
}

/**
 * 作用：处理toggleLike相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function toggleLike() {
  emit('toggleLike', props.id)
}
</script>

<style scoped>
.artwork-card {
  width: 100%;
  max-width: 100%;
  box-sizing: border-box;
  position: relative;
  cursor: pointer;
  transition: 0.3s;
  display: flex;
  flex-direction: column;
  gap: 6px;
  border: none !important;
}

.artwork-card:hover {
  transform: translateY(-3px);
  /* 轻微浮起感 */
}

.cover-shell {
  border-radius: var(--radius-sm);
  margin-bottom: 10px;
}

.title-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 8px;
}

.title {
  font-size: 16px;
  font-weight: 600;
  color: #333;
  line-height: 1.4;
  margin: 0;
}

.status-pill {
  flex-shrink: 0;
  padding: 4px 10px;
  border-radius: var(--radius-pill);
  font-size: 12px;
  font-weight: 600;
}

.status-pill.is-draft {
  background: #eef2f7;
  color: #7d8798;
}

.status-pill.is-pending {
  background: var(--brand-primary-soft);
  color: var(--brand-primary);
}

.status-pill.is-approved {
  background: #edf9f0;
  color: #2f9d5b;
}

.status-pill.is-rejected {
  background: #fff1f1;
  color: #e25555;
}

.reject-reason {
  margin-top: -2px;
  font-size: 12px;
  line-height: 1.6;
  color: #a06a6a;
}

.recommend-reason {
  margin-top: -2px;
  font-size: 12px;
  line-height: 1.6;
  color: #4d6b8a;
}

.info-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-top: 2px;
  padding-bottom: 2px;
}

/* 作者信息 */
.author-info {
  display: flex;
  align-items: center;
  gap: 6px;
}

.author-avatar {
  width: 28px;
  height: 28px;
  border-radius: 50%;
  object-fit: cover;
}
.author-text {
  display: flex;
  flex-direction: column;
  justify-content: center;
  line-height: 1.2;
}

.author-name {
  font-size: 14px;
  font-weight: 600;
  color: #333;
}

.author-date {
  font-size: 12px;
  color: #999;
}

/* 点赞 */
.like-info {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 14px;
  color: #ff4d4f;
}
.action-btn {
  display: flex;
  align-items: center;
  gap: 4px;
  font-size: 14px;
  color: #666;
}

.action-btn:hover {
  color: #ff4d4f;
}

</style>
