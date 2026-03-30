


<template>
  <el-row :gutter="20">
    <el-col
      v-for="item in artworks"
      :key="item.id"
      :xs="24"
      :sm="12"
      :md="8"
      :lg="6"
    >
      <ArtworkCard
        :id="item.id"
        :title="item.title"
        :coverUrl="item.coverUrl"
        :authorName="item.authorName"
        :authorAvatar="item.authorAvatar"
        :liked="item.liked"
        :likeCount="item.likeCount"
        :createTime="item.createTime"
        @click="goDetail"
        @toggleLike="toggleLike"
      />
    </el-col>
  </el-row>


</template>

<script setup>
import { ref,onMounted } from 'vue'
import api from '@/utils/api.js'
import { resolveAvatarUrl } from '@/utils/avatar'
import { resolveArtworkImagePreviewUrl, resolveArtworkPlaceholderUrl } from '@/utils/artworkMedia'
import ArtworkCard from '@/components/ArtworkCard.vue'
import router from '@/router'

const artworks = ref([])

// 页面加载时请求服务器数据
onMounted(async () => {
  try {
    const response = await api.get('/artworks')
    const list = response.data.data

    // 并发处理每个作品
    await Promise.all(list.map(async (item) => {

      // ✅ 1. 封面
      /**
       * 作用：处理coverPromise相关逻辑。
       * 输入：async (。
       * 输出：无返回值或对应处理结果。
       */
      const coverPromise = (async () => {
        try {
          if (!item.coverResourceId) {
            item.coverUrl = resolveArtworkPlaceholderUrl()
            return
          }
          item.coverUrl = resolveArtworkImagePreviewUrl(item.coverResourceId, 'thumb')
        } catch {
          item.coverUrl = resolveArtworkPlaceholderUrl()
        }
      })()

      // ✅ 2. 作者
      /**
       * 作用：处理userPromise相关逻辑。
       * 输入：async (。
       * 输出：无返回值或对应处理结果。
       */
      const userPromise = (async () => {
        try {
          const res = await api.get(`/users/${item.authorId}`)
          item.authorName = res.data.username
          item.authorAvatar = resolveAvatarUrl(res.data.avatar)
        } catch {
          item.authorName = '未知用户'
          item.authorAvatar = resolveAvatarUrl()
        }
      })()

      // ✅ 3. 点赞状态
      /**
       * 作用：处理likePromise相关逻辑。
       * 输入：async (。
       * 输出：无返回值或对应处理结果。
       */
      const likePromise = (async () => {
        try {
          const res = await api.get(`/artworks/like/${item.id}`)
          item.liked = res.data.data
        } catch {
          item.liked = false
        }
      })()

      // 👉 三个请求并发执行
      await Promise.all([coverPromise, userPromise, likePromise])
    }))

    artworks.value = list
    console.log('优化后作品数据:', artworks.value)

  } catch (error) {
    console.error('获取作品数据失败:', error)
  }
})

/**
 * 作用：跳转detail。
 * 输入：id（主键ID）。
 * 输出：无返回值或对应处理结果。
 */
function goDetail(id) {
  console.log('点击作品ID:', id)
  router.push(`/artworks/${id}`)
}

/**
 * 作用：处理toggleLike相关逻辑。
 * 输入：id（主键ID）。
 * 输出：无返回值或对应处理结果。
 */
async function toggleLike(id) {
  const item = artworks.value.find(a => a.id === id)
  if (!item) return

  try {
    if (!item.liked) {
      // 点赞
      await api.post(`/artworks/like/${id}`)
      item.liked = true
      item.likeCount++
    } else {
      // 取消点赞
      await api.delete(`/artworks/like/${id}`)
      item.liked = false
      item.likeCount--
    }
  } catch (err) {
    console.error('点赞操作失败', err)
  }
}
</script>
