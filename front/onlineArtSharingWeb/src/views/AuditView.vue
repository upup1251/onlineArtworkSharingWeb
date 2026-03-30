<template>
  <div class="audit-page">
    <AdminPageHeader
      title="作品审核"
      subtitle="查看待审核、已通过和已驳回作品，并支持撤销审核结论。"
      action-text="刷新"
      @action="fetchAuditArtworks"
    />

    <div class="audit-filter-bar">
      <AdminFilterTabs
        :model-value="activeStatus"
        :items="auditTabs"
        @update:modelValue="changeStatus"
      />
    </div>

    <div v-loading="loading" class="audit-list">
      <EmptyState v-if="!loading && artworks.length === 0" class="audit-empty" tone="card" :text="emptyText" />

      <AdminModerationCard
        v-for="item in artworks"
        :key="item.id"
        class="audit-card"
        :focused="focusedArtworkId === item.id"
        :focus-id="item.id"
        focus-type="artwork"
      >
        <template #preview>
          <button class="audit-preview" type="button" @click="openArtwork(item.id)">
            <ArtworkMedia
              class="audit-cover"
              :src="item.coverUrl"
              :media-type="item.coverMediaType ?? (item.type === 2 ? 2 : 0)"
              :aspect-ratio="1"
              :render-video="item.coverMediaType === 2"
            />
          </button>
        </template>

          <button class="audit-main audit-main-btn" type="button" @click="openArtwork(item.id)">
            <div class="audit-topline">
              <span class="audit-title-btn">
                {{ item.title }}
              </span>
              <span class="audit-status" :class="auditStatusClass(item.status)">{{ auditStatusLabel(item.status) }}</span>
            </div>
            <div class="audit-meta">
              <img :src="item.authorAvatar" alt="avatar" class="audit-avatar audit-author-trigger" @click.stop="goAuthor(item.authorId)" @error="applyDefaultAvatar" />
              <button class="audit-author-name" type="button" @click.stop="goAuthor(item.authorId)">{{ item.authorName }}</button>
              <span class="audit-dot">·</span>
              <span>{{ formatDate(item.createTime) }}</span>
            </div>
            <div v-if="item.duplicateCandidateCount > 0" class="audit-duplicate-warning">
              <span class="audit-duplicate-tag">疑似重复</span>
              <div class="audit-duplicate-content">
                <span>{{ item.duplicateCandidateSummary || `检测到 ${item.duplicateCandidateCount} 条重复线索` }}</span>
                <div v-if="item.duplicateCandidates?.length" class="audit-duplicate-links">
                  <button
                    v-for="candidate in item.duplicateCandidates"
                    :key="candidate.artworkId"
                    type="button"
                    class="audit-duplicate-card"
                    @click.stop="openArtwork(candidate.artworkId)"
                  >
                    <ArtworkMedia
                      class="audit-duplicate-cover"
                      :src="resolveCandidatePreview(candidate)"
                      :media-type="candidate.coverMediaType ?? (candidate.artworkType === 2 ? 2 : 0)"
                      :aspect-ratio="1"
                      badge-size="sm"
                      :render-video="candidate.coverMediaType === 2"
                    />
                    <span class="audit-duplicate-link">
                      {{ candidate.artworkTitle || `作品 #${candidate.artworkId}` }}
                      <span v-if="candidate.authorName"> · {{ candidate.authorName }}</span>
                    </span>
                    <span v-if="candidate.matchedHashCount > 0" class="audit-duplicate-match-count">
                      命中 {{ candidate.matchedHashCount }} 条
                    </span>
                  </button>
                </div>
              </div>
            </div>
            <p class="audit-desc">{{ item.description || '暂无作品描述' }}</p>
            <p v-if="Number(item.status) === 3 && item.rejectReason" class="audit-reason">
              驳回原因：{{ item.rejectReason }}
            </p>
          </button>

        <template #actions>
          <div class="audit-actions">
            <template v-if="activeStatus === 1">
              <el-button type="danger" plain round @click="openRejectDialog(item)">驳回</el-button>
              <el-button type="primary" round @click="approveArtwork(item.id)">通过</el-button>
            </template>
            <el-button v-else type="warning" plain round @click="undoArtworkAudit(item.id)">撤销审核结论</el-button>
          </div>
        </template>
      </AdminModerationCard>

      <div ref="sentinelRef" class="audit-sentinel"></div>
      <LoadMoreState
        :loading="loadingMore"
        :finished="!hasMore && artworks.length > 0"
        loading-text="正在加载更多作品..."
        finished-text="已经到底了"
      />
    </div>

    <el-dialog v-model="rejectDialogVisible" width="520px" :show-close="false">
      <div class="reject-panel">
        <h3 class="reject-title">驳回作品</h3>
        <p class="reject-subtitle">{{ selectedArtwork?.title || '未选择作品' }}</p>
        <el-input
          v-model="rejectReason"
          type="textarea"
          :rows="5"
          maxlength="200"
          show-word-limit
          placeholder="填写驳回原因，方便作者修改后重新提交"
        />
      </div>
      <template #footer>
        <div class="reject-footer">
          <el-button round @click="closeRejectDialog">取消</el-button>
          <el-button type="danger" round @click="rejectArtwork">确认驳回</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, nextTick, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '@/utils/api'
