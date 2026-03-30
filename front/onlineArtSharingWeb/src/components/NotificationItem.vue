<template>
  <div class="notification-item">
    <span v-if="!data.isRead" class="unread-dot"></span>

    <!-- 左侧：头像 -->
    <div class="left clickable" @click="goUserProfile">
      <el-avatar :src="avatarUrl" :size="50" />
    </div>

    <!-- 中间：内容 -->
    <div class="middle">

      <!-- 第一行：用户名 -->
      <div class="row username clickable" @click="goUserProfile">
        {{ data.senderName }}
      </div>

      <!-- 第二行：行为 + 时间 -->
      <div class="row action" :class="{ clickable: hasContentAction }" @click="handleContentClick">
        {{ actionText }}
        <span class="time">{{ formatTime(data.createTime) }}</span>
      </div>

      <!-- 第三行：内容 -->
      <div class="row content" :class="{ clickable: hasContentAction }" @click="handleContentClick">
        {{ data.content }}
      </div>

      <!-- 第四行：被回复内容（可选） -->
      <div
        class="row reply"
        :class="{ clickable: hasContentAction }"
        v-if="data.relatedCommentContent"
        @click="handleContentClick"
      >
        {{ data.relatedCommentAuthorName }}：{{ data.relatedCommentContent }}
      </div>

      <div class="row support-actions">
        <SupportAppealButton
          v-if="canAppealToSupport"
          text="申诉"
          tone="danger"
          :loading="contactingSupport"
          @click.stop="contactSupport"
        />
      </div>

    </div>

    <!-- 右侧：作品 -->
    <div class="right clickable" v-if="data.targetType === 1 || data.targetType === 2" @click="goArtworkOnly">
      <ContentTargetCard
        :cover-src="coverSrc"
        :media-type="Number(data.targetArtworkType) === 2 ? 2 : 0"
        :aspect-ratio="1"
        :title="data.targetTitle"
        clickable
      />
    </div>

  </div>
</template>

