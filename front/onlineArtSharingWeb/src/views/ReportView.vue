<template>
  <div class="report-page">
    <AdminPageHeader
      title="举报处理"
      subtitle="查看用户举报，并支持撤销之前的处理结论后重新判定。"
    />

    <div class="report-filter-bar">
      <AdminFilterTabs
        :model-value="activeStatus"
        :items="tabs"
        @update:modelValue="changeStatus"
      />

      <el-select
        v-model="reasonType"
        class="report-reason-select"
        clearable
        placeholder="全部原因"
        @change="fetchPendingReports"
      >
        <el-option label="色情低俗" :value="1" />
        <el-option label="广告营销" :value="2" />
        <el-option label="侵权抄袭" :value="3" />
        <el-option label="谩骂攻击" :value="4" />
      </el-select>

      <el-input
        v-model="keyword"
        class="report-search-input"
        clearable
        placeholder="搜索作品名或举报人"
        @keyup.enter="fetchPendingReports"
        @clear="fetchPendingReports"
      />
    </div>

    <div v-loading="loading" class="report-list">
      <EmptyState v-if="!loading && reports.length === 0" class="report-empty" tone="card" :text="emptyText" />

      <AdminModerationCard
        v-for="item in reports"
        :key="item.id"
        class="report-card"
        :focused="focusedReportId === item.id"
        :focus-id="item.id"
        focus-type="report"
      >
        <template #preview>
          <button class="report-preview" type="button" @click="openTarget(item)">
            <ArtworkMedia
              class="report-cover"
              :src="resolveTargetPreview(item)"
              :media-type="isVideoTarget(item) ? 2 : 0"
              :aspect-ratio="1"
            />
          </button>
        </template>

          <button class="report-main report-main-btn" type="button" @click="openTarget(item)">
            <div class="report-topline">
              <span class="report-target-btn">
                {{ item.targetTitle || defaultTargetTitle(item.targetType) }}
              </span>
              <span class="report-status" :class="statusClass(item.status)">{{ formatStatus(item.status) }}</span>
            </div>

            <div class="report-meta">
              <img :src="item.reporterAvatarUrl" alt="avatar" class="report-avatar report-reporter-trigger" @click.stop="goReporter(item.reporterId)" @error="applyDefaultAvatar" />
              <button class="reporter-name reporter-trigger-btn" type="button" @click.stop="goReporter(item.reporterId)">
                {{ item.reporterName || '匿名用户' }}
              </button>
              <span class="report-dot">举报了</span>
              <span>{{ buildTargetMeta(item) }}</span>
              <span class="report-dot">·</span>
              <span>{{ formatDate(item.createTime) }}</span>
            </div>

            <div class="report-reason-line">
              <span class="reason-tag">{{ formatReason(item.reasonType) }}</span>
              <span v-if="item.tookDownArtwork || item.processedAction === 'ARTWORK_REJECT'" class="result-tag">处理并下架</span>
              <span v-else-if="item.processedAction === 'COMMENT_DELETE'" class="result-tag is-plain">已删评</span>
              <span v-else-if="item.processedAction === 'USER_BAN'" class="result-tag is-danger">已封禁</span>
              <span v-else-if="activeStatus === 1" class="result-tag is-plain">仅处理</span>
              <span v-else-if="activeStatus === 2" class="result-tag is-muted">已忽略</span>
              <span class="report-id">#{{ item.id }}</span>
            </div>

            <p class="report-content">{{ item.content || '未填写补充说明' }}</p>
            <p v-if="item.evidenceInfo" class="report-evidence">
              <span class="report-evidence-label">权属线索</span>
              <span>{{ item.evidenceInfo }}</span>
            </p>
            <p v-if="item.processRemark && activeStatus !== 0" class="report-process-remark">
              <span class="report-evidence-label">处理备注</span>
              <span>{{ item.processRemark }}</span>
            </p>
            <p v-if="item.processedTime && activeStatus !== 0" class="report-processed-time">
              处理时间：{{ formatDate(item.processedTime) }}
            </p>
          </button>

        <template #actions>
          <div class="report-actions">
            <template v-if="activeStatus === 0 && item.targetType === 1">
              <el-button type="danger" plain round @click="openRejectDialog(item)">处理并下架</el-button>
            </template>
            <template v-if="activeStatus === 0 && item.targetType === 2">
              <el-button type="danger" plain round @click="processCommentReport(item.id)">删除评论</el-button>
            </template>
            <template v-if="activeStatus === 0 && item.targetType === 3">
              <el-button type="danger" plain round @click="processUserReport(item.id)">封禁用户</el-button>
            </template>
            <template v-if="activeStatus === 0">
              <el-button type="info" plain round @click="processReport(item.id, 2)">忽略</el-button>
              <el-button type="primary" round @click="processReport(item.id, 1)">标记已处理</el-button>
            </template>
            <el-button v-else type="warning" plain round @click="undoProcess(item.id)">撤销并重新判定</el-button>
          </div>
        </template>
      </AdminModerationCard>

      <div ref="sentinelRef" class="report-sentinel"></div>
      <LoadMoreState
        :loading="loadingMore"
        :finished="!hasMore && reports.length > 0"
        loading-text="正在加载更多举报..."
        finished-text="已经到底了"
      />
    </div>

    <el-dialog v-model="rejectDialogVisible" width="520px" :show-close="false">
      <div class="reject-panel">
        <h3 class="reject-title">处理举报并下架作品</h3>
        <p class="reject-subtitle">{{ selectedReport?.targetTitle || '未选择作品' }}</p>
        <el-input
          v-model="rejectReason"
          type="textarea"
          :rows="5"
          maxlength="200"
          show-word-limit
          placeholder="填写下架原因，作者会在通知和作品驳回提示中看到"
        />
        <el-input
          v-model="processRemark"
          class="reject-remark-input"
          type="textarea"
          :rows="3"
          maxlength="255"
          show-word-limit
          placeholder="填写管理员处理备注，便于后续复核和追踪"
        />
      </div>
      <template #footer>
        <div class="reject-footer">
          <el-button round @click="closeRejectDialog">取消</el-button>
          <el-button type="danger" round @click="rejectArtworkByReport">确认下架</el-button>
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
import { resolveArtworkImagePreviewUrl, resolveArtworkPlaceholderUrl } from '@/utils/artworkMedia'
import { formatDateTime as formatDate } from '@/utils/date'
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
const reports = ref([])
const currentPage = ref(1)
const pageSize = ref(10)
const total = ref(0)
const loadingMore = ref(false)
const activeStatus = ref(0)
const keyword = ref('')
const reasonType = ref(undefined)
const rejectDialogVisible = ref(false)
const selectedReport = ref(null)
const rejectReason = ref('')
const processRemark = ref('')
const focusedReportId = ref(null)
const tabs = [
  { key: 0, label: '待处理' },
  { key: 1, label: '已处理' },
  { key: 2, label: '已忽略' }
]
const hasMore = computed(() => reports.value.length < total.value)
const { sentinelRef } = useInfiniteScroll(() => {
  if (hasMore.value) {
    fetchPendingReports({ append: true })
  }
})