import { applyDefaultAvatar, resolveAvatarUrl } from '@/utils/avatar'
import { resolveArtworkPlaceholderUrl, resolveArtworkResourceDisplayUrl } from '@/utils/artworkMedia'
import { getArtworkAuditStatusMeta } from '@/utils/artworkStatus'
import { formatDateOnly as formatDate } from '@/utils/date'
import { getCachedArtworkLatestAuditReason, getCachedUserSummary, primeArtworkLatestAuditReasons, primeUserSummaries } from '@/utils/viewDataCache'
import { useInfiniteScroll } from '@/composables/useInfiniteScroll'
import AdminPageHeader from '@/components/AdminPageHeader.vue'
import AdminFilterTabs from '@/components/AdminFilterTabs.vue'
import ArtworkMedia from '@/components/ArtworkMedia.vue'
import AdminModerationCard from '@/components/AdminModerationCard.vue'
import EmptyState from '@/components/EmptyState.vue'
import LoadMoreState from '@/components/LoadMoreState.vue'

const router = useRouter()
const route = useRoute()
const loading = ref(false)
const artworks = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const loadingMore = ref(false)
const activeStatus = ref(1)
const rejectDialogVisible = ref(false)
const selectedArtwork = ref(null)
const rejectReason = ref('')
const focusedArtworkId = ref(null)
const auditTabs = [
  { key: 1, label: '待审核' },
  { key: 2, label: '已通过' },
  { key: 3, label: '已驳回' }
]
const hasMore = computed(() => artworks.value.length < total.value)
const activeStatusMeta = computed(() => getArtworkAuditStatusMeta(activeStatus.value))
const emptyText = computed(() => activeStatusMeta.value.emptyText)
const { sentinelRef } = useInfiniteScroll(() => {
  if (hasMore.value) {
    fetchAuditArtworks({ append: true })
  }
})

/**
 * 作用：打开作品。
 * 输入：id（主键ID）。
 * 输出：无返回值或对应处理结果。
 */
function openArtwork(id) {
  router.push({
    path: route.path,
    query: {
      ...route.query,
      artworkId: String(id)
    }
  })
}

/**
 * 作用：跳转author。
 * 输入：id（主键ID）。
 * 输出：无返回值或对应处理结果。
 */
function goAuthor(id) {
  if (!id) return
  router.push(`/profile/${id}`)
}

/**
 * 作用：规范化作品。
 * 输入：item（当前项）。
 * 输出：对应处理结果。
 */
function normalizeArtwork(item) {
  return {
    ...item,
    coverUrl: resolveArtworkPlaceholderUrl(),
    coverMediaType: item.type === 2 ? 2 : 0,
    authorName: '加载中...',
    authorAvatar: resolveAvatarUrl(),
    rejectReason: ''
  }
}

/**
 * 作用：处理enrichArtwork相关逻辑。
 * 输入：item（当前项）。
 * 输出：无返回值或对应处理结果。
 */
async function enrichArtwork(item) {
  if (item.coverResourceId) {
    try {
      item.coverUrl = await fetchProtectedPreviewUrl(item.coverResourceId, item.type)
      item.coverMediaType = 0
    } catch {
      if (Number(item.type) === 2) {
        try {
          item.coverUrl = await resolveArtworkResourceDisplayUrl(api, {
            resourceId: item.coverResourceId,
            mediaType: 2,
            status: 1,
            mode: 'detail'
          })
          item.coverMediaType = 2
        } catch {}
      }
    }
  }

  try {
    const userSummary = await getCachedUserSummary(api, item.authorId)
    if (userSummary) {
      item.authorName = userSummary.username
      item.authorAvatar = resolveAvatarUrl(userSummary.avatar)
    }
  } catch {}

  if (Number(item.status) === 3) {
    try {
      item.rejectReason = await getCachedArtworkLatestAuditReason(api, item.id)
    } catch {}
  }
}

