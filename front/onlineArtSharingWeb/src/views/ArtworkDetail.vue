<template>
  <div class="artwork-detail-container">
    <div class="artwork-content-wrapper">
      <div class="artwork-left">
        <div class="media-copyright-note">
          {{ copyrightLabel }}
        </div>
        <el-carousel :autoplay="false"  loop="false"  height="100%" class="custom-carousel">
          <el-carousel-item v-for="res in artwork.resources" :key="res.id">
            <div class="media-container">
              <ArtworkMedia
                v-if="res.type === 0"
                :src="res.displayUrl || resolveArtworkImagePreviewUrl(res.id)"
                :media-type="0"
                :aspect-ratio="res.aspectRatio || artwork.coverAspectRatio || 0.8"
                alt="artwork"
                img-loading="eager"
              />
              <ArtworkMedia
                v-else
                :src="res.displayUrl || resolveArtworkRawResourceUrl(res.id)"
                :poster-src="resolveArtworkImagePreviewUrl(res.id)"
                :media-type="2"
                :aspect-ratio="res.aspectRatio || artwork.coverAspectRatio || 0.8"
                :video-controls="true"
                img-loading="eager"
              />
            </div>
          </el-carousel-item>
        </el-carousel>
      </div>

        <div class="artwork-right">
        <div class="info-section">
          <!-- 作者信息 -->
          <div class="author-info">
            <el-avatar :src="artwork.authorAvatar || ''" size="40" class="author-clickable" @click="goAuthorProfile" />
            <span class="author-name author-clickable" @click="goAuthorProfile">{{ artwork.authorName || '作者未知' }}</span>
            <div class="author-actions">
              <el-dropdown v-if="canEditArtwork" trigger="click" @command="handleArtworkCommand">
                <button class="artwork-more-btn" type="button" aria-label="更多操作" :disabled="isBannedUser">
                  <el-icon><MoreFilled /></el-icon>
                </button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="edit">修改作品</el-dropdown-item>
                    <el-dropdown-item v-if="showRejectedNotice || showPendingNotice" command="resubmit">重新提交审核</el-dropdown-item>
                    <el-dropdown-item command="delete">删除作品</el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
              <el-dropdown v-else-if="artwork.authorId && currentUserId && Number(artwork.authorId) !== Number(currentUserId)" trigger="click" @command="handleArtworkCommand">
                <button class="artwork-more-btn" type="button" aria-label="更多操作" :disabled="isBannedUser">
                  <el-icon><MoreFilled /></el-icon>
                </button>
                <template #dropdown>
                  <el-dropdown-menu>
                    <el-dropdown-item command="report">举报</el-dropdown-item>
                  </el-dropdown-menu>
                </template>
              </el-dropdown>
              <el-button
                v-if="artwork.authorId && currentUserId && Number(artwork.authorId) !== Number(currentUserId)"
                type="primary"
                size="small"
                round
                class="follow-btn"
                :disabled="isBannedUser"
                @click="toggleFollow"
              >
                {{ artwork.authorFollowed ? '已关注' : '关注' }}
              </el-button>
            </div>
          </div>
          <!-- 原来的作品标题和描述 -->
          <div class="title-row">
            <div class="title-main">
              <h2 class="title">{{ artwork.title }}</h2>
              <div class="artwork-category" v-if="artwork.category">
                <span class="category-item" @click="goCategory(artwork.category.name)">
                  {{ artwork.category.name }}
                </span>
              </div>
            </div>
          </div>
          <article class="description">
            {{ artwork.description }}
            <span v-if="artwork.tags && artwork.tags.length">
              <template v-for="tag in artwork.tags" :key="tag.id">
                <span class="artwork-tag" @click="goTag(tag.name)">#{{ tag.name }} </span>
              </template>
            </span>
          </article>
          <ArtworkStatusNotice
            v-if="showPendingNotice"
            class="audit-notice"
            tone="pending"
            title="这件作品正在审核中"
            subtitle="审核通过后才会对其他用户公开显示。"
          >
            <template #action>
              <SupportAppealButton
                text="转发给客服"
                tone="info"
                :loading="appealingToSupport"
                @click="forwardAppealToSupport"
              />
            </template>
          </ArtworkStatusNotice>
          <ArtworkStatusNotice
            v-if="showRejectedNotice"
            class="audit-notice"
            tone="danger"
            :title="rejectedNoticeTitle"
            :subtitle="rejectedNoticeSubtitle"
            action-text="申诉"
            action-tone="danger"
            :action-loading="appealingToSupport"
            @action="forwardAppealToSupport"
          />
          <div class="meta-row">
            <div class="meta-info">
              <div class="publish-time">发布于 {{ formatTime(artwork.createTime) }}</div>
              <div class="view-count">浏览 {{ artwork.viewCount || 0 }}</div>
            </div>
          </div>
          <el-divider />
        </div>

        <div class="comments-section">
          <div class="comment-header">共 {{ commentCount }} 条评论</div>
          <div class="comment-list-wrapper">
            <CommentList
              :key="`${props.artworkId}-${commentKey}`"
              :artworkId="artworkId"
              :artwork-author-id="artwork.authorId"
              :interactive="canInteractArtwork"
              :can-report="!isBannedUser"
              :focus-comment-id="focusCommentId"
              :focus-comment-sender-id="focusCommentSenderId"
              :focus-comment-content="focusCommentContent"
              @updateCount="handleUpdateCount"
              @report="openCommentReportDialog"
            />
          </div>
        </div>

        <div class="actions-section">
          <el-divider />
          <div class="interaction-bar">
            <div v-if="canInteractArtwork" class="comment-trigger">
              <el-input v-model="newComment" placeholder="说点什么..." class="fake-input" :prefix-icon="EditPen"
                @keyup.enter.prevent="submitComment" />
            </div>
            <div v-else class="interaction-disabled-tip">
              {{ interactionDisabledText }}
            </div>

            <div v-if="canInteractArtwork" class="stats-group">
              <div class="stat-item" @click="handleToggleLike">
                <el-icon :class="{ active: liked }" class="icon-btn">
                  <HeartFilled v-if="liked" />
                  <HeartNoFill v-else />
                </el-icon>
                <span>{{ artwork.likeCount }}</span>
              </div>

              <div class="stat-item" @click="toggleFavorite">
                <el-icon :class="{ active_fav: favorited }" class="icon-btn">
                  <StarFilled v-if="favorited" />
                  <Star v-else />
                </el-icon>
                <span>{{ artwork.favoriteCount }}</span>
              </div>
            </div>
          </div>

        </div>
      </div>
    </div>

    <ReportDialog
      v-model="reportDialogVisible"
      :target-id="reportTarget.targetId"
      :target-type="reportTarget.targetType"
      :title="reportTarget.title"
    />

    <el-dialog v-model="editDialogVisible" width="640px" class="artwork-edit-dialog" :show-close="false">
      <div class="artwork-edit-panel">
        <div class="artwork-edit-header">
          <h3 class="artwork-edit-title">修改作品</h3>
          <p class="artwork-edit-subtitle">调整作品标题、说明和展示设置。</p>
        </div>

        <el-form :model="editForm" label-position="top" class="artwork-edit-form">
          <el-form-item label="作品标题">
            <el-input v-model="editForm.title" maxlength="100" show-word-limit placeholder="给作品起一个更合适的标题" />
          </el-form-item>

          <el-form-item label="作品描述">
            <el-input
              v-model="editForm.description"
              type="textarea"
              :rows="5"
              placeholder="补充一下创作灵感、媒介、过程或想表达的内容"
            />
          </el-form-item>

          <div class="artwork-edit-grid">
            <el-form-item label="分类">
              <el-cascader
                v-model="editForm.categoryId"
                :options="categoryTree"
                :props="categoryProps"
                placeholder="请选择分类"
                style="width: 100%"
              />
            </el-form-item>

            <el-form-item label="可见性">
              <el-select v-model="editForm.visibility" style="width: 100%">
                <el-option :value="0" label="全员公开" />
                <el-option :value="1" label="仅对自己可见" />
                <el-option :value="2" label="仅粉丝可见" />
              </el-select>
            </el-form-item>
          </div>

          <el-form-item label="版权声明">
            <el-select v-model="editForm.copyrightType" style="width: 100%">
              <el-option :value="0" label="原创作品" />
              <el-option :value="1" label="二创/临摹" />
              <el-option :value="2" label="授权转载" />
              <el-option :value="3" label="禁止商用" />
            </el-select>
          </el-form-item>

          <el-form-item label="标签">
            <el-select
              v-model="editForm.tags"
              multiple
              filterable
              remote
              allow-create
              default-first-option
              :remote-method="searchTags"
              :loading="tagLoading"
              placeholder="搜索已有标签或输入新标签"
              style="width: 100%"
            >
              <el-option v-for="tag in tags" :key="tag.id" :label="tag.name" :value="tag.id" />
            </el-select>
          </el-form-item>
        </el-form>
      </div>

      <template #footer>
        <div class="artwork-edit-footer">
          <el-button round @click="editDialogVisible = false">取消</el-button>
          <el-button type="primary" round @click="saveArtworkEdit">保存修改</el-button>
        </div>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>

