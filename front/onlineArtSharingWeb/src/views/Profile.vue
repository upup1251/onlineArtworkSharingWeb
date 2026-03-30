<template>
  <div class="profile-page">
    <div class="profile-header">
      <div class="profile-avatar-wrap">
        <img :src="user.avatar" alt="avatar" class="profile-avatar" @error="applyDefaultAvatar" />
      </div>

      <div class="profile-info">
        <h2>{{ user.username }}</h2>
        <p class="bio">{{ user.bio || "这个人很懒，还没有写简介" }}</p>

        <div class="meta-pills">
          <div class="meta-pill">
            <el-icon class="meta-gender-icon" :class="genderIconClass">
              <Male v-if="user.gender === 1" />
              <Female v-else-if="user.gender === 2" />
              <UserFilled v-else />
            </el-icon>
            <span class="meta-pill-text">{{ ageText }}</span>
          </div>

          <div class="meta-pill">
            <span class="meta-pill-text">{{ user.email || '未设置邮箱' }}</span>
          </div>
        </div>

        <div class="stats-inline">
          <button
            v-if="isOwnProfile"
            class="stat stat-button"
            type="button"
            @click="openRelationDialog('followed')"
          >
            <div class="num">
              {{ user.followCount }}
            </div>
            <div class="label">关注</div>
          </button>
          <div v-else class="stat">
            <div class="num">
              {{ user.followCount }}
            </div>
            <div class="label">关注</div>
          </div>

          <button
            v-if="isOwnProfile"
            class="stat stat-button"
            type="button"
            @click="openRelationDialog('follower')"
          >
            <div class="num">
              {{ user.fanCount }}
            </div>
            <div class="label">粉丝</div>
          </button>
          <div v-else class="stat">
            <div class="num">
              {{ user.fanCount }}
            </div>
            <div class="label">粉丝</div>
          </div>

          <div class="stat">
            <div class="num">
              {{ (user.likeReceivedCount || 0) + (user.favoriteCount || 0) }}
            </div>
            <div class="label">获赞与收藏</div>
          </div>
        </div>
      </div>

      <div v-if="isOwnProfile" class="profile-actions">
        <button class="edit-icon-btn" type="button" :disabled="isBannedUser" @click="openEditDialog" aria-label="编辑信息">
          <EditPen />
        </button>
      </div>
      <div v-else class="profile-actions">
        <el-dropdown trigger="click" :disabled="isBannedUser" @command="handleUserCommand">
          <button class="profile-more-btn" type="button" :disabled="isBannedUser" aria-label="更多操作">
            <MoreFilled />
          </button>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="report">举报</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
        <el-button
          class="follow-user-btn"
          round
          :type="isFollowed ? 'primary' : 'default'"
          :disabled="isBannedUser"
          @click="toggleFollow"
        >
          {{ isFollowed ? '已关注' : '关注' }}
        </el-button>
        <el-button
          class="message-user-btn"
          round
          :disabled="isBannedUser"
          @click="openChatWithUser"
        >
          私信
        </el-button>
      </div>
    </div>

    <div class="artwork-list">
      <el-tabs v-model="activeTab">
        <el-tab-pane label="作品" name="my"></el-tab-pane>
        <el-tab-pane v-if="isOwnProfile" label="收藏" name="favorite"></el-tab-pane>
        <el-tab-pane v-if="isOwnProfile" label="获赞" name="like"></el-tab-pane>
        <el-tab-pane v-if="isOwnProfile" label="浏览记录" name="view"></el-tab-pane>
      </el-tabs>

      <div v-if="isOwnProfile && activeTab === 'my'" class="artwork-status-filters">
        <button
          v-for="item in artworkStatusFilters"
          :key="item.value"
          class="artwork-status-filter"
          :class="{ 'is-active': myArtworkFilter === item.value }"
          type="button"
          @click="myArtworkFilter = item.value"
        >
          {{ item.label }}
        </button>
      </div>

      <ArtworkList :fetch-url="currentUrl" :key="currentUrl" :show-audit-status="isOwnProfile && activeTab === 'my'" />
    </div>

    <el-dialog v-model="editDialogVisible" width="700px" class="edit-dialog" :show-close="false">
      <div class="edit-panel">
        <div class="edit-panel-header">
          <h2 class="edit-title">编辑个人资料</h2>
          <p class="edit-subtitle">整理一下你的公开形象，让主页看起来更完整。</p>
        </div>

        <div class="edit-panel-body">
          <div class="edit-layout">
            <div class="edit-avatar-preview">
              <el-avatar :size="88" :src="user.avatar" />
              <el-upload
                action="http://localhost:8080/users/avatar"
                :show-file-list="false"
                :headers="authHeader"
                :disabled="isBannedUser"
                :on-success="handleAvatarSuccess"
              >
                <el-button round class="avatar-upload-btn" :disabled="isBannedUser">更换头像</el-button>
              </el-upload>
              <span class="edit-avatar-tip">支持 JPG / PNG，上传后会立即更新预览。</span>
            </div>

            <el-form :model="editForm" label-position="top" class="edit-form">
              <div class="edit-form-grid">
                <el-form-item label="用户名">
                  <el-input v-model="editForm.username" placeholder="输入一个更有辨识度的名字" :disabled="isBannedUser" />
                </el-form-item>

                <el-form-item label="邮箱">
                  <el-input v-model="editForm.email" placeholder="用于接收账户通知" :disabled="isBannedUser" />
                </el-form-item>
              </div>

              <el-form-item label="简介">
                <el-input
                  v-model="editForm.bio"
                  type="textarea"
                  :rows="4"
                  placeholder="写一点你的创作方向、偏爱的媒介或最近在做什么"
                  :disabled="isBannedUser"
                />
              </el-form-item>

              <div class="edit-form-grid">
                <el-form-item label="性别">
                  <el-select v-model="editForm.gender" placeholder="请选择性别" :disabled="isBannedUser">
                    <el-option label="未知" :value="0" />
                    <el-option label="男" :value="1" />
                    <el-option label="女" :value="2" />
                  </el-select>
                </el-form-item>

                <el-form-item label="生日">
                  <el-date-picker v-model="editForm.birthday" type="date" placeholder="选择生日" :disabled="isBannedUser" />
                </el-form-item>
              </div>
            </el-form>
          </div>
        </div>
      </div>

      <template #footer>
        <div class="edit-dialog-footer">
          <el-button round @click="editDialogVisible = false">取消</el-button>
          <el-button type="primary" round :disabled="isBannedUser" @click="updateUser">保存修改</el-button>
        </div>
      </template>
    </el-dialog>

    <el-dialog v-model="relationDialogVisible" width="500px" class="relation-dialog" :show-close="false">
      <div class="relation-panel">
        <div class="relation-panel-header">
          <div>
            <h3 class="relation-title">{{ relationDialogTitle }}</h3>
          </div>
        </div>

        <div v-loading="relationLoading" class="relation-list">
          <div v-if="relationUsers.length === 0" class="relation-empty">
            暂无{{ relationDialogTitle }}
          </div>

          <button v-for="item in relationUsers" :key="item.id" class="relation-item" type="button" @click="goUserProfile(item.id)">
            <el-avatar :src="resolveAvatarUrl(item.avatar)" :size="46" />
            <div class="relation-info">
              <div class="relation-name">{{ item.username }}</div>
              <div class="relation-bio">{{ item.bio || '这个人很懒，还没有写简介' }}</div>
            </div>
          </button>
        </div>
      </div>
    </el-dialog>

    <ReportDialog
      v-model="reportDialogVisible"
      :target-id="profileUserId"
      :target-type="3"
      title="举报用户"
    />

  </div>
