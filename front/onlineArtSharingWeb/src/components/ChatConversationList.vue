<template>
  <div class="chat-layout">
    <div class="conversation-panel">
      <div class="chat-header">
        <div class="chat-title">聊天</div>
        <div class="chat-subtitle">最近联系人与未读消息</div>
      </div>

      <div v-if="notificationItems.length > 0" class="pinned-items">
        <button
          v-for="item in notificationItems"
          :key="item.key"
          type="button"
          class="chat-item pinned"
          :class="{ active: selectedNotificationKey === item.key }"
          @click="selectNotification(item)"
        >
          <div class="pinned-avatar">
            <el-icon class="pinned-icon">
              <component :is="item.icon" />
            </el-icon>
          </div>

          <div class="chat-main">
            <div class="chat-name">{{ item.label }}</div>
            <div class="chat-message">{{ getNotificationPreview(item) }}</div>
          </div>

          <div class="chat-meta">
            <div class="chat-time">{{ getNotificationTime(item) }}</div>
            <div v-if="item.unread > 0" class="chat-unread">{{ item.unread }}</div>
          </div>
        </button>
      </div>

      <EmptyState v-if="loadingConversations" class="chat-state" text="加载中..." />
      <EmptyState v-else-if="conversations.length === 0" class="chat-state empty" text="还没有聊天记录" />

      <div v-else ref="conversationScrollRef" class="chat-items">
        <button
          v-for="item in conversations"
          :key="item.id"
          type="button"
          class="chat-item"
          :class="{ active: selectedConversation?.id === item.id }"
          @click="selectConversation(item)"
        >
          <img
            :src="item.otherUserAvatar"
            :alt="item.otherUserName"
            class="chat-avatar clickable"
          />

          <div class="chat-main">
            <div
              class="chat-name clickable"
            >
              {{ item.otherUserName }}
            </div>
            <div class="chat-message">{{ item.lastMessage || '暂无消息' }}</div>
          </div>

          <div class="chat-meta">
            <div class="chat-time">{{ formatTime(item.lastMessageTime || item.createTime) }}</div>
            <div v-if="item.unreadCount > 0" class="chat-unread">{{ item.unreadCount }}</div>
          </div>
        </button>

        <div ref="conversationSentinelRef" class="chat-sentinel"></div>
      </div>
    </div>

    <div class="message-panel">
      <template v-if="selectedMode === 'notification' && selectedNotificationKey">
        <div class="message-header">
          <div class="message-header-main">
            <div class="message-header-name">{{ selectedNotificationLabel }}</div>
            <div class="message-header-subtitle">通知列表</div>
          </div>
        </div>

        <div class="notification-panel-body">
          <NotificationList
            :type="selectedNotificationKey"
            :key="selectedNotificationKey"
          />
        </div>
      </template>

      <template v-else-if="selectedConversation">
        <div class="message-header">
          <img
            :src="selectedConversation.otherUserAvatar"
            :alt="selectedConversation.otherUserName"
            class="message-header-avatar clickable"
            @click="goUserProfile(selectedConversation.otherUserId)"
          />
          <div class="message-header-main">
            <div
              class="message-header-name clickable"
              @click="goUserProfile(selectedConversation.otherUserId)"
            >
              {{ selectedConversation.otherUserName }}
            </div>
            <div class="message-header-subtitle">私信会话</div>
          </div>
        </div>

        <EmptyState v-if="loadingMessages" class="message-state" text="正在加载消息..." />
        <div v-else ref="messageScrollRef" class="message-list" @scroll.passive="handleMessageScroll">
          <div
            v-for="message in messages"
            :key="message.id"
            class="message-row"
            :class="{ mine: message.senderId === currentUserId }"
          >
            <div class="message-bubble">
              <span
                v-if="message.receiverId === currentUserId && !message.isRead"
                class="message-unread-dot"
              ></span>
              <template v-if="parseSupportForwardMessage(message.content)">
                <SupportForwardCard
                  :title="parseSupportForwardMessage(message.content).title || '通知内容'"
                  :content="parseSupportForwardMessage(message.content).content || ''"
                  :action-text="canOpenSupportForwardMessage(parseSupportForwardMessage(message.content)) ? getSupportForwardButtonText(parseSupportForwardMessage(message.content)) : ''"
                  @action="openSupportForwardMessage(parseSupportForwardMessage(message.content))"
                />
              </template>
              <div v-else class="message-content">{{ message.content }}</div>
              <div class="message-time">{{ formatTime(message.sendTime, true) }}</div>
            </div>
          </div>
          <div v-if="loadingOlderMessages" class="message-history-tip">正在加载更早消息...</div>
        </div>

        <div class="message-composer">
          <div class="composer-shell">
            <el-input
              v-model="draft"
              type="textarea"
              resize="none"
              :rows="3"
              maxlength="500"
              show-word-limit
              placeholder="输入消息..."
              @keydown.enter.exact.prevent="sendCurrentMessage"
            />
          </div>
          <div class="message-actions">
            <el-button
              type="primary"
              round
              :loading="sending"
              :disabled="!draft.trim()"
              @click="sendCurrentMessage"
            >
              发送
            </el-button>
          </div>
        </div>
      </template>

      <EmptyState v-else class="message-empty" text="选择一个会话开始查看消息" />
    </div>
  </div>
