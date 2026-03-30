<template>
  <div class="comment-list">
    <template v-for="comment in structuredComments" :key="comment.commentId">
      <!-- 根评论 -->
      <CommentItem :comment="comment" :currentUserId="currentUserId"
        :artwork-author-id="artworkAuthorId"
        :interactive="interactive"
        :can-report="canReport"
        :avatar="resolveAvatarUrl(comment.avatar)" :liked="comment.liked" :likeCount="comment.likeCount"
        :replyVisibleId="replyVisibleId" v-model:replyContent="replyContent" @like="handleLike" @reply="handleReply"
        @delete="handleDelete" @submitReply="submitReply" @viewUser="goUserProfile" @report="handleReport" />

      <!-- 二级评论（默认折叠） -->
      <div v-if="comment.replies && comment.replies.length" class="replies">
        <div v-if="!expandedReplies[comment.commentId]">
          <button class="toggle-replies-btn" @click="expandedReplies[comment.commentId] = true">
            查看 {{ comment.replies.length }} 条回复
          </button>
        </div>
        <div v-else>
          <CommentItem v-for="reply in comment.replies" :key="reply.commentId" :comment="reply"
            :currentUserId="currentUserId" :avatar="resolveAvatarUrl(reply.avatar)" :liked="reply.liked"
            :artwork-author-id="artworkAuthorId"
            :interactive="interactive"
            :can-report="canReport"
            :likeCount="reply.likeCount" :replyVisibleId="replyVisibleId" v-model:replyContent="replyContent"
            @like="handleLike" @reply="handleReply" @delete="handleDelete" @submitReply="submitReply" @viewUser="goUserProfile" @report="handleReport" />
        </div>
      </div>
    </template>

    <div ref="sentinelRef" class="comment-sentinel"></div>
    <LoadMoreState
      :loading="loadingMore"
      :finished="!hasMore && comments.length > 0"
      loading-text="正在加载更多评论..."
      finished-text="已经到底了"
    />
  </div>
</template>

<script setup>
import { ref, onMounted, computed, nextTick, watch } from 'vue'
import { useRouter } from 'vue-router'
import CommentItem from './CommentItem.vue'
import api from '@/utils/api.js'
import { resolveAvatarUrl } from '@/utils/avatar'
import { useInfiniteScroll } from '@/composables/useInfiniteScroll'
import LoadMoreState from '@/components/LoadMoreState.vue'

const router = useRouter()
const comments = ref([])
const replyVisibleId = ref(null)
const replyContent = ref('')
const expandedReplies = ref({}) // 用来控制哪些父评论的回复展开
const currentPage = ref(1)
const pageSize = ref(20)
const total = ref(0)
const loading = ref(false)
const loadingMore = ref(false)
const hasMore = computed(() => comments.value.length < total.value)

const currentUserId = ref(Number(localStorage.getItem('userId')) || null)

const props = defineProps({
  artworkId: Number,
  artworkAuthorId: Number,
  interactive: {
    type: Boolean,
    default: true
  },
  canReport: {
    type: Boolean,
    default: true
  },
  focusCommentId: Number,
  focusCommentSenderId: Number,
  focusCommentContent: String
})

const emit = defineEmits(['updateCount', 'report'])
const { sentinelRef } = useInfiniteScroll(() => {
  if (hasMore.value) {
    loadComments({ append: true })
  }
})

// 加载评论
/**
 * 作用：加载评论。
 * 输入：结构化参数。
 * 输出：对应处理结果。
 */