</template>

<script setup>
import { ref, computed, onMounted, watch } from 'vue'
import { EditPen, Male, Female, UserFilled, MoreFilled } from '@element-plus/icons-vue'
import api from '@/utils/api.js'
import { applyDefaultAvatar, resolveAvatarUrl } from '@/utils/avatar'
import { isStoredUserBanned } from '@/utils/userStatus'
import { ElMessage } from 'element-plus'
import ArtworkList from '@/components/ArtworkList.vue'
import ReportDialog from '@/components/ReportDialog.vue'
import { useRoute, useRouter } from 'vue-router'

const route = useRoute()
const router = useRouter()
const user = ref({
  avatar: '',
})
const editDialogVisible = ref(false)
const relationDialogVisible = ref(false)
const relationLoading = ref(false)
const relationUsers = ref([])
const relationType = ref('followed')
const isFollowed = ref(false)
const reportDialogVisible = ref(false)
const editForm = ref({
  username: '',
  email: '',
  bio: '',
  gender: 0,
  birthday: ''
})

// 假设你的 token 存在 localStorage 或 Vuex/Pinia
const token = localStorage.getItem('token') // 或者从状态管理里获取
const authHeader = {
  Authorization: `Bearer ${token}` // 常用格式
}

const currentUserId = computed(() => Number(localStorage.getItem('userId')) || null)
const profileUserId = computed(() => Number(route.params.id) || currentUserId.value)
const isOwnProfile = computed(() => profileUserId.value === currentUserId.value)
const isBannedUser = computed(() => isStoredUserBanned())

