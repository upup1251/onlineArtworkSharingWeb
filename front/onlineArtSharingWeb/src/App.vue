<template>
  <div v-if="isFullPageRoute" class="full-page-route">
    <router-view />
  </div>

  <div v-else class="common-layout">
    <el-container class="app-shell">
      <el-header class="app-header">
        <Header />
      </el-header>

      <el-container class="app-body">
        <el-aside width="200px" class="app-aside">
          <Aside />
        </el-aside>

        <el-main :class="['app-main', { 'app-main--contained': isContainedScrollRoute }]">
            <div v-if="isBannedUser" class="global-ban-banner">
              当前账号已被封禁。你仍可登录和查看内容，但不能发布、评论、点赞、收藏、关注或发起其他操作。
            </div>
            <router-view />
        </el-main>
      </el-container>
    </el-container>

    <teleport to="body">
      <transition name="artwork-dialog-fade">
        <div
          v-if="artworkDialogVisible"
          class="global-art-overlay"
          @click.self="closeArtworkDialog"
        >
          <transition name="artwork-dialog-pop" appear>
            <div v-if="artworkDialogVisible" class="global-art-shell">
              <ArtworkDetail
                v-if="selectedArtworkId"
                :artworkId="selectedArtworkId"
                @close="closeArtworkDialog"
              />
            </div>
          </transition>
        </div>
      </transition>
    </teleport>
  </div>
</template>


<script setup>
import { computed, defineAsyncComponent, onBeforeUnmount, onMounted, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import Header from './components/Header.vue';
import Aside from './components/Aside.vue';
const ArtworkDetail = defineAsyncComponent(() => import('@/views/ArtworkDetail.vue'))

const router = useRouter()
const route = useRoute()
const isFullPageRoute = computed(() => Boolean(route.meta.fullPage))
const isContainedScrollRoute = computed(() => Boolean(route.meta.containedScroll))
const artworkDialogVisible = ref(false)
const selectedArtworkId = ref(null)
const userSnapshot = ref(readStoredUser())

/**
 * 作用：处理readStoredUser相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function readStoredUser() {
  const raw = localStorage.getItem('user')
  if (!raw) return null
  try {
    return JSON.parse(raw)
  } catch {
    return null
  }
}

const isBannedUser = computed(() => Number(userSnapshot.value?.status) === 1)

/**
 * 作用：处理syncArtworkDialog相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function syncArtworkDialog() {
  const artworkId = Number(route.query.artworkId)
  if (artworkId && !isFullPageRoute.value) {
    selectedArtworkId.value = artworkId
    artworkDialogVisible.value = true
  } else {
    selectedArtworkId.value = null
    artworkDialogVisible.value = false
  }
}

/**
 * 作用：处理closeArtworkDialog相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function closeArtworkDialog() {
  artworkDialogVisible.value = false
  selectedArtworkId.value = null

  if (!route.query.artworkId) return

  const nextQuery = { ...route.query }
  delete nextQuery.artworkId
  delete nextQuery.commentId
  delete nextQuery.commentSenderId
  delete nextQuery.commentContent
  delete nextQuery.auditRejected
  router.replace({
    path: route.path,
    query: nextQuery
  })
}

/**
 * 作用：处理handleKeydown相关逻辑。
 * 输入：event（事件对象）。
 * 输出：无返回值或对应处理结果。
 */
function handleKeydown(event) {
  if (event.key === 'Escape' && artworkDialogVisible.value) {
    closeArtworkDialog()
  }
}

watch(() => route.fullPath, syncArtworkDialog, { immediate: true })
watch(() => route.fullPath, () => {
  userSnapshot.value = readStoredUser()
}, { immediate: true })

onMounted(() => {
  window.addEventListener('keydown', handleKeydown)
  window.addEventListener('storage', () => {
    userSnapshot.value = readStoredUser()
  })
})

onBeforeUnmount(() => {
  window.removeEventListener('keydown', handleKeydown)
})
</script>

<style>
:root {
  --brand-primary: #2f80ff;
  --brand-primary-hover: #256fe2;
  --brand-primary-soft: #eef5ff;
  --brand-primary-border: #b8d3ff;

  --brand-danger: #d84b4b;
  --brand-danger-hover: #c53d3d;

  --surface-card: #ffffff;
  --surface-muted: #f3f5f8;
  --surface-muted-2: #edf1f5;
  --surface-muted-3: #e6ebf2;

  --border-soft: #e7edf5;
  --border-muted: #d9e0ea;

  --text-primary: #2c3e50;
  --text-secondary: #667085;
  --text-muted: #6b7280;

  --radius-xs: 6px;
  --radius-sm: 10px;
  --radius-md: 14px;
  --radius-lg: 18px;
  --radius-xl: 24px;
  --radius-pill: 999px;

  --shadow-soft: 0 8px 24px rgba(15, 23, 42, 0.05);
  --shadow-focus: 0 12px 30px rgba(47, 128, 255, 0.14);
}

html,
body,
#app {
  width: 100%;
  height: 100%;
  margin: 0;
  overflow: hidden;
}

*,
*::before,
*::after {
  box-sizing: border-box;
}

.full-page-route {
  min-height: 100vh;
}

.common-layout {
  height: 100vh;
  overflow: hidden;
}

