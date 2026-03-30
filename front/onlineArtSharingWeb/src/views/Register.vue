<template>
    <div class="register-page">
        <el-card class="register-card">
            <div style="text-align: center; margin-bottom: 50px;">
                <h2>用户注册</h2>
            </div>
            <el-form :model="form" :rules="rules" ref="registerForm" label-width="100px">
                <el-form-item label="用户名" prop="username">
                    <el-input v-model="form.username" placeholder="请输入用户名"></el-input>
                </el-form-item>

                <el-form-item label="密码" prop="password">
                    <el-input v-model="form.password" type="password" placeholder="请输入密码"></el-input>
                </el-form-item>

                <el-form-item label="确认密码" prop="confirmPassword">
                    <el-input v-model="form.confirmPassword" type="password" placeholder="请再次输入密码"></el-input>
                </el-form-item>

                <el-form-item label="邮箱" prop="email">
                    <el-input v-model="form.email" placeholder="请输入邮箱"></el-input>
                </el-form-item>

                <div style="display: flex; justify-content: center; gap: 16px; margin-top: 50px;">
                    <el-button type="primary" @click="submitForm">注册</el-button>
                    <el-button @click="resetForm">重置</el-button>
                </div>
            </el-form>
        </el-card>
    </div>
</template>

<script setup>
import { ref } from 'vue'
import axios from 'axios'
import { ElMessage } from 'element-plus'
import { useRouter } from 'vue-router'
const router = useRouter()

// 表单数据
const form = ref({
    username: '',
    password: '',
    confirmPassword: '',
    email: ''
})

// 表单验证规则
const rules = {
    username: [
        { required: true, message: '请输入用户名', trigger: 'blur' },
        { min: 3, max: 20, message: '用户名长度在3~20字符', trigger: 'blur' }
    ],
    password: [
        { required: true, message: '请输入密码', trigger: 'blur' },
        { min: 6, message: '密码最少6位', trigger: 'blur' }
    ],
    confirmPassword: [
        { required: true, message: '请再次输入密码', trigger: 'blur' },
        {
            validator: (rule, value) => {
                if (value !== form.value.password) {
                    return new Error('两次输入的密码不一致')
                }
                return true
            },
            trigger: 'blur'
        }
    ],
    email: [
        { required: true, message: '请输入邮箱', trigger: 'blur' },
        {
            type: 'email',
            message: '请输入正确的邮箱地址',
            trigger: ['blur', 'change']
        }
    ]
}

const registerForm = ref(null)

// 提交注册
/**
 * 作用：提交form。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
const submitForm = () => {
    registerForm.value.validate(async valid => {
        if (!valid) return
        try {
            const res = await axios.post('http://localhost:8080/users/register', {
                username: form.value.username,
                password: form.value.password,
                email: form.value.email
            })
            if (res.data.code === 200) {
                ElMessage.success('注册成功，请登录')
                router.push('/login')
            } else {
                ElMessage.error(res.data.message || '注册失败')
            }
        } catch (err) {
            console.error(err)
            ElMessage.error('注册请求失败，请检查网络或后端')
        }
    })
}

// 重置表单
/**
 * 作用：重置form。
 * 输入：无。
 * 输出：无返回值或对应处理结果。
 */
const resetForm = () => {
    registerForm.value.resetFields()
}
</script>

<style scoped>
.register-page {
    min-height: 100vh;
    display: flex;
    justify-content: center;
    align-items: center;
}

.register-card {
    max-width: 450px;
    width: 100%;
    padding: 20px;
}
</style>