import { computed, ref, watch } from 'vue'
import api from '@/utils/api.js'
import { resolveAvatarUrl } from '@/utils/avatar'
import { resolveArtworkImagePreviewUrl, resolveArtworkRawResourceUrl, resolveArtworkResourceDisplayUrl } from '@/utils/artworkMedia'
import { getArtworkOwnerStatusMeta, normalizeArtworkStatus } from '@/utils/artworkStatus'
import { formatRelativeDateTime as formatTime } from '@/utils/date'
import { getCachedArtworkLatestAuditReason, getCachedUserSummary } from '@/utils/viewDataCache'
import { isStoredUserBanned } from '@/utils/userStatus'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import CommentList from '@/components/CommentList.vue'
import ReportDialog from '@/components/ReportDialog.vue'
import ArtworkMedia from '@/components/ArtworkMedia.vue'
import ArtworkStatusNotice from '@/components/ArtworkStatusNotice.vue'
import SupportAppealButton from '@/components/SupportAppealButton.vue'
import HeartNoFill from '@/icons/heartNoFill.vue'
import HeartFilled from '@/icons/heartFilled.vue'
import { Star, StarFilled, EditPen, MoreFilled } from '@element-plus/icons-vue' // 确保图标引入

const router = useRouter()
const route = useRoute()
const artwork = ref({ resources: [], tags: [], category: null })
const liked = ref(false)
const favorited = ref(false)
const newComment = ref('')
const commentCount = ref(0)
const reportDialogVisible = ref(false)
const editDialogVisible = ref(false)
const categories = ref([])
const categoryTree = ref([])
const tags = ref([])
const tagLoading = ref(false)
const categoryProps = {
  value: 'id',
  label: 'name',
  children: 'children',
  emitPath: false
}
const editForm = ref({
  id: null,
  title: '',
  description: '',
  categoryId: null,
  visibility: 0,
  copyrightType: 0,
  tags: []
})