/**
 * 作用：解析并获取candidate预览。
 * 输入：candidate（候选对象）。
 * 输出：对应处理结果。
 */
function resolveCandidatePreview(candidate) {
  return candidate?.coverUrl || resolveArtworkPlaceholderUrl()
}

/**
 * 作用：获取protected预览url。
 * 输入：resourceId（资源ID）；artworkType。
 * 输出：对应处理结果。
 */
async function fetchProtectedPreviewUrl(resourceId, artworkType) {
  return resolveArtworkResourceDisplayUrl(api, {
    resourceId,
    mediaType: artworkType,
    status: 1,
    mode: 'thumb'
  })
}

/**
 * 作用：处理enrichDuplicateCandidates相关逻辑。
 * 输入：item（当前项）。
 * 输出：无返回值或对应处理结果。
 */
async function enrichDuplicateCandidates(item) {
  const candidates = item.duplicateCandidates || []
  await Promise.all(candidates.map(async candidate => {
    try {
      candidate.coverUrl = await fetchProtectedPreviewUrl(candidate.coverResourceId, candidate.artworkType)
      candidate.coverMediaType = 0
    } catch {
      if (Number(candidate.artworkType) === 2 && candidate.coverResourceId) {
        try {
          candidate.coverUrl = await resolveArtworkResourceDisplayUrl(api, {
            resourceId: candidate.coverResourceId,
            mediaType: 2,
            status: 1,
            mode: 'detail'
          })
          candidate.coverMediaType = 2
          return
        } catch {}
      }
      candidate.coverUrl = resolveArtworkPlaceholderUrl()
      candidate.coverMediaType = 0
    }
  }))
}

/**
 * 作用：获取审核作品。
 * 输入：结构化参数。
 * 输出：对应处理结果。
 */
