<template>
  <el-header class="header">
    <div class="logo" @click="backToArtworkList">
      <span class="logo-title">小蓝书</span>
    </div>

    <div class="header-comment-input">
      <el-popover
        placement="bottom"
        :width="560"
        trigger="click"
        popper-class="search-history-popover"
        :visible="historyVisible"
      >
        <template #reference>
          <el-input
            v-model="headerComment"
            placeholder="搜索"
            size="small"
            class="fake-header-input"
            :suffix-icon="Search"
            @keyup.enter="submitHeaderComment"
            @focus="openHistory"
            @click="openHistory"
            clearable
          />
        </template>

        <div class="history-panel">
          <div class="history-header">
            <span class="history-title">搜索历史</span>
            <button
              v-if="searchHistory.length"
              type="button"
              class="history-clear"
              @click="clearHistory"
            >
              清空
            </button>
          </div>

          <div v-if="searchHistory.length" class="history-list">
            <button
              v-for="item in searchHistory"
              :key="item"
              type="button"
              class="history-item"
              @click="applyHistory(item)"
            >
              <span class="history-text">{{ item }}</span>
              <el-icon class="history-remove" @click.stop="removeHistoryItem(item)">
                <Close />
              </el-icon>
            </button>
          </div>

          <div v-else class="history-empty">
            暂无搜索记录
          </div>
        </div>
      </el-popover>
    </div>
  </el-header>
</template>


<script setup>
import { computed, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Close, Search } from '@element-plus/icons-vue'

const router = useRouter()
const route = useRoute()
const headerComment = ref(route.query.keyword || '')
const historyVisible = ref(false)
const historyKey = 'artwork-search-history'
const searchHistory = ref(loadHistory())

/**
 * 作用：提交header评论。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function submitHeaderComment() {
  const keyword = headerComment.value.trim()
  if (!keyword) return

  saveHistory(keyword)
  historyVisible.value = false

  router.push({
    path: '/search',
    query: { keyword }
  })
}

/**
 * 作用：处理backToArtworkList相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function backToArtworkList() {
  headerComment.value = ''
  historyVisible.value = false
  router.push('/artworks')
}

/**
 * 作用：打开history。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function openHistory() {
  historyVisible.value = true
}

/**
 * 作用：应用history。
 * 输入：keyword（关键词）。
 * 输出：无返回值或对应处理结果。
 */
function applyHistory(keyword) {
  headerComment.value = keyword
  submitHeaderComment()
}

/**
 * 作用：移除historyitem。
 * 输入：keyword（关键词）。
 * 输出：无返回值或对应处理结果。
 */
function removeHistoryItem(keyword) {
  searchHistory.value = searchHistory.value.filter(item => item !== keyword)
  localStorage.setItem(historyKey, JSON.stringify(searchHistory.value))
}

/**
 * 作用：清空history。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function clearHistory() {
  searchHistory.value = []
  localStorage.removeItem(historyKey)
}

/**
 * 作用：加载history。
 * 输入：无。
 * 输出：对应处理结果。
 */
function loadHistory() {
  try {
    const raw = localStorage.getItem(historyKey)
    const list = raw ? JSON.parse(raw) : []
    return Array.isArray(list) ? list : []
  } catch {
    return []
  }
}

/**
 * 作用：保存history。
 * 输入：keyword（关键词）。
 * 输出：无返回值或对应处理结果。
 */
function saveHistory(keyword) {
  const next = [keyword, ...searchHistory.value.filter(item => item !== keyword)].slice(0, 8)
  searchHistory.value = next
  localStorage.setItem(historyKey, JSON.stringify(next))
}

watch(() => route.query.keyword, (value) => {
  headerComment.value = typeof value === 'string' ? value : ''
}, { immediate: true })

watch(() => route.fullPath, () => {
  historyVisible.value = false
})
</script>
<style scoped>
.header {
  display: flex;
  align-items: center;
  height: 60px;
  padding: 0 24px;
  background: #ffffff;
}

.logo {
  display: inline-flex;
  align-items: center;
  justify-content: center;
  min-width: 76px;
  height: 32px;
  padding: 0 14px;
  border-radius: 999px;
  cursor: pointer;
  background: linear-gradient(135deg, #2f80ff 0%, #1d5fe3 100%);
  box-shadow: 0 5px 14px rgba(29, 95, 227, 0.14);
  flex-shrink: 0;
}

.logo-title {
  color: #fff;
  font-size: 15px;
  font-weight: 700;
  letter-spacing: 0.02em;
  font-family: "STKaiti", "Kaiti SC", "DFKai-SB", "KaiTi", serif;
}

.user-area {
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 15px;
}

.search-box {
  flex: 1;
  display: flex;
  justify-content: center;
  padding: 0 20px;
}
.search-input {
  width: 100%;
  max-width: 400px;
  border-radius: 20px; /* 圆角 */
  background: #f5f5f5; /* 浅灰背景 */
  padding: 4px 12px;
}

/* 可选：输入框聚焦时微微加阴影 */
.search-input :deep(.el-input__inner:focus) {
  box-shadow: 0 0 0 2px rgba(64, 158, 255, 0.2);
  border-color: transparent;
}

/* 缩小输入框宽度 */
.header-comment-input {
  flex: 1;
  display: flex;
  justify-content: center;
  padding: 0 28px;
}

.header-comment-input :deep(.el-input) {
  max-width: 560px;
}

/* 输入框样式，去掉聚焦显示的方框 */
.fake-header-input :deep(.el-input__wrapper) {
  background: #f5f5f5;
  border-radius: 20px;
  min-height: 34px;
  padding: 5px 14px;
  box-shadow: none !important;
  border: none;
}
.fake-header-input :deep(.el-input__inner) {
  font-size: 15px;
  color: #333;
}
.fake-header-input :deep(.el-input__inner::placeholder) {
  color: #999;
}
.fake-header-input :deep(.el-input__inner:focus) {
  outline: none;
  box-shadow: none !important; /* 去掉聚焦方框 */
}

.history-panel {
  padding: 4px 2px;
}

.history-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 2px 6px 10px;
}

.history-title {
  font-size: 13px;
  font-weight: 600;
  color: #606266;
}

.history-clear {
  border: none;
  background: transparent;
  color: #909399;
  font-size: 12px;
  cursor: pointer;
}

.history-list {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
}

.history-item {
  border: none;
  background: #f7f8fa;
  border-radius: 999px;
  padding: 7px 10px;
  display: flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
  color: #303133;
  transition: background 0.2s ease;
  max-width: 100%;
}

.history-item:hover {
  background: #eef3ff;
}

.history-text {
  font-size: 13px;
  text-align: left;
  white-space: nowrap;
}

.history-remove {
  color: #a0a5ad;
  font-size: 14px;
  flex-shrink: 0;
}

.history-empty {
  padding: 16px 8px 8px;
  text-align: center;
  color: #a0a5ad;
  font-size: 13px;
}
</style>
