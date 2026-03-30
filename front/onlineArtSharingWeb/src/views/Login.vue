<template>
  <div class="login-page">
    <el-card class="login-card">
        <div style="margin-bottom: 50px;">
      <h2 class="title">用户登录</h2>

        </div>

      <el-form :model="form" label-width="80px">
        <el-form-item label="用户名">
          <el-input
            v-model="form.account"
            placeholder="请输入用户名"
            clearable
          />
        </el-form-item>

        <el-form-item label="密码">
          <el-input
            v-model="form.password"
            type="password"
            placeholder="请输入密码"
            show-password
          />
        </el-form-item>

          <div class="btn-box" style="align-items: center;margin-top: 50px;">
            <el-button type="primary" @click="login">登录</el-button>
          </div>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref } from 'vue'
import { useRouter } from 'vue-router'
import { ElMessage } from 'element-plus'
import api from '@/utils/api.js'

const router = useRouter()

const form = ref({
  account: '',
  password: ''
})

/**
 * 作用：处理login相关逻辑。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
async function login() {
  try {
    const res = await api.post('/users/login', {
      account: form.value.account,
      password: form.value.password
    })

    const token = res.data.data
    const userRes = await api.get('/users/me', {
      headers: {
        Authorization: `Bearer ${token}`
      }
    })

    if (token) {
      localStorage.setItem('token', token)
      localStorage.setItem('userId', userRes.data.data.id)
      localStorage.setItem('user', JSON.stringify(userRes.data.data))
      if (Number(userRes.data.data.status) === 1) {
        ElMessage.warning('账号已被封禁，当前仅支持登录和查看内容')
      } else {
        ElMessage.success('登录成功')
      }

      router.push('/artworks')
    } else {
      ElMessage.error('账号或密码错误')
    }
  } catch (err) {
    console.error('登录失败', err)
    ElMessage.error('登录失败，请检查服务器')
  }
}
</script>

<style scoped>
.login-page {
  display: flex;
  justify-content: center;
  align-items: center;
  height: 100vh;
  background: #f5f7fa;
}

.login-card {
  width: 400px;
  padding: 20px;
}

.title {
  text-align: center;
  margin-bottom: 20px;
}

.btn-box {
  width: 100%;
  display: flex;
  justify-content: center;
}
</style>