const props = defineProps({
  artworkId: { type: [String, Number], required: true }
})
const emit = defineEmits(['toggleLikeBySonComponent'])
const focusCommentId = computed(() => Number(route.query.commentId) || null)
const focusCommentSenderId = computed(() => Number(route.query.commentSenderId) || null)
const focusCommentContent = computed(() => typeof route.query.commentContent === 'string' ? route.query.commentContent : '')
const hasAuditRejectedHint = computed(() => route.query.auditRejected === '1')

const currentUserId = ref(null)
const auditReason = ref('')
const appealingToSupport = ref(false)
const reportTarget = ref({
  targetId: null,
  targetType: 1,
  title: '举报作品'
})
const showRejectedNotice = computed(() => {
  return normalizeArtworkStatus(artwork.value.status) === 3
    && Number(artwork.value.authorId) === Number(currentUserId.value)
})
const isApprovedArtwork = computed(() => normalizeArtworkStatus(artwork.value.status) === 2)
const showPendingNotice = computed(() => {
  return normalizeArtworkStatus(artwork.value.status) === 1
    && Number(artwork.value.authorId) === Number(currentUserId.value)
})
const canEditArtwork = computed(() => Number(artwork.value.authorId) === Number(currentUserId.value))
const isBannedUser = computed(() => isStoredUserBanned())
const canInteractArtwork = computed(() => isApprovedArtwork.value && !isBannedUser.value)
const interactionDisabledText = computed(() => {
  if (isBannedUser.value) {
    return '当前账号已被封禁，仅支持查看内容'
  }
  return '作品审核通过后才能点赞、收藏和评论'
})

const artworkStatusMeta = computed(() => getArtworkOwnerStatusMeta({
  status: artwork.value.status,
  reportRemoved: artwork.value.reportRemoved,
  reason: auditReason.value
}))

const rejectedNoticeTitle = computed(() => artworkStatusMeta.value.noticeTitle || '这件作品审核未通过')

const rejectedNoticeSubtitle = computed(() => {
  if (auditReason.value) return auditReason.value
  return artworkStatusMeta.value.noticeSubtitle || '暂未提供具体驳回原因，你可以修改后重新提交。'
})

const copyrightLabel = computed(() => {
  const mapping = {
    0: '原创作品',
    1: '二创/临摹',
    2: '授权转载',
    3: '禁止商用'
  }
  return mapping[Number(artwork.value.copyrightType)] || '原创作品'
})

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
 * 作用：处理toggleFollow相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function toggleFollow() {
  if (showBannedActionTip()) return
  try {
    if (!artwork.value.authorFollowed) {
      await api.post(`/users/follow/${artwork.value.authorId}`)
      artwork.value.authorFollowed = true
    } else {
      await api.delete(`/users/follow/${artwork.value.authorId}`)
      artwork.value.authorFollowed = false
    }
  } catch (err) {
    ElMessage.error('操作失败')
  }
}

/**
 * 作用：获取作品。
 * 输入：无。
 * 输出：对应处理结果。
 */