async function fetchAuditArtworks({ append = false } = {}) {
  if ((append && loadingMore.value) || (!append && loading.value)) return
  const targetPage = append ? currentPage.value + 1 : 1
  if (append && !hasMore.value) return
  const requestPageSize = !append && focusedArtworkId.value ? Math.max(pageSize.value, 100) : pageSize.value

  append ? loadingMore.value = true : loading.value = true
  try {
    const res = await api.get('/artworks/audit', {
      params: {
        status: activeStatus.value,
        page: targetPage,
        pageSize: requestPageSize
      }
    })
    const pageData = res.data.data || {}
    const list = (pageData.records || []).map(normalizeArtwork)
    total.value = Number(pageData.total) || 0
    currentPage.value = Number(pageData.page) || targetPage
    pageSize.value = Number(pageData.pageSize) || requestPageSize || 10
    await primeUserSummaries(api, list.map(item => item.authorId))
    await primeArtworkLatestAuditReasons(api, list.filter(item => Number(item.status) === 3).map(item => item.id))
    await Promise.all(list.map(async item => {
      await enrichArtwork(item)
      await enrichDuplicateCandidates(item)
    }))
    artworks.value = append ? [...artworks.value, ...list] : list
    if (!append && focusedArtworkId.value) {
      await nextTick()
      scrollToFocusedArtwork()
    }
  } catch (err) {
    if (!append) {
      artworks.value = []
    }
    ElMessage.error(err?.response?.data?.message || '获取审核作品失败')
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

/**
 * 作用：切换状态。
 * 输入：status（状态值）。
 * 输出：无返回值或对应处理结果。
 */
function changeStatus(status) {
  if (activeStatus.value === status) return
  activeStatus.value = status
  artworks.value = []
  total.value = 0
  currentPage.value = 1
  fetchAuditArtworks()
}

/**
 * 作用：审核通过作品。
 * 输入：id（主键ID）。
 * 输出：无返回值或对应处理结果。
 */
async function approveArtwork(id) {
  try {
    await api.patch(`/artworks/audit/${id}/approve`)
    artworks.value = artworks.value.filter(item => item.id !== id)
    ElMessage.success('审核通过')
  } catch (err) {
    ElMessage.error(err?.response?.data?.message || '审核失败')
  }
}

/**
 * 作用：打开reject弹窗。
 * 输入：item（当前项）。
 * 输出：无返回值或对应处理结果。
 */
function openRejectDialog(item) {
  selectedArtwork.value = item
  rejectReason.value = ''
  rejectDialogVisible.value = true
}

/**
 * 作用：处理closeRejectDialog相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function closeRejectDialog() {
  rejectDialogVisible.value = false
  selectedArtwork.value = null
  rejectReason.value = ''
}

/**
 * 作用：审核驳回作品。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function rejectArtwork() {
  if (!selectedArtwork.value) return
  try {
    await api.patch(`/artworks/audit/${selectedArtwork.value.id}/reject`, {
      reason: rejectReason.value.trim()
    })
    artworks.value = artworks.value.filter(item => item.id !== selectedArtwork.value.id)
    closeRejectDialog()
    ElMessage.success('已驳回')
  } catch (err) {
    ElMessage.error(err?.response?.data?.message || '驳回失败')
  }
}

/**
 * 作用：撤销作品审核。
 * 输入：id（主键ID）。
 * 输出：无返回值或对应处理结果。
 */
async function undoArtworkAudit(id) {
  try {
    await api.patch(`/artworks/audit/${id}/undo`)
    artworks.value = artworks.value.filter(item => item.id !== id)
    ElMessage.success('已撤销审核结论')
  } catch (err) {
    ElMessage.error(err?.response?.data?.message || '撤销失败')
  }
}

/**
 * 作用：处理auditStatusLabel相关逻辑。
 * 输入：status（状态值）。
 * 输出：无返回值或对应处理结果。
 */
function auditStatusLabel(status) {
  return getArtworkAuditStatusMeta(status).text
}

/**
 * 作用：处理auditStatusClass相关逻辑。
 * 输入：status（状态值）。
 * 输出：无返回值或对应处理结果。
 */
function auditStatusClass(status) {
  return getArtworkAuditStatusMeta(status).className
}

/**
 * 作用：应用路由focus。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function applyRouteFocus() {
  const routeStatus = Number(route.query.status)
  const routeArtworkId = Number(route.query.focusArtworkId)
  if ([1, 2, 3].includes(routeStatus)) {
    activeStatus.value = routeStatus
  }
  focusedArtworkId.value = routeArtworkId || null
}

/**
 * 作用：滚动定位tofocused作品。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function scrollToFocusedArtwork() {
  if (!focusedArtworkId.value) return
  const element = document.querySelector(`[data-artwork-id="${focusedArtworkId.value}"]`)
  if (!element) return
  element.scrollIntoView({ behavior: 'smooth', block: 'center' })
}

watch(
  () => [route.query.status, route.query.focusArtworkId],
  () => {
    applyRouteFocus()
    artworks.value = []
    total.value = 0
    currentPage.value = 1
    fetchAuditArtworks()
  }
)

onMounted(() => {
  applyRouteFocus()
  fetchAuditArtworks()
})
</script>

<style scoped>
.audit-page {
  max-width: 980px;
  margin: 0 auto;
}

.audit-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 24px;
}

.audit-title {
  margin: 0;
  font-size: 28px;
  color: #222;
}

.audit-subtitle {
  margin: 6px 0 0;
  color: #8a94a6;
  font-size: 14px;
}

.audit-filter-bar {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 22px;
  padding: 12px 14px;
  background: #fff;
  border: 1px solid #edf0f5;
  border-radius: 22px;
}

.audit-tabs {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 4px;
  background: #f5f7fa;
  border-radius: 999px;
}

.audit-tab {
  padding: 9px 18px;
  border: 0;
  border-radius: 999px;
  background: transparent;
  color: #707988;
  font-size: 14px;
  font-weight: 600;
  cursor: pointer;
  transition: all 0.2s ease;
}

.audit-tab.active {
  background: #ffffff;
  color: #2e5fb8;
  box-shadow: 0 2px 10px rgba(52, 94, 184, 0.12);
}

.audit-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.audit-sentinel {
  width: 100%;
  height: 1px;
}

.audit-status-tip {
  display: flex;
  justify-content: center;
  padding: 8px 0 2px;
  color: #98a2b3;
  font-size: 13px;
}

.audit-empty {
  padding: 48px 0;
  text-align: center;
  color: #8a94a6;
  background: #fff;
  border-radius: 24px;
}

.audit-card {
  display: flex;
  gap: 18px;
  padding: 18px;
  background: #fff;
  border: 1px solid #edf0f5;
  border-radius: 24px;
}

.audit-card.is-focused {
  border-color: #b9d3ff;
  box-shadow: 0 16px 34px rgba(47, 128, 255, 0.14);
}

.audit-preview {
  position: relative;
  width: 180px;
  height: 180px;
  flex-shrink: 0;
  padding: 0;
  border: 0;
  background: transparent;
  cursor: pointer;
}

.audit-cover {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 18px;
  display: block;
}

.audit-video-tip {
  position: absolute;
  top: 10px;
  right: 10px;
  width: 28px;
  height: 28px;
  border-radius: 50%;
  background: rgba(255, 255, 255, 0.22);
  backdrop-filter: blur(16px) saturate(180%);
  -webkit-backdrop-filter: blur(16px) saturate(180%);
  border: 1px solid rgba(255, 255, 255, 0.4);
  box-shadow:
    0 10px 24px rgba(15, 23, 32, 0.18),
    inset 0 1px 0 rgba(255, 255, 255, 0.42);
  display: flex;
  align-items: center;
  justify-content: center;
}

.audit-video-triangle {
  width: 0;
  height: 0;
  border-top: 5px solid transparent;
  border-bottom: 5px solid transparent;
  border-left: 9px solid rgba(255, 255, 255, 0.98);
  margin-left: 3px;
}

.audit-body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 16px;
}

.audit-main {
  min-width: 0;
}

.audit-main-btn {
  width: 100%;
  padding: 0;
  border: 0;
  background: transparent;
  text-align: left;
  cursor: pointer;
}

.audit-topline {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.audit-title-btn {
  font-size: 20px;
  font-weight: 700;
  color: #1f2937;
}

.audit-status {
  padding: 4px 10px;
  border-radius: 999px;
  background: #eef5ff;
  color: #2f80ff;
  font-size: 12px;
  font-weight: 600;
}

.audit-status.is-approved {
  background: #e8f7ee;
  color: #157347;
}

.audit-status.is-rejected {
  background: #fff1e6;
  color: #b54708;
}

.audit-meta {
  display: flex;
  align-items: center;
  gap: 8px;
  color: #7b8698;
  font-size: 13px;
}

.audit-avatar {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  object-fit: cover;
}

.audit-author-trigger {
  cursor: pointer;
}

.audit-author-name {
  padding: 0;
  border: 0;
  background: transparent;
  color: inherit;
  font: inherit;
  cursor: pointer;
}

.audit-author-name:hover {
  color: #2f80ff;
}

.audit-dot {
  color: #c5cbd6;
}

.audit-desc {
  margin: 12px 0 0;
  color: #5f6b7c;
  line-height: 1.7;
}

.audit-reason {
  margin: 10px 0 0;
  color: #b54708;
  font-size: 13px;
  line-height: 1.6;
}

.audit-duplicate-warning {
  display: flex;
  align-items: flex-start;
  gap: 8px;
  margin-top: 10px;
  color: #8a5a1f;
  font-size: 13px;
  line-height: 1.6;
}

.audit-duplicate-content {
  min-width: 0;
}

.audit-duplicate-links {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 6px;
}

.audit-duplicate-card {
  position: relative;
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 6px;
  border: 1px solid rgba(214, 171, 95, 0.24);
  border-radius: 12px;
  background: rgba(255, 250, 242, 0.88);
  cursor: pointer;
}

.audit-duplicate-card:hover {
  background: rgba(255, 246, 232, 0.96);
  border-color: rgba(191, 137, 45, 0.34);
}

.audit-duplicate-cover {
  width: 44px;
  height: 44px;
  border-radius: 10px;
  object-fit: cover;
  flex-shrink: 0;
  background: #eceff3;
}

.audit-duplicate-link {
  color: #8b5e25;
  font-size: 12px;
  line-height: 1.5;
  text-align: left;
}

.audit-duplicate-match-count {
  flex-shrink: 0;
  margin-left: auto;
  color: #9b6b2a;
  font-size: 11px;
  line-height: 1;
}

.audit-duplicate-card:hover .audit-duplicate-link {
  color: #6d4515;
}

.audit-duplicate-video-tip {
  position: absolute;
  left: 19px;
  top: 19px;
  width: 16px;
  height: 16px;
  border-radius: 50%;
  background: rgba(17, 24, 39, 0.62);
  display: flex;
  align-items: center;
  justify-content: center;
}

.audit-duplicate-video-triangle {
  width: 0;
  height: 0;
  border-top: 4px solid transparent;
  border-bottom: 4px solid transparent;
  border-left: 6px solid rgba(255, 255, 255, 0.95);
  margin-left: 1px;
}

.audit-duplicate-tag {
  flex-shrink: 0;
  padding: 2px 8px;
  border-radius: 999px;
  background: rgba(240, 180, 64, 0.16);
  color: #a96712;
  font-size: 12px;
  font-weight: 600;
}

.audit-actions {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

.reject-panel {
  padding-top: 8px;
}

.reject-title {
  margin: 0;
  font-size: 22px;
  color: #222;
}

.reject-subtitle {
  margin: 8px 0 18px;
  color: #8a94a6;
}

.reject-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
