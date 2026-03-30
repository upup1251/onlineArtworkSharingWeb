<template>
  <ArtworkEditorForm
    mode="edit"
    title="修改作品"
    subtitle="像重新上传一样调整资源、顺序和作品信息。"
    :initial-form="form"
    :initial-file-list="fileList"
    :category-tree="categoryTree"
    :category-props="categoryProps"
    :tags="tags"
    :tag-loading="tagLoading"
    :is-submitting="isSubmitting"
    :is-banned-user="isBannedUser"
    :submit-text="submitText"
    :search-tags="searchTags"
    @back="$router.back()"
    @submit="submit"
  />
</template>

<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '@/utils/api'
import { isStoredUserBanned } from '@/utils/userStatus'
import ArtworkEditorForm from '@/components/ArtworkEditorForm.vue'

const router = useRouter()
const route = useRoute()
const artworkId = Number(route.params.id)
const isSubmitting = ref(false)
const fileList = ref([])
const categories = ref([])
const tags = ref([])
const categoryTree = ref([])
const tagLoading = ref(false)
const originalStatus = ref(null)
const isBannedUser = ref(false)
const duplicateWarnings = ref([])
const categoryProps = {
  value: 'id',
  label: 'name',
  children: 'children',
  emitPath: false
}

const form = ref({
  title: '',
  description: '',
  categoryId: null,
  visibility: 0,
  copyrightType: 0,
  tags: []
})

const submitText = computed(() => {
  const status = normalizeStatus(originalStatus.value)
  if (status === 0 || status === 3) return '保存并提交审核'
  return '保存修改'
})

onMounted(loadEditData)

/**
 * 作用：加载editdata。
 * 输入：无。
 * 输出：对应处理结果。
 */
async function loadEditData() {
  isBannedUser.value = isStoredUserBanned()
  try {
    const [categoryRes, tagRes, artworkRes, resourceRes, artworkTagRes] = await Promise.all([
      api.get('/categories'),
      api.get('/tag'),
      api.get(`/artworks/${artworkId}`),
      api.get(`/artworks/resources/${artworkId}`),
      api.get(`/artworks/getTags/${artworkId}`).catch(() => ({ data: { data: [] } }))
    ])

    categories.value = categoryRes.data.data || []
    tags.value = tagRes.data.data || []
    categoryTree.value = buildTree(categories.value)

    const artwork = artworkRes.data.data
    originalStatus.value = artwork.status
    form.value = {
      title: artwork.title || '',
      description: artwork.description || '',
      categoryId: artwork.categoryId || null,
      visibility: artwork.visibility ?? 0,
      copyrightType: artwork.copyrightType ?? 0,
      tags: (artworkTagRes.data.data || []).map(tag => tag.id)
    }

    const resources = (resourceRes.data.data || []).slice().sort((a, b) => (a.sortOrder || 0) - (b.sortOrder || 0))
    fileList.value = await Promise.all(resources.map(resourceToUploadItem))
  } catch (err) {
    console.error('加载作品编辑数据失败', err)
    ElMessage.error(err?.response?.data?.message || '加载作品失败')
  }
}

/**
 * 作用：构建树结构。
 * 输入：list（列表数据）。
 * 输出：对应处理结果。
 */
function buildTree(list) {
  const map = {}
  const tree = []
  list.forEach(item => {
    map[item.id] = { ...item, children: [] }
  })
  list.forEach(item => {
    if (item.parentId === 0) tree.push(map[item.id])
    else if (map[item.parentId]) map[item.parentId].children.push(map[item.id])
  })
  return tree
}

/**
 * 作用：处理resourceToUploadItem相关逻辑。
 * 输入：resource。
 * 输出：无返回值或对应处理结果。
 */
async function resourceToUploadItem(resource) {
  const response = await api.get(`/artworks/resources/raw/${resource.id}`, {
    responseType: 'blob'
  })
  const blob = response.data
  const url = URL.createObjectURL(blob)
  const file = new File([blob], resource.resourceUrl, { type: blob.type || 'image/png' })
  return {
    uid: `existing-${resource.id}`,
    name: resource.resourceUrl,
    url,
    raw: file,
    mediaType: resource.type ?? 0
  }
}

