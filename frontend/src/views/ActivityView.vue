<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Location, Tickets } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { api } from '../services/api'
import { authStore } from '../stores/auth'

const router = useRouter()
const items = ref([])
const loading = ref(true)
const acting = ref(null)

async function load() {
  loading.value = true
  try {
    items.value = await api.activities()
  } finally {
    loading.value = false
  }
}

async function toggle(item) {
  // 未登录先去登录，登录后带着 redirect 回到本页继续预约
  if (!authStore.user) {
    ElMessage.info('登录后即可预约岁时常')
    router.push({ name: 'login', query: { redirect: '/activities' } })
    return
  }
  acting.value = item.id
  try {
    const updated = item.signed ? await api.cancelSignup(item.id) : await api.signup(item.id)
    Object.assign(item, updated)
    ElMessage.success(updated.signed ? '预约成功，可在个人中心查看' : '已取消预约')
  } finally {
    acting.value = null
  }
}

onMounted(load)

function formatDay(date) {
  if (!date) return ''
  const parts = date.split('-')
  return `${Number(parts[1])} 月 ${Number(parts[2])} 日`
}
</script>

<template>
  <main class="activity-page">
    <section class="simple-page-hero">
      <div class="container">
        <div class="eyebrow light"><span></span>SEASONAL GATHERINGS</div>
        <h1>岁时雅集</h1>
        <p>跟着节气走进工坊、戏台与窑口，把非遗从展柜里请回到手上。</p>
      </div>
    </section>

    <section class="container activity-content">
      <div class="activity-summary">
        <p>共 <strong>{{ items.length }}</strong> 场在约活动，预约成功后凭个人中心记录入场。</p>
        <RouterLink to="/profile" class="link-button">我的预约 →</RouterLink>
      </div>

      <el-skeleton v-if="loading" :rows="8" animated />
      <div v-else class="signup-grid">
        <article v-for="item in items" :key="item.id" class="signup-card">
          <div class="signup-cover">
            <img :src="item.coverUrl" :alt="item.title" />
            <span class="signup-type">{{ item.category }}</span>
          </div>
          <div class="signup-body">
            <div class="signup-date">
              <span>{{ formatDay(item.activityDate) }}</span>
              <small>{{ item.season }}</small>
            </div>
            <h3>{{ item.title }}</h3>
            <p class="signup-place"><el-icon><Location /></el-icon>{{ item.location }}</p>
            <div class="signup-seats">
              <div class="seat-track">
                <i :style="{ width: `${Math.min(100, (item.signupCount / Math.max(1, item.signupCount + item.seats)) * 100)}%` }"></i>
              </div>
              <span>{{ item.signupCount }} 人已约 · 余 {{ item.seats }} 席</span>
            </div>
            <button
              class="signup-button"
              :class="{ signed: item.signed }"
              :disabled="acting === item.id || (!item.signed && item.seats <= 0)"
              @click="toggle(item)"
            >
              <el-icon><Tickets /></el-icon>
              {{ item.signed ? '已预约 · 点击取消' : item.seats <= 0 ? '名额已满' : '立即预约' }}
            </button>
          </div>
        </article>
      </div>
      <el-empty v-if="!loading && !items.length" description="暂无开放预约的活动" />
    </section>
  </main>
</template>