async function fetchArtwork() {
  try {
    const res = await api.get(`/artworks/${props.artworkId}`)
    artwork.value = res.data.data
    await fetchLatestAuditReason()
    await fetchArtworkResources()
    await fetchAuthorInfo(artwork.value.authorId)
    await fetchArtworkTags(props.artworkId)
    await fetchArtworkCategories(artwork.value.categoryId)
  } catch (err) { ElMessage.error('获取作品详情失败') }
}

/**
 * 作用：新增作品视图record。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function addArtworkViewRecord() {
  if (normalizeArtworkStatus(artwork.value.status) !== 2) {
    return
  }
  try {
    await api.post(`/artworks/views/${props.artworkId}`)
    artwork.value.viewCount = (artwork.value.viewCount || 0) + 1
  } catch (err) {
    console.error('更新浏览记录失败', err)
  }
}

/**
 * 作用：获取作品资源。
 * 输入：无。
 * 输出：对应处理结果。
 */
async function fetchArtworkResources() {
  try {
    const res = await api.get(`/artworks/resources/${props.artworkId}`)
    const resources = res.data.data || []
    const artworkStatus = normalizeArtworkStatus(artwork.value.status)
    artwork.value.resources = await Promise.all(resources.map(async resource => ({
      ...resource,
      displayUrl: await resolveArtworkResourceDisplayUrl(api, {
        resourceId: resource.id,
        mediaType: resource.type === 1 ? 2 : 0,
        status: artworkStatus,
        mode: 'detail'
      })
    })))
  } catch (err) { console.error(err) }
}

/**
 * 作用：获取authorinfo。
 * 输入：authorId。
 * 输出：对应处理结果。
 */
async function fetchAuthorInfo(authorId) {
  try {
    const userSummary = await getCachedUserSummary(api, authorId)
    if (userSummary) {
      artwork.value.authorName = userSummary.username
      artwork.value.authorAvatar = resolveAvatarUrl(userSummary.avatar)
    }
    const res1 = await api.get(`/users/follow/${authorId}`)
    artwork.value.authorFollowed = res1.data.data
  } catch (err) { console.error(err) }
}

/**
 * 作用：获取点赞状态。
 * 输入：无。
 * 输出：对应处理结果。
 */
async function fetchLikeStatus() {
  try {
    const res = await api.get(`/artworks/like/${props.artworkId}`)
    liked.value = res.data.data
  } catch (err) { console.error(err) }
}

/**
 * 作用：获取作品标签。
 * 输入：artworkId（作品ID）。
 * 输出：对应处理结果。
 */
async function fetchArtworkTags(artworkId) {
  try {
    const res = await api.get(`/artworks/getTags/${artworkId}`)  // 假设后端提供这个接口
    // 返回格式: [{id:1,name:'插画'},{id:2,name:'水彩'}]
    artwork.value.tags = res.data.data
  } catch (err) {
    console.error('获取作品标签失败', err)
  }
}
/**
 * 作用：获取作品分类。
 * 输入：tagId（标签ID）。
 * 输出：对应处理结果。
 */
async function fetchArtworkCategories(tagId) {
  try {
    const res = await api.get(`/categories/name/${tagId}`)  // 假设后端提供这个接口
    artwork.value.category = res.data.data
  } catch (err) {
    console.error('获取作品分类失败', err)
  }
}

/**
 * 作用：获取最新审核原因。
 * 输入：无。
 * 输出：对应处理结果。
 */
async function fetchLatestAuditReason() {
  if (normalizeArtworkStatus(artwork.value.status) !== 3) {
    auditReason.value = ''
    return
  }

  try {
    auditReason.value = await getCachedArtworkLatestAuditReason(api, props.artworkId)
  } catch (err) {
    auditReason.value = ''
    console.error('获取审核原因失败', err)
  }
}

/**
 * 作用：转发appealto客服。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function forwardAppealToSupport() {
  if (!props.artworkId || appealingToSupport.value) return

  appealingToSupport.value = true
  try {
    const res = await api.post(`/conversations/support/artworks/${props.artworkId}`)
    const supportUserId = res.data.data?.supportUserId
    if (!supportUserId) {
      throw new Error('missing support user id')
    }
    ElMessage.success(showPendingNotice.value ? '已转发给客服' : '已转发给客服进行申诉')
    router.push({
      path: '/notifications',
      query: {
        chatUserId: String(supportUserId)
      }
    })
  } catch (err) {
    ElMessage.error(err?.response?.data?.message || '转发申诉失败')
  } finally {
    appealingToSupport.value = false
  }
}

/**
 * 作用：获取分类。
 * 输入：无。
 * 输出：对应处理结果。
 */
async function fetchCategories() {
  try {
    const res = await api.get('/categories')
    categories.value = res.data.data || []
    categoryTree.value = buildCategoryTree(categories.value)
  } catch (err) {
    console.error('获取分类失败', err)
  }
}