const emptyText = computed(() => {
  if (activeStatus.value === 1) return '当前没有已处理举报'
  if (activeStatus.value === 2) return '当前没有已忽略举报'
  return '当前没有待处理举报'
})

/**
 * 作用：格式化原因。
 * 输入：reasonType。
 * 输出：对应处理结果。
 */
function formatReason(reasonType) {
  const mapping = {
    1: '色情低俗',
    2: '广告营销',
    3: '侵权抄袭',
    4: '谩骂攻击'
  }
  return mapping[reasonType] || '其他原因'
}

/**
 * 作用：格式化状态。
 * 输入：status（状态值）。
 * 输出：对应处理结果。
 */
function formatStatus(status) {
  if (status === 1) return '已处理'
  if (status === 2) return '已忽略'
  return '待处理'
}

/**
 * 作用：处理statusClass相关逻辑。
 * 输入：status（状态值）。
 * 输出：无返回值或对应处理结果。
 */
function statusClass(status) {
  if (status === 1) return 'is-processed'
  if (status === 2) return 'is-ignored'
  return ''
}

/**
 * 作用：切换状态。
 * 输入：status（状态值）。
 * 输出：无返回值或对应处理结果。
 */
function changeStatus(status) {
  if (activeStatus.value === status) return
  activeStatus.value = status
  reports.value = []
  total.value = 0
  currentPage.value = 1
  fetchPendingReports()
}

