<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { Calendar, Collection, ChatDotRound, Clock, Tickets } from '@element-plus/icons-vue'
import { ElMessage } from 'element-plus'
import { api } from '../services/api'
import { authStore } from '../stores/auth'
import HeritageCard from '../components/HeritageCard.vue'

const router = useRouter()
const loading = ref(true)
const profile = ref({ stats: {} })
const signups = ref([])
const history = ref([])
const activeTab = ref('signups')
const nickname = ref('')
const passwordForm = reactive({ oldPassword: '', newPassword: '' })
const savingName = ref(false)
const savingPassword = ref(false)
// 成长体系数据：积分、签到、徽章、消息、核销码
const growth = ref({ points: 0, checkedToday: false, checkinDays: 0, checkinHistory: [], recentPoints: [], badges: [], badgeCount: 0 })
const inbox = ref({ list: [], unread: 0 })
const codes = ref([])
const checkingIn = ref(false)

const statCards = computed(() => [
  { label: '我的收藏', value: profile.value.stats?.favorites || 0, unit: '项', icon: Collection },
  { label: '观展笔记', value: profile.value.stats?.comments || 0, unit: '条', icon: ChatDotRound },
  { label: '活动预约', value: profile.value.stats?.signups || 0, unit: '场', icon: Tickets },
  { label: '浏览足迹', value: profile.value.stats?.history || 0, unit: '处', icon: Clock }
])

async function load() {
  loading.value = true
  try {
    // 个人中心五个数据源：资料统计、我的预约、最近浏览、成长数据、站内消息
    const [info, mySignups, recent, growthData, messageData, myCodes] = await Promise.all([
      api.profile(),
      api.mySignups(),
      api.history(),
      api.growth(),
      api.messages(),
      api.myCodes()
    ])
    profile.value = info
    nickname.value = info.username
    signups.value = mySignups
    history.value = recent
    growth.value = growthData
    inbox.value = messageData
    codes.value = myCodes
  } finally {
    loading.value = false
  }
}

// 签到：连续天数越多积分越高，签到后徽章可能自动解锁
async function doCheckin() {
  checkingIn.value = true
  try {
    const result = await api.checkin()
    ElMessage.success(`签到成功，连续 ${result.streak} 天，获得 ${result.points} 积分`)
    growth.value = await api.growth()
    inbox.value = await api.messages()
  } finally {
    checkingIn.value = false
  }
}

async function readAll() {
  await api.readAllMessages()
  inbox.value = await api.messages()
}

function statusText(status) {
  if (status === 1) return '已核销'
  if (status === 2) return '已失效'
  return '待入场'
}

async function saveName() {
  if (!nickname.value.trim()) {
    ElMessage.warning('昵称不能为空')
    return
  }
  savingName.value = true
  try {
    const updated = await api.updateProfile(nickname.value.trim())
    profile.value = updated
    // 同步全局登录态，页头用户名立即跟着变化
    authStore.setUser({ ...authStore.user, username: updated.username })
    ElMessage.success('昵称已更新')
  } finally {
    savingName.value = false
  }
}

async function savePassword() {
  if (passwordForm.newPassword.length < 8) {
    ElMessage.warning('新密码至少 8 位，且需要包含字母和数字')
    return
  }
  savingPassword.value = true
  try {
    await api.changePassword({ ...passwordForm })
    passwordForm.oldPassword = ''
    passwordForm.newPassword = ''
    ElMessage.success('密码已修改，下次登录请使用新密码')
  } finally {
    savingPassword.value = false
  }
}

async function cancelSignup(item) {
  await api.cancelSignup(item.activityId)
  ElMessage.success('已取消预约')
  await load()
}

function formatDay(date) {
  if (!date) return ''
  const parts = date.split('-')
  return `${parts[0]} 年 ${Number(parts[1])} 月 ${Number(parts[2])} 日`
}

onMounted(load)
</script>

