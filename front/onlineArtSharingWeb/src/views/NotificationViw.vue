<template>
  <div class="notification-page">
    <ChatConversationList
      :notification-items="navItemsWithUnread"
    />
  </div>
</template>

<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { Bell, ChatDotRound, Star, User } from '@element-plus/icons-vue'
import api from '@/utils/api'
import ChatConversationList from '@/components/ChatConversationList.vue'

const unreadCounts = ref({
  comment: 0,
  likeAndFavorite: 0,
  follow: 0,
  system: 0
})
const latestNotifications = ref({
  comment: null,
  likeAndFavorite: null,
  follow: null,
  system: null
})
const navItems = [
  { key: 'comment', label: '评论', icon: ChatDotRound },
  { key: 'likeAndFavorite', label: '点赞收藏', icon: Star },
  { key: 'follow', label: '关注', icon: User },
  { key: 'system', label: '系统通知', icon: Bell }
]
const pollIntervalMs = 10000
let notificationPollTimer = null
let isPageVisible = true

const navItemsWithUnread = computed(() => {
  return navItems.map(item => ({
    ...item,
    unread: unreadCounts.value[item.key] || 0,
    latest: latestNotifications.value[item.key]
  }))
})

/**
 * 作用：加载unreadcounts。
 * 输入：无。
 * 输出：对应处理结果。
 */
async function loadUnreadCounts() {
  try {
    const res = await api.get('/notifications/overview')
    const overview = res.data.data || {}

    unreadCounts.value = {
      comment: Number(overview.commentUnreadCount) || 0,
      likeAndFavorite: Number(overview.likeAndFavoriteUnreadCount) || 0,
      follow: Number(overview.followUnreadCount) || 0,
      system: Number(overview.systemUnreadCount) || 0
    }
    latestNotifications.value = {
      comment: overview.latestCommentNotification || null,
      likeAndFavorite: overview.latestLikeAndFavoriteNotification || null,
      follow: overview.latestFollowNotification || null,
      system: overview.latestSystemNotification || null
    }
  } catch (err) {
    console.error('获取通知未读数量失败', err)
    unreadCounts.value = {
      comment: 0,
      likeAndFavorite: 0,
      follow: 0,
      system: 0
    }
    latestNotifications.value = {
      comment: null,
      likeAndFavorite: null,
      follow: null,
      system: null
    }
  }
}

onMounted(() => {
  loadUnreadCounts()
  notificationPollTimer = window.setInterval(() => {
    if (!isPageVisible) return
    loadUnreadCounts()
  }, pollIntervalMs)
  window.addEventListener('notification-status-changed', loadUnreadCounts)
  document.addEventListener('visibilitychange', handleVisibilityChange)
})

onBeforeUnmount(() => {
  if (notificationPollTimer) {
    window.clearInterval(notificationPollTimer)
    notificationPollTimer = null
  }
  window.removeEventListener('notification-status-changed', loadUnreadCounts)
  document.removeEventListener('visibilitychange', handleVisibilityChange)
})

/**
 * 作用：处理handleVisibilityChange相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function handleVisibilityChange() {
  isPageVisible = document.visibilityState === 'visible'
  if (isPageVisible) {
    loadUnreadCounts()
  }
}
</script>

<style scoped>
.notification-page {
  padding-top: 8px;
  height: 100%;
  min-height: 0;
}
</style>
