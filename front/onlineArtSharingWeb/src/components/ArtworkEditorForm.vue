<template>
  <div class="publish-container">
    <div class="publish-card">
      <div class="publish-header">
        <h2 class="title">{{ title }}</h2>
        <p class="subtitle">{{ subtitle }}</p>
      </div>

      <div class="publish-content">
        <div class="upload-section">
          <div v-if="isBannedUser" class="ban-inline-tip">
            当前账号已被封禁，仅支持查看内容，不能{{ mode === 'edit' ? '修改作品或上传资源' : '发布作品或上传资源' }}。
          </div>
          <div class="section-label">作品内容</div>

          <div
            class="upload-area"
            :class="{ 'is-empty': localFileList.length === 0 }"
            @dragenter.prevent
            @dragover.prevent
            @drop.prevent="handleDrop"
          >
            <draggable
              v-model="localFileList"
              item-key="uid"
              class="draggable-container"
              animation="300"
              :disabled="isBannedUser"
              ghost-class="ghost"
            >
              <template #item="{ element, index }">
                <div class="preview-item">
                  <img v-if="getFileType(element) === 0" :src="element.url" class="preview-img" />
                  <video v-else :src="element.url" class="preview-video" muted playsinline preload="metadata" />
                  <div v-if="getFileType(element) === 1" class="media-badge">视频</div>
                  <div v-if="index === 0" class="cover-tag">封面</div>
                  <div class="order-badge">{{ index + 1 }}</div>
                  <div class="delete-mask" :class="{ disabled: isBannedUser }" @click.stop="removeFile(index)">
                    <el-icon :size="20"><Delete /></el-icon>
                    <span>删除</span>
                  </div>
                </div>
              </template>
            </draggable>

            <el-upload
              v-if="localFileList.length < maxFileCount"
              v-model:file-list="localFileList"
              list-type="picture-card"
              :show-file-list="false"
              :auto-upload="false"
              :on-change="handleFileChange"
              multiple
              :disabled="isBannedUser"
              accept="image/jpeg,image/png,video/mp4"
              class="custom-uploader"
            >
              <div class="upload-trigger">
                <el-icon :size="28"><Plus /></el-icon>
                <span v-if="localFileList.length === 0">点击或拖拽上传</span>
              </div>
            </el-upload>
          </div>

          <div class="upload-tip">
            <el-icon><InfoFilled /></el-icon>
            支持 JPG/PNG/MP4。视频作品当前仅支持单个 MP4 文件，不能与图片混传。
          </div>
        </div>

        <div class="info-section">
          <el-form :model="localForm" label-position="top">
            <el-form-item label="作品标题">
              <el-input v-model="localForm.title" placeholder="给作品起一个响亮的标题" maxlength="100" show-word-limit :disabled="isBannedUser" />
            </el-form-item>

            <el-form-item label="作品描述">
              <el-input v-model="localForm.description" type="textarea" :rows="5" placeholder="介绍一下你的创作灵感和过程..." :disabled="isBannedUser" />
            </el-form-item>

            <div class="form-row">
              <el-form-item label="分类" class="flex-1">
                <el-cascader
                  v-model="localForm.categoryId"
                  :options="categoryTree"
                  :props="categoryProps"
                  placeholder="请选择分类"
                  style="width: 100%"
                  :disabled="isBannedUser"
                />
              </el-form-item>

              <el-form-item label="可见性" class="flex-1">
                <el-select v-model="localForm.visibility" style="width: 100%" :disabled="isBannedUser">
                  <el-option :value="0" label="全员公开" />
                  <el-option :value="1" label="仅对自己可见" />
                  <el-option :value="2" label="仅粉丝可见" />
                </el-select>
              </el-form-item>
            </div>

            <el-form-item label="版权声明">
              <el-select v-model="localForm.copyrightType" style="width: 100%" :disabled="isBannedUser">
                <el-option :value="0" label="原创作品" />
                <el-option :value="1" label="二创/临摹" />
                <el-option :value="2" label="授权转载" />
                <el-option :value="3" label="禁止商用" />
              </el-select>
            </el-form-item>

            <el-form-item label="添加标签">
              <el-select
                v-model="localForm.tags"
                multiple
                filterable
                remote
                allow-create
                default-first-option
                :remote-method="handleSearchTags"
                :loading="tagLoading"
                :disabled="isBannedUser"
                placeholder="搜索已有标签或输入新标签"
                style="width: 100%"
              >
                <el-option v-for="tag in tags" :key="tag.id" :label="tag.name" :value="tag.id" />
              </el-select>
            </el-form-item>

            <div class="submit-area">
              <el-button size="large" round @click="$emit('back')">返回</el-button>
              <el-button type="primary" size="large" round class="publish-btn" :loading="isSubmitting" :disabled="isBannedUser" @click="handleSubmit">
                {{ submitText }}
              </el-button>
            </div>
          </el-form>
        </div>
      </div>
    </div>
  </div>
</template>

