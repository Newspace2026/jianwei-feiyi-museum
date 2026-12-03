import { reactive } from 'vue'
import { api } from '../services/api'

// 轻量全局登录状态：用 Vue 的 reactive 代替 Pinia，页面和路由守卫共享同一份 user
export const authStore = reactive({
  user: null,
  ready: false,
  booting: null,

  async bootstrap() {
    if (this.ready) return this.user
    // booting 缓存进行中的请求：多个路由同时初始化时只打一次 /auth/me
    if (this.booting) return this.booting
    this.booting = api
      .me()
      .then((user) => {
        this.user = user
        return user
      })
      .catch(() => {
        this.user = null
        return null
      })
      .finally(() => {
        this.ready = true
        this.booting = null
      })
    return this.booting
  },

  setUser(user) {
    this.user = user
    this.ready = true
  },

  async logout() {
    await api.logout()
    this.user = null
  }
})
