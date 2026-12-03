<script setup>
import { onBeforeUnmount, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowDown, Close, Menu, Search, User } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { authStore } from '../stores/auth'

const route = useRoute()
const router = useRouter()
const scrolled = ref(false)
const mobileOpen = ref(false)
const isHome = ref(false)

const navItems = [
  { label: '首页', to: '/' },
  { label: '非遗馆藏', to: '/heritage' },
  { label: '岁时雅集', to: '/activities' },
  { label: '文化探索', to: '/explore' },
  { label: '热门榜单', to: '/ranking' },
  { label: '关于见微', to: '/#about' }
]

function onScroll() {
  // 页面滚动超过 24px 时给页头加阴影/背景，避免和内容重叠看不清
  scrolled.value = window.scrollY > 24
}

async function logout() {
  // 退出登录：先清后端 Session，再清前端登录态并回首页
  await authStore.logout()
  ElMessage.success('已安全退出')
  router.push('/')
}

function handleCommand(command) {
  // 头像下拉菜单的操作统一在这里分发
  if (command === 'profile') router.push('/profile')
  if (command === 'favorites') router.push('/favorites')
  if (command === 'quiz') router.push('/quiz')
  if (command === 'report') router.push('/report')
  if (command === 'admin') router.push('/admin')
  if (command === 'logout') logout()
}

onMounted(() => {
  isHome.value = route.name === 'home'
  onScroll()
  window.addEventListener('scroll', onScroll, { passive: true })
})
onBeforeUnmount(() => window.removeEventListener('scroll', onScroll))
</script>

<template>
  <header class="site-header" :class="{ 'is-scrolled': scrolled, 'is-home': isHome }">
    <div class="header-inner">
      <RouterLink to="/" class="brand" aria-label="见微首页">
        <span class="brand-seal">見</span>
        <span class="brand-copy">
          <strong>见微</strong>
          <small>非物质文化遗产数字馆</small>
        </span>
      </RouterLink>

      <nav class="desktop-nav" aria-label="主导航">
        <RouterLink
          v-for="item in navItems"
          :key="item.to"
          :to="item.to"
          class="nav-link"
          :class="{ active: route.path === item.to }"
        >
          {{ item.label }}
        </RouterLink>
      </nav>

      <div class="header-actions">
        <RouterLink to="/heritage" class="icon-button" aria-label="搜索非遗">
          <el-icon><Search /></el-icon>
        </RouterLink>
        <template v-if="authStore.user">
          <el-dropdown trigger="click" @command="handleCommand">
            <button class="user-chip">
              <span class="avatar">{{ authStore.user.username.slice(0, 1) }}</span>
              <span class="user-name">{{ authStore.user.username }}</span>
              <el-icon><ArrowDown /></el-icon>
            </button>
            <template #dropdown>
              <el-dropdown-menu>
                <el-dropdown-item command="profile">个人中心</el-dropdown-item>
                <el-dropdown-item command="favorites">我的收藏</el-dropdown-item>
                <el-dropdown-item command="quiz">知识闯关</el-dropdown-item>
                <el-dropdown-item command="report">年度观展报告</el-dropdown-item>
                <el-dropdown-item v-if="authStore.user.role === 'ADMIN'" command="admin">
                  管理后台
                </el-dropdown-item>
                <el-dropdown-item divided command="logout">退出登录</el-dropdown-item>
              </el-dropdown-menu>
            </template>
          </el-dropdown>
        </template>
        <RouterLink v-else to="/login" class="login-link">
          <el-icon><User /></el-icon>
          登录
        </RouterLink>
        <button class="mobile-toggle" aria-label="打开导航" @click="mobileOpen = true">
          <el-icon><Menu /></el-icon>
        </button>
      </div>
    </div>
  </header>

  <el-drawer v-model="mobileOpen" direction="rtl" size="82%" :with-header="false" class="mobile-menu">
    <div class="mobile-menu-head">
      <div class="brand">
        <span class="brand-seal">見</span>
        <span class="brand-copy"><strong>见微</strong><small>非遗数字馆</small></span>
      </div>
      <button class="icon-button" @click="mobileOpen = false"><el-icon><Close /></el-icon></button>
    </div>
    <nav class="mobile-nav">
      <RouterLink v-for="item in navItems" :key="item.to" :to="item.to" @click="mobileOpen = false">
        {{ item.label }}
        <span>→</span>
      </RouterLink>
    </nav>
    <div class="mobile-auth">
      <RouterLink v-if="!authStore.user" to="/login" class="primary-button" @click="mobileOpen = false">
        登录 / 注册
      </RouterLink>
      <template v-else>
        <RouterLink to="/profile" class="secondary-button" @click="mobileOpen = false">个人中心</RouterLink>
        <RouterLink to="/favorites" class="secondary-button" @click="mobileOpen = false">我的收藏</RouterLink>
        <button class="secondary-button" @click="logout">退出登录</button>
      </template>
    </div>
  </el-drawer>
</template>
