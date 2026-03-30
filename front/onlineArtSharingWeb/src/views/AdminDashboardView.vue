<template>
  <div class="dashboard-page">
    <div class="dashboard-header">
      <div>
        <h2 class="dashboard-title">管理员总览</h2>
        <p class="dashboard-subtitle">集中查看用户、作品、审核与举报的关键状态。</p>
      </div>
      <el-button round @click="fetchDashboard">刷新</el-button>
    </div>

    <div v-loading="loading" class="dashboard-body">
      <div class="metric-grid">
        <section v-for="item in metricCards" :key="item.key" class="metric-card">
          <div class="metric-label">{{ item.label }}</div>
          <div class="metric-value">{{ item.value }}</div>
          <div class="metric-hint">{{ item.hint }}</div>
        </section>
      </div>

      <div class="overview-grid">
        <section class="panel-card">
          <div class="panel-title">作品状态</div>
          <div class="status-list">
            <div class="status-row">
              <span>待审核</span>
              <strong>{{ dashboard.pendingArtworks || 0 }}</strong>
            </div>
            <div class="status-row">
              <span>已通过</span>
              <strong>{{ dashboard.approvedArtworks || 0 }}</strong>
            </div>
            <div class="status-row">
              <span>已驳回 / 已下架</span>
              <strong>{{ dashboard.rejectedArtworks || 0 }}</strong>
            </div>
          </div>
        </section>

        <section class="panel-card">
          <div class="panel-title">举报处理</div>
          <div class="status-list">
            <div class="status-row">
              <span>待处理</span>
              <strong>{{ dashboard.pendingReports || 0 }}</strong>
            </div>
            <div class="status-row">
              <span>已处理</span>
              <strong>{{ dashboard.processedReports || 0 }}</strong>
            </div>
            <div class="status-row">
              <span>已忽略</span>
              <strong>{{ dashboard.ignoredReports || 0 }}</strong>
            </div>
          </div>
        </section>
      </div>

      <div class="overview-grid">
        <section class="panel-card">
          <div class="panel-title">审核结果分布</div>
          <div class="dist-list">
            <div v-for="item in artworkStatusDistribution" :key="item.label" class="dist-row">
              <span class="dist-label">{{ item.label }}</span>
              <div class="dist-track">
                <span class="dist-fill dist-fill--art" :style="{ width: `${getDistributionWidth(item.value, artworkStatusMax)}%` }"></span>
              </div>
              <strong>{{ item.value }}</strong>
            </div>
          </div>
        </section>

        <section class="panel-card">
          <div class="panel-title">举报原因分布</div>
          <div class="dist-list">
            <div v-for="item in reportReasonDistribution" :key="item.label" class="dist-row">
              <span class="dist-label">{{ item.label }}</span>
              <div class="dist-track">
                <span class="dist-fill dist-fill--report" :style="{ width: `${getDistributionWidth(item.value, reportReasonMax)}%` }"></span>
              </div>
              <strong>{{ item.value }}</strong>
            </div>
          </div>
        </section>
      </div>

      <section class="panel-card trend-card">
        <div class="panel-title">最近 7 天新增趋势</div>
        <div class="trend-chart">
          <div v-for="item in trends" :key="item.label" class="trend-group">
            <div class="trend-bars">
              <div class="trend-bar trend-bar--user">
                <span :style="{ height: `${getTrendHeight(item.users)}%` }"></span>
              </div>
              <div class="trend-bar trend-bar--artwork">
                <span :style="{ height: `${getTrendHeight(item.artworks)}%` }"></span>
              </div>
              <div class="trend-bar trend-bar--report">
                <span :style="{ height: `${getTrendHeight(item.reports)}%` }"></span>
              </div>
            </div>
            <div class="trend-label">{{ item.label }}</div>
            <div class="trend-values">U {{ item.users }} / A {{ item.artworks }} / R {{ item.reports }}</div>
          </div>
        </div>
        <div class="trend-legend">
          <span><i class="legend-dot legend-dot--user"></i> 用户</span>
          <span><i class="legend-dot legend-dot--artwork"></i> 作品</span>
          <span><i class="legend-dot legend-dot--report"></i> 举报</span>
        </div>
      </section>

      <div class="overview-grid">
        <section class="panel-card">
          <div class="panel-head">
            <div class="panel-title">最近待审核作品</div>
            <button type="button" class="panel-link" @click="goAuditList">查看全部</button>
          </div>
          <div v-if="pendingArtworks.length" class="quick-list">
            <button
              v-for="item in pendingArtworks"
              :key="item.id"
              type="button"
              class="quick-item"
              @click="goPendingArtwork(item.id)"
            >
              <div class="quick-main">
                <div class="quick-title">{{ item.title || `作品 #${item.id}` }}</div>
                <div class="quick-meta">{{ item.authorName || '未知作者' }} · {{ formatDateOnly(item.createTime, '-') }}</div>
              </div>
              <span class="quick-action">去审核</span>
            </button>
          </div>
          <div v-else class="panel-empty">当前没有待审核作品</div>
        </section>

        <section class="panel-card">
          <div class="panel-head">
            <div class="panel-title">最近待处理举报</div>
            <button type="button" class="panel-link" @click="goReportList">查看全部</button>
          </div>
          <div v-if="pendingReports.length" class="quick-list">
            <button
              v-for="item in pendingReports"
              :key="item.id"
              type="button"
              class="quick-item"
              @click="goPendingReport(item.id)"
            >
              <div class="quick-main">
                <div class="quick-title">{{ item.targetTitle || `举报 #${item.id}` }}</div>
                <div class="quick-meta">{{ reportTypeLabel(item.targetType) }} · {{ reportReasonLabel(item.reasonType) }} · {{ item.reporterName || '未知用户' }}</div>
              </div>
              <span class="quick-action">去处理</span>
            </button>
          </div>
          <div v-else class="panel-empty">当前没有待处理举报</div>
        </section>
      </div>

      <section class="panel-card">
        <div class="panel-title">最近管理员操作</div>
        <div v-if="recentAdminActions.length" class="action-list">
          <div v-for="item in recentAdminActions" :key="`${item.type}-${item.action}-${item.operateTime}-${item.targetTitle}`" class="action-row">
            <div class="action-main">
              <div class="action-title">{{ item.action }} · {{ item.targetTitle || '未知对象' }}</div>
              <div class="action-meta">{{ item.adminName || '管理员' }} · {{ formatDateTime(item.operateTime, '-') }}</div>
            </div>
            <span class="action-tag" :class="`action-tag--${item.type}`">{{ item.type === 'audit' ? '审核' : '举报' }}</span>
          </div>
        </div>
        <div v-else class="panel-empty">当前还没有管理员处理记录</div>
      </section>
    </div>
  </div>
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '@/utils/api'
import { formatDateOnly, formatDateTime } from '@/utils/date'

