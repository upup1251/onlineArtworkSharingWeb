<template>
  <ArtworkEditorForm
    mode="create"
    title="发布新作品"
    subtitle="让世界看到你的创意，支持多图及视频拖拽排序"
    :initial-form="form"
    :initial-file-list="fileList"
    :category-tree="categoryTree"
    :tags="tags"
    :tag-loading="tagLoading"
    :is-submitting="isSubmitting"
    :is-banned-user="isBannedUser"
    submit-text="确认发布作品"
    :search-tags="searchTags"
    @back="$router.back()"
    @submit="submit"
  />
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '@/utils/api'
import { isStoredUserBanned } from '@/utils/userStatus'
import ArtworkEditorForm from '@/components/ArtworkEditorForm.vue'

const router = useRouter()
const isSubmitting = ref(false)
const fileList = ref([])
const categories = ref([])
const categoryTree = ref([])
const tags = ref([])
const tagLoading = ref(false)
const isBannedUser = ref(false)
const duplicateWarnings = ref([])

const form = ref({
  title: '',
  description: '',
  categoryId: null,
  visibility: 0,
  copyrightType: 0,
  tags: [],
  resources: []
})

onMounted(async () => {
  isBannedUser.value = isStoredUserBanned()
  try {
    const [cRes, tRes] = await Promise.all([
      api.get('/categories'),
      api.get('/tag')
    ])
    categories.value = cRes.data.data
    tags.value = tRes.data.data
    categoryTree.value = buildTree(categories.value)
  } catch (err) {
    console.error('数据加载失败', err)
  }
})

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
    if (item.parentId === 0) {
      tree.push(map[item.id])
    } else if (map[item.parentId]) {
      map[item.parentId].children.push(map[item.id])
    }
  })

  return tree
}

/**
 * 作用：搜索标签。
 * 输入：query（查询内容）。
 * 输出：无返回值或对应处理结果。
 */
async function searchTags(query) {
  if (isBannedUser.value && query) return
  if (!query) return

  tagLoading.value = true
  try {
    const res = await api.get('/tag', {
      params: { name: query }
    })
    tags.value = res.data.data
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
 * 作用：提交相关逻辑。
 * 输入：结构化参数。
 * 输出：无返回值或对应处理结果。
 */
async function submit({ form: nextForm, fileList: nextFileList }) {
  if (isBannedUser.value) {
    ElMessage.warning('当前账号已被封禁，仅支持查看内容')
    return
  }
  if (!nextForm.title) return ElMessage.warning('请填写作品标题')
  if (nextFileList.length === 0) return ElMessage.warning('请至少上传一张图片或一个视频')

  isSubmitting.value = true
  try {
    duplicateWarnings.value = []
    const draftRes = await api.post('/artworks/draft', nextForm)
    const artworkId = draftRes.data.data

    const tagIds = await handleTags(nextForm.tags)
    for (const tagId of tagIds) {
      await api.post('/artworks/tags', {
        artworkId,
        tagId
      })
    }

    for (let i = 0; i < nextFileList.length; i++) {
      const file = nextFileList[i]
      const formData = new FormData()
      const artworkResource = {
        artworkId,
        type: file.raw?.type?.startsWith('video/') ? 1 : 0,
        sortOrder: i
      }

      formData.append(
        'artworkResource',
        new Blob([JSON.stringify(artworkResource)], { type: 'application/json' })
      )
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

    await api.patch('/artworks/publish', null, { params: { id: artworkId } })

    ElMessage.success('恭喜！作品发布成功')
    if (duplicateWarnings.value.length > 0) {
      ElMessage.warning(`已检测到疑似重复资源，审核时会重点提示：${duplicateWarnings.value[0]}`)
    }
    router.push('/artworks')
  } catch (err) {
    console.error('发布流程出错', err)
    ElMessage.error(err?.code === 'ECONNABORTED' ? '资源上传超时，请稍后重试' : '发布过程中出现错误，请检查内容后重试')
  } finally {
    isSubmitting.value = false
  }
}
</script>
