import { defineConfig } from 'vite'
import vue from '@vitejs/plugin-vue'

export default defineConfig(() => {
  // 后端地址：默认 8080，可用环境变量 VITE_API_TARGET 指向别的端口（如演示时的 18080）
  const apiTarget = process.env.VITE_API_TARGET || 'http://localhost:8080'
  return {
    plugins: [vue()],
    server: {
      port: 5173,
      // 开发期把 /api 开头的请求代理到 Spring Boot，从而绕开浏览器跨域限制
      proxy: {
        '/api': {
          target: apiTarget,
          changeOrigin: true
        }
      }
    },
    build: {
      outDir: 'dist',
      sourcemap: false
    }
  }
})