<script setup>
import { ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import { Plus, Delete, InfoFilled } from '@element-plus/icons-vue'
import draggable from 'vuedraggable'

const props = defineProps({
  mode: { type: String, default: 'create' },
  title: { type: String, required: true },
  subtitle: { type: String, required: true },
  initialForm: { type: Object, required: true },
  initialFileList: { type: Array, default: () => [] },
  categoryTree: { type: Array, default: () => [] },
  categoryProps: {
    type: Object,
    default: () => ({
      value: 'id',
      label: 'name',
      children: 'children',
      emitPath: false
    })
  },
  tags: { type: Array, default: () => [] },
  tagLoading: { type: Boolean, default: false },
  isSubmitting: { type: Boolean, default: false },
  isBannedUser: { type: Boolean, default: false },
  submitText: { type: String, default: '确认提交' },
  maxFileCount: { type: Number, default: 9 },
  searchTags: { type: Function, default: null }
})

const emit = defineEmits(['submit', 'back'])

const localForm = ref(createFormSnapshot(props.initialForm))
const localFileList = ref([...props.initialFileList])

const ALLOWED_FILE_TYPES = new Set(['image/jpeg', 'image/png', 'video/mp4'])

watch(
  () => props.initialForm,
  (value) => {
    localForm.value = createFormSnapshot(value)
  },
  { immediate: true, deep: true }
)

watch(
  () => props.initialFileList,
  (value) => {
    localFileList.value = [...value]
  },
  { immediate: true, deep: true }
)

/**
 * 作用：创建formsnapshot。
 * 输入：form（表单对象）。
 * 输出：无返回值或对应处理结果。
 */
function createFormSnapshot(form) {
  return {
    title: '',
    description: '',
    categoryId: null,
    visibility: 0,
    copyrightType: 0,
    tags: [],
    ...form,
    tags: [...(form?.tags || [])]
  }
}

/**
 * 作用：处理showBannedActionTip相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function showBannedActionTip() {
  if (!props.isBannedUser) return false
  ElMessage.warning('当前账号已被封禁，仅支持查看内容')
  return true
}

/**
 * 作用：获取file类型。
 * 输入：file（上传文件）。
 * 输出：对应处理结果。
 */
function getFileType(file) {
  if (typeof file.mediaType === 'number') return file.mediaType
  if (!file.raw) return 0
  return file.raw.type.startsWith('video/') ? 1 : 0
}

/**
 * 作用：校验file。
 * 输入：file（上传文件）。
 * 输出：无返回值或对应处理结果。
 */
function validateFile(file) {
  const raw = file?.raw || file
  if (!raw) {
    ElMessage.warning('文件读取失败，请重新选择')
    return false
  }
  if (!ALLOWED_FILE_TYPES.has(raw.type)) {
    ElMessage.warning('仅支持 JPG、PNG 或 MP4 文件')
    return false
  }
  return true
}

/**
 * 作用：规范化filelist。
 * 输入：nextFileList（文件列表）。
 * 输出：对应处理结果。
 */
function normalizeFileList(nextFileList) {
  const validFiles = []
  for (const file of nextFileList) {
    if (!validateFile(file)) continue
    validFiles.push(file)
  }

  if (validFiles.length === 0) {
    return []
  }

  const hasVideo = validFiles.some(file => getFileType(file) === 1)
  const hasImage = validFiles.some(file => getFileType(file) === 0)

  if (hasVideo && hasImage) {
    ElMessage.warning('视频作品不能和图片一起上传')
    return [...localFileList.value]
  }

  if (hasVideo && validFiles.length > 1) {
    ElMessage.warning('当前仅支持上传单个视频作品')
    return [...localFileList.value]
  }

  if (validFiles.length > props.maxFileCount) {
    ElMessage.warning(`最多只能上传 ${props.maxFileCount} 个文件`)
    return validFiles.slice(0, props.maxFileCount)
  }

  return validFiles
}

/**
 * 作用：处理handleFileChange相关逻辑。
 * 输入：file（上传文件）；updatedFileList。
 * 输出：无返回值或对应处理结果。
 */
function handleFileChange(file, updatedFileList) {
  if (showBannedActionTip()) return
  const normalized = normalizeFileList(updatedFileList)
  if (!normalized) return
  localFileList.value = normalized
}

/**
 * 作用：处理handleDrop相关逻辑。
 * 输入：event（事件对象）。
 * 输出：无返回值或对应处理结果。
 */
function handleDrop(event) {
  if (showBannedActionTip()) return
  const droppedFiles = Array.from(event.dataTransfer?.files || [])
  if (!droppedFiles.length) return

  const availableSlots = Math.max(props.maxFileCount - localFileList.value.length, 0)
  const nextFiles = droppedFiles.slice(0, availableSlots).map((file, index) => ({
    uid: `dropped-${Date.now()}-${index}`,
    name: file.name,
    url: URL.createObjectURL(file),
    raw: file
  }))

  const normalized = normalizeFileList([...localFileList.value, ...nextFiles])
  if (!normalized) return
  localFileList.value = normalized
}

/**
 * 作用：移除file。
 * 输入：index。
 * 输出：无返回值或对应处理结果。
 */
function removeFile(index) {
  if (showBannedActionTip()) return
  localFileList.value.splice(index, 1)
}

/**
 * 作用：处理handleSearchTags相关逻辑。
 * 输入：query（查询内容）。
 * 输出：无返回值或对应处理结果。
 */
function handleSearchTags(query) {
  props.searchTags?.(query)
}

/**
 * 作用：处理handleSubmit相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function handleSubmit() {
  emit('submit', {
    form: {
      ...localForm.value,
      tags: [...localForm.value.tags]
    },
    fileList: [...localFileList.value]
  })
}
</script>

<style scoped>
.publish-container {
  min-height: 80vh;
  padding: 10px 10px;
  display: flex;
  justify-content: center;
}

.publish-card {
  background: var(--surface-card);
  width: 100%;
  max-width: 1100px;
  border-radius: var(--radius-xl);
  box-shadow: 0 15px 35px rgba(0, 0, 0, 0.05);
  padding: 40px;
}

.publish-header {
  margin-bottom: 35px;
  border-left: 5px solid #409eff;
  padding-left: 20px;
}

.title {
  font-size: 26px;
  font-weight: 700;
  color: #2c3e50;
  margin: 0;
}

.subtitle {
  color: #7f8c8d;
  margin-top: 6px;
  font-size: 14px;
}

.publish-content {
  display: grid;
  grid-template-columns: 390px minmax(0, 1fr);
  gap: 50px;
}

.upload-section,
.info-section {
  min-width: 0;
}

.upload-area {
  display: grid;
  grid-template-columns: repeat(3, 108px);
  justify-content: start;
  align-content: start;
  gap: 12px;
  background: #fbfbfd;
  padding: 20px;
  border-radius: var(--radius-md);
  border: 1px solid #e1e4e8;
  min-height: 200px;
}

.upload-area.is-empty {
  grid-template-columns: 1fr;
  height: 300px;
  justify-content: center;
  align-items: center;
  justify-items: center;
  border: 2px dashed #d2d2d7;
}

.draggable-container {
  display: contents;
}

.preview-item {
  position: relative;
  width: 108px;
  height: 108px;
  border-radius: 12px;
  overflow: hidden;
  cursor: grab;
  border: 1px solid #ddd;
}

.preview-img,
.preview-video {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.preview-video {
  background: #111;
}

.media-badge {
  position: absolute;
  top: 6px;
  right: 6px;
  background: rgba(17, 17, 17, 0.8);
  color: #fff;
  font-size: 11px;
  padding: 2px 8px;
  border-radius: var(--radius-pill);
  z-index: 5;
}

.delete-mask {
  position: absolute;
  inset: 0;
  background: rgba(0, 0, 0, 0.5);
  color: white;
  display: flex;
  flex-direction: column;
  justify-content: center;
  align-items: center;
  opacity: 0;
  transition: 0.3s;
  cursor: pointer;
}

.preview-item:hover .delete-mask {
  opacity: 1;
}

.cover-tag {
  position: absolute;
  top: 6px;
  left: 6px;
  background: #409eff;
  color: white;
  font-size: 11px;
  padding: 2px 8px;
  border-radius: 4px;
  z-index: 5;
}

.order-badge {
  position: absolute;
  bottom: 6px;
  right: 6px;
  background: rgba(255, 255, 255, 0.9);
  color: #333;
  width: 18px;
  height: 18px;
  border-radius: 50%;
  font-size: 11px;
  display: flex;
  justify-content: center;
  align-items: center;
}

.custom-uploader :deep(.el-upload--picture-card) {
  width: 108px;
  height: 108px;
  border-radius: 12px;
  background-color: #f0f2f5;
  transition: 0.3s;
}

.upload-trigger {
  display: flex;
  flex-direction: column;
  align-items: center;
  color: #909399;
}

.upload-trigger span {
  font-size: 13px;
  margin-top: 8px;
}

.upload-tip {
  margin-top: 15px;
  font-size: 12px;
  color: #909399;
  display: flex;
  align-items: center;
  gap: 5px;
}

.form-row {
  display: flex;
  gap: 20px;
}

.flex-1 {
  flex: 1;
}

.submit-area {
  margin-top: 28px;
  display: flex;
  justify-content: flex-end;
  gap: 12px;
}

.ban-inline-tip {
  margin-bottom: 14px;
  padding: 10px 14px;
  border-radius: var(--radius-md);
  background: #f7f8fb;
  color: #566074;
  font-size: 13px;
  line-height: 1.5;
}

.delete-mask.disabled {
  cursor: not-allowed;
  opacity: 0.7;
}

@media (max-width: 980px) {
  .publish-content {
    grid-template-columns: 1fr;
    gap: 28px;
  }

  .upload-area {
    grid-template-columns: repeat(3, 108px);
  }
}

@media (max-width: 520px) {
  .upload-area {
    grid-template-columns: repeat(2, 108px);
  }
}

.is-empty :deep(.el-upload--picture-card) {
  width: 100% !important;
  height: 260px !important;
  background: transparent !important;
  border: none !important;
}
</style>
