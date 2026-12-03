<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import {
  ArrowLeft,
  Bell,
  Calendar,
  ChatDotRound,
  ChatLineRound,
  Collection,
  Delete,
  Download,
  EditPen,
  House,
  Plus,
  Search,
  SwitchButton,
  UploadFilled,
  User
} from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../services/api'
import { authStore } from '../stores/auth'

const router = useRouter()
const loading = ref(true)
const activeMenu = ref('heritage')
const data = reactive({ stats: {}, heritage: [], users: [], chats: [], notices: [], comments: [], signups: [] })
const dialogVisible = ref(false)
const saving = ref(false)
const editingId = ref(null)
const formRef = ref()
const imageUploading = ref(false)
const searchKeyword = ref('')
const noticeDialog = ref(false)
const noticeSaving = ref(false)
const editingNoticeId = ref(null)
const noticeForm = reactive({ title: '', content: '', level: 'normal', status: 1 })

const menuLabels = {
  heritage: '馆藏管理',
  users: '用户管理',
  chats: 'AI 对话记录',
  notices: '公告管理',
  comments: '评论管理',
  signups: '预约管理',
  topics: '专题策展',
  wishes: '心愿审核',
  quiz: '题库管理',
  codes: '活动核销',
  logs: '操作日志',
  export: '报表导出'
}

// ---- 本轮新增的后台模块数据 ----
const extra = reactive({ topics: [], wishes: [], questions: [], codes: [], logs: [], exportTypes: [] })
const topicDialog = ref(false)
const topicSaving = ref(false)
const editingTopicId = ref(null)
const topicForm = reactive({ title: '', subtitle: '', coverUrl: '', heritageIds: '', status: 1 })
const questionDialog = ref(false)
const questionForm = reactive({ question: '', optionA: '', optionB: '', optionC: '', optionD: '', answer: 'A', analysis: '', category: '' })
const verifyCode = ref('')
const verifying = ref(false)
const lastVerified = ref(null)

const emptyForm = () => ({
  title: '',
  category: '传统技艺',
  region: '',
  era: '国家级非物质文化遗产',
  summary: '',
  description: '',
  history: '',
  inheritance: '',
  coverUrl: '/assets/heritage/suxiu.svg',
  glyph: '',
  accent: 'cinnabar',
  tags: '',
  featured: false,
  status: 1
})
const form = reactive(emptyForm())
const categories = ['传统技艺', '表演艺术', '民俗节庆', '传统美术', '传统医药', '民间文学']
const accents = [
  { label: '朱砂', value: 'cinnabar', color: '#a94030' },
  { label: '靛青', value: 'indigo', color: '#3d5268' },
  { label: '青瓷', value: 'celadon', color: '#759185' },
  { label: '赭石', value: 'ochre', color: '#b17b45' },
  { label: '海棠', value: 'rose', color: '#b8636b' },
  { label: '琥珀', value: 'amber', color: '#bc8847' },
  { label: '檀木', value: 'brown', color: '#705241' },
  { label: '艾绿', value: 'sage', color: '#6f8067' }
]
const rules = {
  title: [{ required: true, message: '请填写项目名称', trigger: 'blur' }],
  category: [{ required: true, message: '请选择类别', trigger: 'change' }],
  summary: [{ required: true, message: '请填写项目简介', trigger: 'blur' }]
}

const filteredHeritage = computed(() => {
  // 后台列表的本地搜索：按名称/类别/地区做包含匹配，不额外请求后端
  const keyword = searchKeyword.value.trim().toLowerCase()
  if (!keyword) return data.heritage
  return data.heritage.filter((item) =>
    [item.title, item.category, item.region].join(' ').toLowerCase().includes(keyword)
  )
})

const stats = computed(() => [
  { label: '馆藏项目', value: data.stats.heritage || 0, hint: '正在展示的非遗', icon: Collection, tone: 'red' },
  { label: '注册用户', value: data.stats.users || 0, hint: '普通用户总数', icon: User, tone: 'green' },
  { label: 'AI 对话', value: data.stats.chats || 0, hint: '累计问答次数', icon: ChatLineRound, tone: 'gold' },
  { label: '用户收藏', value: data.stats.favorites || 0, hint: '内容互动次数', icon: House, tone: 'blue' },
  { label: '在架公告', value: data.stats.notices || 0, hint: '前台正在展示', icon: Bell, tone: 'gold' },
  { label: '观展笔记', value: data.stats.comments || 0, hint: '档案评论总数', icon: ChatDotRound, tone: 'green' },
  { label: '活动预约', value: data.stats.signups || 0, hint: '有效预约人次', icon: Calendar, tone: 'blue' }
])