/**
 * 作用：处理showBannedActionTip相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function showBannedActionTip() {
  if (!isBannedUser.value) return false
  ElMessage.warning('当前账号已被封禁，仅支持查看内容')
  return true
}

/**
 * 作用：加载profile用户。
 * 输入：无。
 * 输出：对应处理结果。
 */
async function loadProfileUser() {
  const res = isOwnProfile.value
    ? await api.get('/users/me')
    : await api.get(`/users/${profileUserId.value}`)
  const current = isOwnProfile.value ? res.data.data : res.data
  user.value = {
    ...current,
    avatar: resolveAvatarUrl(current.avatar)
  }
  if (isOwnProfile.value) {
    localStorage.setItem('user', JSON.stringify(current))
  }
}

/**
 * 作用：处理handleAvatarSuccess相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function handleAvatarSuccess() {
  await loadProfileUser()
  ElMessage.success('头像上传成功')
}

const genderText = computed(() => {
  if (user.value.gender === 1) return '男'
  if (user.value.gender === 2) return '女'
  return '未知'
})

const genderIconClass = computed(() => {
  if (user.value.gender === 1) return 'is-male'
  if (user.value.gender === 2) return 'is-female'
  return 'is-unknown'
})

const ageText = computed(() => {
  if (!user.value.birthday) return '年龄未知'
  const birthday = new Date(user.value.birthday)
  if (Number.isNaN(birthday.getTime())) return '年龄未知'

  const today = new Date()
  let age = today.getFullYear() - birthday.getFullYear()
  const monthDiff = today.getMonth() - birthday.getMonth()
  const dayDiff = today.getDate() - birthday.getDate()

  if (monthDiff < 0 || (monthDiff === 0 && dayDiff < 0)) {
    age -= 1
  }

  return age >= 0 ? `${age} 岁` : '年龄未知'
})

const relationDialogTitle = computed(() => {
  return relationType.value === 'followed' ? '关注列表' : '粉丝列表'
})

/**
 * 作用：打开edit弹窗。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function openEditDialog() {
  if (showBannedActionTip()) return
  editForm.value = {
    id: user.value.id,
    username: user.value.username,
    email: user.value.email,
    bio: user.value.bio,
    gender: user.value.gender,
    birthday: user.value.birthday
  }
  editDialogVisible.value = true
}

/**
 * 作用：更新用户。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function updateUser() {
  if (showBannedActionTip()) return
  try {
    await api.patch('/users', editForm.value)
    await loadProfileUser()
    editDialogVisible.value = false
    ElMessage.success('保存成功')
  } catch (err) {
    console.error('更新个人信息失败', err)
    ElMessage.error('更新失败')
  }
}

/**
 * 作用：打开relation弹窗。
 * 输入：type。
 * 输出：无返回值或对应处理结果。
 */
async function openRelationDialog(type) {
  if (!isOwnProfile.value) return
  relationType.value = type
  relationDialogVisible.value = true
  relationLoading.value = true

  try {
    const endpoint = type === 'followed' ? '/users/followed' : '/users/follower'
    const res = await api.get(endpoint)
    relationUsers.value = res.data.data || []
  } catch (err) {
    console.error('获取关系列表失败', err)
    relationUsers.value = []
    ElMessage.error(`获取${relationDialogTitle.value}失败`)
  } finally {
    relationLoading.value = false
  }
}

/**
 * 作用：加载关注状态。
 * 输入：无。
 * 输出：对应处理结果。
 */
async function loadFollowStatus() {
  if (isOwnProfile.value || !profileUserId.value) {
    isFollowed.value = false
    return
  }

  const res = await api.get(`/users/follow/${profileUserId.value}`)
  isFollowed.value = Boolean(res.data.data)
}

