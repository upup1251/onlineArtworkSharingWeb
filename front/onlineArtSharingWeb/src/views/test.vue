<template>
  <div class="comment-list">
    <CommentItem v-for="comment in comments" :key="comment.id" :comment="comment" :currentUserId="currentUserId"
      :avatar="getAvatar(comment.avatar)" :liked="comment.liked" :likeCount="comment.likeCount" @like="handleLike"
      @reply="handleReply" @delete="handleDelete" />
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import api from '@/utils/api'
import { resolveAvatarUrl } from '@/utils/avatar'
import CommentItem from '@/components/CommentItem.vue'

const currentUserId = localStorage.getItem('userId')

const artworkId = 29        // 当前作品ID

// 评论列表
const comments = ref([])

// 获取头像示例函数
/**
 * 作用：获取头像。
 * 输入：avatarUrl。
 * 输出：对应处理结果。
 */
function getAvatar(avatarUrl) {
  return resolveAvatarUrl(avatarUrl)
}

// 加载评论列表
/**
 * 作用：加载评论。
 * 输入：无。
 * 输出：对应处理结果。
 */
async function loadComments() {
  try {
    const res = await api.get(`/comments/${artworkId}`)
    comments.value = res.data.data
    console.log('加载评论列表', comments.value)
  } catch (err) {
    console.error(err)
  }
}

// 点赞 / 取消点赞
/**
 * 作用：处理handleLike相关逻辑。
 * 输入：commentId。
 * 输出：无返回值或对应处理结果。
 */
async function handleLike(commentId) {
  const comment = comments.find(c => c.id === commentId)
  if (!comment) return

  try {
    if (!comment.liked) {
      // 点赞
      await api.post(`/comments/like/${commentId}`)
      comment.liked = true
      comment.likeCount += 1
    } else {
      // 取消点赞
      await api.delete(`/comments/like/${commentId}`)
      comment.liked = false
      comment.likeCount -= 1
    }
  } catch (err) {
    console.error(err)
  }
}

// 回复
/**
 * 作用：处理handleReply相关逻辑。
 * 输入：comment。
 * 输出：无返回值或对应处理结果。
 */
function handleReply(comment) {
  console.log('点击回复', comment)
  // 可以弹出回复输入框或跳转
}

// 删除
/**
 * 作用：处理handleDelete相关逻辑。
 * 输入：commentId。
 * 输出：无返回值或对应处理结果。
 */
async function handleDelete(commentId) {
  try {
    await api.delete(`/comments/${commentId}`)
    const index = comments.findIndex(c => c.id === commentId)
    if (index !== -1) comments.splice(index, 1)
  } catch (err) {
    console.error(err)
  }
}

onMounted(loadComments)

</script>
