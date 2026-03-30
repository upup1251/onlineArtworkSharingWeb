<template>
  <div class="aside">
    <div class="aside-menu">
      <div
        v-for="item in visibleMenus"
        :key="item.key"
        class="aside-item"
        :class="{ active: activeKey === item.key }"
        @click="handleClick(item)"
      >
        <span v-if="item.icon" class="icon-wrap">
          <el-icon class="icon">
            <component :is="item.icon" />
          </el-icon>
        </span>
        <img v-else-if="item.avatar" :src="item.avatar" :alt="item.label" class="avatar-icon" @error="applyDefaultAvatar" />
        <span class="text">{{ item.label }}</span>
        <span v-if="getMenuBadgeCount(item.key) > 0" class="menu-count-badge">
          {{ formatBadgeCount(getMenuBadgeCount(item.key)) }}
        </span>
      </div>
    </div>

    <el-dropdown placement="top-start" trigger="click" class="more-dropdown">
      <div class="aside-item more-item">
        <el-icon class="icon">
          <MoreFilled />
        </el-icon>
        <span class="text">更多</span>
      </div>
      <template #dropdown>
        <el-dropdown-menu>
          <el-dropdown-item @click="logout">登出</el-dropdown-item>
        </el-dropdown-menu>
      </template>
    </el-dropdown>
  </div>

</template>

<script setup>
import { computed, ref, watch, onMounted, onBeforeUnmount } from 'vue'
import { useRouter, useRoute } from 'vue-router'
import { House, CirclePlus, ChatRound, MoreFilled, Finished, Warning, DataAnalysis } from '@element-plus/icons-vue'
import api from '@/utils/api'
import { applyDefaultAvatar, resolveAvatarUrl } from '@/utils/avatar'

const router = useRouter()
const route = useRoute()
const currentUser = ref(parseStoredUser())
const targetProfileUser = ref(null)
const unreadCount = ref(0)
const pendingAuditCount = ref(0)
const pendingReportCount = ref(0)
const pollIntervalMs = 10000
let unreadPollTimer = null

// 菜单配置（绑定点击行为）
const baseMenus = [
  { key: 'home', label: '发现', icon: House, path: '/artworks' },
  { key: 'upload', label: '发布', icon: CirclePlus, path: '/upload' },
  { key: 'notice', label: '通知', icon: ChatRound, path: '/notifications' },
  { key: 'admin-dashboard', label: '总览', icon: DataAnalysis, path: '/admin/dashboard', adminOnly: true },
  { key: 'audit', label: '审核', icon: Finished, path: '/audit', adminOnly: true },
  { key: 'report-manage', label: '举报', icon: Warning, path: '/reports/manage', adminOnly: true },
  { key: 'profile', label: '我', path: '/profile' }
]

const visibleMenus = computed(() => {
  const filteredMenus = baseMenus.filter(item => !item.adminOnly || currentUser.value?.role === 1)

  const profileMenu = {
    ...filteredMenus[filteredMenus.length - 1],
    avatar: resolveAvatarUrl(currentUser.value?.avatar)
  }

  const menus = [...filteredMenus.slice(0, -1), profileMenu]

  if (targetProfileUser.value) {
    menus.push({
      key: 'target-profile',
      label: targetProfileUser.value.username || '用户主页',
      path: `/profile/${targetProfileUser.value.id}`,
      avatar: resolveAvatarUrl(targetProfileUser.value.avatar)
    })
  }

  return menus
})

const activeKey = computed(() => {
  if (targetProfileUser.value && route.path === `/profile/${targetProfileUser.value.id}`) {
    return 'target-profile'
  }

  const current = visibleMenus.value.find(m => route.path === m.path || route.path.startsWith(`${m.path}/`))
  return current?.key || 'home'
})

/**
 * 作用：处理handleClick相关逻辑。
 * 输入：item（当前项）。
 * 输出：无返回值或对应处理结果。
 */
function handleClick(item) {
  router.push(item.path)
}

/**
 * 作用：获取menubadge数量。
 * 输入：key。
 * 输出：对应处理结果。
 */
function getMenuBadgeCount(key) {
  if (key === 'notice') return unreadCount.value
  if (key === 'audit') return pendingAuditCount.value
  if (key === 'report-manage') return pendingReportCount.value
  return 0
}

/**
 * 作用：格式化badge数量。
 * 输入：count。
 * 输出：对应处理结果。
 */
function formatBadgeCount(count) {
  return count > 99 ? '99+' : String(count)
}

