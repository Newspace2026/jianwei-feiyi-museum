import axios from 'axios'
import { ElMessage } from 'element-plus'

// 统一的 Axios 实例：请求地址都以 /api 开头，由 Vite 代理或部署服务器转发到 Spring Boot
const http = axios.create({
  baseURL: '/api',
  timeout: 25000,
  withCredentials: true // 携带 Session Cookie，后端靠它识别登录用户
})

// 响应拦截器：成功时把 { code, message, data } 拆包，直接返回 data；失败时统一弹出中文提示
http.interceptors.response.use(
  (response) => {
    const payload = response.data
    if (payload && typeof payload.code === 'number' && payload.code !== 0) {
      return Promise.reject(new Error(payload.message || '请求失败'))
    }
    return payload?.data
  },
  (error) => {
    const status = error.response?.status
    const message =
      error.response?.data?.message ||
      (status === 401
        ? '请先登录后再操作'
        : status === 403
          ? '没有权限执行此操作'
          : status === 429
            ? '操作太频繁，请稍后再试'
            : error.code === 'ECONNABORTED'
              ? '请求超时，请稍后再试'
              : '网络连接失败，请检查后端服务')
    if (!error.config?.silent) ElMessage.error(message)
    // silent=true 的请求（如启动时探测 /auth/me）不弹提示，交给调用方自己处理
    const normalized = new Error(message)
    normalized.status = status
    return Promise.reject(normalized)
  }
)

export default http