const router = useRouter()
const loading = ref(false)
const dashboard = ref({})

const metricCards = computed(() => [
  {
    key: 'users',
    label: '总用户数',
    value: dashboard.value.totalUsers || 0,
    hint: `今日新增 ${dashboard.value.todayNewUsers || 0}，封禁 ${dashboard.value.bannedUsers || 0}`
  },
  {
    key: 'artworks',
    label: '总作品数',
    value: dashboard.value.totalArtworks || 0,
    hint: `今日新增 ${dashboard.value.todayNewArtworks || 0}`
  },
  {
    key: 'reports',
    label: '举报总量',
    value: dashboard.value.totalReports || 0,
    hint: `待处理 ${dashboard.value.pendingReports || 0}`
  },
  {
    key: 'audit',
    label: '审核队列',
    value: dashboard.value.pendingArtworks || 0,
    hint: `已通过 ${dashboard.value.approvedArtworks || 0} / 已驳回 ${dashboard.value.rejectedArtworks || 0}`
  }
])

const trends = computed(() => dashboard.value.recentTrends || [])
const artworkStatusDistribution = computed(() => dashboard.value.artworkStatusDistribution || [])
const reportReasonDistribution = computed(() => dashboard.value.reportReasonDistribution || [])
const pendingArtworks = computed(() => dashboard.value.recentPendingArtworks || [])
const pendingReports = computed(() => dashboard.value.recentPendingReports || [])
const recentAdminActions = computed(() => dashboard.value.recentAdminActions || [])
const maxTrendValue = computed(() => {
  const values = trends.value.flatMap(item => [item.users || 0, item.artworks || 0, item.reports || 0])
  return Math.max(...values, 1)
})
const artworkStatusMax = computed(() => Math.max(...artworkStatusDistribution.value.map(item => Number(item.value) || 0), 1))
const reportReasonMax = computed(() => Math.max(...reportReasonDistribution.value.map(item => Number(item.value) || 0), 1))