/**
 * 作用：处理toggleFollow相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function toggleFollow() {
  if (showBannedActionTip()) return
  try {
    if (isFollowed.value) {
      await api.delete(`/users/follow/${profileUserId.value}`)
      isFollowed.value = false
      user.value.fanCount = Math.max((user.value.fanCount || 1) - 1, 0)
      ElMessage.success('已取消关注')
    } else {
      await api.post(`/users/follow/${profileUserId.value}`)
      isFollowed.value = true
      user.value.fanCount = (user.value.fanCount || 0) + 1
      ElMessage.success('关注成功')
    }
  } catch (err) {
    console.error('关注操作失败', err)
    ElMessage.error('操作失败')
  }
}

/**
 * 作用：打开聊天with用户。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function openChatWithUser() {
  if (isOwnProfile.value || !profileUserId.value) return
  if (showBannedActionTip()) return

  try {
    await api.post(`/conversations/${profileUserId.value}`)
  } catch (err) {
    const message = err?.response?.data?.message || ''
    if (!message.includes('不能重复创建消息列表')) {
      console.error('创建会话失败', err)
      ElMessage.error('打开私信失败')
      return
    }
  }

  router.push({
    path: '/notifications',
    query: {
      chatUserId: String(profileUserId.value)
    }
  })
}

/**
 * 作用：处理handleUserCommand相关逻辑。
 * 输入：command。
 * 输出：无返回值或对应处理结果。
 */
function handleUserCommand(command) {
  if (showBannedActionTip()) return
  if (command === 'report') {
    reportDialogVisible.value = true
  }
}

/**
 * 作用：跳转用户profile。
 * 输入：id（主键ID）。
 * 输出：无返回值或对应处理结果。
 */
function goUserProfile(id) {
  relationDialogVisible.value = false
  router.push(`/profile/${id}`)
}

const activeTab = ref('my')
const myArtworkFilter = ref('all')
const artworkStatusFilters = [
  { label: '全部', value: 'all' },
  { label: '待审核', value: 'pending' },
  { label: '已通过', value: 'approved' },
  { label: '已驳回', value: 'rejected' },
  { label: '已下架', value: 'removed' }
]

const currentUrl = computed(() => {
  if (!isOwnProfile.value) return `/users/${profileUserId.value}/artworks`
  if (activeTab.value === 'my') return `/artworks/my?filter=${myArtworkFilter.value}`
  if (activeTab.value === 'favorite') return '/artworks/favorite'
  if (activeTab.value === 'like') return '/artworks/liked'
  if (activeTab.value === 'view') return '/users/views'
  return '/artworks'
})

/**
 * 作用：加载profile分页。
 * 输入：无。
 * 输出：对应处理结果。
 */
async function loadProfilePage() {
  try {
    if (!isOwnProfile.value && activeTab.value !== 'my') {
      activeTab.value = 'my'
    }
    relationDialogVisible.value = false
    await Promise.all([
      loadProfileUser(),
      loadFollowStatus()
    ])
  } catch (err) {
    console.error('获取用户信息失败', err)
    ElMessage.error('获取用户信息失败')
  }
}

onMounted(loadProfilePage)

watch(() => route.params.id, loadProfilePage)
watch(activeTab, (value) => {
  if (value !== 'my') {
    myArtworkFilter.value = 'all'
  }
})
</script>

<style scoped>
.profile-page {
  width: 100%;
  max-width: 1270px;
  box-sizing: border-box;
  padding: 0 16px;
  margin: 40px auto;
}

.artwork-list :deep(.el-tabs__header) {
  display: flex;
  justify-content: center;
}

.artwork-list :deep(.el-tabs__nav-wrap) {
  display: flex;
  justify-content: center;
}

.artwork-list :deep(.el-tabs__nav-scroll) {
  display: flex;
  justify-content: center;
}

.artwork-status-filters {
  display: flex;
  flex-wrap: wrap;
  justify-content: center;
  gap: 10px;
  margin: 0 0 18px;
}

.artwork-status-filter {
  border: 1px solid #dbe4ef;
  border-radius: 999px;
  background: #fff;
  color: #667085;
  padding: 6px 14px;
  font-size: 13px;
  cursor: pointer;
  transition: all 0.2s ease;
}

.artwork-status-filter:hover {
  border-color: #dbe4ef;
  color: #667085;
}