.app-shell {
  height: 100%;
  overflow: hidden;
}

.app-header {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  z-index: 100;
  height: 60px;
  padding: 0;
}

.app-body {
  height: 100vh;
  padding-top: 60px;
  overflow: hidden;
}

.app-aside {
  position: fixed;
  top: 60px;
  left: 0;
  height: calc(100vh - 60px);
  width: 200px !important;
  padding: 20px 16px;
  overflow: hidden;
  box-sizing: border-box;
}

.app-main {
  margin-left: 200px;
  height: calc(100vh - 60px);
  padding: 24px 32px;
  overflow-y: auto;
  overflow-x: hidden;
  min-width: 0;
  min-height: 0;
  box-sizing: border-box;
  scrollbar-width: none;
  -ms-overflow-style: none;
}

.app-main::-webkit-scrollbar {
  width: 0;
  height: 0;
  display: none;
}

.app-main--contained {
  display: flex;
  flex-direction: column;
  overflow: hidden;
}

.app-main--contained > * {
  flex: 1;
  min-height: 0;
}

.global-ban-banner {
  margin-bottom: 18px;
  padding: 12px 16px;
  border-radius: 16px;
  background: linear-gradient(90deg, #fff4e8 0%, #fff8f0 100%);
  border: 1px solid #f5dcc2;
  color: #9b5a22;
  font-size: 14px;
  line-height: 1.6;
}

.global-art-overlay {
  position: fixed;
  inset: 0;
  z-index: 2000;
  display: flex;
  align-items: center;
  justify-content: center;
  padding: 24px;
  background: rgba(0, 0, 0, 0.45);
  box-sizing: border-box;
}

.global-art-shell {
  width: min(1200px, calc(100vw - 48px));
  height: min(90vh, calc(100vh - 48px));
  overflow: hidden;
}

.artwork-dialog-fade-enter-active,
.artwork-dialog-fade-leave-active {
  transition: opacity 0.22s ease;
}

.artwork-dialog-fade-enter-from,
.artwork-dialog-fade-leave-to {
  opacity: 0;
}

.artwork-dialog-pop-enter-active,
.artwork-dialog-pop-leave-active {
  transition:
    transform 0.34s cubic-bezier(0.22, 1, 0.36, 1),
    opacity 0.26s ease;
  transform-origin: center center;
}

.artwork-dialog-pop-enter-from,
.artwork-dialog-pop-leave-to {
  opacity: 0;
  transform: translateY(18px) scale(0.965);
}

/* 全局覆盖 Element Plus 卡片样式 */
.el-card {
  box-shadow: none !important;   /* 删除阴影 */
  border: none !important;       /* 删除边框 */
  background-color: transparent;  /* 可选：背景透明，如果想保持白色可删掉这一行 */
}

/* 全局修改 Element Plus Tabs 样式 */

/* 1. 隐藏底部那条贯穿全屏的灰色浅线 */
.el-tabs__nav-wrap::after {
  height: 0 !important;
}


/* 2. 修改 Tab 标签项的默认状态 */
.el-tabs__item {
  font-size: 16px !important;
  color: #909399 !important; /* 未选中时的灰色 */
  font-weight: 500 !important;
  padding: 0 20px !important;
  transition: all 0.3s cubic-bezier(0.645, 0.045, 0.355, 1) !important;
}

/* 3. 悬浮状态（Hover） */
.el-tabs__item:hover {
  color: #409eff !important;
  cursor: pointer;
}

/* 4. 激活状态（Active/Selected） */
.el-tabs__item.is-active {
  color: #303133 !important; /* 选中时加深颜色 */
  font-weight: 700 !important;
  /* 稍微放大一点点，增加灵动感 */
  transform: translateY(-1px);
}

/* 5. 修改底部滑块（那条蓝色的横线） */
.el-tabs__active-bar {
  height: 4px !important;
  border-radius: 10px !important; /* 让滑块两头变圆润 */
  background-color: #409eff !important;
  /* 增加一个淡淡的外发光阴影，让它看起来更立体 */
  box-shadow: 0 2px 10px rgba(64, 158, 255, 0.4);
}

/* 6. 调整 Tab 头部与下方内容的间距 */
.el-tabs__header {
  margin-bottom: 25px !important;
}

/* 全局统一下拉选项样式 */
.el-select__popper.el-popper,
.el-dropdown__popper.el-popper {
  border: 1px solid #edf0f5 !important;
  border-radius: 16px !important;
  box-shadow: 0 14px 32px rgba(18, 31, 53, 0.08) !important;
  overflow: hidden;
}

.el-select-dropdown__list,
.el-dropdown-menu {
  padding: 8px !important;
}

.el-select-dropdown__item,
.el-dropdown-menu__item {
  min-height: 38px !important;
  line-height: 38px !important;
  margin: 2px 0 !important;
  border-radius: 10px !important;
  color: #485468 !important;
  font-size: 14px !important;
  font-weight: 500 !important;
}

.el-select-dropdown__item:hover,
.el-dropdown-menu__item:hover,
.el-dropdown-menu__item:not(.is-disabled):focus {
  background: #f5f8ff !important;
  color: #2f80ff !important;
}

.el-select-dropdown__item.is-selected {
  background: #edf4ff !important;
  color: #2f80ff !important;
  font-weight: 600 !important;
}
</style>