/**
 * 作用：打开作品。
 * 输入：id（主键ID）。
 * 输出：无返回值或对应处理结果。
 */
function openArtwork(id) {
  if (!id) return
  router.push({
    path: route.path,
    query: {
      ...route.query,
      artworkId: String(id)
    }
  })
}

/**
 * 作用：打开目标。
 * 输入：item（当前项）。
 * 输出：无返回值或对应处理结果。
 */
function openTarget(item) {
  if (item.targetType === 3) {
    router.push(`/profile/${item.targetId}`)
    return
  }

  if (item.targetType === 2 && item.targetArtworkId) {
    router.push({
      path: route.path,
      query: {
        ...route.query,
        artworkId: String(item.targetArtworkId),
        commentId: String(item.targetId)
      }
    })
    return
  }

  openArtwork(item.targetId)
}

/**
 * 作用：跳转reporter。
 * 输入：id（主键ID）。
 * 输出：无返回值或对应处理结果。
 */
function goReporter(id) {
  if (!id) return
  router.push(`/profile/${id}`)
}

/**
 * 作用：处理defaultTargetTitle相关逻辑。
 * 输入：targetType。
 * 输出：无返回值或对应处理结果。
 */
function defaultTargetTitle(targetType) {
  if (targetType === 2) return '评论内容'
  if (targetType === 3) return '用户主页'
  return '未知作品'
}

/**
 * 作用：构建目标meta。
 * 输入：item（当前项）。
 * 输出：对应处理结果。
 */
function buildTargetMeta(item) {
  if (item.targetType === 2) {
    return `${item.targetAuthorName || '未知用户'} 的评论`
  }
  if (item.targetType === 3) {
    return '该用户主页'
  }
  return `${item.targetAuthorName || '未知作者'} 的作品`
}

/**
 * 作用：解析并获取目标预览。
 * 输入：item（当前项）。
 * 输出：对应处理结果。
 */
function resolveTargetPreview(item) {
  if (item.targetType === 3) {
    return resolveAvatarUrl(item.targetAvatar)
  }
  return item.coverUrl
}

/**
 * 作用：处理isVideoTarget相关逻辑。
 * 输入：item（当前项）。
 * 输出：布尔判断结果。
 */
function isVideoTarget(item) {
  return item.targetType !== 3 && Number(item.targetArtworkType) === 2
}

/**
 * 作用：规范化举报。
 * 输入：item（当前项）。
 * 输出：对应处理结果。
 */
function normalizeReport(item) {
  return {
    ...item,
    coverUrl: resolveArtworkPlaceholderUrl(),
    reporterAvatarUrl: resolveAvatarUrl(item.reporterAvatar)
  }
}

/**
 * 作用：处理enrichReport相关逻辑。
 * 输入：item（当前项）。
 * 输出：无返回值或对应处理结果。
 */
async function enrichReport(item) {
  if (!item.targetCoverResourceId) return
  try {
    item.coverUrl = resolveArtworkImagePreviewUrl(item.targetCoverResourceId, 'thumb')
  } catch {}
}

/**
 * 作用：获取待处理举报。
 * 输入：结构化参数。
 * 输出：对应处理结果。
 */
