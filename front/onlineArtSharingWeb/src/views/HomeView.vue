<template>
  <div class="home-view">
    <div class="feed-tabs">
      <button
        v-for="item in tabs"
        :key="item.key"
        type="button"
        class="feed-tab"
        :class="{ active: activeTab === item.key }"
        @click="changeTab(item.key)"
      >
        {{ item.label }}
      </button>
    </div>

    <div v-if="activeTab === 'hot'" class="hot-window-tabs">
      <button
        v-for="item in hotWindows"
        :key="item.key"
        type="button"
        class="hot-window-tab"
        :class="{ active: activeHotWindow === item.key }"
        @click="changeHotWindow(item.key)"
      >
        {{ item.label }}
      </button>
    </div>

    <div v-if="isPlaceholderTab" class="feed-placeholder">
      <div class="placeholder-title">{{ currentTabLabel }}</div>
      <div class="placeholder-text">这一栏我先给你留好了，等你后面把对应系统接上再展示真实结果。</div>
    </div>

    <div v-else-if="showFollowingEmpty" class="feed-placeholder following-empty">
      <div class="placeholder-title">关注</div>
      <div class="placeholder-text">去关注一些创作者后，这里会出现他们的新作品。</div>
    </div>

    <ArtworkList
      v-else
      :fetch-url="currentFetchUrl"
      :key="`${activeTab}-${currentFetchUrl}`"
      @loaded="handleArtworkLoaded"
    />
  </div>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import ArtworkList from '@/components/ArtworkList.vue'

const route = useRoute()
const router = useRouter()
const currentArtworkCount = ref(null)

const tabs = [
  { key: 'latest', label: '最新' },
  { key: 'following', label: '关注' },
  { key: 'recommend', label: '推荐' },
  { key: 'hot', label: '热门' }
]
const hotWindows = [
  { key: 'all', label: '全部' },
  { key: '24h', label: '24小时' },
  { key: '7d', label: '7天' },
  { key: '30d', label: '30天' }
]

const validTabKeys = new Set(tabs.map(item => item.key))

const activeTab = computed(() => {
  const tab = typeof route.query.feed === 'string' ? route.query.feed : 'latest'
  return validTabKeys.has(tab) ? tab : 'latest'
})

const currentTabLabel = computed(() => {
  return tabs.find(item => item.key === activeTab.value)?.label || '最新'
})

const activeHotWindow = computed(() => {
  const window = typeof route.query.hotWindow === 'string' ? route.query.hotWindow : 'all'
  return hotWindows.some(item => item.key === window) ? window : 'all'
})

const isPlaceholderTab = computed(() => {
  return false
})

const currentFetchUrl = computed(() => {
  if (activeTab.value === 'following') return '/artworks/following'
  if (activeTab.value === 'hot') return '/artworks/hot'
  if (activeTab.value === 'recommend') return '/artworks/recommend'
  return '/artworks'
})

const showFollowingEmpty = computed(() => {
  return activeTab.value === 'following' && currentArtworkCount.value === 0
})

/**
 * 作用：切换tab。
 * 输入：tab。
 * 输出：无返回值或对应处理结果。
 */
function changeTab(tab) {
  const nextQuery = {
    ...route.query,
    feed: tab
  }
  if (tab !== 'hot') {
    delete nextQuery.hotWindow
  } else if (!nextQuery.hotWindow) {
    nextQuery.hotWindow = 'all'
  }
  router.replace({
    path: '/artworks',
    query: nextQuery
  })
}

/**
 * 作用：切换热门window。
 * 输入：window。
 * 输出：无返回值或对应处理结果。
 */
function changeHotWindow(window) {
  router.replace({
    path: '/artworks',
    query: {
      ...route.query,
      feed: 'hot',
      hotWindow: window
    }
  })
}

/**
 * 作用：处理handleArtworkLoaded相关逻辑。
 * 输入：count。
 * 输出：无返回值或对应处理结果。
 */
function handleArtworkLoaded(count) {
  currentArtworkCount.value = Number(count) || 0
}

watch(activeTab, () => {
  currentArtworkCount.value = null
})
</script>

<style scoped>
.home-view {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.feed-tabs {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 14px;
  padding: 4px 0 6px;
}

.hot-window-tabs {
  display: flex;
  justify-content: center;
  gap: 10px;
}

.hot-window-tab {
  border: 1px solid #dbe4ef;
  background: #fff;
  color: #667085;
  border-radius: 999px;
  padding: 6px 14px;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.hot-window-tab.active {
  border-color: #2f80ff;
  color: #2f80ff;
  background: #eef5ff;
}

.feed-tab {
  border: none;
  background: transparent;
  color: #8d95a3;
  font-size: 15px;
  font-weight: 600;
  padding: 8px 2px;
  position: relative;
  cursor: pointer;
  transition: color 0.2s ease;
}

.feed-tab::after {
  content: '';
  position: absolute;
  left: 50%;
  bottom: -2px;
  width: 0;
  height: 3px;
  border-radius: 999px;
  background: #2f80ff;
  transform: translateX(-50%);
  transition: width 0.2s ease;
}

.feed-tab:hover {
  color: #4b5563;
}

.feed-tab.active {
  color: #1f2937;
}

.feed-tab.active::after {
  width: 22px;
}

.feed-placeholder {
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  min-height: 280px;
  border: 1px solid #edf1f6;
  border-radius: 24px;
  background: #fff;
  color: #6b7280;
}

.placeholder-title {
  font-size: 18px;
  font-weight: 600;
  color: #1f2937;
  margin-bottom: 10px;
}

.placeholder-text {
  font-size: 14px;
}

.following-empty {
  min-height: 220px;
}
</style>