/**
 * 作用：获取all标签。
 * 输入：无。
 * 输出：对应处理结果。
 */
async function fetchAllTags() {
  try {
    const res = await api.get('/tag')
    tags.value = res.data.data || []
  } catch (err) {
    console.error('获取标签失败', err)
  }
}

/**
 * 作用：构建分类树结构。
 * 输入：list（列表数据）。
 * 输出：对应处理结果。
 */
function buildCategoryTree(list) {
  const map = {}
  const tree = []

  list.forEach(item => {
    map[item.id] = { ...item, children: [] }
  })

  list.forEach(item => {
    if (item.parentId === 0) {
      tree.push(map[item.id])
    } else if (map[item.parentId]) {
      map[item.parentId].children.push(map[item.id])
    }
  })

  return tree
}

/**
 * 作用：处理handleUpdateCount相关逻辑。
 * 输入：count。
 * 输出：无返回值或对应处理结果。
 */
function handleUpdateCount(count) {
  commentCount.value = Number(count) || 0
  artwork.value.commentCount = commentCount.value
}

/**
 * 作用：处理handleToggleLike相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function handleToggleLike() {
  if (showBannedActionTip()) return
  try {
    if (!liked.value) {
      await api.post(`/artworks/like/${props.artworkId}`)
      liked.value = true
      artwork.value.likeCount += 1
    } else {
      await api.delete(`/artworks/like/${props.artworkId}`)
      liked.value = false
      artwork.value.likeCount -= 1
    }
    emit('toggleLikeBySonComponent', props.artworkId)
  } catch (err) { ElMessage.error('操作失败') }
}

/**
 * 作用：处理toggleFavorite相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function toggleFavorite() {
  if (showBannedActionTip()) return
  try {
    if (!favorited.value) {
      await api.post(`/artworks/favorite/${props.artworkId}`)
      favorited.value = true
      artwork.value.favoriteCount++
    } else {
      await api.delete(`/artworks/favorite/${props.artworkId}`)
      favorited.value = false
      artwork.value.favoriteCount--
    }
  } catch (err) { ElMessage.error('操作失败') }
}

/**
 * 作用：处理resubmitArtwork相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function resubmitArtwork() {
  if (showBannedActionTip()) return
  try {
    await api.patch('/artworks/publish', null, {
      params: { id: props.artworkId }
    })
    artwork.value.status = 1
    const nextQuery = { ...route.query }
    delete nextQuery.auditRejected
    router.replace({
      path: route.path,
      query: nextQuery
    })
    ElMessage.success('已重新提交审核')
  } catch (err) {
    ElMessage.error(err?.response?.data?.message || '重新提交失败')
  }
}

/**
 * 作用：打开edit弹窗。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function openEditDialog() {
  editForm.value = {
    id: artwork.value.id,
    title: artwork.value.title || '',
    description: artwork.value.description || '',
    categoryId: artwork.value.categoryId || null,
    visibility: artwork.value.visibility ?? 0,
    copyrightType: artwork.value.copyrightType ?? 0,
    tags: (artwork.value.tags || []).map(tag => tag.id)
  }
  editDialogVisible.value = true
}

/**
 * 作用：搜索标签。
 * 输入：query（查询内容）。
 * 输出：无返回值或对应处理结果。
 */
async function searchTags(query) {
  if (!query) {
    await fetchAllTags()
    return
  }

  tagLoading.value = true
  try {
    const res = await api.get('/tag', {
      params: { name: query }
    })
    tags.value = res.data.data || []
  } catch (err) {
    console.error('搜索标签失败', err)
  } finally {
    tagLoading.value = false
  }
}

/**
 * 作用：规范化edit标签。
 * 输入：无。
 * 输出：对应处理结果。
 */
async function normalizeEditTags() {
  const tagIds = []

  for (const tag of editForm.value.tags) {
    if (typeof tag === 'number') {
      tagIds.push(tag)
      continue
    }

    try {
      const res = await api.post('/tag', { name: tag })
      tagIds.push(res.data.data)
    } catch (err) {
      if (err?.response?.data?.code === 21000) {
        const searchRes = await api.get('/tag', {
          params: { name: tag }
        })
        const exactTag = (searchRes.data.data || []).find(item => item.name === tag)
        if (exactTag) {
          tagIds.push(exactTag.id)
          continue
        }
      }
      throw err
    }
  }

  return [...new Set(tagIds)]
}