async function fetchPendingReports({ append = false } = {}) {
  if ((append && loadingMore.value) || (!append && loading.value)) return
  const targetPage = append ? currentPage.value + 1 : 1
  if (append && !hasMore.value) return
  const requestPageSize = !append && focusedReportId.value ? Math.max(pageSize.value, 100) : pageSize.value

  append ? loadingMore.value = true : loading.value = true
  try {
    const res = await api.get('/reports/admin', {
      params: {
        status: activeStatus.value,
        keyword: keyword.value.trim() || undefined,
        reasonType: reasonType.value,
        page: targetPage,
        pageSize: requestPageSize
      }
    })
    const pageData = res.data.data || {}
    const list = (pageData.records || []).map(normalizeReport)
    total.value = Number(pageData.total) || 0
    currentPage.value = Number(pageData.page) || targetPage
    pageSize.value = Number(pageData.pageSize) || requestPageSize || 10
    await Promise.all(list.map(enrichReport))
    reports.value = append ? [...reports.value, ...list] : list
    if (!append && focusedReportId.value) {
      await nextTick()
      scrollToFocusedReport()
    }
  } catch (err) {
    if (!append) {
      reports.value = []
    }
    ElMessage.error(err?.response?.data?.message || '获取举报列表失败')
  } finally {
    loading.value = false
    loadingMore.value = false
  }
}

/**
 * 作用：处理processReport相关逻辑。
 * 输入：id（主键ID）；status（状态值）。
 * 输出：无返回值或对应处理结果。
 */
async function processReport(id, status) {
  try {
    await api.patch(`/reports/${id}/process`, { status, processRemark: '' })
    reports.value = reports.value.filter(item => item.id !== id)
    ElMessage.success(status === 1 ? '已标记为处理完成' : '已忽略该举报')
  } catch (err) {
    ElMessage.error(err?.response?.data?.message || '处理举报失败')
  }
}

/**
 * 作用：处理processCommentReport相关逻辑。
 * 输入：id（主键ID）。
 * 输出：无返回值或对应处理结果。
 */
async function processCommentReport(id) {
  try {
    await api.patch(`/reports/${id}/process`, {
      status: 1,
      deleteComment: true,
      processRemark: ''
    })
    reports.value = reports.value.filter(item => item.id !== id)
    ElMessage.success('已删除评论并完成处理')
  } catch (err) {
    ElMessage.error(err?.response?.data?.message || '处理失败')
  }
}

/**
 * 作用：处理processUserReport相关逻辑。
 * 输入：id（主键ID）。
 * 输出：无返回值或对应处理结果。
 */
async function processUserReport(id) {
  try {
    await api.patch(`/reports/${id}/process`, {
      status: 1,
      banUser: true,
      processRemark: ''
    })
    reports.value = reports.value.filter(item => item.id !== id)
    ElMessage.success('已封禁用户并完成处理')
  } catch (err) {
    ElMessage.error(err?.response?.data?.message || '处理失败')
  }
}

/**
 * 作用：撤销process。
 * 输入：id（主键ID）。
 * 输出：无返回值或对应处理结果。
 */
async function undoProcess(id) {
  try {
    await api.patch(`/reports/${id}/undo`)
    reports.value = reports.value.filter(item => item.id !== id)
    ElMessage.success('已撤销，举报重新回到待处理')
  } catch (err) {
    ElMessage.error(err?.response?.data?.message || '撤销失败')
  }
}

/**
 * 作用：打开reject弹窗。
 * 输入：item（当前项）。
 * 输出：无返回值或对应处理结果。
 */
function openRejectDialog(item) {
  selectedReport.value = item
  rejectReason.value = ''
  processRemark.value = ''
  rejectDialogVisible.value = true
}