/**
 * 作用：获取趋势height。
 * 输入：value。
 * 输出：对应处理结果。
 */
function getTrendHeight(value) {
  return Math.max((Number(value) || 0) / maxTrendValue.value * 100, 6)
}

/**
 * 作用：获取distributionwidth。
 * 输入：value；max。
 * 输出：对应处理结果。
 */
function getDistributionWidth(value, max) {
  return Math.max((Number(value) || 0) / Math.max(Number(max) || 1, 1) * 100, 8)
}

/**
 * 作用：处理reportTypeLabel相关逻辑。
 * 输入：type。
 * 输出：无返回值或对应处理结果。
 */
function reportTypeLabel(type) {
  if (Number(type) === 1) return '作品'
  if (Number(type) === 2) return '用户'
  if (Number(type) === 3) return '评论'
  return '未知'
}

/**
 * 作用：处理reportReasonLabel相关逻辑。
 * 输入：type。
 * 输出：无返回值或对应处理结果。
 */
function reportReasonLabel(type) {
  if (Number(type) === 1) return '色情'
  if (Number(type) === 2) return '广告'
  if (Number(type) === 3) return '侵权'
  if (Number(type) === 4) return '谩骂'
  return '其他'
}

/**
 * 作用：跳转审核list。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function goAuditList() {
  router.push({ path: '/audit', query: { status: '1' } })
}

/**
 * 作用：跳转待处理作品。
 * 输入：artworkId（作品ID）。
 * 输出：无返回值或对应处理结果。
 */
function goPendingArtwork(artworkId) {
  router.push({ path: '/audit', query: { status: '1', focusArtworkId: String(artworkId) } })
}

/**
 * 作用：跳转举报list。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function goReportList() {
  router.push({ path: '/reports/manage', query: { status: '0' } })
}

/**
 * 作用：跳转待处理举报。
 * 输入：reportId（举报ID）。
 * 输出：无返回值或对应处理结果。
 */
function goPendingReport(reportId) {
  router.push({ path: '/reports/manage', query: { status: '0', reportId: String(reportId) } })
}

/**
 * 作用：获取看板。
 * 输入：无。
 * 输出：对应处理结果。
 */
async function fetchDashboard() {
  loading.value = true
  try {
    const res = await api.get('/admin/dashboard')
    dashboard.value = res.data.data || {}
  } catch (err) {
    ElMessage.error(err?.response?.data?.message || '获取管理员总览失败')
  } finally {
    loading.value = false
  }
}

onMounted(fetchDashboard)
</script>

