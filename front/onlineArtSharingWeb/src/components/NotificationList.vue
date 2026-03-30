
<template>
  <div>
    <NotificationItem
      v-for="item in list"
      :key="item.id"
      :data="item"
    />

    <div ref="sentinelRef" class="notification-sentinel"></div>
    <LoadMoreState
      :loading="loadingMore"
      :finished="!hasMore && list.length > 0"
      loading-text="正在加载更多通知..."
      finished-text="已经到底了"
    />
  </div>
</template>

<script setup>
import { computed, ref, watch, onMounted } from 'vue'
import api from '@/utils/api'
import NotificationItem from '@/components/NotificationItem.vue'
import { useInfiniteScroll } from '@/composables/useInfiniteScroll'
import LoadMoreState from '@/components/LoadMoreState.vue'

const props = defineProps({
  type: String
})

const list = ref([])
const currentPage = ref(1)
const pageSize = ref(20)
const total = ref(0)
const loading = ref(false)
const loadingMore = ref(false)
const hasMore = computed(() => list.value.length < total.value)
const { sentinelRef } = useInfiniteScroll(() => {
  if (hasMore.value) {
    fetchList({ append: true })
  }
}, {
  getRoot: () => sentinelRef.value?.closest('.notification-panel-body') || document.querySelector('.app-main'),
  threshold: 900
})

/**
 * 作用：获取list。
 * 输入：结构化参数。
 * 输出：对应处理结果。
 */
async function fetchList({ append = false } = {}) {
  if ((append && loadingMore.value) || (!append && loading.value)) return
  const targetPage = append ? currentPage.value + 1 : 1
  if (append && !hasMore.value) return

  append ? loadingMore.value = true : loading.value = true
  try {
    const res = await api.get(`/notifications/${props.type}`, {
      params: {
        page: targetPage,
        pageSize: pageSize.value
      }
    })
    const pageData = res.data.data || {}
    const records = pageData.records || []
    list.value = append ? [...list.value, ...records] : records
    total.value = Number(pageData.total) || 0
    currentPage.value = Number(pageData.page) || targetPage
    pageSize.value = Number(pageData.pageSize) || 20
    await markVisibleNotificationsAsRead()
  } catch (err) {
    console.error('获取通知失败', err)
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

/**
 * 作用：处理markVisibleNotificationsAsRead相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function markVisibleNotificationsAsRead() {
  const unreadIds = list.value
    .filter(item => !item.isRead)
    .map(item => item.id)

  if (unreadIds.length === 0) return

  try {
    await api.patch('/notifications/read/batch', unreadIds)
    list.value = list.value.map(item => unreadIds.includes(item.id)
      ? { ...item, isRead: 1 }
      : item)
    window.dispatchEvent(new CustomEvent('notification-status-changed'))
  } catch (err) {
    console.error('更新通知已读状态失败', err)
  }
}

watch(() => props.type, () => {
  list.value = []
  total.value = 0
  currentPage.value = 1
  fetchList()
})
onMounted(() => fetchList())
</script>

<style scoped>
.notification-sentinel {
  width: 100%;
  height: 1px;
}

</style>