async function load() {
  loading.value = true
  try {
    // overview 负责统计与馆藏/用户/对话；各模块用自己的接口，互不干扰
    const [overview, notices, comments, signups] = await Promise.all([
      api.adminOverview(),
      api.adminNotices(),
      api.adminComments(),
      api.adminSignups()
    ])
    Object.assign(data, overview)
    data.notices = notices
    data.comments = comments
    data.signups = signups
  } finally {
    loading.value = false
  }
}

// 后台各面板按需加载，避免一次开页面就发十几个请求
async function loadExtra(menu) {
  if (menu === 'topics' && !extra.topics.length) extra.topics = await api.adminTopics()
  if (menu === 'wishes' && !extra.wishes.length) extra.wishes = await api.adminWishes()
  if (menu === 'quiz' && !extra.questions.length) extra.questions = await api.adminQuestions()
  if (menu === 'codes' && !extra.codes.length) extra.codes = await api.adminCodes()
  if (menu === 'logs' && !extra.logs.length) extra.logs = await api.adminLogs()
  if (menu === 'export' && !extra.exportTypes.length) extra.exportTypes = await api.exportTypes()
}

function switchMenu(menu) {
  activeMenu.value = menu
  loadExtra(menu)
}

function openTopicCreate() {
  editingTopicId.value = null
  Object.assign(topicForm, { title: '', subtitle: '', coverUrl: '', heritageIds: '', status: 1 })
  topicDialog.value = true
}

function openTopicEdit(row) {
  editingTopicId.value = row.id
  Object.assign(topicForm, {
    title: row.title,
    subtitle: row.subtitle,
    coverUrl: row.coverUrl,
    heritageIds: row.heritageIds,
    status: row.status
  })
  topicDialog.value = true
}

async function saveTopic() {
  if (!topicForm.title.trim() || !topicForm.heritageIds.trim()) {
    ElMessage.warning('请填写专题标题与包含的档案编号')
    return
  }
  topicSaving.value = true
  try {
    if (editingTopicId.value) await api.updateTopic(editingTopicId.value, { ...topicForm })
    else await api.createTopic({ ...topicForm })
    ElMessage.success('专题已保存')
    topicDialog.value = false
    extra.topics = await api.adminTopics()
  } finally {
    topicSaving.value = false
  }
}

async function removeTopic(row) {
  await ElMessageBox.confirm(`确定删除专题“${row.title}”吗？`, '删除专题', { type: 'warning' })
  await api.deleteTopic(row.id)
  extra.topics = await api.adminTopics()
  ElMessage.success('专题已删除')
}

async function reviewWish(row, status) {
  await api.reviewWish(row.id, status)
  row.status = status
  ElMessage.success(status === 1 ? '已采纳并展示到心愿墙' : '已驳回')
}

async function saveQuestion() {
  if (!questionForm.question.trim() || !questionForm.optionA.trim()) {
    ElMessage.warning('请至少填写题干与 A 选项')
    return
  }
  await api.addQuestion({ ...questionForm })
  ElMessage.success('题目已加入题库')
  questionDialog.value = false
  extra.questions = await api.adminQuestions()
}

async function removeQuestion(row) {
  await ElMessageBox.confirm('确定删除这道题吗？', '删除题目', { type: 'warning' })
  await api.deleteQuestion(row.id)
  extra.questions = await api.adminQuestions()
  ElMessage.success('题目已删除')
}

async function doVerify() {
  if (!verifyCode.value.trim()) {
    ElMessage.warning('请输入核销码')
    return
  }
  verifying.value = true
  try {
    lastVerified.value = await api.verifyCode(verifyCode.value.trim())
    verifyCode.value = ''
    extra.codes = await api.adminCodes()
    ElMessage.success('核销成功，已登记入场')
  } finally {
    verifying.value = false
  }
}

async function downloadReport(type) {
  // 直接跳转到导出接口，浏览器按响应头下载 CSV
  window.open(api.exportUrl(type), '_blank')
}

function openNoticeCreate() {
  editingNoticeId.value = null
  Object.assign(noticeForm, { title: '', content: '', level: 'normal', status: 1 })
  noticeDialog.value = true
}

function openNoticeEdit(row) {
  editingNoticeId.value = row.id
  Object.assign(noticeForm, {
    title: row.title,
    content: row.content,
    level: row.level,
    status: row.status
  })
  noticeDialog.value = true
}

async function saveNotice() {
  if (!noticeForm.title.trim() || !noticeForm.content.trim()) {
    ElMessage.warning('请填写公告标题和内容')
    return
  }
  noticeSaving.value = true
  try {
    if (editingNoticeId.value) await api.updateNotice(editingNoticeId.value, { ...noticeForm })
    else await api.createNotice({ ...noticeForm })
    ElMessage.success(editingNoticeId.value ? '公告已更新' : '公告已发布')
    noticeDialog.value = false
    await load()
  } finally {
    noticeSaving.value = false
  }
}

