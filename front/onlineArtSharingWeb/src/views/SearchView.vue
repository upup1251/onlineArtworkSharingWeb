<template>
  <div class="search-page">
    <div class="search-head">
      <h2 class="search-title">搜索结果</h2>
      <p class="search-subtitle" v-if="keyword">“{{ keyword }}” 的相关内容</p>
      <p class="search-subtitle" v-else>输入关键词搜索作品、分类、标签或用户</p>
    </div>

    <el-tabs v-model="activeTab">
      <el-tab-pane label="作品" name="artwork">
        <ArtworkList v-if="keyword" fetch-url="/artworks" search-keyword-mode="query" />
        <div v-else class="search-empty">输入关键词开始搜索</div>
      </el-tab-pane>

      <el-tab-pane label="分类" name="category">
        <ArtworkList v-if="keyword" fetch-url="/artworks/search/category" search-keyword-mode="query" />
        <div v-else class="search-empty">输入关键词开始搜索</div>
      </el-tab-pane>

      <el-tab-pane label="标签" name="tag">
        <ArtworkList v-if="keyword" fetch-url="/artworks/search/tag" search-keyword-mode="query" />
        <div v-else class="search-empty">输入关键词开始搜索</div>
      </el-tab-pane>

      <el-tab-pane label="用户" name="user">
        <div v-if="keyword" v-loading="userLoading" class="user-results">
          <button
            v-for="item in users"
            :key="item.id"
            type="button"
            class="user-item"
            @click="goUserProfile(item.id)"
          >
            <img :src="resolveAvatarUrl(item.avatar)" :alt="item.username" class="user-avatar" @error="applyDefaultAvatar" />
            <div class="user-main">
              <div class="user-name">{{ item.username }}</div>
              <div class="user-bio">{{ item.bio || item.email || '这个人很懒，还没有写简介' }}</div>
            </div>
          </button>

          <div v-if="!userLoading && users.length === 0" class="search-empty">没有找到相关用户</div>

          <div ref="userSentinelRef" class="user-sentinel"></div>
          <div v-if="userLoadingMore" class="user-status">正在加载更多用户...</div>
          <div v-else-if="!userHasMore && users.length > 0" class="user-status">已经到底了</div>
        </div>
        <div v-else class="search-empty">输入关键词开始搜索</div>
      </el-tab-pane>
    </el-tabs>
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import api from '@/utils/api'
import ArtworkList from '@/components/ArtworkList.vue'
import { applyDefaultAvatar, resolveAvatarUrl } from '@/utils/avatar'
import { useInfiniteScroll } from '@/composables/useInfiniteScroll'

const route = useRoute()
const router = useRouter()
const activeTab = ref('artwork')
const users = ref([])
const userLoading = ref(false)
const userLoadingMore = ref(false)
const userPage = ref(1)
const userPageSize = ref(10)
const userTotal = ref(0)
const keyword = computed(() => typeof route.query.keyword === 'string' ? route.query.keyword.trim() : '')
const validTabs = ['artwork', 'category', 'tag', 'user']
const userHasMore = computed(() => users.value.length < userTotal.value)
const { sentinelRef: userSentinelRef } = useInfiniteScroll(() => {
  if (activeTab.value === 'user' && userHasMore.value) {
    fetchUsers({ append: true })
  }
})

/**
 * 作用：获取用户。
 * 输入：结构化参数。
 * 输出：对应处理结果。
 */
async function fetchUsers({ append = false } = {}) {
  if (!keyword.value) {
    users.value = []
    userTotal.value = 0
    return
  }
  if ((append && userLoadingMore.value) || (!append && userLoading.value)) return

  const targetPage = append ? userPage.value + 1 : 1
  if (append && !userHasMore.value) return

  append ? userLoadingMore.value = true : userLoading.value = true
  try {
    const res = await api.get('/users/search', {
      params: {
        keyword: keyword.value,
        page: targetPage,
        pageSize: userPageSize.value
      }
    })
    const pageData = res.data.data || {}
    const records = pageData.records || []
    users.value = append ? [...users.value, ...records] : records
    userTotal.value = Number(pageData.total) || 0
    userPage.value = Number(pageData.page) || targetPage
    userPageSize.value = Number(pageData.pageSize) || 10
  } catch (err) {
    console.error('搜索用户失败', err)
    if (!append) {
      users.value = []
    }
  } finally {
    userLoading.value = false
    userLoadingMore.value = false
  }
}

/**
 * 作用：跳转用户profile。
 * 输入：id（主键ID）。
 * 输出：无返回值或对应处理结果。
 */
function goUserProfile(id) {
  router.push(`/profile/${id}`)
}

watch(() => route.query.tab, (value) => {
  activeTab.value = validTabs.includes(value) ? value : 'artwork'
}, { immediate: true })

watch(activeTab, (value) => {
  if ((route.query.tab || 'artwork') === value) return
  router.replace({
    path: route.path,
    query: {
      ...route.query,
      tab: value
    }
  })
})

watch(() => keyword.value, () => {
  users.value = []
  userTotal.value = 0
  userPage.value = 1
  fetchUsers()
}, { immediate: true })
</script>

<style scoped>
.search-page {
  min-height: 100%;
}

.search-head {
  margin-bottom: 8px;
}

.search-title {
  margin: 0;
  font-size: 24px;
  font-weight: 700;
  color: #1f2329;
}

.search-subtitle {
  margin: 8px 0 0;
  color: #8b8f97;
  font-size: 14px;
}

.search-empty {
  padding: 48px 0;
  text-align: center;
  color: #a0a5ad;
  font-size: 14px;
}

.user-results {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.user-sentinel {
  width: 100%;
  height: 1px;
}

.user-status {
  display: flex;
  justify-content: center;
  margin-top: 8px;
  color: #98a2b3;
  font-size: 13px;
}

.user-item {
  width: 100%;
  border: 1px solid #eef1f4;
  border-radius: 18px;
  background: #fff;
  padding: 16px 18px;
  display: flex;
  align-items: center;
  gap: 14px;
  text-align: left;
  cursor: pointer;
  transition: border-color 0.2s ease, transform 0.2s ease;
}

.user-item:hover {
  border-color: #cddcf7;
  transform: translateY(-1px);
}

.user-avatar {
  width: 52px;
  height: 52px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
}

.user-main {
  min-width: 0;
}

.user-name {
  font-size: 15px;
  font-weight: 600;
  color: #1f2329;
}

.user-bio {
  margin-top: 6px;
  font-size: 13px;
  color: #8b8f97;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}
</style>
