<script setup>
import { reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, Lock, Message } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { api } from '../services/api'
import { authStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const formRef = ref()
const loading = ref(false)
const mode = ref(route.query.mode === 'admin' ? 'admin' : 'user')
// 登录模式由地址参数决定：从后台守卫跳转过来时 query.mode=admin，直接展示管理员表单
const form = reactive({ email: '', password: '' })
const rules = {
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入有效邮箱', trigger: 'blur' }
  ],
  password: [{ required: true, message: '请输入密码', trigger: 'blur' }]
}

function switchMode(value) {
  mode.value = value
  form.email = ''
  form.password = ''
}

function fillDemo() {
  // 答辩演示用：按当前模式一键填入预置账号，省去手输
  if (mode.value === 'admin') {
    form.email = 'admin@feiyi.local'
    form.password = 'Admin@123456'
  } else {
    form.email = 'visitor@feiyi.local'
    form.password = 'Visitor@123456'
  }
}

async function submit() {
  await formRef.value.validate()
  loading.value = true
  try {
    // 普通/管理员走不同接口（管理员接口会额外校验角色），成功后写入全局登录态
    const user = mode.value === 'admin'
      ? await api.adminLogin(form)
      : await api.login(form)
    authStore.setUser(user)
    ElMessage.success(`欢迎回来，${user.username}`)
    // 优先回到被拦截的原页面，否则管理员进后台、普通用户回首页
    const redirect = typeof route.query.redirect === 'string' ? route.query.redirect : ''
    router.push(redirect || (user.role === 'ADMIN' ? '/admin' : '/'))
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <main class="auth-page">
    <section class="auth-art">
      <RouterLink to="/" class="auth-back"><el-icon><ArrowLeft /></el-icon>返回首页</RouterLink>
      <img class="auth-art-bg" src="/assets/hero-ink.svg" alt="山水非遗艺术背景" />
      <div class="auth-art-overlay"></div>
      <div class="auth-art-copy">
        <div class="brand light-brand">
          <span class="brand-seal">見</span>
          <span class="brand-copy"><strong>见微</strong><small>非物质文化遗产数字馆</small></span>
        </div>
        <blockquote>
          <span>“</span>
          知所从来，<br />方明所往。
        </blockquote>
        <p>登录后收藏非遗档案，与更多传统技艺再次相遇。</p>
      </div>
      <div class="auth-vertical">见 · 人 · 见 · 物 · 见 · 生 · 活</div>
    </section>

    <section class="auth-panel">
      <div class="auth-form-wrap">
        <div class="auth-heading">
          <span class="auth-eyebrow">{{ mode === 'admin' ? 'MANAGEMENT' : 'WELCOME BACK' }}</span>
          <h1>{{ mode === 'admin' ? '管理员登录' : '欢迎回来' }}</h1>
          <p>{{ mode === 'admin' ? '登录以维护馆藏内容与用户信息。' : '继续你的非遗探索之旅。' }}</p>
        </div>

        <div class="auth-mode-switch">
          <button :class="{ active: mode === 'user' }" @click="switchMode('user')">用户登录</button>
          <button :class="{ active: mode === 'admin' }" @click="switchMode('admin')">管理员登录</button>
        </div>

        <el-form ref="formRef" :model="form" :rules="rules" label-position="top" @submit.prevent="submit">
          <el-form-item label="邮箱" prop="email">
            <el-input v-model="form.email" size="large" placeholder="name@example.com" :prefix-icon="Message" />
          </el-form-item>
          <el-form-item label="密码" prop="password">
            <el-input
              v-model="form.password"
              size="large"
              type="password"
              show-password
              placeholder="请输入密码"
              :prefix-icon="Lock"
              @keyup.enter="submit"
            />
          </el-form-item>
          <div class="form-helper">
            <el-checkbox>记住我</el-checkbox>
            <button type="button" class="link-button" @click="ElMessage.info('请联系管理员重置密码')">忘记密码？</button>
          </div>
          <button class="primary-button auth-submit" type="button" :disabled="loading" @click="submit">
            {{ loading ? '正在登录…' : mode === 'admin' ? '进入管理后台' : '登录' }}
          </button>
        </el-form>

        <button class="demo-account" @click="fillDemo">
          <span>演示账号</span>
          {{ mode === 'admin' ? 'admin@feiyi.local' : 'visitor@feiyi.local' }}
          <small>点击填入</small>
        </button>

        <p v-if="mode === 'user'" class="auth-footer">
          还没有账号？<RouterLink to="/register">创建新账号</RouterLink>
        </p>
        <p v-else class="auth-footer">
          普通用户请使用<button class="link-button" @click="switchMode('user')">用户登录</button>
        </p>
      </div>
    </section>
  </main>
</template>