</template>

<script setup>
import { computed, nextTick, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { useRoute, useRouter } from 'vue-router'
import api from '@/utils/api'
import { resolveAvatarUrl } from '@/utils/avatar'
import { formatRelativeDateTime, formatTimeOnly } from '@/utils/date'
import { getCachedUserSummary, primeUserSummaries } from '@/utils/viewDataCache'
import NotificationList from '@/components/NotificationList.vue'
import { useInfiniteScroll } from '@/composables/useInfiniteScroll'
import SupportForwardCard from '@/components/SupportForwardCard.vue'
import EmptyState from '@/components/EmptyState.vue'

const props = defineProps({
  notificationItems: {
    type: Array,
    default: () => []
  }
})
const router = useRouter()
const route = useRoute()

const currentUserId = Number(localStorage.getItem('userId')) || 0
const loadingConversations = ref(false)
const loadingMoreConversations = ref(false)
const loadingMessages = ref(false)
const loadingOlderMessages = ref(false)
const sending = ref(false)
const conversations = ref([])
const conversationScrollRef = ref(null)
const conversationLoadedUntilPage = ref(1)
const conversationPageSize = ref(30)
const conversationTotal = ref(0)
const selectedConversation = ref(null)
const selectedMode = ref('')
const selectedNotificationKey = ref('')
const messages = ref([])
const messageScrollRef = ref(null)
const messageLoadedPage = ref(1)
const messageTotalPages = ref(0)
const messagePageSize = ref(20)
const draft = ref('')
const readDelayMs = 400
const conversationPollMs = 8000
const messagePollMs = 4000
const supportForwardPrefix = '__SUPPORT_FORWARD__'
const selectedConversationStorageKey = 'chat:selectedConversationId'
let conversationPollTimer = null
let messagePollTimer = null
let isPageVisible = true
const hasMoreConversations = computed(() => conversations.value.length < conversationTotal.value)
const selectedNotificationLabel = computed(() => {
  return props.notificationItems.find(item => item.key === selectedNotificationKey.value)?.label || '通知'
})
const { sentinelRef: conversationSentinelRef } = useInfiniteScroll(() => {
  if (hasMoreConversations.value) {
    fetchConversations(selectedConversation.value?.id || null, { append: true, silent: true })
  }
}, {
  getRoot: () => conversationScrollRef.value,
  threshold: 900
})

/**
 * 作用：处理readSelectedConversationId相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function readSelectedConversationId() {
  const raw = Number(sessionStorage.getItem(selectedConversationStorageKey))
  return Number.isFinite(raw) && raw > 0 ? raw : null
}

/**
 * 作用：保存selected会话ID。
 * 输入：conversationId（会话ID）。
 * 输出：无返回值或对应处理结果。
 */
function saveSelectedConversationId(conversationId) {
  if (!conversationId) return
  sessionStorage.setItem(selectedConversationStorageKey, String(conversationId))
}

/**
 * 作用：清空selected会话ID。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function clearSelectedConversationId() {
  sessionStorage.removeItem(selectedConversationStorageKey)
}

/**
 * 作用：获取消息分页。
 * 输入：conversationId（会话ID）；page（页码）。
 * 输出：对应处理结果。
 */
async function fetchMessagePage(conversationId, page) {
  const res = await api.get(`/conversations/messages/${conversationId}`, {
    params: { page, pageSize: messagePageSize.value, latestFirst: true }
  })
  const pageData = res.data.data || {}
  return {
    pageData,
    list: Array.isArray(pageData.records) ? [...pageData.records].reverse() : []
  }
}

/**
 * 作用：获取conversations。
 * 输入：selectConversationId；options。
 * 输出：对应处理结果。
 */
async function fetchConversations(selectConversationId = null, options = {}) {
  const { silent = false, append = false } = options
  if ((append && loadingMoreConversations.value) || (!append && !silent && loadingConversations.value)) {
    return
  }
  if (append && !hasMoreConversations.value) return

  const targetPage = append ? conversationLoadedUntilPage.value + 1 : 1

  if (append) {
    loadingMoreConversations.value = true
  } else if (!silent) {
    loadingConversations.value = true
  }

  try {
    const res = await api.get('/conversations', {
      params: { page: targetPage, pageSize: conversationPageSize.value }
    })
    const rawList = Array.isArray(res.data.data?.records) ? res.data.data.records : []
    const pageData = res.data.data || {}
    const otherUserIds = rawList.map(item => (item.user1Id === currentUserId ? item.user2Id : item.user1Id))
    await primeUserSummaries(api, otherUserIds)

    const enrichedList = await Promise.all(rawList.map(async item => {
      const otherUserId = item.user1Id === currentUserId ? item.user2Id : item.user1Id
      const unreadCount = item.user1Id === currentUserId ? (item.user1Unread || 0) : (item.user2Unread || 0)

      try {
        const userRes = await getCachedUserSummary(api, otherUserId)
        return {
          ...item,
          otherUserId,
          otherUserName: userRes?.username || '未知用户',
          otherUserAvatar: resolveAvatarUrl(userRes?.avatar),
          unreadCount
        }
      } catch {
        return {
          ...item,
          otherUserId,
          otherUserName: '未知用户',
          otherUserAvatar: resolveAvatarUrl(''),
          unreadCount
        }
      }
    }))

    const sortedIncoming = enrichedList.sort((a, b) => {
      const timeA = new Date(a.lastMessageTime || a.createTime || 0).getTime()
      const timeB = new Date(b.lastMessageTime || b.createTime || 0).getTime()
      return timeB - timeA
    })

    conversationTotal.value = Number(pageData.total) || 0
    if (append) {
      conversationLoadedUntilPage.value = Number(pageData.page) || targetPage
    } else {
      conversationLoadedUntilPage.value = Math.max(
        conversationLoadedUntilPage.value,
        Number(pageData.page) || targetPage
      )
    }
    conversationPageSize.value = Number(pageData.pageSize) || conversationPageSize.value

    if (append) {
      const existingIds = new Set(conversations.value.map(item => item.id))
      conversations.value = [...conversations.value, ...sortedIncoming.filter(item => !existingIds.has(item.id))]
    } else if (silent && conversations.value.length > 0) {
      const merged = new Map(conversations.value.map(item => [item.id, item]))
      sortedIncoming.forEach(item => {
        merged.set(item.id, {
          ...(merged.get(item.id) || {}),
          ...item
        })
      })
      conversations.value = Array.from(merged.values()).sort((a, b) => {
        const timeA = new Date(a.lastMessageTime || a.createTime || 0).getTime()
        const timeB = new Date(b.lastMessageTime || b.createTime || 0).getTime()
        return timeB - timeA
      })
    } else {
      conversations.value = sortedIncoming
    }

    const targetId = selectConversationId ?? selectedConversation.value?.id
    const matched = conversations.value.find(item => item.id === targetId)
    selectedConversation.value = matched || null

    if (matched && selectedMode.value === 'conversation') {
      selectedMode.value = 'conversation'
    } else if (!matched && selectedMode.value === 'conversation') {
      messages.value = []
    }

    window.dispatchEvent(new CustomEvent('chat-status-changed'))
  } catch (err) {
    console.error('获取聊天列表失败', err)
    if (!append && !silent) {
      conversations.value = []
      selectedConversation.value = null
      messages.value = []
    }
  } finally {
    if (append) {
      loadingMoreConversations.value = false
    } else if (!silent) {
      loadingConversations.value = false
    }
  }
}

/**
 * 作用：处理selectConversation相关逻辑。
 * 输入：item（当前项）。
 * 输出：无返回值或对应处理结果。
 */
async function selectConversation(item) {
  selectedMode.value = 'conversation'
  selectedNotificationKey.value = ''
  selectedConversation.value = item
  saveSelectedConversationId(item.id)
  await loadMessages(item)
  restartMessagePolling()
}

/**
 * 作用：处理selectNotification相关逻辑。
 * 输入：item（当前项）。
 * 输出：无返回值或对应处理结果。
 */
function selectNotification(item) {
  selectedMode.value = 'notification'
  selectedNotificationKey.value = item.key
  selectedConversation.value = null
  messages.value = []
  clearSelectedConversationId()
  stopMessagePolling()
}

/**
 * 作用：跳转用户profile。
 * 输入：userId（用户ID）。
 * 输出：无返回值或对应处理结果。
 */
function goUserProfile(userId) {
  if (!userId) return
  router.push(`/profile/${userId}`)
}

/**
 * 作用：获取通知预览。
 * 输入：item（当前项）。
 * 输出：对应处理结果。
 */
function getNotificationPreview(item) {
  const latest = item.latest
  if (!latest) return '还没有通知'

  const sender = latest.senderName || '有人'
  const title = latest.targetTitle ? `《${latest.targetTitle}》` : ''
  const relatedComment = latest.relatedCommentContent ? `：${latest.relatedCommentContent}` : ''

  if (item.key === 'comment') {
    if (latest.targetType === 2) {
      return `${sender} 回复了你的评论${relatedComment}`
    }
    return `${sender} 评论了你的作品 ${title}`.trim()
  }

  if (item.key === 'likeAndFavorite') {
    if (latest.actionType === 2) {
      return `${sender} 收藏了你的作品 ${title}`.trim()
    }
    if (latest.targetType === 2) {
      return `${sender} 点赞了你的评论${relatedComment}`
    }
    return `${sender} 点赞了你的作品 ${title}`.trim()
  }

  if (item.key === 'follow') {
    if (latest.targetType === 1) {
      return `${sender} 发布了新作品 ${title}`.trim()
    }
    return `${sender} 关注了你`
  }

  if (item.key === 'system') {
    return latest.content || '你有一条新的系统通知'
  }

  return latest.content || title || '点击查看这类通知'
}

/**
 * 作用：获取通知time。
 * 输入：item（当前项）。
 * 输出：对应处理结果。
 */
function getNotificationTime(item) {
  return formatTime(item.latest?.createTime || '', false)
}

/**
 * 作用：加载消息。
 * 输入：conversation。
 * 输出：对应处理结果。
 */
async function loadMessages(conversation) {
  if (!conversation) return

  const shouldShowLoading = messages.value.length === 0 || selectedConversation.value?.id !== conversation.id
  if (shouldShowLoading) {
    loadingMessages.value = true
  }
  const conversationId = conversation.id

  try {
    const { pageData, list } = await fetchMessagePage(conversation.id, 1)
    const totalPages = Number(pageData.totalPages) || 0
    messages.value = [...list]
    messageLoadedPage.value = Number(pageData.page) || 1
    messageTotalPages.value = totalPages
  } catch (err) {
    console.error('获取消息失败', err)
    messages.value = []
    messageLoadedPage.value = 1
    messageTotalPages.value = 0
  } finally {
    loadingMessages.value = false
    await nextTick()
    scrollMessagesToBottom()
    window.setTimeout(() => {
      if (selectedConversation.value?.id !== conversationId) return
      markMessagesAsRead(listMessagesSnapshot())
    }, readDelayMs)
  }
}

/**
 * 作用：刷新最新消息。
 * 输入：conversation。
 * 输出：无返回值或对应处理结果。
 */
async function refreshLatestMessages(conversation) {
  if (!conversation) return

  const container = messageScrollRef.value
  const wasNearBottom = container
    ? container.scrollHeight - container.scrollTop - container.clientHeight <= 160
    : true
  const previousScrollHeight = container?.scrollHeight ?? 0
  const previousScrollTop = container?.scrollTop ?? 0

  try {
    const res = await api.get(`/conversations/messages/${conversation.id}`, {
      params: { page: 1, pageSize: messagePageSize.value, latestFirst: true }
    })
    const pageData = res.data.data || {}
    const latestList = Array.isArray(pageData.records) ? [...pageData.records].reverse() : []
    messageTotalPages.value = Number(pageData.totalPages) || messageTotalPages.value

    const merged = new Map(messages.value.map(item => [item.id, item]))
    latestList.forEach(item => {
      merged.set(item.id, item)
    })

    messages.value = Array.from(merged.values()).sort((a, b) => {
      const timeA = new Date(a.sendTime || 0).getTime()
      const timeB = new Date(b.sendTime || 0).getTime()
      if (timeA === timeB) return (a.id || 0) - (b.id || 0)
      return timeA - timeB
    })

    await nextTick()
    if (!container) return

    if (wasNearBottom) {
      scrollMessagesToBottom()
      return
    }

    const scrollDelta = container.scrollHeight - previousScrollHeight
    if (scrollDelta > 0) {
      container.scrollTop = previousScrollTop + scrollDelta
    }
  } catch (err) {
    console.error('刷新最新消息失败', err)
  }
}

/**
 * 作用：加载older消息。
 * 输入：无。
 * 输出：对应处理结果。
 */
async function loadOlderMessages() {
  if (!selectedConversation.value || loadingMessages.value || loadingOlderMessages.value) return
  if (messageLoadedPage.value >= messageTotalPages.value) return

  const container = messageScrollRef.value
  const previousScrollHeight = container?.scrollHeight ?? 0
  const previousScrollTop = container?.scrollTop ?? 0
  loadingOlderMessages.value = true

  try {
    const targetPage = messageLoadedPage.value + 1
    const res = await api.get(`/conversations/messages/${selectedConversation.value.id}`, {
      params: { page: targetPage, pageSize: messagePageSize.value, latestFirst: true }
    })
    const pageData = res.data.data || {}
    const list = Array.isArray(pageData.records) ? [...pageData.records].reverse() : []
    messageLoadedPage.value = Number(pageData.page) || targetPage
    messageTotalPages.value = Number(pageData.totalPages) || messageTotalPages.value
    messages.value = [...list, ...messages.value]

    await nextTick()
    if (container) {
      const scrollDelta = container.scrollHeight - previousScrollHeight
      container.scrollTop = previousScrollTop + scrollDelta
    }
  } catch (err) {
    console.error('获取更早消息失败', err)
  } finally {
    loadingOlderMessages.value = false
  }
}

/**
 * 作用：处理markMessagesAsRead相关逻辑。
 * 输入：list（列表数据）。
 * 输出：无返回值或对应处理结果。
 */
async function markMessagesAsRead(list) {
  if (!selectedConversation.value) return

  const unreadMessages = list.filter(
    item => item.receiverId === currentUserId && !item.isRead
  )

  if (unreadMessages.length === 0) return

  try {
    const selectedId = selectedConversation.value.id
    conversations.value = conversations.value.map(item => (
      item.id === selectedId
        ? clearConversationUnread(item)
        : item
    ))
    selectedConversation.value = clearConversationUnread(selectedConversation.value)
    window.dispatchEvent(new CustomEvent('chat-status-changed'))

    await Promise.all(unreadMessages.map(item => api.patch(`/conversations/messages/${item.id}`)))
    await fetchConversations(selectedConversation.value.id)
  } catch (err) {
    console.error('更新消息已读失败', err)
  }
}

/**
 * 作用：发送当前消息。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function sendCurrentMessage() {
  const content = draft.value.trim()
  if (!content || !selectedConversation.value) return

  sending.value = true

  try {
    await api.post('/conversations/messages', {
      conversationId: selectedConversation.value.id,
      content
    })
    draft.value = ''
    await fetchConversations(selectedConversation.value.id)
    await refreshLatestMessages(selectedConversation.value)
    await nextTick()
    scrollMessagesToBottom()
  } catch (err) {
    console.error('发送消息失败', err)
    ElMessage.error('发送消息失败')
  } finally {
    sending.value = false
  }
}

/**
 * 作用：滚动定位消息tobottom。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function scrollMessagesToBottom() {
  const container = messageScrollRef.value
  if (container) {
    container.scrollTop = container.scrollHeight
  }
}

/**
 * 作用：处理handleMessageScroll相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function handleMessageScroll() {
  const container = messageScrollRef.value
  if (!container || selectedMode.value !== 'conversation') return
  if (container.scrollTop <= 120) {
    loadOlderMessages()
  }
}

/**
 * 作用：处理listMessagesSnapshot相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function listMessagesSnapshot() {
  return messages.value.map(item => ({ ...item }))
}

/**
 * 作用：格式化time。
 * 输入：value；short。
 * 输出：对应处理结果。
 */
function formatTime(value, short = false) {
  return short ? formatTimeOnly(value) : formatRelativeDateTime(value, '')
}

/**
 * 作用：解析客服forward消息。
 * 输入：content。
 * 输出：无返回值或对应处理结果。
 */
function parseSupportForwardMessage(content) {
  if (typeof content !== 'string' || !content.startsWith(supportForwardPrefix)) return null
  try {
    return JSON.parse(content.slice(supportForwardPrefix.length))
  } catch {
    return null
  }
}

/**
 * 作用：处理canOpenSupportForwardMessage相关逻辑。
 * 输入：payload（消息载荷）。
 * 输出：布尔判断结果。
 */
function canOpenSupportForwardMessage(payload) {
  if (!payload) return false
  return Boolean(payload.reportId || payload.auditArtworkId || payload.artworkId || payload.userId)
}

/**
 * 作用：获取客服forwardbuttontext。
 * 输入：payload（消息载荷）。
 * 输出：对应处理结果。
 */
function getSupportForwardButtonText(payload) {
  if (!payload) return '查看关联内容'
  if (payload.auditArtworkId) return '查看审核处理'
  if (payload.reportId) return '查看举报处理'
  return '查看关联内容'
}

/**
 * 作用：打开客服forward消息。
 * 输入：payload（消息载荷）。
 * 输出：无返回值或对应处理结果。
 */
function openSupportForwardMessage(payload) {
  if (!payload) return

  if (payload.auditArtworkId) {
    router.push({
      path: '/audit',
      query: {
        status: String(Number(payload.auditStatus) || 3),
        focusArtworkId: String(payload.auditArtworkId)
      }
    })
    return
  }

  if (payload.reportId) {
    router.push({
      path: '/reports/manage',
      query: {
        status: String(Number(payload.reportStatus) || 1),
        reportId: String(payload.reportId)
      }
    })
    return
  }

  if (payload.commentId && payload.artworkId) {
    router.push({
      path: '/notifications',
      query: {
        artworkId: String(payload.artworkId),
        commentId: String(payload.commentId)
      }
    })
    return
  }

  if (payload.artworkId) {
    router.push({
      path: '/notifications',
      query: {
        artworkId: String(payload.artworkId)
      }
    })
    return
  }

  if (payload.userId) {
    router.push(`/profile/${payload.userId}`)
  }
}

onMounted(async () => {
  await fetchConversations()
  const savedConversationId = readSelectedConversationId()
  if (savedConversationId) {
    const savedConversation = conversations.value.find(item => item.id === savedConversationId)
    if (savedConversation) {
      await selectConversation(savedConversation)
    }
  }
  conversationPollTimer = window.setInterval(() => {
    if (!isPageVisible) return
    fetchConversations(selectedConversation.value?.id || null, { silent: true })
    if (selectedMode.value === 'conversation' && selectedConversation.value) {
      refreshLatestMessages(selectedConversation.value)
    }
  }, conversationPollMs)
  applyRouteConversationSelection()
  document.addEventListener('visibilitychange', handleVisibilityChange)
})

onBeforeUnmount(() => {
  if (conversationPollTimer) {
    window.clearInterval(conversationPollTimer)
    conversationPollTimer = null
  }
  stopMessagePolling()
  document.removeEventListener('visibilitychange', handleVisibilityChange)
})

watch(() => route.query.chatUserId, () => {
  applyRouteConversationSelection()
})

/**
 * 作用：清空会话unread。
 * 输入：item（当前项）。
 * 输出：无返回值或对应处理结果。
 */
function clearConversationUnread(item) {
  if (!item) return item

  return {
    ...item,
    unreadCount: 0,
    user1Unread: item.user1Id === currentUserId ? 0 : item.user1Unread,
    user2Unread: item.user2Id === currentUserId ? 0 : item.user2Unread
  }
}

/**
 * 作用：应用路由会话selection。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function applyRouteConversationSelection() {
  const chatUserId = Number(route.query.chatUserId) || null
  if (!chatUserId) return

  if (conversations.value.length === 0) {
    await fetchConversations(null, { silent: true })
  }

  const matched = conversations.value.find(item => item.otherUserId === chatUserId)
  if (!matched) {
    await fetchConversations(null, { silent: true })
  }
  const selected = conversations.value.find(item => item.otherUserId === chatUserId)
  if (!selected) return
  await selectConversation(selected)

  const nextQuery = { ...route.query }
  delete nextQuery.chatUserId
  router.replace({
    path: route.path,
    query: nextQuery
  })
}

/**
 * 作用：处理restartMessagePolling相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function restartMessagePolling() {
  stopMessagePolling()
  if (!selectedConversation.value) return

  messagePollTimer = window.setInterval(() => {
    if (!isPageVisible) return
    if (selectedMode.value !== 'conversation' || !selectedConversation.value) return
    refreshLatestMessages(selectedConversation.value)
  }, messagePollMs)
}

/**
 * 作用：处理stopMessagePolling相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function stopMessagePolling() {
  if (messagePollTimer) {
    window.clearInterval(messagePollTimer)
    messagePollTimer = null
  }
}

/**
 * 作用：处理handleVisibilityChange相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function handleVisibilityChange() {
  isPageVisible = document.visibilityState === 'visible'
  if (!isPageVisible) return
  fetchConversations(selectedConversation.value?.id || null, { silent: true })
  if (selectedMode.value === 'conversation' && selectedConversation.value) {
    refreshLatestMessages(selectedConversation.value)
  }
}
</script>

<style scoped>
.chat-layout {
  display: grid;
  grid-template-columns: 320px minmax(0, 1fr);
  gap: 18px;
  width: 100%;
  min-width: 0;
  height: min(620px, 100%);
  min-height: 0;
}

.conversation-panel,
.message-panel {
  border: 1px solid #eef1f4;
  border-radius: 22px;
  background: #fff;
  height: 100%;
  min-height: 0;
}

.conversation-panel {
  overflow: hidden;
  display: flex;
  flex-direction: column;
}

.pinned-items {
  display: flex;
  flex-direction: column;
  border-bottom: 1px solid #eef1f4;
  background: #fcfdff;
}

.chat-header {
  padding: 20px 18px 16px;
  border-bottom: 1px solid #eef1f4;
}

.chat-title {
  font-size: 18px;
  font-weight: 700;
  color: #1f2329;
}

.chat-subtitle {
  margin-top: 4px;
  font-size: 13px;
  color: #8b8f97;
}

.chat-items {
  display: flex;
  flex-direction: column;
  overflow: auto;
}

.chat-sentinel {
  width: 100%;
  height: 1px;
}

.chat-item {
  width: 100%;
  border: none;
  background: transparent;
  display: flex;
  align-items: center;
  gap: 14px;
  padding: 14px 18px;
  border-bottom: 1px solid #eef1f4;
  text-align: left;
  cursor: pointer;
  transition: background 0.2s ease;
}

.chat-item:hover {
  background: #f8fbff;
}

.chat-item.active {
  background: #f2f7ff;
}

.chat-item.pinned {
  background: transparent;
}

.chat-item.pinned:hover {
  background: #f8fbff;
}

.pinned-avatar {
  width: 48px;
  height: 48px;
  border-radius: 16px;
  border: 1px solid #e4ebf5;
  background: #f3f7ff;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.pinned-icon {
  font-size: 20px;
  color: #2f80ff;
}

.chat-avatar,
.message-header-avatar {
  width: 48px;
  height: 48px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
}

.chat-main {
  flex: 1;
  min-width: 0;
}

.chat-name {
  font-size: 15px;
  font-weight: 600;
  color: #1f2329;
}

.chat-message {
  margin-top: 6px;
  font-size: 13px;
  color: #8b8f97;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.chat-meta {
  min-width: 56px;
  display: flex;
  flex-direction: column;
  align-items: flex-end;
  gap: 8px;
}

.chat-time {
  font-size: 12px;
  color: #a0a5ad;
  white-space: nowrap;
}

.chat-unread {
  min-width: 20px;
  height: 20px;
  padding: 0 6px;
  border-radius: 999px;
  background: #f56c6c;
  color: #fff;
  font-size: 12px;
  font-weight: 600;
  line-height: 20px;
  text-align: center;
  box-sizing: border-box;
}

.message-panel {
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.message-header {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 18px 20px;
  border-bottom: 1px solid #eef1f4;
}

.message-header-name {
  font-size: 16px;
  font-weight: 700;
  color: #1f2329;
}

.clickable {
  cursor: pointer;
}

.clickable:hover {
  color: #2f80ff;
}

.message-header-subtitle {
  margin-top: 4px;
  font-size: 12px;
  color: #99a0aa;
}

.message-list {
  flex: 1;
  overflow: auto;
  padding: 18px 20px;
  background: linear-gradient(180deg, #fafbfd 0%, #ffffff 100%);
}

.notification-panel-body {
  flex: 1;
  overflow: auto;
  padding: 4px 0 0;
}

.message-row {
  display: flex;
  margin-bottom: 12px;
}

.message-row.mine {
  justify-content: flex-end;
}

.message-history-tip {
  display: flex;
  justify-content: center;
  padding: 6px 0 12px;
  color: #98a2b3;
  font-size: 12px;
}

.message-bubble {
  position: relative;
  max-width: min(72%, 460px);
  padding: 10px 12px;
  border-radius: 16px;
  background: #f3f5f7;
}

.message-row.mine .message-bubble {
  background: #2f80ff;
  color: #fff;
}

.message-content {
  font-size: 14px;
  line-height: 1.5;
  white-space: pre-wrap;
  word-break: break-word;
}

.message-row.mine :deep(.support-forward-action) {
  background: rgba(255, 255, 255, 0.22);
  color: #fff;
}

.message-unread-dot {
  position: absolute;
  top: 10px;
  left: -12px;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: #f56c6c;
}

.message-time {
  margin-top: 6px;
  font-size: 11px;
  opacity: 0.72;
  text-align: right;
}

.message-composer {
  flex-shrink: 0;
  padding: 16px 18px 18px;
  border-top: 1px solid #eef1f4;
  background: linear-gradient(180deg, #ffffff 0%, #fbfcfe 100%);
}

.composer-shell {
  border: 1px solid #e6ebf2;
  border-radius: 18px;
  background: #fff;
  padding: 10px 12px 4px;
  transition: border-color 0.2s ease, box-shadow 0.2s ease;
}

.composer-shell:focus-within {
  border-color: #b9d3ff;
  box-shadow: 0 0 0 4px rgba(47, 128, 255, 0.08);
}

.composer-shell :deep(.el-textarea__inner) {
  padding: 0;
  border: none;
  box-shadow: none;
  background: transparent;
  color: #1f2329;
  font-size: 14px;
  line-height: 1.6;
}

.composer-shell :deep(.el-input__count) {
  color: #a0a5ad;
  background: transparent;
  right: 0;
  bottom: -2px;
}

.message-actions {
  display: flex;
  justify-content: flex-end;
  margin-top: 12px;
}

.chat-state,
.message-empty,
.message-state {
  display: flex;
  align-items: center;
  justify-content: center;
  min-height: 180px;
  text-align: center;
  font-size: 14px;
  color: #8b8f97;
}

.chat-state.empty,
.message-empty {
  color: #a0a5ad;
}
</style>