.artwork-status-filter.is-active {
  border-color: #2f80ff;
  color: #2f80ff;
  background: #eef5ff;
}

.profile-header {
  display: flex;
  align-items: stretch;
  justify-content: space-between;
  gap: 20px;
  margin-bottom: 60px;
}

.profile-avatar-wrap {
  flex-shrink: 0;
  width: 150px;
  display: flex;
}

.profile-avatar {
  width: 100%;
  height: 100%;
  border-radius: 28px;
  object-fit: cover;
  display: block;
}

.profile-info {
  flex: 1;
}

.profile-info h2 {
  margin: 0;
}

.bio {
  color: #666;
  margin: 5px 0;
}

.meta-pills {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-top: 14px;
}

.meta-pill {
  display: inline-flex;
  align-items: center;
  gap: 5px;
  padding: 5px 10px;
  border-radius: 999px;
  background: #f3f4f6;
  box-shadow: 0 2px 6px rgba(15, 23, 42, 0.03);
}

.meta-pill-label {
  font-size: 12px;
  font-weight: 500;
  color: #8f96a3;
}

.meta-pill-text {
  font-size: 12px;
  font-weight: 500;
  color: #666f7d;
}

.meta-divider {
  width: 1px;
  height: 10px;
  background: #dde1e7;
}

.meta-gender-icon {
  font-size: 12px;
}

.meta-gender-icon.is-male {
  color: #2f80ff;
}

.meta-gender-icon.is-female {
  color: #ef5a6f;
}

.meta-gender-icon.is-unknown {
  color: #8b95a7;
}

.stats-inline {
  display: flex;
  gap: 28px;
  margin-top: 10px;
}

.stats-inline .stat {
  display: flex;
  align-items: center;
  gap: 6px;
  font-size: 14px;
}

.stat-button {
  padding: 0;
  border: none;
  background: transparent;
  cursor: pointer;
  color: inherit;
}

.stats-inline .stat .num {
  font-size: 16px;
  font-weight: bold;
}

.stats-inline .stat .label {
  font-size: 14px;
  color: #888;
}

.extra {
  color: #666;
  font-size: 14px;
}

.green {
  color: #67C23A;
  margin-left: 6px;
  font-size: 14px;
}

.red {
  color: #F56C6C;
  margin-left: 6px;
  font-size: 14px;
}

.edit-icon-btn {
  margin-left: 8px;
  width: 34px;
  height: 34px;
  border: none;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: transparent;
  color: #9aa3b2;
  cursor: pointer;
  flex-shrink: 0;
  transition: background 0.2s ease, color 0.2s ease;
}

.edit-icon-btn:hover {
  background: #f3f6fb;
  color: #2f80ff;
}

.edit-icon-btn:disabled,
.profile-more-btn:disabled {
  cursor: not-allowed;
  opacity: 0.45;
}

.profile-actions {
  align-self: flex-start;
  display: flex;
  align-items: center;
  gap: 10px;
  margin-left: 8px;
  flex-shrink: 0;
}

.profile-more-btn {
  width: 34px;
  height: 34px;
  border: none;
  border-radius: 50%;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  background: transparent;
  color: #9aa3b2;
  cursor: pointer;
  flex-shrink: 0;
  transition: background 0.2s ease, color 0.2s ease;
}

.profile-more-btn:hover {
  background: #f3f6fb;
  color: #2f80ff;
}

.follow-user-btn {
  min-width: 92px;
}

.message-user-btn {
  min-width: 88px;
}

.edit-dialog :deep(.el-dialog__body) {
  padding: 0 24px 8px;
}