<template>
  <main class="profile-page">
    <section class="simple-page-hero">
      <div class="container">
        <div class="eyebrow light"><span></span>MY MUSEUM JOURNEY</div>
        <h1>个人中心</h1>
        <p>收藏、笔记、预约与足迹，都收在这一页。</p>
      </div>
    </section>

    <section class="container profile-content">
      <el-skeleton v-if="loading" :rows="10" animated />
      <template v-else>
        <div class="profile-grid">
          <aside class="profile-card">
            <div class="profile-avatar">{{ profile.username?.slice(0, 1) }}</div>
            <h2>{{ profile.username }}</h2>
            <p class="profile-email">{{ profile.email }}</p>
            <div class="profile-meta">
              <span>{{ profile.role === 'ADMIN' ? '馆方管理员' : '登记观众' }}</span>
              <small>加入于 {{ profile.createdAt?.slice(0, 10) }}</small>
            </div>
            <div class="profile-stats">
              <div v-for="stat in statCards" :key="stat.label">
                <el-icon><component :is="stat.icon" /></el-icon>
                <strong>{{ stat.value }}<em>{{ stat.unit }}</em></strong>
                <small>{{ stat.label }}</small>
              </div>
            </div>
          </aside>

          <div class="profile-main">
            <div class="profile-tabs">
              <button :class="{ active: activeTab === 'signups' }" @click="activeTab = 'signups'">
                我的预约 {{ signups.length }}
              </button>
              <button :class="{ active: activeTab === 'history' }" @click="activeTab = 'history'">
                最近浏览 {{ history.length }}
              </button>
              <button :class="{ active: activeTab === 'growth' }" @click="activeTab = 'growth'">
                成长与徽章
              </button>
              <button :class="{ active: activeTab === 'inbox' }" @click="activeTab = 'inbox'">
                站内消息 <em v-if="inbox.unread">({{ inbox.unread }})</em>
              </button>
              <button :class="{ active: activeTab === 'codes' }" @click="activeTab = 'codes'">
                入场核销码
              </button>
              <button :class="{ active: activeTab === 'setting' }" @click="activeTab = 'setting'">账号设置</button>
            </div>

            <div v-if="activeTab === 'signups'" class="profile-panel">
              <div v-for="item in signups" :key="item.id" class="signup-line">
                <div class="signup-line-date">
                  <el-icon><Calendar /></el-icon>
                  <span>{{ formatDay(item.activityDate) }}</span>
                </div>
                <div class="signup-line-main">
                  <strong>{{ item.title }}</strong>
                  <small>{{ item.location }} · {{ item.season }}</small>
                </div>
                <button class="line-button" @click="cancelSignup(item)">取消预约</button>
              </div>
              <el-empty v-if="!signups.length" description="还没有预约任何岁时常">
                <RouterLink to="/activities" class="primary-button">去浏览岁时雅集</RouterLink>
              </el-empty>
            </div>

            <div v-else-if="activeTab === 'history'" class="profile-panel">
              <div v-if="history.length" class="archive-grid profile-history">
                <HeritageCard v-for="(item, index) in history" :key="item.id" :item="item" :index="index" />
              </div>
              <el-empty v-else description="还没有浏览记录，去展厅逛逛吧">
                <RouterLink to="/heritage" class="primary-button">进入馆藏</RouterLink>
              </el-empty>
            </div>

            <div v-else-if="activeTab === 'growth'" class="profile-panel">
              <div class="growth-head">
                <div class="growth-points">
                  <strong>{{ growth.points }}</strong>
                  <span>累计积分</span>
                </div>
                <div class="growth-meta">
                  <p>已签到 {{ growth.checkinDays }} 天 · 获得 {{ growth.badgeCount }} 枚徽章</p>
                  <el-button type="primary" :loading="checkingIn" :disabled="growth.checkedToday" @click="doCheckin">
                    {{ growth.checkedToday ? '今天已签到' : '今日签到' }}
                  </el-button>
                </div>
              </div>

              <h3 class="panel-title">徽章墙</h3>
              <div class="badge-grid">
                <div v-for="badge in growth.badges" :key="badge.id" class="badge-card" :class="{ earned: badge.earned }">
                  <span class="badge-icon">{{ badge.icon || '徽' }}</span>
                  <strong>{{ badge.name }}</strong>
                  <small>{{ badge.description }}</small>
                  <em>{{ badge.earned ? '已获得' : '未解锁' }}</em>
                </div>
              </div>

              <h3 class="panel-title">最近积分</h3>
              <div v-for="row in growth.recentPoints" :key="row.createdAt + row.note" class="point-line">
                <span>{{ row.note }}</span>
                <strong>+{{ row.points }}</strong>
              </div>
              <el-empty v-if="!growth.recentPoints?.length" description="还没有积分记录" :image-size="60" />
            </div>

            <div v-else-if="activeTab === 'inbox'" class="profile-panel">
              <div class="inbox-head">
                <span>共 {{ inbox.list.length }} 条消息</span>
                <button class="line-button" @click="readAll">全部标为已读</button>
              </div>
              <div v-for="msg in inbox.list" :key="msg.id" class="msg-line" :class="{ unread: !msg.isRead }">
                <div>
                  <strong>{{ msg.title }}</strong>
                  <p>{{ msg.content }}</p>
                </div>
                <small>{{ msg.createdAt?.slice(0, 16).replace('T', ' ') }}</small>
              </div>
              <el-empty v-if="!inbox.list.length" description="暂时没有消息" :image-size="60" />
            </div>

            <div v-else-if="activeTab === 'codes'" class="profile-panel">
              <p class="panel-tip">入场时把核销码出示给馆方工作人员即可完成签到。</p>
              <div v-for="code in codes" :key="code.code" class="code-card">
                <div>
                  <strong>{{ code.title }}</strong>
                  <small>{{ code.activityDate }} · {{ code.location }}</small>
                </div>
                <div class="code-value">
                  <span>{{ code.code }}</span>
                  <em :class="`s${code.status}`">{{ statusText(code.status) }}</em>
                </div>
              </div>
              <el-empty v-if="!codes.length" description="还没有可用的核销码" :image-size="60" />
            </div>

            <div v-else class="profile-panel profile-setting">
              <div class="setting-block">
                <h3>修改昵称</h3>
                <p>昵称会显示在你的评论与预约记录里。</p>
                <div class="setting-row">
                  <el-input v-model="nickname" maxlength="40" placeholder="2 至 40 个字符" />
                  <button class="primary-button" :disabled="savingName" @click="saveName">保存</button>
                </div>
              </div>
              <div class="setting-block">
                <h3>修改密码</h3>
                <p>至少 8 位，同时包含字母与数字；修改后下次登录需使用新密码。</p>
                <div class="setting-row">
                  <el-input v-model="passwordForm.oldPassword" type="password" show-password placeholder="原密码" />
                  <el-input v-model="passwordForm.newPassword" type="password" show-password placeholder="新密码" />
                  <button class="primary-button" :disabled="savingPassword" @click="savePassword">修改</button>
                </div>
              </div>
              <div class="setting-block">
                <h3>快捷入口</h3>
                <div class="setting-links">
                  <button class="line-button" @click="router.push('/favorites')">我的收藏</button>
                  <button class="line-button" @click="router.push('/ranking')">热门榜单</button>
                </div>
              </div>
            </div>
          </div>
        </div>
      </template>
    </section>
  </main>
</template>