async function loadComments({ append = false } = {}) {
  if ((append && loadingMore.value) || (!append && loading.value)) return
  const targetPage = append ? currentPage.value + 1 : 1
  if (append && !hasMore.value) return

  append ? loadingMore.value = true : loading.value = true
  try {
    const response = await api.get(`/comments/${props.artworkId}`, {
      params: {
        page: targetPage,
        pageSize: pageSize.value
      }
    })
    const pageData = response.data.data || {}
    const records = pageData.records || []
    comments.value = append ? [...comments.value, ...records] : records
    total.value = Number(pageData.total) || 0
    currentPage.value = Number(pageData.page) || targetPage
    pageSize.value = Number(pageData.pageSize) || 20
    emit('updateCount', total.value)
    await scrollToTargetComment()
  } catch (err) {
    console.error(err)
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

const structuredComments = computed(() => {
  const map = {}
  const roots = []

  // 先初始化 map
  comments.value.forEach(c => {
    c.replies = []
    map[c.commentId] = c
  })

  comments.value.forEach(c => {
    if (c.rootId == null || c.rootId === 0) {
      // 根评论
      roots.push(c)
    } else if (map[c.rootId]) {
      // 二级评论，插入父评论的 replies
      map[c.rootId].replies.push(c)
    } else {
      // 如果找不到父评论，可以把它当作根评论，避免丢失
      roots.push(c)
    }
  })

  return roots
})

// 点赞 / 取消点赞
/**
 * 作用：处理handleLike相关逻辑。
 * 输入：commentId。
 * 输出：无返回值或对应处理结果。
 */
async function handleLike(commentId) {
  if (!props.interactive) return
  const comment = comments.value.find(c => c.commentId === commentId)
  if (!comment) return
  try {
    if (!comment.liked) {
      await api.post(`/comments/like/${commentId}`)
      comment.liked = true
      comment.likeCount += 1
    } else {
      await api.delete(`/comments/like/${commentId}`)
      comment.liked = false
      comment.likeCount -= 1
    }
  } catch (err) {
    console.error(err)
  }
}

// 回复显示
/**
 * 作用：处理handleReply相关逻辑。
 * 输入：comment。
 * 输出：无返回值或对应处理结果。
 */
function handleReply(comment) {
  if (!props.interactive) return
  replyVisibleId.value = comment.commentId
  replyContent.value = ''
}

// 提交回复
/**
 * 作用：提交reply。
 * 输入：comment。
 * 输出：无返回值或对应处理结果。
 */
async function submitReply(comment) {
  if (!props.interactive) return
  if (!replyContent.value.trim()) return
  try {
    const resp = await api.post('/comments', {
      content: replyContent.value,
      parentId: comment.commentId,
      rootId: comment.rootId === 0 ? comment.commentId : comment.rootId, // 如果是回复根评论，rootId 就是父评论ID；如果是回复二级评论，rootId 就是父评论的rootId
      artworkId: comment.artworkId
    })
    replyContent.value = ''
    replyVisibleId.value = null
    // 重新加载评论，并确保是新数组
    await loadComments()
    comments.value = [...comments.value]
  } catch (err) {
    console.error(err)
  }
}

// 删除
/**
 * 作用：处理handleDelete相关逻辑。
 * 输入：commentId。
 * 输出：无返回值或对应处理结果。
 */
async function handleDelete(commentId) {
  if (!props.interactive) return
  try {
    await api.delete(`/comments/${commentId}`)
    await loadComments()
  } catch (err) {
    console.error(err)
  }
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
 * 作用：处理handleReport相关逻辑。
 * 输入：comment。
 * 输出：无返回值或对应处理结果。
 */
function handleReport(comment) {
  if (!props.canReport) return
  emit('report', comment)
}

/**
 * 作用：滚动定位to目标评论。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function scrollToTargetComment() {
  const targetComment = findTargetComment()
  if (!targetComment) return

  if (targetComment.rootId && targetComment.rootId !== 0) {
    expandedReplies.value = {
      ...expandedReplies.value,
      [targetComment.rootId]: true
    }
  }

  await nextTick()

  const el = document.querySelector(`[data-comment-id="${targetComment.commentId}"]`)
  if (!el) return

  el.scrollIntoView({
    behavior: 'smooth',
    block: 'center'
  })

  el.classList.add('comment-focus')
  window.setTimeout(() => {
    el.classList.remove('comment-focus')
  }, 1800)
}

/**
 * 作用：查找目标评论。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function findTargetComment() {
  if (props.focusCommentId) {
    return comments.value.find(item => item.commentId === props.focusCommentId) || null
  }

  if (props.focusCommentSenderId && props.focusCommentContent) {
    return comments.value.find(item =>
      item.userId === props.focusCommentSenderId &&
      item.content === props.focusCommentContent
    ) || null
  }

  return null
}

onMounted(() => loadComments())
watch(() => props.artworkId, () => {
  comments.value = []
  total.value = 0
  currentPage.value = 1
  loadComments()
})
watch(
  () => [props.focusCommentId, props.focusCommentSenderId, props.focusCommentContent, comments.value.length],
  scrollToTargetComment
)

</script>

<style scoped>
.comment-list :deep(.comment-focus) {
  background: rgba(64, 158, 255, 0.08);
  border-radius: 10px;
  transition: background 0.3s ease;
}

.replies {
  margin-left: 40px;
  padding-left: 10px;
}

.toggle-replies-btn {
  background: none;
  border: none;
  color: #666;
  cursor: pointer;
  font-size: 14px;
  margin: 4px 0;
}

.toggle-replies-btn:hover {
  color: #333;
}

.comment-sentinel {
  width: 100%;
  height: 1px;
}

</style>
