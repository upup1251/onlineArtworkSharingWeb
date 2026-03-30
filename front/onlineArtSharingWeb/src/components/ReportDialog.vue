<template>
  <el-dialog :model-value="modelValue" width="520px" :show-close="false" @update:model-value="handleVisibleChange">
    <div class="report-panel">
      <h3 class="report-title">{{ titleText }}</h3>
      <p class="report-subtitle">{{ subtitleText }}</p>
      <el-form label-position="top">
        <el-form-item label="举报原因">
          <el-select v-model="reportForm.reasonType" style="width: 100%">
            <el-option :value="1" label="色情低俗" />
            <el-option :value="2" label="广告营销" />
            <el-option :value="3" label="侵权抄袭/盗用搬运" />
            <el-option :value="4" label="谩骂攻击" />
          </el-select>
        </el-form-item>
        <el-form-item label="补充说明">
          <el-input
            v-model="reportForm.content"
            type="textarea"
            :rows="4"
            maxlength="200"
            show-word-limit
            :placeholder="contentPlaceholder"
          />
        </el-form-item>
        <el-form-item v-if="reportForm.reasonType === 3" label="权属说明 / 证据线索">
          <el-input
            v-model="reportForm.evidenceInfo"
            type="textarea"
            :rows="4"
            maxlength="500"
            show-word-limit
            placeholder="请填写原始作品链接、发布时间、授权情况、原工程文件说明等证据线索"
          />
        </el-form-item>
      </el-form>
    </div>
    <template #footer>
      <div class="report-footer">
        <el-button round @click="emit('update:modelValue', false)">取消</el-button>
        <el-button type="danger" round @click="submitReport">提交举报</el-button>
      </div>
    </template>
  </el-dialog>
</template>

<script setup>
import { computed, ref, watch } from 'vue'
import { ElMessage } from 'element-plus'
import api from '@/utils/api'

const props = defineProps({
  modelValue: {
    type: Boolean,
    default: false
  },
  targetId: {
    type: [String, Number],
    default: null
  },
  targetType: {
    type: Number,
    required: true
  },
  title: {
    type: String,
    default: ''
  }
})

const emit = defineEmits(['update:modelValue', 'success'])

const reportForm = ref({
  reasonType: 1,
  content: '',
  evidenceInfo: ''
})

const titleText = computed(() => {
  if (props.title) return props.title
  if (props.targetType === 2) return '举报评论'
  if (props.targetType === 3) return '举报用户'
  return '举报作品'
})

const subtitleText = computed(() => {
  if (reportForm.value.reasonType === 3) {
    return '如涉及侵权，请尽量补充原始链接、创作时间或授权说明，便于平台核查。'
  }
  return '请选择举报原因，并补充必要说明。'
})

const contentPlaceholder = computed(() => {
  if (reportForm.value.reasonType === 3) {
    return '可填写原作链接、发布时间、授权情况或其它权属证明线索'
  }
  return '补充你认为需要说明的信息'
})

watch(
  () => props.modelValue,
  visible => {
    if (visible) {
      reportForm.value = {
        reasonType: 1,
        content: '',
        evidenceInfo: ''
      }
    }
  }
)

/**
 * 作用：处理handleVisibleChange相关逻辑。
 * 输入：value。
 * 输出：无返回值或对应处理结果。
 */
function handleVisibleChange(value) {
  emit('update:modelValue', value)
}

/**
 * 作用：提交举报。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function submitReport() {
  if (reportForm.value.reasonType === 3 && !reportForm.value.evidenceInfo?.trim()) {
    ElMessage.warning('侵权举报请补充权属说明或证据线索')
    return
  }
  try {
    await api.post('/reports', {
      targetId: Number(props.targetId),
      targetType: props.targetType,
      reasonType: reportForm.value.reasonType,
      content: reportForm.value.content?.trim() || '',
      evidenceInfo: reportForm.value.evidenceInfo?.trim() || ''
    })
    emit('update:modelValue', false)
    emit('success')
    ElMessage.success('举报已提交')
  } catch (err) {
    ElMessage.error(err?.response?.data?.message || '举报失败')
  }
}
</script>

<style scoped>
.report-panel {
  padding-top: 4px;
}

.report-title {
  margin: 0 0 8px;
  font-size: 20px;
  color: #1f2329;
}

.report-subtitle {
  margin: 0 0 18px;
  color: #8a94a6;
  font-size: 14px;
}

.report-footer {
  display: flex;
  justify-content: flex-end;
  gap: 10px;
}
</style>
