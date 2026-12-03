<script setup>
import { reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowLeft, Lock, Message, User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { api } from '../services/api'
import { authStore } from '../stores/auth'

const router = useRouter()
const formRef = ref()
const loading = ref(false)
const form = reactive({
  username: '',
  email: '',
  password: '',
  confirmPassword: ''
})

const confirmValidator = (rule, value, callback) => {
  // 自定义校验规则：两次密码必须一致（Element Plus 表单 rules 中可直接引用）
  if (value !== form.password) callback(new Error('两次输入的密码不一致'))
  else callback()
}
const rules = {
  username: [
    { required: true, message: '请输入昵称', trigger: 'blur' },
    { min: 2, max: 40, message: '昵称长度为 2 至 40 个字符', trigger: 'blur' }
  ],
  email: [
    { required: true, message: '请输入邮箱', trigger: 'blur' },
    { type: 'email', message: '请输入有效邮箱', trigger: 'blur' }
  ],
  password: [
    { required: true, message: '请输入密码', trigger: 'blur' },
    { min: 8, message: '密码至少 8 位', trigger: 'blur' },
    {
      pattern: /^(?=.*[A-Za-z])(?=.*\d).+$/,
      message: '密码需要同时包含字母和数字',
      trigger: 'blur'
    }
  ],
  confirmPassword: [
    { required: true, message: '请再次输入密码', trigger: 'blur' },
    { validator: confirmValidator, trigger: 'blur' }
  ]
}

async function submit() {
  await formRef.value.validate()
  loading.value = true
  try {
    // 后端注册成功会直接建立 Session，这里同步更新前端登录态并回首页
    const user = await api.register({
      username: form.username,
      email: form.email,
      password: form.password
    })
    authStore.setUser(user)
    ElMessage.success('账号创建成功')
    router.push('/')
  } finally {
    loading.value = false
  }
}
</script>

<template>
  <main class="auth-page register-page">
    <section class="auth-art">
      <RouterLink to="/" class="auth-back"><el-icon><ArrowLeft /></el-icon>返回首页</RouterLink>
      <img class="auth-art-bg" src="/assets/heritage/porcelain.svg" alt="瓷器艺术背景" />
      <div class="auth-art-overlay"></div>
      <div class="auth-art-copy">
        <div class="brand light-brand">
          <span class="brand-seal">見</span>
          <span class="brand-copy"><strong>见微</strong><small>非物质文化遗产数字馆</small></span>
        </div>
        <blockquote>
          <span>“</span>
          每一次凝视，<br />都是传承的开始。
        </blockquote>
        <p>创建账号，收藏打动你的非遗档案，开启属于自己的文化路径。</p>
      </div>
      <div class="auth-vertical">与 · 古 · 为 · 新 · 与 · 今 · 同 · 行</div>
    </section>

    <section class="auth-panel">
      <div class="auth-form-wrap">
        <div class="auth-heading">
          <span class="auth-eyebrow">JOIN JIANWEI</span>
          <h1>创建账号</h1>
          <p>留下你的名字，开始一段非遗探索。</p>
        </div>
        <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
          <el-form-item label="昵称" prop="username">
            <el-input v-model="form.username" size="large" placeholder="如何称呼你" :prefix-icon="User" />
          </el-form-item>
          <el-form-item label="邮箱" prop="email">
            <el-input v-model="form.email" size="large" placeholder="name@example.com" :prefix-icon="Message" />
          </el-form-item>
          <div class="form-two-columns">
            <el-form-item label="密码" prop="password">
              <el-input v-model="form.password" size="large" type="password" show-password placeholder="至少 8 位" :prefix-icon="Lock" />
            </el-form-item>
            <el-form-item label="确认密码" prop="confirmPassword">
              <el-input v-model="form.confirmPassword" size="large" type="password" show-password placeholder="再次输入" :prefix-icon="Lock" />
            </el-form-item>
          </div>
          <button class="primary-button auth-submit" type="button" :disabled="loading" @click="submit">
            {{ loading ? '正在创建…' : '创建账号' }}
          </button>
        </el-form>
        <p class="auth-footer">已有账号？<RouterLink to="/login">返回登录</RouterLink></p>
      </div>
    </section>
  </main>
</template>