/**
 * 作用：保存作品edit。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function saveArtworkEdit() {
  if (showBannedActionTip()) return
  if (!editForm.value.title?.trim()) {
    ElMessage.warning('请填写作品标题')
    return
  }

  try {
    const tagIds = await normalizeEditTags()
    await api.patch('/artworks', {
      id: editForm.value.id,
      title: editForm.value.title.trim(),
      description: editForm.value.description?.trim() || '',
      categoryId: editForm.value.categoryId,
      visibility: editForm.value.visibility,
      copyrightType: editForm.value.copyrightType
    })
    await api.patch(`/artworks/${editForm.value.id}/tags`, tagIds)

    artwork.value.title = editForm.value.title.trim()
    artwork.value.description = editForm.value.description?.trim() || ''
    artwork.value.categoryId = editForm.value.categoryId
    artwork.value.visibility = editForm.value.visibility
    artwork.value.copyrightType = editForm.value.copyrightType
    await fetchArtworkCategories(editForm.value.categoryId)
    await fetchArtworkTags(editForm.value.id)

    editDialogVisible.value = false
    ElMessage.success('作品修改成功')
  } catch (err) {
    ElMessage.error(err?.response?.data?.message || '修改失败')
  }
}

/**
 * 作用：获取收藏状态。
 * 输入：无。
 * 输出：对应处理结果。
 */
async function fetchFavoriteStatus() {
  try {
    const res = await api.get(`/artworks/favorite/${props.artworkId}`)
    favorited.value = res.data.data
  } catch (err) { console.error(err) }
}

const commentKey = ref(0)
/**
 * 作用：提交评论。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function submitComment() {
  if (showBannedActionTip()) return
  if (!newComment.value.trim()) return
  try {
    await api.post('/comments', { artworkId: props.artworkId, content: newComment.value })
    newComment.value = ''
    ElMessage.success('评论成功')
    commentKey.value++
  } catch (err) { ElMessage.error('发表评论失败') }
}
/**
 * 作用：跳转分类。
 * 输入：name。
 * 输出：无返回值或对应处理结果。
 */
function goCategory(name) {
  if (!name) return
  router.push({
    path: '/search',
    query: {
      keyword: name,
      tab: 'category'
    }
  })
}

/**
 * 作用：跳转标签。
 * 输入：name。
 * 输出：无返回值或对应处理结果。
 */
function goTag(name) {
  if (!name) return
  router.push({
    path: '/search',
    query: {
      keyword: name,
      tab: 'tag'
    }
  })
}

/**
 * 作用：跳转authorprofile。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function goAuthorProfile() {
  if (!artwork.value.authorId) return
  router.push(`/profile/${artwork.value.authorId}`)
}

/**
 * 作用：跳转edit作品。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function goEditArtwork() {
  if (!artwork.value.id) return
  router.push(`/artworks/${artwork.value.id}/edit`)
}

/**
 * 作用：处理handleArtworkCommand相关逻辑。
 * 输入：command。
 * 输出：无返回值或对应处理结果。
 */
async function handleArtworkCommand(command) {
  if (command === 'edit') {
    goEditArtwork()
    return
  }

  if (command === 'resubmit') {
    await resubmitArtwork()
    return
  }

  if (command === 'report') {
    openReportDialog()
    return
  }

  if (command === 'delete') {
    await deleteArtwork()
  }
}

/**
 * 作用：删除作品。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function deleteArtwork() {
  if (showBannedActionTip()) return
  try {
    await ElMessageBox.confirm('删除后将无法恢复，确认删除这件作品吗？', '删除作品', {
      confirmButtonText: '删除',
      cancelButtonText: '取消',
      type: 'warning'
    })
  } catch {
    return
  }

  try {
    await api.delete(`/artworks/${props.artworkId}`)
    const nextQuery = { ...route.query }
    delete nextQuery.artworkId
    delete nextQuery.commentId
    delete nextQuery.commentSenderId
    delete nextQuery.commentContent
    delete nextQuery.auditRejected
    await router.replace({
      path: route.path,
      query: nextQuery
    })
    ElMessage.success('作品已删除')
  } catch (err) {
    ElMessage.error(err?.response?.data?.message || '删除失败')
  }
}

/**
 * 作用：打开举报弹窗。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function openReportDialog() {
  if (showBannedActionTip()) return
  reportTarget.value = {
    targetId: Number(props.artworkId),
    targetType: 1,
    title: '举报作品'
  }
  reportDialogVisible.value = true
}

/**
 * 作用：打开评论举报弹窗。
 * 输入：comment。
 * 输出：无返回值或对应处理结果。
 */
function openCommentReportDialog(comment) {
  if (showBannedActionTip()) return
  reportTarget.value = {
    targetId: Number(comment.commentId),
    targetType: 2,
    title: '举报评论'
  }
  reportDialogVisible.value = true
}

/**
 * 作用：加载作品detail。
 * 输入：无。
 * 输出：对应处理结果。
 */
async function loadArtworkDetail() {
  currentUserId.value = localStorage.getItem('userId')
  commentCount.value = 0
  await fetchCategories()
  await fetchAllTags()
  await fetchArtwork()
  await fetchLikeStatus()
  await fetchFavoriteStatus()
  await addArtworkViewRecord()
}