<script setup>
import { useRoute, useRouter } from 'vue-router'
import { computed, onBeforeUnmount, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import api from '@/utils/api'
import { resolveAvatarUrl } from '@/utils/avatar'
import { resolveArtworkPlaceholderUrl, resolveArtworkResourceDisplayUrl } from '@/utils/artworkMedia'
import { canAppealFromNotification } from '@/utils/artworkStatus'
import { formatRelativeDateTime as formatTime } from '@/utils/date'
import SupportAppealButton from '@/components/SupportAppealButton.vue'
import ContentTargetCard from '@/components/ContentTargetCard.vue'

const props = defineProps({
  data: Object
})

const route = useRoute()
const router = useRouter()
const contactingSupport = ref(false)
const coverSrc = ref(resolveArtworkPlaceholderUrl())
let coverObjectUrl = null

// 👉 头像地址
const avatarUrl = computed(() => {
  return resolveAvatarUrl(props.data.senderAvatar)
})

// 👉 封面
const isVideoTarget = computed(() => Number(props.data.targetArtworkType) === 2)
const canAppealToSupport = computed(() => canAppealFromNotification(props.data))

// 👉 行为文字
const actionText = computed(() => {
  const { actionType, targetType } = props.data

  if (actionType === 1) {
    if (targetType === 1) return '点赞了你的作品'
    if (targetType === 2) return '点赞了你的评论'
  }

  if (actionType === 2) return '收藏了你的作品'

  if (actionType === 3) {
    if (targetType === 1) return '评论了你的作品'
    if (targetType === 2) return '回复了你的评论'
  }

  if (actionType === 4) {
    if (targetType === 1) return '发布了新作品'
    return '关注了你'
  }
  if (actionType === 5) return props.data.title || '系统通知'

  return ''
})

const hasContentAction = computed(() => {
  const { actionType, targetId, senderId } = props.data

  if (actionType === 4) return Boolean(targetId || senderId)
  if (actionType === 5) return Boolean(targetId)
  return Boolean(targetId)
})

// 👉 点击跳转
/**
 * 作用：处理handleContentClick相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function handleContentClick() {
  const { actionType, targetType } = props.data

  if (actionType === 4) {
    if (targetType === 1) {
      goArtworkOnly()
    } else {
      goUserProfile()
    }
    return
  }

  if (actionType === 5) {
    goArtworkOnly()
    return
  }

  if (actionType === 3) {
    goArtworkWithCommentFocus()
    return
  }

  if (actionType === 1 && targetType === 2) {
    goArtworkWithCommentFocus()
    return
  }

  goArtworkOnly()
}

/**
 * 作用：跳转作品with评论focus。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function goArtworkWithCommentFocus() {
  if (!props.data.targetId) return

  const nextQuery = {
    ...route.query,
    artworkId: String(props.data.targetId)
  }

  if (props.data.relatedCommentId) {
    nextQuery.commentId = String(props.data.relatedCommentId)
  } else if (props.data.relatedCommentAuthorId && props.data.relatedCommentContent) {
    nextQuery.commentSenderId = String(props.data.relatedCommentAuthorId)
    nextQuery.commentContent = props.data.relatedCommentContent
  } else if (props.data.senderId && props.data.content) {
    nextQuery.commentSenderId = String(props.data.senderId)
    nextQuery.commentContent = props.data.content
  }

  router.push({
    path: route.path,
    query: nextQuery
  })
}

/**
 * 作用：跳转作品only。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function goArtworkOnly() {
  if (!props.data.targetId) return

  const nextQuery = {
    ...route.query,
    artworkId: String(props.data.targetId)
  }

  if (props.data.actionType === 5 && /驳回|未通过审核/.test(`${props.data.title || ''}${props.data.content || ''}`)) {
    nextQuery.auditRejected = '1'
  } else {
    delete nextQuery.auditRejected
  }

  delete nextQuery.commentId
  delete nextQuery.commentSenderId
  delete nextQuery.commentContent

  router.push({
    path: route.path,
    query: nextQuery
  })
}

/**
 * 作用：跳转用户profile。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function goUserProfile() {
  if (props.data.senderId) {
    router.push(`/profile/${props.data.senderId}`)
  }
}

/**
 * 作用：处理contactSupport相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function contactSupport() {
  if (!canAppealToSupport.value) return
  if (!props.data.id || contactingSupport.value) return

  contactingSupport.value = true
  try {
    const res = await api.post(`/conversations/support/notifications/${props.data.id}`)
    const supportUserId = res.data.data?.supportUserId
    if (!supportUserId) {
      throw new Error('missing support user id')
    }
    ElMessage.success('已转发给客服')
    router.push({
      path: '/notifications',
      query: {
        chatUserId: String(supportUserId)
      }
    })
  } catch (err) {
    console.error('转发给客服失败', err)
    ElMessage.error(err?.response?.data?.message || err?.response?.data?.msg || '转发给客服失败')
  } finally {
    contactingSupport.value = false
  }
}

/**
 * 作用：处理cleanupCoverObjectUrl相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function cleanupCoverObjectUrl() {
  if (coverObjectUrl) {
    URL.revokeObjectURL(coverObjectUrl)
    coverObjectUrl = null
  }
}

/**
 * 作用：加载封面。
 * 输入：无。
 * 输出：对应处理结果。
 */
async function loadCover() {
  cleanupCoverObjectUrl()
  const resourceId = props.data?.targetCoverResourceId
  if (!resourceId || !(props.data?.targetType === 1 || props.data?.targetType === 2)) {
    coverSrc.value = resolveArtworkPlaceholderUrl()
    return
  }

  try {
    coverSrc.value = await resolveArtworkResourceDisplayUrl(api, {
      resourceId,
      mediaType: props.data?.targetArtworkType,
      status: props.data?.targetArtworkStatus,
      mode: 'thumb'
    })
    coverObjectUrl = coverSrc.value.startsWith('blob:') ? coverSrc.value : null
  } catch (err) {
    coverSrc.value = resolveArtworkPlaceholderUrl()
    console.error('加载通知封面失败', err)
  }
}

watch(
  () => [
    props.data?.targetCoverResourceId,
    props.data?.targetArtworkType,
    props.data?.targetArtworkStatus,
    props.data?.targetType
  ],
  () => {
    loadCover()
  },
  { immediate: true }
)

onBeforeUnmount(() => {
  cleanupCoverObjectUrl()
})
</script>

<style scoped>
.notification-item {
  position: relative;
  display: flex;
  padding: 12px;
  border-bottom: 1px solid #ebeef5;
  cursor: pointer;
  transition: background 0.2s;
}

.notification-item:hover {
  background: #f5f7fa;
}

.unread-dot {
  position: absolute;
  top: 16px;
  left: 2px;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #f56c6c;
}

/* 左 */
.left {
  margin-right: 12px;
}

/* 中 */
.middle {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 4px;
}

.row {
  font-size: 14px;
}

.support-actions {
  margin-top: 8px;
}

.username {
  font-weight: bold;
}

.clickable {
  cursor: pointer;
}

.username:hover,
.right:hover .title {
  color: #2f80ff;
}

.action {
  color: #606266;
}

.time {
  margin-left: 8px;
  font-size: 12px;
  color: #909399;
}

.content {
  color: #303133;
}

.reply {
  color: #909399;
  font-size: 13px;
  background: #f5f7fa;
  padding: 4px 8px;
  border-radius: 6px;
}

/* 右 */
.right {
  width: 80px;
  display: flex;
  flex-direction: column;
  align-items: center;
  margin-left: 10px;
}

</style>
