<template>
  <div class="artwork-list-shell">
    <div ref="waterfallRef" class="artwork-waterfall">
      <div
        v-for="(column, columnIndex) in waterfallColumns"
        :key="`column-${columnIndex}`"
        class="artwork-waterfall-column"
      >
        <div
          v-for="item in column"
          :key="item.id"
          class="artwork-waterfall-item"
          :ref="el => setWaterfallItemRef(el, item.id, item._loadedPage)"
        >
          <ArtworkCard
            :id="item.id"
            :title="item.title"
            :coverUrl="item.coverUrl"
            :coverAspectRatio="item.coverAspectRatio"
            :media-type="item.type"
            :authorName="item.authorName"
            :authorAvatar="item.authorAvatar"
            :recommendReason="item.recommendReason"
            :show-recommend-reason="props.fetchUrl === '/artworks/recommend'"
            :liked="item.liked"
            :likeCount="item.likeCount"
            :createTime="item.createTime"
            :status="item.status"
            :reportRemoved="item.reportRemoved"
            :rejectReason="item.rejectReason"
            :show-audit-status="showAuditStatus"
            @click="openDialog"
            @toggleLike="toggleLike"
          />
        </div>
      </div>
    </div>

    <EmptyState v-if="loading" class="list-status" text="正在加载作品..." />
    <EmptyState v-else-if="!loading && artworks.length === 0" class="list-status" text="暂无内容" />
  </div>
</template>