watch(() => props.artworkId, loadArtworkDetail, { immediate: true })
</script>

<style scoped>
/* 容器全屏或固定高度，方便左右对齐 */
.artwork-detail-container {
  display: flex;
  justify-content: center;
  width: 100%;
  max-width: 100%;
  min-width: 0;
  background-color: #f5f5f5;
  height: 90vh;
  /* 设定整体视口高度 */
  border-radius: 12px;
}

.artwork-content-wrapper {
  display: flex;
  width: min(1200px, 100%);
  max-width: 100%;
  /* 或者 100% */
  background: #fff;
  border-radius: 12px;
  overflow: hidden;
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.1);
}

/* 左侧样式 */
.artwork-left {
  flex: 1.5; /* 原来 1.2 → 更大 */
  position: relative;
  background-color: #000;
  display: flex;
  align-items: center;
}

.custom-carousel {
  width: 100%;
  height: 100%;
}

.media-container {
  height: 100%;
  display: flex;
  justify-content: center;
  align-items: center;
}

.media-container img,
.media-container video {
  width: 100%;
  height: 100%;
  object-fit: contain;
}

.media-container :deep(.artwork-media-shell) {
  width: 100%;
  height: 100%;
}

.media-container :deep(.artwork-media) {
  object-fit: contain;
}

.author-clickable {
  cursor: pointer;
}

.author-actions {
  margin-left: auto;
  display: inline-flex;
  align-items: center;
  gap: 8px;
}

.artwork-more-btn {
  width: 34px;
  height: 34px;
  border: none;
  border-radius: 50%;
  background: transparent;
  color: #4b5563;
  display: inline-flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: color 0.2s ease, background 0.2s ease;
}

.artwork-more-btn:hover {
  background: #f3f4f6;
}

.report-btn {
  color: #7b8698;
  padding: 0 4px;
}

/* 右侧样式：Flex纵向布局 */
.artwork-right {
  flex: 0.7; /* 原来 0.8 → 更小 */
  display: flex;
  flex-direction: column;
  padding: 24px;
  background: #fff;
  border-left: 1px solid #eee;
}

.info-section {
  flex-shrink: 0;
  /* 头部不压缩 */
}

.title-row {
  display: flex;
  align-items: center;
  gap: 12px;
  margin-bottom: 12px;
  flex-wrap: wrap;
}

.title-main {
  display: inline-flex;
  align-items: center;
  gap: 10px;
  flex-wrap: wrap;
}

.title {
  margin: 0;
  font-size: 1.5rem;
  color: #333;
}

.audit-notice {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  padding: 12px 14px;
  margin-bottom: 14px;
  border-radius: 16px;
  background: #fff5f5;
  border-left: 3px solid #e25555;
}

.audit-appeal-btn {
  flex-shrink: 0;
  background: #d84b4b;
  border-color: #d84b4b;
  color: #fff;
}

.audit-appeal-btn:hover,
.audit-appeal-btn:focus {
  background: #c53d3d;
  border-color: #c53d3d;
  color: #fff;
}

.audit-contact-btn {
  background: #2f80ff;
  border-color: #2f80ff;
  color: #fff;
}

.audit-contact-btn:hover,
.audit-contact-btn:focus {
  background: #256fe0;
  border-color: #256fe0;
  color: #fff;
}

.audit-notice-title {
  font-size: 14px;
  font-weight: 600;
  color: #9b3131;
}

.audit-notice-subtitle {
  margin-top: 4px;
  font-size: 12px;
  color: #b06d6d;
}

.audit-notice.is-pending {
  background: #f3f7ff;
  border-left-color: #2f80ff;
}

.audit-notice.is-pending .audit-notice-title {
  color: #315ea8;
}

.audit-notice.is-pending .audit-notice-subtitle {
  color: #6a82b2;
}

/* 作品分类 */
.artwork-category {
  display: flex;
  gap: 6px;
}
.category-item {
  background: #f0f2f5;
  padding: 2px 6px;
  border-radius: 12px;
  font-size: 0.85rem;
  color: #606266;
  cursor: pointer;
  transition: all 0.2s;
}
.category-item:hover {
  background: #409eff;
  color: #fff;
}

.description {
  color: #666;
  line-height: 1.6;
  margin-bottom: 12px;
}

.meta-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 12px;
}

.media-copyright-note {
  position: absolute;
  top: 14px;
  left: 14px;
  z-index: 8;
  padding: 6px 10px;
  border-radius: 999px;
  color: #98a2b3;
  font-size: 12px;
  line-height: 1.4;
  white-space: nowrap;
  background: rgba(255, 255, 255, 0.18);
  border: 1px solid rgba(255, 255, 255, 0.3);
  backdrop-filter: blur(14px) saturate(150%);
  -webkit-backdrop-filter: blur(14px) saturate(150%);
}