<style scoped>
.dashboard-page {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.dashboard-header {
  display: flex;
  justify-content: space-between;
  align-items: flex-start;
  gap: 16px;
}

.dashboard-title {
  margin: 0;
  font-size: 28px;
  font-weight: 700;
  color: #1f2937;
}

.dashboard-subtitle {
  margin: 8px 0 0;
  color: #6b7280;
  font-size: 14px;
}

.dashboard-body {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.metric-grid {
  display: grid;
  grid-template-columns: repeat(4, minmax(0, 1fr));
  gap: 16px;
}

.metric-card,
.panel-card {
  border: 1px solid #edf1f6;
  border-radius: 22px;
  background: #fff;
  padding: 18px 20px;
}

.metric-label,
.panel-title {
  color: #667085;
  font-size: 14px;
}

.metric-value {
  margin-top: 10px;
  font-size: 32px;
  font-weight: 700;
  color: #111827;
}

.metric-hint {
  margin-top: 8px;
  color: #98a2b3;
  font-size: 13px;
}

.overview-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.status-list {
  margin-top: 14px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.status-row {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 12px 14px;
  border-radius: 16px;
  background: #f8fafc;
  color: #334155;
}

.status-row strong {
  font-size: 20px;
  color: #111827;
}

.trend-card {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.trend-chart {
  display: grid;
  grid-template-columns: repeat(7, minmax(0, 1fr));
  gap: 14px;
  align-items: end;
}

.trend-group {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10px;
}

.trend-bars {
  width: 100%;
  height: 180px;
  display: flex;
  align-items: end;
  justify-content: center;
  gap: 8px;
}

.trend-bar {
  flex: 1;
  max-width: 20px;
  height: 100%;
  display: flex;
  align-items: end;
}

.trend-bar span {
  width: 100%;
  min-height: 8px;
  border-radius: 999px 999px 8px 8px;
}

.trend-bar--user span {
  background: linear-gradient(180deg, #60a5fa 0%, #2563eb 100%);
}

.trend-bar--artwork span {
  background: linear-gradient(180deg, #34d399 0%, #059669 100%);
}

.trend-bar--report span {
  background: linear-gradient(180deg, #fda4af 0%, #e11d48 100%);
}

.trend-label {
  font-size: 13px;
  color: #475467;
}

.trend-values {
  font-size: 12px;
  color: #98a2b3;
}

.trend-legend {
  display: flex;
  gap: 18px;
  color: #667085;
  font-size: 13px;
}

.dist-list {
  margin-top: 14px;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.dist-row {
  display: grid;
  grid-template-columns: 90px minmax(0, 1fr) 44px;
  align-items: center;
  gap: 12px;
}

.dist-label {
  color: #475467;
  font-size: 13px;
}

.dist-track {
  height: 10px;
  background: #edf2f7;
  border-radius: 999px;
  overflow: hidden;
}

.dist-fill {
  display: block;
  height: 100%;
  border-radius: 999px;
}

.dist-fill--art {
  background: linear-gradient(90deg, #60a5fa 0%, #2563eb 100%);
}

.dist-fill--report {
  background: linear-gradient(90deg, #fb7185 0%, #e11d48 100%);
}

.panel-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.panel-link {
  border: none;
  background: transparent;
  color: #2563eb;
  font-size: 13px;
  cursor: pointer;
}

.quick-list {
  margin-top: 14px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.quick-item {
  border: 1px solid #edf1f6;
  background: #fbfcfe;
  border-radius: 16px;
  padding: 12px 14px;
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  text-align: left;
  cursor: pointer;
}

.quick-main {
  min-width: 0;
}

.quick-title {
  color: #111827;
  font-size: 14px;
  font-weight: 600;
}

.quick-meta {
  margin-top: 6px;
  color: #98a2b3;
  font-size: 12px;
}

.quick-action {
  flex-shrink: 0;
  color: #2563eb;
  font-size: 13px;
}

.panel-empty {
  margin-top: 14px;
  color: #98a2b3;
  font-size: 13px;
}

.action-list {
  margin-top: 14px;
  display: flex;
  flex-direction: column;
  gap: 10px;
}

.action-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
  padding: 12px 14px;
  border: 1px solid #edf1f6;
  border-radius: 16px;
  background: #fbfcfe;
}

.action-title {
  color: #111827;
  font-size: 14px;
  font-weight: 600;
}

.action-meta {
  margin-top: 6px;
  color: #98a2b3;
  font-size: 12px;
}

.action-tag {
  flex-shrink: 0;
  padding: 5px 10px;
  border-radius: 999px;
  font-size: 12px;
}

.action-tag--audit {
  background: #eaf2ff;
  color: #2563eb;
}

.action-tag--report {
  background: #fff1f2;
  color: #e11d48;
}

.legend-dot {
  display: inline-block;
  width: 10px;
  height: 10px;
  border-radius: 50%;
  margin-right: 6px;
}

.legend-dot--user {
  background: #3b82f6;
}

.legend-dot--artwork {
  background: #10b981;
}

.legend-dot--report {
  background: #e11d48;
}

@media (max-width: 1100px) {
  .metric-grid,
  .overview-grid {
    grid-template-columns: 1fr 1fr;
  }
}

@media (max-width: 760px) {
  .metric-grid,
  .overview-grid,
  .trend-chart {
    grid-template-columns: 1fr;
  }

  .trend-bars {
    height: 120px;
  }
}
</style>