/**
 * 作用：处理closeRejectDialog相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function closeRejectDialog() {
  rejectDialogVisible.value = false
  selectedReport.value = null
  rejectReason.value = ''
  processRemark.value = ''
}

/**
 * 作用：审核驳回作品by举报。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function rejectArtworkByReport() {
  if (!selectedReport.value) return
  try {
    await api.patch(`/reports/${selectedReport.value.id}/process`, {
      status: 1,
      rejectArtwork: true,
      reason: rejectReason.value.trim(),
      processRemark: processRemark.value.trim()
    })
    reports.value = reports.value.filter(item => item.id !== selectedReport.value.id)
    closeRejectDialog()
    ElMessage.success('已处理举报并下架作品')
  } catch (err) {
    ElMessage.error(err?.response?.data?.message || '下架失败')
  }
}

/**
 * 作用：应用路由focus。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function applyRouteFocus() {
  const routeStatus = Number(route.query.status)
  const routeReportId = Number(route.query.reportId)

  if ([0, 1, 2].includes(routeStatus)) {
    activeStatus.value = routeStatus
  }
  focusedReportId.value = routeReportId || null
}

/**
 * 作用：滚动定位tofocused举报。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function scrollToFocusedReport() {
  if (!focusedReportId.value) return
  const element = document.querySelector(`[data-report-id="${focusedReportId.value}"]`)
  if (!element) return
  element.scrollIntoView({ behavior: 'smooth', block: 'center' })
}

watch(
  () => [route.query.status, route.query.reportId],
  () => {
    applyRouteFocus()
    reports.value = []
    total.value = 0
    currentPage.value = 1
    fetchPendingReports()
  }
)

onMounted(() => {
  applyRouteFocus()
  fetchPendingReports()
})
</script>

<style scoped>
.report-page {
  max-width: 980px;
  margin: 0 auto;
}

.report-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 24px;
}

.report-title {
  margin: 0;
  font-size: 28px;
  color: #222;
}

.report-subtitle {
  margin: 6px 0 0;
  color: #8a94a6;
  font-size: 14px;
}

.report-list {
  display: flex;
  flex-direction: column;
  gap: 16px;
}

.report-sentinel {
  width: 100%;
  height: 1px;
}

.report-status-tip {
  display: flex;
  justify-content: center;
  padding: 8px 0 2px;
  color: #98a2b3;
  font-size: 13px;
}

.report-filter-bar {
  display: flex;
  align-items: center;
  gap: 14px;
  margin-bottom: 22px;
  padding: 12px 14px;
  background: #fff;
  border: 1px solid #edf0f5;
  border-radius: 22px;
}

.report-reason-select {
  width: 180px;
}

.report-tabs {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  gap: 6px;
  padding: 4px;
  background: #f5f7fa;
  border-radius: 999px;
  flex-shrink: 0;
}

.report-tab {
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

.report-tab.active {
  background: #ffffff;
  color: #2e5fb8;
  box-shadow: 0 2px 10px rgba(52, 94, 184, 0.12);
}

.report-search-input {
  flex: 1;
  min-width: 240px;
}

.report-reason-select :deep(.el-select__wrapper),
.report-search-input :deep(.el-input__wrapper) {
  min-height: 42px;
  border-radius: 16px;
  box-shadow: none;
  background: #f7f9fc;
}

.report-reason-select :deep(.el-select__wrapper.is-focused),
.report-search-input :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  box-shadow: 0 0 0 1px #8fb2ff inset;
}

.report-empty {
  padding: 48px 0;
  text-align: center;
  color: #8a94a6;
  background: #fff;
  border-radius: 24px;
}

.report-card {
  display: flex;
  gap: 18px;
  padding: 18px;
  background: #fff;
  border: 1px solid #edf0f5;
  border-radius: 24px;
}

.report-card.is-focused {
  border-color: #b9d3ff;
  box-shadow: 0 16px 34px rgba(47, 128, 255, 0.14);
}

.report-preview {
  position: relative;
  width: 180px;
  height: 180px;
  flex-shrink: 0;
  padding: 0;
  border: 0;
  background: transparent;
  cursor: pointer;
}

.report-cover {
  width: 100%;
  height: 100%;
  object-fit: cover;
  border-radius: 18px;
  display: block;
}

.report-video-tip {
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

.report-video-triangle {
  width: 0;
  height: 0;
  border-top: 5px solid transparent;
  border-bottom: 5px solid transparent;
  border-left: 9px solid rgba(255, 255, 255, 0.98);
  margin-left: 3px;
}

.report-body {
  flex: 1;
  min-width: 0;
  display: flex;
  flex-direction: column;
  justify-content: space-between;
  gap: 16px;
}

.report-main {
  min-width: 0;
}

.report-main-btn {
  width: 100%;
  padding: 0;
  border: 0;
  background: transparent;
  text-align: left;
  cursor: pointer;
}

.report-topline {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
}

.report-target-btn {
  color: #1f2329;
  font-size: 20px;
  font-weight: 700;
}

.report-status {
  padding: 4px 10px;
  border-radius: 999px;
  background: #eff5ff;
  color: #3d74ff;
  font-size: 12px;
}

.report-status.is-processed {
  background: #edf8f1;
  color: #2e8b57;
}

.report-status.is-ignored {
  background: #f5f6f8;
  color: #7a8597;
}

.report-meta {
  display: flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  color: #6f7785;
  font-size: 13px;
  margin-bottom: 12px;
}

.report-avatar {
  width: 24px;
  height: 24px;
  border-radius: 50%;
  object-fit: cover;
}

.report-reporter-trigger {
  cursor: pointer;
}

.reporter-trigger-btn {
  padding: 0;
  border: 0;
  background: transparent;
  color: inherit;
  font: inherit;
  cursor: pointer;
}

.reporter-trigger-btn:hover {
  color: #2f80ff;
}

.report-dot {
  color: #b7bfca;
}

.report-reason-line {
  display: flex;
  align-items: center;
  gap: 10px;
  margin-bottom: 10px;
}

.reason-tag {
  display: inline-flex;
  align-items: center;
  padding: 4px 10px;
  border-radius: 999px;
  background: #f4f6f9;
  color: #566074;
  font-size: 12px;
}

.report-id {
  color: #9aa3b2;
  font-size: 12px;
}

.result-tag {
  display: inline-flex;
  align-items: center;
  padding: 4px 10px;
  border-radius: 999px;
  background: #fceee8;
  color: #c45a33;
  font-size: 12px;
}

.result-tag.is-plain {
  background: #edf4ff;
  color: #4d74c7;
}

.result-tag.is-danger {
  background: #fdeeee;
  color: #c25555;
}

.result-tag.is-muted {
  background: #f3f4f6;
  color: #7c8698;
}

.report-content {
  margin: 0;
  color: #3c4657;
  line-height: 1.7;
  white-space: pre-wrap;
}

.report-evidence,
.report-process-remark,
.report-processed-time {
  margin: 10px 0 0;
  color: #5f697b;
  font-size: 13px;
  line-height: 1.7;
  white-space: pre-wrap;
}

.report-evidence-label {
  display: inline-block;
  margin-right: 8px;
  color: #8a94a6;
}

.report-actions {
  display: flex;
  flex-wrap: wrap;
  gap: 10px;
  justify-content: flex-end;
}

.reject-panel {
  padding-top: 4px;
}

.reject-title {
  margin: 0 0 8px;
  font-size: 20px;
  color: #1f2329;
}

.reject-subtitle {
  margin: 0 0 18px;
  color: #8a94a6;
  font-size: 14px;
}

.reject-remark-input {
  margin-top: 12px;
}

.reject-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

@media (max-width: 860px) {
  .report-filter-bar {
    align-items: stretch;
    flex-wrap: wrap;
  }

  .report-tabs {
    width: 100%;
  }

  .report-tab {
    flex: 1;
  }

  .report-reason-select,
  .report-search-input {
    width: 100%;
    max-width: none;
  }

  .report-card {
    flex-direction: column;
  }

  .report-preview {
    width: 100%;
    height: 220px;
  }

  .report-actions {
    justify-content: flex-start;
  }
}
</style>