async function removeNotice(row) {
  await ElMessageBox.confirm(`确定删除公告“${row.title}”吗？`, '删除公告', {
    confirmButtonText: '删除',
    cancelButtonText: '取消',
    type: 'warning'
  })
  await api.deleteNotice(row.id)
  ElMessage.success('公告已删除')
  await load()
}

async function toggleComment(row, value) {
  // 评论审核开关：乐观更新，失败时回滚
  try {
    await api.setCommentStatus(row.id, value ? 1 : 0)
    row.status = value ? 1 : 0
    ElMessage.success(value ? '评论已显示' : '评论已隐藏')
  } catch {
    row.status = value ? 0 : 1
  }
}

async function removeComment(row) {
  await ElMessageBox.confirm('确定删除这条评论吗？', '删除评论', {
    confirmButtonText: '删除',
    cancelButtonText: '取消',
    type: 'warning'
  })
  await api.deleteAdminComment(row.id)
  ElMessage.success('评论已删除')
  await load()
}

function openCreate() {
  editingId.value = null
  Object.assign(form, emptyForm())
  dialogVisible.value = true
}

function openEdit(item) {
  editingId.value = item.id
  Object.assign(form, {
    ...emptyForm(),
    ...item,
    featured: item.featured === 1,
    status: item.status
  })
  dialogVisible.value = true
}

async function save() {
  await formRef.value.validate()
  saving.value = true
  // 弹窗表单复用：editingId 有值走 PUT 更新，没有则走 POST 新增；status 同时兼容布尔与 1/0
  const payload = {
    ...form,
    featured: Boolean(form.featured),
    numericStatus: form.status
  }
  try {
    if (editingId.value) await api.updateHeritage(editingId.value, payload)
    else await api.createHeritage(payload)
    ElMessage.success(editingId.value ? '馆藏已更新' : '馆藏已发布')
    dialogVisible.value = false
    await load()
  } finally {
    saving.value = false
  }
}

async function toggleStatus(row, value) {
  // 开关采用“乐观更新”：先假设成功，接口失败再把开关状态改回去
  try {
    await api.updateHeritage(row.id, {
      ...row,
      featured: row.featured === 1,
      numericStatus: value ? 1 : 0
    })
    row.status = value ? 1 : 0
    ElMessage.success(value ? '已公开显示' : '已设为隐藏')
  } catch {
    row.status = value ? 0 : 1
  }
}

async function toggleFeatured(row, value) {
  try {
    await api.updateHeritage(row.id, {
      ...row,
      featured: value,
      numericStatus: row.status
    })
    row.featured = value ? 1 : 0
    ElMessage.success(value ? '已加入首页精选' : '已移出首页精选')
  } catch {
    row.featured = value ? 0 : 1
  }
}

async function remove(item) {
  // 删除前弹确认框，避免误点；确认后才调用 DELETE 并刷新列表
  await ElMessageBox.confirm(
    `确定删除“${item.title}”吗？相关收藏记录也会一并移除。`,
    '删除馆藏',
    { confirmButtonText: '确认删除', cancelButtonText: '取消', type: 'warning' }
  )
  await api.deleteHeritage(item.id)
  ElMessage.success('馆藏已删除')
  await load()
}

async function uploadCover(options) {
  // el-upload 的自定义上传：接管默认请求，先调到后端接口，再把返回 url 写回表单
  imageUploading.value = true
  try {
    const file = await api.uploadFile(options.file)
    form.coverUrl = file.url
    options.onSuccess(file)
    ElMessage.success('封面图片上传成功')
  } catch (error) {
    options.onError(error)
  } finally {
    imageUploading.value = false
  }
}

async function toggleUser(row, value) {
  try {
    await api.updateUserStatus(row.id, value ? 1 : 0)
    row.status = value ? 1 : 0
    ElMessage.success(value ? '账号已启用' : '账号已停用')
  } catch {
    row.status = value ? 0 : 1
  }
}

async function logout() {
  await authStore.logout()
  router.push('/login')
}

onMounted(load)
</script>