.meta-info {
  display: flex;
  align-items: center;
  justify-content: space-between;
  gap: 14px;
  min-width: 0;
  width: 100%;
}

.report-panel {
  padding-top: 8px;
}

.report-title {
  margin: 0;
  font-size: 22px;
  color: #222;
}

.report-subtitle {
  margin: 8px 0 18px;
  color: #8a94a6;
}

.report-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

.publish-time {
  font-size: 12px;
  color: #999;
}

.view-count {
  font-size: 12px;
  color: #999;
  white-space: nowrap;
  margin-left: auto;
  text-align: right;
}

.artwork-edit-panel {
  padding-top: 8px;
}

.artwork-edit-header {
  margin-bottom: 18px;
}

.artwork-edit-title {
  margin: 0;
  font-size: 24px;
  color: #222;
}

.artwork-edit-subtitle {
  margin: 8px 0 0;
  color: #8a94a6;
  font-size: 14px;
}

.artwork-edit-grid {
  display: grid;
  grid-template-columns: repeat(2, minmax(0, 1fr));
  gap: 16px;
}

.artwork-edit-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}

/* 中间评论区高度固定并滚动 */
.comments-section {
  flex: 1;
  /* 自动撑开 */
  overflow: hidden;
  /* 防止溢出 */
  display: flex;
  flex-direction: column;
  min-height: 200px;
}

.comment-list-wrapper {
  flex: 1;
  overflow-y: auto;
  /* 只有这里滚动 */
  padding-right: 8px;
}

.comment-header {
  font-weight: bold;
  margin-bottom: 12px;
  color: #333;
}

/* 底部操作区 */
.actions-section {
  flex-shrink: 0;
  background: #fff;
  padding: 2px 0; /* 只压缩上下留白 */
}

.interaction-bar {
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 2px 0; /* 只减少上下间距，不改横向布局 */
}

/* 评论输入框整体容器（仿小红书） */
.comment-trigger {
  flex: 1;
  display: flex;
  align-items: center;
  background: #f5f5f5;
  border-radius: 20px;
  padding: 6px 12px;
  transition: all 0.2s;
}

/* hover效果 */
.comment-trigger:hover {
  background: #eee;
}

/* 输入框去除默认样式 */
.fake-input :deep(.el-input__wrapper) {
  background: transparent;
  box-shadow: none;
  padding: 0;
}

/* 去除输入框内的focus样式 */
.fake-input :deep(.el-input__inner:focus) {
  outline: none;
  box-shadow: none;
}

/* 输入文字 */
.fake-input :deep(.el-input__inner) {
  font-size: 14px;
  color: #333;
}

/* placeholder颜色 */
.fake-input :deep(.el-input__inner::placeholder) {
  color: #999;
}

/* 聚焦时更明显一点 */
.fake-input :deep(.el-input__wrapper.is-focus) {
  background: #fff;
  border-radius: 20px;
  box-shadow: none !important; /* 去掉默认蓝色边框 */
  outline: none;
}

/* 评论输入框外层获得焦点时的轻微边框 */
.comment-trigger:focus-within {
  background: #fff;
  box-shadow: 0 0 0 1px #e4e7ed; /* 轻微边框替代默认蓝框 */
}

.stats-group {
  display: flex;
  gap: 16px;
  margin-left: 10px;
}

.interaction-disabled-tip {
  flex: 1;
  padding: 10px 14px;
  border-radius: 18px;
  background: #f3f4f6;
  color: #7b8698;
  font-size: 13px;
}

.stat-item {
  display: flex;
  align-items: center;
  gap: 4px;
  cursor: pointer;
  color: #666;
  font-size: 13px;
}

.icon-btn {
  font-size: 24px;
  transition: transform 0.2s;
}

.icon-btn:hover {
  transform: scale(1.1);
}

.active {
  color: #f56c6c;
}

.active_fav {
  color: #f7ba2a;
}


/* 自定义滚动条 */
.comment-list-wrapper::-webkit-scrollbar {
  width: 6px;
}

.comment-list-wrapper::-webkit-scrollbar-thumb {
  background-color: #ddd;
  border-radius: 3px;
}


.author-info {
  display: flex;
  align-items: center;
  gap: 8px;
  margin-bottom: 12px;
}
.author-name {
  font-weight: 500;
  color: #333;
  margin-left: 8px;
}
.follow-btn {
  margin-left: auto;
  height: 28px;
  padding: 0 12px;
  font-size: 13px;
}
</style>
<style scoped>
.artwork-tag {
  color: #409eff;
  cursor: pointer;
  margin-left: 4px;
  font-size: 0.9rem;
}
.artwork-tag:hover {
  text-decoration: underline;
}
</style>
