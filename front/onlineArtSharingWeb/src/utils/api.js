// utils/api.js
import axios from 'axios'

const api = axios.create({
  baseURL: 'http://localhost:8080', // 统一基础 URL
  timeout: 5000
})

// 请求拦截器：自动带上 JWT
api.interceptors.request.use(config => {
  const token = localStorage.getItem('token')
  if (token) {
    config.headers.Authorization = `Bearer ${token}`
  }
  return config
}, error => Promise.reject(error))

api.interceptors.response.use(response => {
  const result = response?.data

  if (result && typeof result === 'object' && 'code' in result) {
    const successCodes = new Set([200, 20000, 20001])

    if (!successCodes.has(result.code)) {
      const error = new Error(result.message || '请求失败')
      error.response = response
      error.businessCode = result.code
      return Promise.reject(error)
    }
  }

  return response
}, error => Promise.reject(error))

export default api