<template>
  <div class="admin-layout">
    <aside class="admin-sidebar">
      <div class="admin-brand">
        <span class="brand-seal">見</span>
        <div><strong>见微</strong><small>内容管理后台</small></div>
      </div>
      <div class="admin-nav-label">工作台</div>
      <nav class="admin-nav">
        <button :class="{ active: activeMenu === 'heritage' }" @click="switchMenu('heritage')">
          <el-icon><Collection /></el-icon><span>馆藏管理</span>
        </button>
        <button :class="{ active: activeMenu === 'users' }" @click="switchMenu('users')">
          <el-icon><User /></el-icon><span>用户管理</span>
        </button>
        <button :class="{ active: activeMenu === 'chats' }" @click="switchMenu('chats')">
          <el-icon><ChatLineRound /></el-icon><span>AI 对话记录</span>
        </button>
        <button :class="{ active: activeMenu === 'notices' }" @click="switchMenu('notices')">
          <el-icon><Bell /></el-icon><span>公告管理</span>
        </button>
        <button :class="{ active: activeMenu === 'comments' }" @click="switchMenu('comments')">
          <el-icon><ChatDotRound /></el-icon><span>评论管理</span>
        </button>
        <button :class="{ active: activeMenu === 'signups' }" @click="switchMenu('signups')">
          <el-icon><Calendar /></el-icon><span>预约管理</span>
        </button>
        <div class="admin-nav-label">策展与运营</div>
        <button :class="{ active: activeMenu === 'topics' }" @click="switchMenu('topics')">
          <el-icon><Collection /></el-icon><span>专题策展</span>
        </button>
        <button :class="{ active: activeMenu === 'wishes' }" @click="switchMenu('wishes')">
          <el-icon><House /></el-icon><span>心愿审核</span>
        </button>
        <button :class="{ active: activeMenu === 'quiz' }" @click="switchMenu('quiz')">
          <el-icon><EditPen /></el-icon><span>题库管理</span>
        </button>
        <button :class="{ active: activeMenu === 'codes' }" @click="switchMenu('codes')">
          <el-icon><Calendar /></el-icon><span>活动核销</span>
        </button>
        <button :class="{ active: activeMenu === 'logs' }" @click="switchMenu('logs')">
          <el-icon><Bell /></el-icon><span>操作日志</span>
        </button>
        <button :class="{ active: activeMenu === 'export' }" @click="switchMenu('export')">
          <el-icon><Download /></el-icon><span>报表导出</span>
        </button>
      </nav>
      <div class="admin-sidebar-footer">
        <button @click="router.push('/')"><el-icon><ArrowLeft /></el-icon><span>返回网站</span></button>
        <button @click="logout"><el-icon><SwitchButton /></el-icon><span>退出登录</span></button>
        <div class="admin-user">
          <span>{{ authStore.user?.username.slice(0, 1) }}</span>
          <div><strong>{{ authStore.user?.username }}</strong><small>管理员</small></div>
        </div>
      </div>
    </aside>

    <main class="admin-main">
      <header class="admin-topbar">
        <div>
          <span>见微数字馆</span>
          <small>/ {{ menuLabels[activeMenu] }}</small>
        </div>
        <RouterLink to="/" class="admin-preview">预览网站 ↗</RouterLink>
      </header>

      <div class="admin-content">
        <div class="admin-welcome">
          <div>
            <span class="admin-kicker">CONTENT CONSOLE</span>
            <h1>{{ authStore.user?.username }}，欢迎回来</h1>
            <p>维护馆藏内容，关注与访客之间的每一次文化连接。</p>
          </div>
          <div class="admin-date">
            <strong>{{ new Date().getDate() }}</strong>
            <span>{{ new Date().getFullYear() }}.{{ String(new Date().getMonth() + 1).padStart(2, '0') }}</span>
          </div>
        </div>

        <div class="admin-stats">
          <article v-for="stat in stats" :key="stat.label" class="admin-stat-card" :class="`tone-${stat.tone}`">
            <div class="admin-stat-icon"><el-icon><component :is="stat.icon" /></el-icon></div>
            <div><p>{{ stat.label }}</p><strong>{{ stat.value }}</strong><small>{{ stat.hint }}</small></div>
          </article>
        </div>

        <section v-if="activeMenu === 'heritage'" class="admin-panel">
          <div class="admin-panel-head">
            <div><h2>馆藏内容</h2><p>所有对外展示的非遗项目</p></div>
            <div class="admin-panel-actions">
              <el-input v-model="searchKeyword" placeholder="搜索项目" :prefix-icon="Search" clearable />
              <button class="primary-button admin-add" @click="openCreate">
                <el-icon><Plus /></el-icon>新建馆藏
              </button>
            </div>
          </div>
          <el-table v-loading="loading" :data="filteredHeritage" class="admin-table" row-key="id">
            <el-table-column label="项目" min-width="240">
              <template #default="{ row }">
                <div class="project-cell">
                  <img :src="row.coverUrl || '/assets/heritage/suxiu.svg'" :alt="row.title" />
                  <div><strong>{{ row.title }}</strong><span>{{ row.region }} · {{ row.category }}</span></div>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="era" label="项目级别" min-width="150" show-overflow-tooltip />
            <el-table-column label="首页精选" width="100" align="center">
              <template #default="{ row }">
                <el-switch
                  :model-value="row.featured === 1"
                  @change="(value) => toggleFeatured(row, value)"
                />
              </template>
            </el-table-column>
            <el-table-column label="状态" width="100" align="center">
              <template #default="{ row }">
                <el-switch
                  :model-value="row.status === 1"
                  inline-prompt
                  active-text="公开"
                  inactive-text="隐藏"
                  @change="(value) => toggleStatus(row, value)"
                />
              </template>
            </el-table-column>
            <el-table-column prop="viewCount" label="浏览" width="80" align="center" />
            <el-table-column label="操作" width="170" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" :icon="EditPen" @click="openEdit(row)">编辑</el-button>
                <el-button link type="danger" :icon="Delete" @click="remove(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </section>

        <section v-if="activeMenu === 'users'" class="admin-panel">
          <div class="admin-panel-head">
            <div><h2>用户管理</h2><p>查看账号并控制登录状态</p></div>
            <span class="panel-count">{{ data.users.length }} 个账号</span>
          </div>
          <el-table :data="data.users" class="admin-table">
            <el-table-column label="用户" min-width="210">
              <template #default="{ row }">
                <div class="user-cell">
                  <span>{{ row.username.slice(0, 1) }}</span>
                  <div><strong>{{ row.username }}</strong><small>{{ row.email }}</small></div>
                </div>
              </template>
            </el-table-column>
            <el-table-column label="身份" width="120">
              <template #default="{ row }">
                <el-tag :type="row.role === 'ADMIN' ? 'warning' : 'info'" effect="plain">
                  {{ row.role === 'ADMIN' ? '管理员' : '普通用户' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createdAt" label="注册时间" min-width="180" />
            <el-table-column label="账号状态" width="130" align="center">
              <template #default="{ row }">
                <el-switch
                  :model-value="row.status === 1"
                  :disabled="row.id === authStore.user?.id"
                  inline-prompt
                  active-text="启用"
                  inactive-text="停用"
                  @change="(value) => toggleUser(row, value)"
                />
              </template>
            </el-table-column>
          </el-table>
        </section>

        <section v-if="activeMenu === 'chats'" class="admin-panel">
          <div class="admin-panel-head">
            <div><h2>AI 对话记录</h2><p>查看访客关注的非遗内容</p></div>
            <span class="panel-count">最近 {{ data.chats.length }} 条</span>
          </div>
          <el-table :data="data.chats" class="admin-table chat-table">
            <el-table-column prop="userName" label="访客" width="110" />
            <el-table-column prop="question" label="问题" min-width="220" show-overflow-tooltip />
            <el-table-column prop="answer" label="AI 回答" min-width="340" show-overflow-tooltip />
            <el-table-column label="来源" width="100">
              <template #default="{ row }">
                <el-tag size="small" :type="row.source === 'openai' ? 'success' : 'info'" effect="plain">
                  {{ row.source === 'openai' ? '大模型' : '知识库' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createdAt" label="时间" width="170" />
          </el-table>
        </section>
        <section v-if="activeMenu === 'notices'" class="admin-panel">
          <div class="admin-panel-head">
            <div><h2>公告管理</h2><p>发布后立即在网站顶部滚动展示</p></div>
            <div class="admin-panel-actions">
              <button class="primary-button admin-add" @click="openNoticeCreate">
                <el-icon><Plus /></el-icon>发布公告
              </button>
            </div>
          </div>
          <el-table :data="data.notices" class="admin-table">
            <el-table-column prop="title" label="公告标题" min-width="200" show-overflow-tooltip />
            <el-table-column prop="content" label="内容" min-width="320" show-overflow-tooltip />
            <el-table-column label="级别" width="110">
              <template #default="{ row }">
                <el-tag size="small" :type="row.level === 'notice' ? 'warning' : 'info'" effect="plain">
                  {{ row.level === 'notice' ? '重要' : '普通' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column prop="createdAt" label="发布时间" width="170" />
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" :icon="EditPen" @click="openNoticeEdit(row)">编辑</el-button>
                <el-button link type="danger" :icon="Delete" @click="removeNotice(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </section>

        <section v-if="activeMenu === 'comments'" class="admin-panel">
          <div class="admin-panel-head">
            <div><h2>评论管理</h2><p>审核观众在非遗档案下留下的笔记</p></div>
            <span class="panel-count">{{ data.comments.length }} 条评论</span>
          </div>
          <el-table :data="data.comments" class="admin-table">
            <el-table-column prop="heritageTitle" label="所属档案" width="150" show-overflow-tooltip />
            <el-table-column label="观众" width="130">
              <template #default="{ row }">
                <div class="user-cell">
                  <span>{{ row.userName.slice(0, 1) }}</span>
                  <div><strong>{{ row.userName }}</strong><small>ID {{ row.userId }}</small></div>
                </div>
              </template>
            </el-table-column>
            <el-table-column prop="content" label="评论内容" min-width="320" show-overflow-tooltip />
            <el-table-column prop="createdAt" label="时间" width="170" />
            <el-table-column label="显示" width="90" align="center">
              <template #default="{ row }">
                <el-switch :model-value="row.status === 1" @change="(value) => toggleComment(row, value)" />
              </template>
            </el-table-column>
            <el-table-column label="操作" width="90" fixed="right">
              <template #default="{ row }">
                <el-button link type="danger" :icon="Delete" @click="removeComment(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </section>

        <section v-if="activeMenu === 'signups'" class="admin-panel">
          <div class="admin-panel-head">
            <div><h2>预约管理</h2><p>查看每场岁时雅集的有效预约</p></div>
            <span class="panel-count">{{ data.signups.length }} 条有效预约</span>
          </div>
          <el-table :data="data.signups" class="admin-table">
            <el-table-column prop="userName" label="预约人" width="120" />
            <el-table-column prop="title" label="活动" min-width="220" show-overflow-tooltip />
            <el-table-column prop="activityDate" label="活动日期" width="130" />
            <el-table-column prop="location" label="地点" min-width="180" show-overflow-tooltip />
            <el-table-column prop="season" label="节气" width="90" />
            <el-table-column prop="createdAt" label="预约时间" width="170" />
          </el-table>
        </section>

        <section v-if="activeMenu === 'topics'" class="admin-panel">
          <div class="admin-panel-head">
            <div><h2>专题策展</h2><p>把几件档案编成一个有主题的合集</p></div>
            <button class="primary-button admin-add" @click="openTopicCreate">
              <el-icon><Plus /></el-icon>新建专题
            </button>
          </div>
          <el-table :data="extra.topics" class="admin-table">
            <el-table-column prop="title" label="专题标题" width="180" show-overflow-tooltip />
            <el-table-column prop="subtitle" label="副标题" min-width="260" show-overflow-tooltip />
            <el-table-column prop="heritageIds" label="包含档案编号" min-width="200" show-overflow-tooltip />
            <el-table-column label="状态" width="90" align="center">
              <template #default="{ row }">
                <el-tag size="small" :type="row.status === 1 ? 'success' : 'info'" effect="plain">
                  {{ row.status === 1 ? '展示中' : '已下线' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" :icon="EditPen" @click="openTopicEdit(row)">编辑</el-button>
                <el-button link type="danger" :icon="Delete" @click="removeTopic(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </section>

        <section v-if="activeMenu === 'wishes'" class="admin-panel">
          <div class="admin-panel-head">
            <div><h2>心愿审核</h2><p>观众希望收录的非遗项目，采纳后会出现在前台心愿墙</p></div>
            <span class="panel-count">{{ extra.wishes.length }} 条心愿</span>
          </div>
          <el-table :data="extra.wishes" class="admin-table">
            <el-table-column prop="title" label="项目" width="160" show-overflow-tooltip />
            <el-table-column prop="region" label="地区" width="120" />
            <el-table-column prop="userName" label="许愿人" width="110" />
            <el-table-column prop="reason" label="理由" min-width="240" show-overflow-tooltip />
            <el-table-column prop="supportCount" label="附议" width="80" align="center" />
            <el-table-column label="状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag size="small" :type="row.status === 1 ? 'success' : row.status === 2 ? 'info' : 'warning'" effect="plain">
                  {{ row.status === 1 ? '已采纳' : row.status === 2 ? '已驳回' : '待审核' }}
                </el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="150" fixed="right">
              <template #default="{ row }">
                <el-button link type="primary" @click="reviewWish(row, 1)">采纳</el-button>
                <el-button link type="danger" @click="reviewWish(row, 2)">驳回</el-button>
              </template>
            </el-table-column>
          </el-table>
        </section>

        <section v-if="activeMenu === 'quiz'" class="admin-panel">
          <div class="admin-panel-head">
            <div><h2>题库管理</h2><p>知识闯关使用的题目，每题四选一</p></div>
            <button class="primary-button admin-add" @click="questionDialog = true">
              <el-icon><Plus /></el-icon>新增题目
            </button>
          </div>
          <el-table :data="extra.questions" class="admin-table">
            <el-table-column prop="id" label="ID" width="70" />
            <el-table-column prop="question" label="题干" min-width="320" show-overflow-tooltip />
            <el-table-column prop="category" label="类别" width="110" />
            <el-table-column prop="answer" label="答案" width="80" align="center" />
            <el-table-column label="操作" width="90" fixed="right">
              <template #default="{ row }">
                <el-button link type="danger" :icon="Delete" @click="removeQuestion(row)">删除</el-button>
              </template>
            </el-table-column>
          </el-table>
        </section>

        <section v-if="activeMenu === 'codes'" class="admin-panel">
          <div class="admin-panel-head">
            <div><h2>活动核销</h2><p>现场输入观众出示的核销码完成入场登记</p></div>
          </div>
          <div class="verify-box">
            <el-input v-model="verifyCode" placeholder="输入核销码，如 JW8K3M9Q" maxlength="12" style="max-width: 260px" />
            <button class="primary-button" :disabled="verifying" @click="doVerify">核销</button>
          </div>
          <el-alert
            v-if="lastVerified"
            type="success"
            :closable="false"
            show-icon
            :title="`${lastVerified.userName} · ${lastVerified.title} 核销成功`"
            style="margin-bottom: 16px"
          />
          <el-table :data="extra.codes" class="admin-table">
            <el-table-column prop="code" label="核销码" width="130" />
            <el-table-column prop="userName" label="观众" width="120" />
            <el-table-column prop="title" label="活动" min-width="200" show-overflow-tooltip />
            <el-table-column prop="activityDate" label="活动日期" width="130" />
            <el-table-column label="状态" width="100" align="center">
              <template #default="{ row }">
                <el-tag size="small" :type="row.status === 1 ? 'success' : row.status === 2 ? 'info' : 'warning'" effect="plain">
                  {{ row.status === 1 ? '已核销' : row.status === 2 ? '已失效' : '待入场' }}
                </el-tag>
              </template>
            </el-table-column>
          </el-table>
        </section>

        <section v-if="activeMenu === 'logs'" class="admin-panel">
          <div class="admin-panel-head">
            <div><h2>操作日志</h2><p>后台所有写操作都会自动留痕</p></div>
            <span class="panel-count">{{ extra.logs.length }} 条记录</span>
          </div>
          <el-table :data="extra.logs" class="admin-table">
            <el-table-column prop="createdAt" label="时间" width="180" />
            <el-table-column prop="adminName" label="操作人" width="120" />
            <el-table-column prop="action" label="动作" width="100" />
            <el-table-column prop="target" label="模块" width="140" />
            <el-table-column prop="detail" label="参数" min-width="200" show-overflow-tooltip />
          </el-table>
        </section>

        <section v-if="activeMenu === 'export'" class="admin-panel">
          <div class="admin-panel-head">
            <div><h2>报表导出</h2><p>导出为 UTF-8 CSV，Excel 打开中文不乱码</p></div>
          </div>
          <div class="export-grid">
            <div v-for="item in extra.exportTypes" :key="item.type" class="export-card">
              <strong>{{ item.name }}</strong>
              <small>{{ item.type }}.csv</small>
              <button class="line-button" @click="downloadReport(item.type)">下载</button>
            </div>
          </div>
        </section>
      </div>
    </main>

    <el-dialog v-model="topicDialog" :title="editingTopicId ? '编辑专题' : '新建专题'" width="560px" destroy-on-close>
      <el-form label-position="top">
        <el-form-item label="专题标题">
          <el-input v-model="topicForm.title" maxlength="80" placeholder="如：一针一线的江南" />
        </el-form-item>
        <el-form-item label="副标题">
          <el-input v-model="topicForm.subtitle" maxlength="200" placeholder="一句话说明这组档案的共同点" />
        </el-form-item>
        <el-form-item label="封面图地址">
          <el-input v-model="topicForm.coverUrl" placeholder="/assets/heritage/suxiu.svg" />
        </el-form-item>
        <el-form-item label="包含档案编号（英文逗号分隔）">
          <el-input v-model="topicForm.heritageIds" placeholder="1001,1002,1003" />
        </el-form-item>
        <el-form-item label="展示设置">
          <el-switch v-model="topicForm.status" :active-value="1" :inactive-value="0" active-text="前台展示" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="topicDialog = false">取消</el-button>
        <el-button type="primary" :loading="topicSaving" @click="saveTopic">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="questionDialog" title="新增题目" width="620px" destroy-on-close>
      <el-form label-position="top">
        <el-form-item label="题干">
          <el-input v-model="questionForm.question" type="textarea" :rows="2" maxlength="200" />
        </el-form-item>
        <div class="dialog-grid">
          <el-form-item label="A 选项"><el-input v-model="questionForm.optionA" /></el-form-item>
          <el-form-item label="B 选项"><el-input v-model="questionForm.optionB" /></el-form-item>
          <el-form-item label="C 选项"><el-input v-model="questionForm.optionC" /></el-form-item>
          <el-form-item label="D 选项"><el-input v-model="questionForm.optionD" /></el-form-item>
        </div>
        <div class="dialog-grid">
          <el-form-item label="正确答案">
            <el-radio-group v-model="questionForm.answer">
              <el-radio-button value="A">A</el-radio-button>
              <el-radio-button value="B">B</el-radio-button>
              <el-radio-button value="C">C</el-radio-button>
              <el-radio-button value="D">D</el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="所属类别">
            <el-input v-model="questionForm.category" placeholder="如：传统技艺" />
          </el-form-item>
        </div>
        <el-form-item label="答案解析">
          <el-input v-model="questionForm.analysis" type="textarea" :rows="2" maxlength="300" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="questionDialog = false">取消</el-button>
        <el-button type="primary" @click="saveQuestion">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="noticeDialog"
      class="heritage-dialog notice-form-dialog"
      :title="editingNoticeId ? '编辑公告' : '发布公告'"
      width="560px"
      destroy-on-close
    >
      <el-form label-position="top">
        <el-form-item label="公告标题">
          <el-input v-model="noticeForm.title" maxlength="120" placeholder="如：冬季场次开放预约" />
        </el-form-item>
        <el-form-item label="公告内容">
          <el-input v-model="noticeForm.content" type="textarea" :rows="4" maxlength="600" show-word-limit />
        </el-form-item>
        <el-form-item label="公告级别">
          <el-radio-group v-model="noticeForm.level">
            <el-radio-button value="normal">普通</el-radio-button>
            <el-radio-button value="notice">重要</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="展示设置">
          <el-switch v-model="noticeForm.status" :active-value="1" :inactive-value="0" active-text="前台展示" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="noticeDialog = false">取消</el-button>
        <el-button type="primary" :loading="noticeSaving" @click="saveNotice">
          {{ editingNoticeId ? '保存修改' : '发布公告' }}
        </el-button>
      </template>
    </el-dialog>

    <el-dialog
      v-model="dialogVisible"
      class="heritage-dialog"
      :title="editingId ? '编辑非遗档案' : '新建非遗档案'"
      width="820px"
      destroy-on-close
    >
      <el-form ref="formRef" :model="form" :rules="rules" label-position="top">
        <div class="dialog-grid">
          <el-form-item label="项目名称" prop="title">
            <el-input v-model="form.title" placeholder="如：苏绣" maxlength="80" />
          </el-form-item>
          <el-form-item label="项目类别" prop="category">
            <el-select v-model="form.category" style="width: 100%">
              <el-option v-for="category in categories" :key="category" :label="category" :value="category" />
            </el-select>
          </el-form-item>
          <el-form-item label="所在地区">
            <el-input v-model="form.region" placeholder="如：江苏 · 苏州" />
          </el-form-item>
          <el-form-item label="项目级别">
            <el-input v-model="form.era" placeholder="如：国家级非物质文化遗产" />
          </el-form-item>
        </div>
        <el-form-item label="一句话简介" prop="summary">
          <el-input v-model="form.summary" type="textarea" :rows="2" maxlength="220" show-word-limit />
        </el-form-item>
        <el-form-item label="详细介绍">
          <el-input v-model="form.description" type="textarea" :rows="3" maxlength="5000" show-word-limit />
        </el-form-item>
        <div class="dialog-grid">
          <el-form-item label="历史脉络">
            <el-input v-model="form.history" type="textarea" :rows="4" maxlength="5000" />
          </el-form-item>
          <el-form-item label="当代传承">
            <el-input v-model="form.inheritance" type="textarea" :rows="4" maxlength="3000" />
          </el-form-item>
        </div>
        <div class="dialog-grid cover-form-grid">
          <el-form-item label="封面素材">
            <div class="cover-uploader">
              <img :src="form.coverUrl || '/assets/heritage/suxiu.svg'" alt="馆藏封面预览" />
              <el-upload
                :show-file-list="false"
                accept=".jpg,.jpeg,.png,.webp,.gif"
                :http-request="uploadCover"
              >
                <el-button :loading="imageUploading" :icon="UploadFilled">上传图片</el-button>
              </el-upload>
              <a v-if="form.coverUrl" :href="form.coverUrl" download class="cover-download">
                <el-icon><Download /></el-icon>下载
              </a>
            </div>
          </el-form-item>
          <div>
            <el-form-item label="标识字">
              <el-input v-model="form.glyph" maxlength="2" placeholder="如：绣" />
            </el-form-item>
            <el-form-item label="标签（英文逗号分隔）">
              <el-input v-model="form.tags" placeholder="针法,丝线,江南" />
            </el-form-item>
          </div>
        </div>
        <div class="dialog-grid">
          <el-form-item label="视觉主题">
            <el-radio-group v-model="form.accent" class="accent-picker">
              <el-radio-button v-for="accent in accents" :key="accent.value" :value="accent.value">
                <i :style="{ background: accent.color }"></i>{{ accent.label }}
              </el-radio-button>
            </el-radio-group>
          </el-form-item>
          <el-form-item label="展示设置">
            <div class="setting-switches">
              <el-switch v-model="form.featured" active-text="首页精选" />
              <el-switch v-model="form.status" :active-value="1" :inactive-value="0" active-text="公开显示" />
            </div>
          </el-form-item>
        </div>
      </el-form>
      <template #footer>
        <el-button @click="dialogVisible = false">取消</el-button>
        <el-button type="primary" :loading="saving" @click="save">
          {{ editingId ? '保存修改' : '发布馆藏' }}
        </el-button>
      </template>
    </el-dialog>
  </div>
</template>