/**
 * 作用：解析stored用户。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function parseStoredUser() {
  const raw = localStorage.getItem('user')
  if (!raw) return null

  try {
    return JSON.parse(raw)
  } catch {
    return null
  }
}

/**
 * 作用：处理syncAsideUsers相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function syncAsideUsers() {
  currentUser.value = parseStoredUser()

  const currentUserId = Number(localStorage.getItem('userId')) || null
  const routeProfileId = Number(route.params.id) || null

  if (!routeProfileId || !currentUserId || routeProfileId === currentUserId) {
    targetProfileUser.value = null
    return
  }

  try {
    const res = await api.get(`/users/${routeProfileId}`)
    targetProfileUser.value = res.data
  } catch {
    targetProfileUser.value = null
  }
}

/**
 * 作用：加载unread数量。
 * 输入：无。
 * 输出：对应处理结果。
 */
async function loadUnreadCount() {
  try {
    const requests = [
      api.get('/notifications/unread-count'),
      api.get('/conversations').catch(() => ({ data: [] }))
    ]

    if (currentUser.value?.role === 1) {
      requests.push(api.get('/artworks/audit/pending/count'))
      requests.push(api.get('/reports/admin/pending/count'))
    }

    const [notificationRes, conversationRes, auditRes, reportRes] = await Promise.all(requests)

    const currentUserId = Number(localStorage.getItem('userId')) || 0
    const chatUnreadCount = Array.isArray(conversationRes.data)
      ? conversationRes.data.reduce((total, item) => {
          if (item.user1Id === currentUserId) return total + (item.user1Unread || 0)
          if (item.user2Id === currentUserId) return total + (item.user2Unread || 0)
          return total
        }, 0)
      : 0

    unreadCount.value = (notificationRes.data.data || 0) + chatUnreadCount
    pendingAuditCount.value = currentUser.value?.role === 1 ? (auditRes?.data?.data || 0) : 0
    pendingReportCount.value = currentUser.value?.role === 1 ? (reportRes?.data?.data || 0) : 0
  } catch {
    unreadCount.value = 0
    pendingAuditCount.value = 0
    pendingReportCount.value = 0
  }
}

/**
 * 作用：处理logout相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function logout() {
  localStorage.removeItem('token')
  localStorage.removeItem('userId')
  localStorage.removeItem('user')
  router.push('/login')
}

watch(() => route.fullPath, async () => {
  await syncAsideUsers()
  await loadUnreadCount()
}, { immediate: true })

onMounted(() => {
  loadUnreadCount()
  unreadPollTimer = window.setInterval(loadUnreadCount, pollIntervalMs)
  window.addEventListener('notification-status-changed', loadUnreadCount)
  window.addEventListener('chat-status-changed', loadUnreadCount)
})

onBeforeUnmount(() => {
  if (unreadPollTimer) {
    window.clearInterval(unreadPollTimer)
    unreadPollTimer = null
  }
  window.removeEventListener('notification-status-changed', loadUnreadCount)
  window.removeEventListener('chat-status-changed', loadUnreadCount)
})
</script>

<style scoped>
.aside {
  width: 100%;
  height: 100%;
  padding: 12px 8px;
  box-sizing: border-box;
  display: flex;
  flex-direction: column;
}

.aside-menu {
  display: flex;
  flex-direction: column;
  gap: 12px;
  flex: 1;
}

/* 每一项 */
.aside-item {
  display: flex;
  align-items: center;
  gap: 10px;
  padding: 10px 14px;
  border-radius: 12px;
  cursor: pointer;
  transition: all 0.25s ease;
  font-size: 15px;
  font-weight: 600; /* ✅ 加粗 */
  color: #333;
}

/* hover 阴影（黑色+四边） */
.aside-item:hover {
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.25);
  transform: translateX(4px);
}

/* 选中状态 */
.aside-item.active {
  box-shadow: 0 4px 14px rgba(0, 0, 0, 0.35);
  background: #fff;
}

/* icon */
.icon {
  font-size: 18px;
}

.icon-wrap {
  width: 24px;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
}

.avatar-icon {
  width: 22px;
  height: 22px;
  border-radius: 50%;
  object-fit: cover;
  flex-shrink: 0;
}

/* 文字 */
.text {
  flex: 1;
}

.menu-count-badge {
  flex-shrink: 0;
  min-width: 18px;
  height: 18px;
  padding: 0 5px;
  border-radius: 999px;
  background: #f04f50;
  color: #fff;
  font-size: 11px;
  line-height: 18px;
  text-align: center;
}

.more-dropdown {
  width: 100%;
  margin-top: auto;
}

.more-item {
  width: 100%;
  box-sizing: border-box;
}
</style>