.edit-dialog :deep(.el-dialog) {
  border-radius: 36px;
  overflow: hidden;
  background: linear-gradient(180deg, #f7f9ff 0%, #ffffff 100%);
  box-shadow: 0 24px 60px rgba(36, 71, 140, 0.16);
}

.edit-dialog :deep(.el-dialog__header) {
  display: none;
}

.edit-dialog :deep(.el-dialog__footer) {
  padding: 0 24px 24px;
}

.edit-panel {
  display: flex;
  flex-direction: column;
  gap: 18px;
}

.edit-panel-header {
  padding: 26px 26px 0;
}

.edit-layout {
  display: flex;
  align-items: flex-start;
  gap: 24px;
}

.edit-avatar-preview {
  width: 180px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
  text-align: center;
}

.edit-avatar-tip {
  font-size: 11px;
  line-height: 1.4;
  color: #7a8baa;
}

.avatar-upload-btn {
  border-color: #d7e5ff;
  color: #2f80ff;
  background: #fff;
}

.relation-list {
  min-height: 160px;
  max-height: 420px;
  overflow-y: auto;
  padding-right: 4px;
}

.relation-item {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  border-radius: 16px;
  background: #ffffff;
  border: 1px solid #edf1f6;
  margin-bottom: 10px;
  width: 100%;
  text-align: left;
  cursor: pointer;
}

.relation-item:last-child {
  margin-bottom: 0;
}

.relation-item:hover {
  border-color: #d9e6ff;
}

.relation-info {
  min-width: 0;
}

.relation-name {
  font-size: 14px;
  font-weight: 600;
  color: #2f3645;
}

.relation-bio {
  margin-top: 4px;
  font-size: 12px;
  color: #8a92a0;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.relation-empty {
  padding: 42px 0;
  text-align: center;
  font-size: 13px;
  color: #8a92a0;
}

.relation-dialog :deep(.el-dialog) {
  border-radius: 24px;
  overflow: hidden;
  background: #ffffff;
  box-shadow: 0 20px 48px rgba(15, 23, 42, 0.12);
}

.relation-dialog :deep(.el-dialog__header) {
  display: none;
}

.relation-dialog :deep(.el-dialog__body) {
  padding: 0;
}

.relation-panel {
  padding: 24px;
}

.relation-panel-header {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16px;
  margin-bottom: 18px;
  padding: 0 0 14px;
  border-bottom: 1px solid #eef2f7;
  position: relative;
}

.relation-panel-header::before {
  content: '';
  position: absolute;
  left: 0;
  top: 2px;
  width: 4px;
  height: 28px;
  border-radius: 999px;
  background: #2f80ff;
}

.relation-title {
  margin: 0 0 0 14px;
  font-size: 20px;
  font-weight: 700;
  color: #20304f;
}

.relation-subtitle {
  margin: 8px 0 0 14px;
  font-size: 13px;
  color: #70809d;
}

.relation-close-btn {
  width: 32px;
  height: 32px;
  border: 1px solid #edf1f6;
  border-radius: 50%;
  background: #ffffff;
  color: #7d8aa3;
  font-size: 20px;
  line-height: 1;
  cursor: pointer;
}

.edit-title {
  margin: 0;
  font-size: 24px;
  font-weight: 700;
  color: #20304f;
}

.edit-subtitle {
  margin: 8px 0 0;
  color: #70809d;
  font-size: 14px;
  line-height: 1.6;
}

.edit-panel-body {
  margin: 0 2px;
  padding: 22px 22px 8px;
  border-radius: 24px;
  background: rgba(255, 255, 255, 0.82);
  box-shadow: inset 0 0 0 1px rgba(218, 228, 246, 0.9);
}

.edit-form-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.edit-form :deep(.el-form-item) {
  margin-bottom: 18px;
}

.edit-form :deep(.el-form-item__label) {
  padding-bottom: 8px;
  font-size: 14px;
  font-weight: 600;
  color: #31486f;
}

.edit-form :deep(.el-input__wrapper),
.edit-form :deep(.el-textarea__inner),
.edit-form :deep(.el-select__wrapper),
.edit-form :deep(.el-date-editor.el-input__wrapper) {
  border-radius: 16px;
  background: #f5f8ff;
  box-shadow: inset 0 0 0 1px rgba(209, 221, 242, 0.95);
}

.edit-form :deep(.el-input__wrapper),
.edit-form :deep(.el-select__wrapper),
.edit-form :deep(.el-date-editor.el-input__wrapper) {
  min-height: 44px;
}

.edit-form :deep(.el-textarea__inner) {
  min-height: 120px;
  padding-top: 12px;
}

.edit-dialog-footer {
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

.edit-form {
  flex: 1;
}

@media (max-width: 640px) {
  .artwork-status-filters {
    gap: 8px;
    margin-bottom: 14px;
  }

  .artwork-status-filter {
    padding: 8px 12px;
  }

  .meta-pills {
    flex-direction: column;
    align-items: flex-start;
  }

  .edit-layout {
    flex-direction: column;
  }

  .edit-form-grid {
    grid-template-columns: 1fr;
  }

  .edit-avatar-preview {
    width: 100%;
  }
}
</style>