/**
 * 作用：搜索标签。
 * 输入：query（查询内容）。
 * 输出：无返回值或对应处理结果。
 */
async function searchTags(query) {
  if (isBannedUser.value && query) return
  if (!query) {
    const res = await api.get('/tag')
    tags.value = res.data.data || []
    return
  }
  tagLoading.value = true
  try {
    const res = await api.get('/tag', { params: { name: query } })
    tags.value = res.data.data || []
  } catch (err) {
    console.error('搜索标签失败', err)
  } finally {
    tagLoading.value = false
  }
}

/**
 * 作用：处理handleTags相关逻辑。
 * 输入：tagValues。
 * 输出：无返回值或对应处理结果。
 */
async function handleTags(tagValues) {
  const tagIds = []
  for (const tag of tagValues) {
    if (typeof tag === 'number') {
      tagIds.push(tag)
      continue
    }
    try {
      const res = await api.post('/tag', { name: tag })
      tagIds.push(res.data.data)
    } catch (err) {
      if (err?.response?.data?.code === 21000) {
        const searchRes = await api.get('/tag', { params: { name: tag } })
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
  if (status && typeof status === 'object' && 'code' in status) return status.code
  return null
}

/**
 * 作用：提交相关逻辑。
 * 输入：结构化参数。
 * 输出：无返回值或对应处理结果。
 */
async function submit({ form: nextForm, fileList: nextFileList }) {
  if (isBannedUser.value) {
    ElMessage.warning('当前账号已被封禁，仅支持查看内容')
    return
  }
  if (!nextForm.title.trim()) return ElMessage.warning('请填写作品标题')
  if (nextFileList.length === 0) return ElMessage.warning('请至少上传一张图片或一个视频')

  isSubmitting.value = true
  try {
    duplicateWarnings.value = []
    await api.patch('/artworks', {
      id: artworkId,
      title: nextForm.title.trim(),
      description: nextForm.description?.trim() || '',
      categoryId: nextForm.categoryId,
      visibility: nextForm.visibility,
      copyrightType: nextForm.copyrightType
    })

    const tagIds = await handleTags(nextForm.tags)
    await api.patch(`/artworks/${artworkId}/tags`, tagIds)
    await api.delete(`/artworks/${artworkId}/resources`)

    for (let i = 0; i < nextFileList.length; i++) {
      const file = nextFileList[i]
      const formData = new FormData()
      const artworkResource = {
        artworkId,
        type: typeof file.mediaType === 'number' ? file.mediaType : (file.raw?.type?.startsWith('video/') ? 1 : 0),
        sortOrder: i
      }
      formData.append('artworkResource', new Blob([JSON.stringify(artworkResource)], { type: 'application/json' }))
      formData.append('file', file.raw)
      const uploadRes = await api.post('/artworks/resource', formData, {
        timeout: 180000
      })
      const uploadData = uploadRes.data?.data
      if (uploadData?.duplicateCandidateCount > 0) {
        const titles = (uploadData.duplicateCandidates || [])
          .map(item => item.artworkTitle || '未命名作品')
          .join('、')
        duplicateWarnings.value.push(`第 ${i + 1} 个资源疑似与 ${titles} 重复`)
      }
    }

    const status = normalizeStatus(originalStatus.value)
    if (status === 0 || status === 3) {
      await api.patch('/artworks/publish', null, { params: { id: artworkId } })
    }

    ElMessage.success(status === 0 || status === 3 ? '作品已更新并重新提交审核' : '作品修改成功')
    if (duplicateWarnings.value.length > 0) {
      ElMessage.warning(`已检测到疑似重复资源，审核时会重点提示：${duplicateWarnings.value[0]}`)
    }
    router.push({ path: '/artworks', query: { artworkId: String(artworkId) } })
  } catch (err) {
    console.error('修改作品失败', err)
    ElMessage.error(err?.code === 'ECONNABORTED' ? '资源上传超时，请稍后重试' : (err?.response?.data?.message || '修改过程中出现错误，请稍后重试'))
  } finally {
    isSubmitting.value = false
  }
}
</script>
