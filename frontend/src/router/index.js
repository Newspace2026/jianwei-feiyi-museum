import { createRouter, createWebHistory } from 'vue-router'
import { authStore } from '../stores/auth'

const routes = [
  {
    path: '/',
    name: 'home',
    // 路由组件用 import() 懒加载：首屏只下载当前页面，切换路由时再按需加载
    component: () => import('../views/HomeView.vue'),
    meta: { title: '见微 · 非遗数字馆' }
  },
  {
    path: '/heritage',
    name: 'heritage',
    component: () => import('../views/HeritageView.vue'),
    meta: { title: '非遗馆藏' }
  },
  {
    path: '/heritage/:id',
    name: 'heritage-detail',
    component: () => import('../views/HeritageDetailView.vue'),
    meta: { title: '非遗档案' }
  },
  {
    path: '/activities',
    name: 'activities',
    component: () => import('../views/ActivityView.vue'),
    meta: { title: '岁时雅集' }
  },
  {
    path: '/ranking',
    name: 'ranking',
    component: () => import('../views/RankingView.vue'),
    meta: { title: '热门榜单' }
  },
  {
    path: '/explore',
    name: 'explore',
    component: () => import('../views/ExploreView.vue'),
    meta: { title: '文化探索' }
  },
  {
    path: '/quiz',
    name: 'quiz',
    component: () => import('../views/QuizView.vue'),
    meta: { title: '知识闯关' }
  },
  {
    path: '/insight',
    name: 'insight',
    component: () => import('../views/InsightView.vue'),
    meta: { title: '数据洞察' }
  },
  {
    path: '/report',
    name: 'report',
    component: () => import('../views/ReportView.vue'),
    meta: { title: '年度观展报告', requiresAuth: true }
  },
  {
    path: '/profile',
    name: 'profile',
    component: () => import('../views/ProfileView.vue'),
    meta: { title: '个人中心', requiresAuth: true }
  },
  {
    path: '/favorites',
    name: 'favorites',
    component: () => import('../views/FavoritesView.vue'),
    meta: { title: '我的收藏', requiresAuth: true }
  },
  {
    path: '/login',
    name: 'login',
    component: () => import('../views/LoginView.vue'),
    meta: { title: '登录', hideChrome: true }
  },
  {
    path: '/register',
    name: 'register',
    component: () => import('../views/RegisterView.vue'),
    meta: { title: '注册', hideChrome: true }
  },
  {
    path: '/admin',
    name: 'admin',
    component: () => import('../views/AdminView.vue'),
    meta: { title: '管理后台', requiresAdmin: true }
  },
  {
    path: '/:pathMatch(.*)*',
    redirect: '/'
  }
]

const router = createRouter({
  history: createWebHistory(),
  routes,
  scrollBehavior(to, from, savedPosition) {
    if (savedPosition) return savedPosition
    if (to.hash) return { el: to.hash, behavior: 'smooth' }
    return { top: 0, behavior: 'smooth' }
  }
})

router.beforeEach(async (to) => {
  // 全局前置守卫：先确保登录态已初始化，再按 meta 里的 requiresAuth / requiresAdmin 做跳转
  document.title = `${to.meta.title || '见微'} · 非物质文化遗产`
  if (!authStore.ready) await authStore.bootstrap()

  // 未登录访问收藏页 → 去登录页，并把原地址放进 redirect，登录后自动跳回
  if (to.meta.requiresAuth && !authStore.user) {
    return { name: 'login', query: { redirect: to.fullPath } }
  }
  // 非管理员访问后台 → 跳管理员登录（mode=admin 让登录页直接切到管理员表单）
  if (to.meta.requiresAdmin && authStore.user?.role !== 'ADMIN') {
    return { name: 'login', query: { redirect: to.fullPath, mode: 'admin' } }
  }
  if ((to.name === 'login' || to.name === 'register') && authStore.user) {
    // 已登录用户再点登录页：管理员回后台，普通用户回首页
    return authStore.user.role === 'ADMIN' ? '/admin' : '/'
  }
})

export default router
