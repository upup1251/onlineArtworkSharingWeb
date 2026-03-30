<template>
  <div class="edit-page">

    <el-card class="edit-card">

      <h2>编辑个人资料</h2>

      <el-form
        :model="editForm"
        label-width="80px"
      >

        <el-form-item label="用户名">
          <el-input v-model="editForm.username"/>
        </el-form-item>

        <el-form-item label="邮箱">
          <el-input v-model="editForm.email"/>
        </el-form-item>

        <el-form-item label="简介">
          <el-input
            v-model="editForm.bio"
            type="textarea"
          />
        </el-form-item>

        <el-form-item label="性别">
          <el-select v-model="editForm.gender">

            <el-option label="未知" :value="0"/>
            <el-option label="男" :value="1"/>
            <el-option label="女" :value="2"/>

          </el-select>
        </el-form-item>

        <el-form-item label="生日">
          <el-date-picker
            v-model="editForm.birthday"
            type="date"
          />
        </el-form-item>

        <el-form-item>

          <el-button type="primary" @click="updateUser">
            保存
          </el-button>

          <el-button @click="goBack">
            取消
          </el-button>

        </el-form-item>

      </el-form>

    </el-card>

  </div>
</template>

<script setup>

import { ref,onMounted } from 'vue'
import { useRouter } from 'vue-router'
import api from '@/utils/api'
import { ElMessage } from 'element-plus'

const router = useRouter()

const editForm = ref({
  username:'',
  email:'',
  bio:'',
  gender:0,
  birthday:''
})

onMounted(async ()=>{
  try {
    const res = await api.get("/users/me")
    editForm.value = res.data.data
  } catch (err) {
    console.error('获取个人信息失败', err)
    ElMessage.error('获取个人信息失败')
  }

})

/**
 * 作用：更新用户。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function updateUser(){
  try {
    await api.patch("/users",editForm.value)
    localStorage.setItem('user', JSON.stringify(editForm.value))
    ElMessage.success('保存成功')
    router.push('/profile')
  } catch (err) {
    console.error('更新个人信息失败', err)
    ElMessage.error('更新失败')
  }

}

/**
 * 作用：跳转back。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
function goBack(){

  router.back()

}

</script>

<style scoped>

.edit-page{

  display:flex;
  justify-content:center;
  margin-top:80px;

}

.edit-card{

  width:500px;

}

</style>