<script setup>
import { nextTick, ref, onMounted, onBeforeUnmount, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import api from '@/utils/api.js'
import { resolveAvatarUrl } from '@/utils/avatar'
import { getArtworkPlaceholderAspectRatio, loadArtworkMediaAspectRatio, resolveArtworkPlaceholderUrl, resolveArtworkResourceDisplayUrl } from '@/utils/artworkMedia'
import { getCachedArtworkLatestAuditReason, getCachedArtworkLikeStatus, getCachedUserSummary, primeArtworkLatestAuditReasons, primeArtworkLikeStatuses, primeUserSummaries, setCachedArtworkLikeStatus } from '@/utils/viewDataCache'
import ArtworkCard from '@/components/ArtworkCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import { ElMessage } from 'element-plus'

const route = useRoute()
const router = useRouter()
const emit = defineEmits(['loaded'])
const props = defineProps({
  fetchUrl: {
    type: String,
    required: true
  },
  showAuditStatus: {
    type: Boolean,
    default: false
  },
  searchKeywordMode: {
    type: String,
    default: 'none'
  }
})

const artworks = ref([])
const waterfallColumns = ref([])
const waterfallRef = ref(null)
const loadedUntilPage = ref(1)
const pageSize = ref(12)
const total = ref(0)
const loading = ref(false)
const loadingMore = ref(false)
const pagePrefetchLead = 80
const maxColumns = 4
const minCardWidth = 280
const maxCardWidth = 300
const cardGap = 4
let boundScrollHost = null
let nearBottomDebounceTimer = null
let resizeDebounceTimer = null
let resizeObserver = null
let mediaLazyObserver = null
const waterfallItemElements = new Map()
const artworkHeightCache = new Map()

/**
 * 作用：获取column数量。
 * 输入：无。
 * 输出：对应处理结果。
 */
function getColumnCount() {
  const containerWidth = waterfallRef.value?.clientWidth || window.innerWidth || minCardWidth
  for (let count = maxColumns; count >= 1; count -= 1) {
    const totalGap = Math.max(0, count - 1) * cardGap
    const columnWidth = (containerWidth - totalGap) / count
    if (columnWidth >= minCardWidth && columnWidth <= maxCardWidth) {
      return count
    }
  }
  return Math.max(1, Math.min(maxColumns, Math.floor((containerWidth + cardGap) / (minCardWidth + cardGap))))
}

/**
 * 作用：获取columnwidth。
 * 输入：无。
 * 输出：对应处理结果。
 */
function getColumnWidth() {
  const columnCount = getColumnCount()
  const containerWidth = waterfallRef.value?.clientWidth || window.innerWidth || minCardWidth
  const totalGap = Math.max(0, columnCount - 1) * cardGap
  const rawWidth = (containerWidth - totalGap) / columnCount
  return Math.min(maxCardWidth, Math.max(minCardWidth, rawWidth))
}

/**
 * 作用：处理estimateArtworkHeight相关逻辑。
 * 输入：item（当前项）。
 * 输出：无返回值或对应处理结果。
 */
function estimateArtworkHeight(item) {
  const cachedHeight = artworkHeightCache.get(item.id)
  if (typeof cachedHeight === 'number' && cachedHeight > 0) {
    return cachedHeight
  }
  const aspectRatio = Number(item.coverAspectRatio) > 0 ? Number(item.coverAspectRatio) : 0.72
  const columnWidth = getColumnWidth()
  const mediaHeight = columnWidth / aspectRatio
  const metaHeight = item.rejectReason ? 168 : item.recommendReason ? 154 : 130
  return mediaHeight + metaHeight
}

/**
 * 作用：创建emptycolumns。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function createEmptyColumns() {
  return Array.from({ length: getColumnCount() }, () => [])
}

/**
 * 作用：处理rebuildWaterfallColumns相关逻辑。
 * 输入：list（列表数据）。
 * 输出：无返回值或对应处理结果。
 */
function rebuildWaterfallColumns(list = artworks.value) {
  const columns = createEmptyColumns()
  const heights = columns.map(() => 0)

  list.forEach(item => {
    let targetIndex = 0
    for (let i = 1; i < heights.length; i += 1) {
      if (heights[i] < heights[targetIndex]) {
        targetIndex = i
      }
    }
    columns[targetIndex].push(item)
    heights[targetIndex] += estimateArtworkHeight(item)
  })

  waterfallColumns.value = columns
}

/**
 * 作用：处理setWaterfallItemRef相关逻辑。
 * 输入：el；artworkId（作品ID）；loadedPage。
 * 输出：无返回值或对应处理结果。
 */
function setWaterfallItemRef(el, artworkId, loadedPage) {
  if (!artworkId) return

  const previousEl = waterfallItemElements.get(artworkId)
  if (previousEl && previousEl !== el && resizeObserver) {
    resizeObserver.unobserve(previousEl)
  }
  if (previousEl && previousEl !== el && mediaLazyObserver) {
    mediaLazyObserver.unobserve(previousEl)
  }

  if (!el) {
    waterfallItemElements.delete(artworkId)
    return
  }

  el.dataset.artworkId = String(artworkId)
  el.dataset.loadedPage = String(loadedPage ?? '')
  waterfallItemElements.set(artworkId, el)
  if (resizeObserver) {
    resizeObserver.observe(el)
  }
  if (mediaLazyObserver) {
    mediaLazyObserver.observe(el)
  }
}

/**
 * 作用：处理initResizeObserver相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function initResizeObserver() {
  if (resizeObserver || typeof ResizeObserver === 'undefined') return

  resizeObserver = new ResizeObserver((entries) => {
    entries.forEach(entry => {
      const artworkId = Number(entry.target?.dataset?.artworkId)
      if (!artworkId) return
      const nextHeight = entry.contentRect?.height
      if (nextHeight && Number.isFinite(nextHeight)) {
        artworkHeightCache.set(artworkId, nextHeight)
      }
    })
  })
}

/**
 * 作用：处理initMediaLazyObserver相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function initMediaLazyObserver() {
  if (mediaLazyObserver || typeof IntersectionObserver === 'undefined') return

  mediaLazyObserver = new IntersectionObserver((entries) => {
    entries.forEach((entry) => {
      if (!entry.isIntersecting) return
      const artworkId = Number(entry.target?.dataset?.artworkId)
      if (!artworkId) return
      const item = artworks.value.find(artwork => artwork.id === artworkId)
      if (!item || item._mediaLoaded || item._mediaLoading) return
      hydrateArtworkMedia(item)
      mediaLazyObserver.unobserve(entry.target)
    })
  }, {
    root: getScrollHost(),
    rootMargin: '900px 0px 900px 0px',
    threshold: 0.01
  })
}

/**
 * 作用：处理observeRenderedItems相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function observeRenderedItems() {
  if (!resizeObserver) return
  waterfallItemElements.forEach((el, artworkId) => {
    if (!el.dataset.artworkId) {
      el.dataset.artworkId = String(artworkId)
    }
    resizeObserver.observe(el)
    mediaLazyObserver?.observe(el)
  })
}

/**
 * 作用：处理appendToWaterfallColumns相关逻辑。
 * 输入：list（列表数据）。
 * 输出：无返回值或对应处理结果。
 */
function appendToWaterfallColumns(list) {
  if (!list.length) return

  const expectedColumnCount = getColumnCount()
  if (waterfallColumns.value.length !== expectedColumnCount) {
    rebuildWaterfallColumns()
    return
  }

  const columns = waterfallColumns.value.map(column => [...column])
  const heights = columns.map(column =>
    column.reduce((sum, item) => sum + estimateArtworkHeight(item), 0)
  )

  list.forEach(item => {
    let targetIndex = 0
    for (let i = 1; i < heights.length; i += 1) {
      if (heights[i] < heights[targetIndex]) {
        targetIndex = i
      }
    }
    columns[targetIndex].push(item)
    heights[targetIndex] += estimateArtworkHeight(item)
  })

  waterfallColumns.value = columns
}

/**
 * 作用：获取scrollhost。
 * 输入：无。
 * 输出：对应处理结果。
 */
function getScrollHost() {
  return document.querySelector('.app-main')
}

/**
 * 作用：获取分页startoffset。
 * 输入：page（页码）。
 * 输出：对应处理结果。
 */
function getPageStartOffset(page) {
  let minOffset = Number.POSITIVE_INFINITY
  waterfallItemElements.forEach((el) => {
    if (Number(el?.dataset?.loadedPage) !== page) return
    minOffset = Math.min(minOffset, el.offsetTop)
  })
  return Number.isFinite(minOffset) ? minOffset : null
}

/**
 * 作用：处理shouldPrefetchNextPage相关逻辑。
 * 输入：无。
 * 输出：布尔判断结果。
 */
function shouldPrefetchNextPage() {
  const host = getScrollHost()
  if (!host || loading.value || loadingMore.value) return false
  if (artworks.value.length >= total.value) return false
  if (loadedUntilPage.value < 2) return true

  const triggerOffset = getPageStartOffset(loadedUntilPage.value)
  if (triggerOffset == null) return false
  return host.scrollTop + pagePrefetchLead >= triggerOffset
}

/**
 * 作用：更新nearbottomstate。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function updateNearBottomState() {
  if (nearBottomDebounceTimer) {
    window.clearTimeout(nearBottomDebounceTimer)
  }

  nearBottomDebounceTimer = window.setTimeout(() => {
    if (shouldPrefetchNextPage()) {
      appendNextPage()
    }
    nearBottomDebounceTimer = null
  }, 120)
}

/**
 * 作用：处理bindScrollHost相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function bindScrollHost() {
  const nextHost = getScrollHost()
  if (!nextHost || boundScrollHost === nextHost) return

  if (boundScrollHost) {
    boundScrollHost.removeEventListener('scroll', updateNearBottomState)
  }

  boundScrollHost = nextHost
  boundScrollHost.addEventListener('scroll', updateNearBottomState, { passive: true })
  updateNearBottomState()
}

/**
 * 作用：打开弹窗。
 * 输入：id（主键ID）。
 * 输出：无返回值或对应处理结果。
 */
function openDialog(id) {
  router.push({
    path: route.path,
    query: {
      ...route.query,
      artworkId: String(id)
    }
  })
}

/**
 * 作用：处理enrichArtworks相关逻辑。
 * 输入：list（列表数据）。
 * 输出：无返回值或对应处理结果。
 */
async function enrichArtworks(list) {
  await primeUserSummaries(api, list.map(item => item.authorId))
  if (!props.showAuditStatus) {
    await primeArtworkLikeStatuses(api, list.map(item => item.id))
  }
  if (props.showAuditStatus) {
    await primeArtworkLatestAuditReasons(api, list.filter(item => normalizeStatus(item.status) === 3).map(item => item.id))
  }
  await Promise.all(list.map(async item => {
    if (item.coverResourceId) {
      try {
        item.coverUrl = await resolveArtworkResourceDisplayUrl(api, {
          resourceId: item.coverResourceId,
          mediaType: item.type,
          status: normalizeStatus(item.status),
          mode: 'thumb'
        })
        if (!(Number(item.coverAspectRatio) > 0)) {
          item.coverAspectRatio = await loadArtworkMediaAspectRatio(item.coverUrl, item.type)
        }
      } catch {}
    }
    try {
      const userSummary = await getCachedUserSummary(api, item.authorId)
      if (userSummary) {
        item.authorName = userSummary.username
        item.authorAvatar = resolveAvatarUrl(userSummary.avatar)
      }
    } catch {}
    try {
      item.liked = await getCachedArtworkLikeStatus(api, item.id)
    } catch {}
    if (props.showAuditStatus && normalizeStatus(item.status) === 3) {
      try {
        item.rejectReason = await getCachedArtworkLatestAuditReason(api, item.id)
      } catch {}
    }
  }))
}

/**
 * 作用：处理hydrateArtworkMedia相关逻辑。
 * 输入：item（当前项）。
 * 输出：无返回值或对应处理结果。
 */
async function hydrateArtworkMedia(item) {
  if (!item?.coverResourceId || item._mediaLoaded || item._mediaLoading) return
  item._mediaLoading = true
  try {
    item.coverUrl = await resolveArtworkResourceDisplayUrl(api, {
      resourceId: item.coverResourceId,
      mediaType: item.type,
      status: normalizeStatus(item.status),
      mode: 'thumb'
    })
    if (!(Number(item.coverAspectRatio) > 0)) {
      item.coverAspectRatio = await loadArtworkMediaAspectRatio(item.coverUrl, item.type)
    }
    item._mediaLoaded = true
  } catch {
    item._mediaLoaded = false
  } finally {
    item._mediaLoading = false
  }
}

/**
 * 作用：构建作品items。
 * 输入：records；loadedPage。
 * 输出：对应处理结果。
 */
function buildArtworkItems(records, loadedPage) {
  return (records || []).map(item => ({
    ...item,
    _loadedPage: loadedPage,
    _mediaLoaded: false,
    _mediaLoading: false,
    coverUrl: resolveArtworkPlaceholderUrl(),
    coverAspectRatio: Number(item.coverAspectRatio) > 0 ? Number(item.coverAspectRatio) : getArtworkPlaceholderAspectRatio(),
    authorName: '加载中...',
    authorAvatar: resolveAvatarUrl(),
    liked: false,
    reportRemoved: Boolean(item.reportRemoved),
    rejectReason: '',
    recommendReason: item.recommendReason || ''
  }))
}

/**
 * 作用：构建requestparams。
 * 输入：targetPage。
 * 输出：对应处理结果。
 */
function buildRequestParams(targetPage) {
  const keyword = route.path === '/artworks' && typeof route.query.keyword === 'string'
    ? route.query.keyword.trim()
    : ''
  const searchKeyword = typeof route.query.keyword === 'string'
    ? route.query.keyword.trim()
    : ''

  if (props.fetchUrl === '/artworks/hot') {
    return {
      window: typeof route.query.hotWindow === 'string' ? route.query.hotWindow : 'all',
      page: targetPage,
      pageSize: pageSize.value
    }
  }

  if (props.fetchUrl === '/artworks/recommend') {
    return { page: targetPage, pageSize: pageSize.value }
  }

  if (props.searchKeywordMode === 'query' && searchKeyword) {
    return { keyword: searchKeyword, page: targetPage, pageSize: pageSize.value }
  }

  if (keyword && props.fetchUrl === '/artworks') {
    return { keyword, page: targetPage, pageSize: pageSize.value }
  }

  return { page: targetPage, pageSize: pageSize.value }
}

// 获取作品列表
/**
 * 作用：获取作品。
 * 输入：page（页码）。
 * 输出：对应处理结果。
 */
async function fetchArtworks(page = 1) {
  if (loading.value) return

  loading.value = true
  try {
    const response = await api.get(props.fetchUrl, {
      params: buildRequestParams(page)
    })
    const pageData = response.data.data || {}
    total.value = Number(pageData.total) || 0
    pageSize.value = Number(pageData.pageSize) || 12
    loadedUntilPage.value = Number(pageData.page) || page
    const list = buildArtworkItems(pageData.records, loadedUntilPage.value)

    await enrichArtworks(list)
    artworks.value = [...list]
    rebuildWaterfallColumns(list)
    await nextTick()
    observeRenderedItems()
    updateNearBottomState()
    const scrollHost = getScrollHost()
    scrollHost?.scrollTo({
      top: 0,
      behavior: 'smooth'
    })
    emit('loaded', total.value)
  } catch (err) {
    console.error('获取作品失败', err)
    artworks.value = []
    emit('loaded', 0)
  } finally {
    loading.value = false
  }
}

/**
 * 作用：处理appendNextPage相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function appendNextPage() {
  if (loading.value || loadingMore.value) return
  if (artworks.value.length >= total.value) return

  loadingMore.value = true
  try {
    const nextPage = loadedUntilPage.value + 1
    const response = await api.get(props.fetchUrl, {
      params: buildRequestParams(nextPage)
    })
    const pageData = response.data.data || {}
    total.value = Number(pageData.total) || total.value
    pageSize.value = Number(pageData.pageSize) || pageSize.value
    loadedUntilPage.value = Number(pageData.page) || nextPage
    const list = buildArtworkItems(pageData.records, loadedUntilPage.value)

    await enrichArtworks(list)
    artworks.value = [...artworks.value, ...list]
    appendToWaterfallColumns(list)
    await nextTick()
    observeRenderedItems()
    updateNearBottomState()
    emit('loaded', total.value)
  } catch (err) {
    console.error('获取下一页作品失败', err)
  } finally {
    loadingMore.value = false
  }
}

/**
 * 作用：处理handleResize相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function handleResize() {
  if (resizeDebounceTimer) {
    window.clearTimeout(resizeDebounceTimer)
  }
  resizeDebounceTimer = window.setTimeout(() => {
    rebuildWaterfallColumns()
    resizeDebounceTimer = null
  }, 120)
}

// 点赞
/**
 * 作用：处理toggleLike相关逻辑。
 * 输入：id（主键ID）。
 * 输出：无返回值或对应处理结果。
 */
async function toggleLike(id) {
  if (props.showAuditStatus) return
  const item = artworks.value.find(a => a.id === id)
  if (!item) return
  try {
    if (!item.liked) {
      await api.post(`/artworks/like/${id}`)
      item.liked = true
      item.likeCount++
      setCachedArtworkLikeStatus(id, true)
    } else {
      await api.delete(`/artworks/like/${id}`)
      item.liked = false
      item.likeCount--
      setCachedArtworkLikeStatus(id, false)
    }
  } catch (err) {
    console.error('点赞失败', err)
    ElMessage.error('操作失败')
  }
}

/**
 * 作用：规范化状态。
 * 输入：status（状态值）。
 * 输出：对应处理结果。
 */
function normalizeStatus(status) {
  if (typeof status === 'number') return status
  if (typeof status === 'string') {
    const statusMap = { DRAFT: 0, PENDING: 1, APPROVED: 2, REJECTED: 3 }
    return statusMap[status] ?? null
  }
  if (status && typeof status === 'object' && 'code' in status) {
    return status.code
  }
  return null
}

onMounted(() => {
  initResizeObserver()
  initMediaLazyObserver()
  bindScrollHost()
  window.addEventListener('resize', handleResize, { passive: true })
  fetchArtworks(1)
})

onBeforeUnmount(() => {
  boundScrollHost?.removeEventListener('scroll', updateNearBottomState)
  boundScrollHost = null
  window.removeEventListener('resize', handleResize)
  if (nearBottomDebounceTimer) {
    window.clearTimeout(nearBottomDebounceTimer)
    nearBottomDebounceTimer = null
  }
  if (resizeDebounceTimer) {
    window.clearTimeout(resizeDebounceTimer)
    resizeDebounceTimer = null
  }
  if (resizeObserver) {
    resizeObserver.disconnect()
    resizeObserver = null
  }
  if (mediaLazyObserver) {
    mediaLazyObserver.disconnect()
    mediaLazyObserver = null
  }
  waterfallItemElements.clear()
})

watch(
  [
    () => props.fetchUrl,
    () => route.query.keyword,
    () => route.query.hotWindow
  ],
  () => {
    bindScrollHost()
    artworks.value = []
    total.value = 0
    loadedUntilPage.value = 1
    fetchArtworks(1)
    updateNearBottomState()
  }
)
</script>

<style scoped>
.artwork-list-shell {
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.artwork-waterfall {
  display: flex;
  align-items: flex-start;
  justify-content: flex-start;
  width: 100%;
  gap: 4px;
}

.artwork-waterfall-column {
  flex: 1 1 0;
  min-width: 0;
}

.artwork-waterfall-item {
  width: 100%;
  margin-bottom: 4px;
}

.list-status {
  display: flex;
  justify-content: center;
  color: #98a2b3;
  font-size: 13px;
  padding: 8px 0 4px;
}
</style>
