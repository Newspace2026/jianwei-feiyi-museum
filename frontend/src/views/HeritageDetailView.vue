<script setup>
import { computed, onMounted, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ArrowLeft, ChatDotRound, CollectionTag, Download, Star, StarFilled, View } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { api } from '../services/api'
import { authStore } from '../stores/auth'
import HeritageCard from '../components/HeritageCard.vue'

const route = useRoute()
const router = useRouter()
const item = ref(null)
const related = ref([])
const loading = ref(true)
const favorited = ref(false)
const favoriteLoading = ref(false)
const comments = ref([])
const commentText = ref('')
const posting = ref(false)
// 评分：average 平均分、total 参评人数、mine 我打的分
const rating = ref({ average: 0, total: 0, mine: 0 })
const replyTo = ref(null)
const replyText = ref('')

const cover = computed(() => item.value?.coverUrl || '/assets/heritage/suxiu.svg')

const observationGuides = {
  苏绣: {
    focus: ['丝线方向', '明暗过渡', '边缘转折'],
    questions: ['哪些光影由针脚制造？', '绣面在远看与近看时有什么不同？']
  },
  昆曲: {
    focus: ['字音归韵', '身段水袖', '笛声节奏'],
    questions: ['程式如何替代写实布景？', '一个字的唱腔为什么可以持续很久？']
  },
  景德镇手工制瓷: {
    focus: ['器型比例', '釉面光泽', '釉下与釉上'],
    questions: ['同一种釉为何会有不同效果？', '修坯如何改变器物的气质？']
  },
  二十四节气: {
    focus: ['物候变化', '农事节奏', '地方差异'],
    questions: ['你所在的城市最近有哪些物候变化？', '节气经验如何应对当代气候？']
  },
  泉州簪花围: {
    focus: ['花材搭配', '发髻结构', '社区礼俗'],
    questions: ['花饰如何表达场合与身份？', '游客体验与社区生活如何相互尊重？']
  },
  皮影戏: {
    focus: ['雕刻镂空', '透光色彩', '操影节奏'],
    questions: ['光与影如何共同完成表演？', '影偶关节怎样产生人物性格？']
  },
  榫卯营造技艺: {
    focus: ['受力关系', '节点精度', '木纹方向'],
    questions: ['为什么有些连接不用钉子？', '可拆装结构对今天有什么启发？']
  },
  中医诊疗法: {
    focus: ['整体观察', '医患沟通', '生活调养'],
    questions: ['文化知识与医疗建议的边界在哪里？', '为什么要区分个体与季节差异？']
  }
}

const guide = computed(() => observationGuides[item.value?.title] || {
  focus: ['材料与工具', '动作与节奏', '人与生活'],
  questions: ['这项技艺最打动你的细节是什么？', '它如何与今天的日常生活发生联系？']
})

async function load() {
  // 详情、同类推荐、收藏状态、评论列表在同一个流程里完成；收藏与评论只对已登录用户附加查询
  loading.value = true
  try {
    item.value = await api.getHeritage(route.params.id)
    related.value = (await api.listHeritage({ category: item.value.category }))
      .filter((entry) => entry.id !== item.value.id)
      .slice(0, 3)
    comments.value = await api.comments(item.value.id)
    rating.value = await api.rating(item.value.id)
    if (authStore.user) {
      const favorites = await api.favorites()
      favorited.value = favorites.some((entry) => entry.id === item.value.id)
    }
  } finally {
    loading.value = false
  }
}

async function submitComment() {
  // 评论必须登录：未登录直接去登录页，登录后跳回当前档案
  if (!authStore.user) {
    ElMessage.info('登录后即可留下观展笔记')
    router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  const text = commentText.value.trim()
  if (!text) {
    ElMessage.warning('写点什么再发布吧')
    return
  }
  posting.value = true
  try {
    const created = await api.addComment(item.value.id, text)
    comments.value = [created, ...comments.value]
    commentText.value = ''
    ElMessage.success('笔记已发布')
  } finally {
    posting.value = false
  }
}

async function removeComment(comment) {
  await ElMessageBox.confirm('确定删除这条观展笔记吗？', '删除笔记', {
    confirmButtonText: '删除',
    cancelButtonText: '取消',
    type: 'warning'
  })
  await api.deleteComment(comment.id)
  comments.value = comments.value.filter((entry) => entry.id !== comment.id)
  ElMessage.success('已删除')
}

function canDelete(comment) {
  // 作者本人或管理员可以删除，其他观众只能看
  return authStore.user && (authStore.user.id === comment.userId || authStore.user.role === 'ADMIN')
}

// 打分：同一用户重复打分覆盖旧分数，服务端返回最新平均分
async function rate(score) {
  if (!authStore.user) {
    ElMessage.info('登录后即可为这项非遗打分')
    router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  rating.value = await api.rate(item.value.id, score)
  ElMessage.success(`已打 ${score} 星`)
}

async function toggleLike(comment) {
  if (!authStore.user) {
    ElMessage.info('登录后可以点赞')
    return
  }
  const data = await api.likeComment(comment.id)
  comment.liked = data.liked
  comment.likeCount = data.likeCount
}

function openReply(comment) {
  if (!authStore.user) {
    ElMessage.info('登录后才能回复')
    return
  }
  replyTo.value = replyTo.value === comment.id ? null : comment.id
  replyText.value = ''
}

async function sendReply(comment) {
  const text = replyText.value.trim()
  if (!text) {
    ElMessage.warning('写点什么再回复')
    return
  }
  comment.replies = await api.replyComment(comment.id, text)
  replyText.value = ''
  replyTo.value = null
  ElMessage.success('回复已发布')
}

async function toggleFavorite() {
  // 未登录先拦截并带着当前地址去登录，登录成功后由路由 query.redirect 跳回来
  if (!authStore.user) {
    ElMessage.info('登录后即可收藏非遗项目')
    router.push({ name: 'login', query: { redirect: route.fullPath } })
    return
  }
  favoriteLoading.value = true
  try {
    const result = await api.toggleFavorite(item.value.id)
    favorited.value = result.favorited
    ElMessage.success(result.favorited ? '已加入收藏' : '已取消收藏')
  } finally {
    favoriteLoading.value = false
  }
}

onMounted(load)
</script>

<template>
  <main class="detail-page">
    <el-skeleton v-if="loading" class="container detail-skeleton" :rows="12" animated />
    <template v-else-if="item">
      <section class="detail-hero" :class="`accent-${item.accent}`">
        <div class="container">
          <button class="back-link" @click="router.back()">
            <el-icon><ArrowLeft /></el-icon>
            返回馆藏
          </button>
          <div class="detail-hero-grid">
            <div class="detail-title-block" v-reveal>
              <div class="detail-kicker">{{ item.era }}</div>
              <h1>{{ item.title }}</h1>
              <p>{{ item.summary }}</p>
              <div class="detail-tags">
                <span><el-icon><CollectionTag /></el-icon>{{ item.category }}</span>
                <span>{{ item.region }}</span>
                <span><el-icon><View /></el-icon>{{ item.viewCount }} 次浏览</span>
              </div>
            </div>
            <div class="detail-cover" v-reveal="100">
              <img :src="cover" :alt="item.title" />
              <span class="detail-glyph">{{ item.glyph }}</span>
              <a class="download-button" :href="item.coverUrl" download title="下载封面素材">
                <el-icon><Download /></el-icon>
              </a>
            </div>
          </div>
        </div>
      </section>

      <section class="container detail-content">
        <aside class="detail-aside">
          <div class="aside-sticky">
            <span class="aside-label">非遗档案</span>
            <div class="aside-meta"><span>类别</span><strong>{{ item.category }}</strong></div>
            <div class="aside-meta"><span>地区</span><strong>{{ item.region }}</strong></div>
            <div class="aside-meta"><span>项目级别</span><strong>{{ item.era }}</strong></div>
            <button class="favorite-button" :class="{ active: favorited }" :disabled="favoriteLoading" @click="toggleFavorite">
              <el-icon><StarFilled v-if="favorited" /><Star v-else /></el-icon>
              {{ favorited ? '已收藏' : '收藏这篇档案' }}
            </button>

            <div class="rating-box">
              <div class="rating-summary">
                <strong>{{ Number(rating.average || 0).toFixed(1) }}</strong>
                <div>
                  <el-rate :model-value="Number(rating.average || 0)" disabled allow-half size="small" />
                  <small>{{ rating.total }} 人评过</small>
                </div>
              </div>
              <div class="rating-action">
                <span>我的评分</span>
                <el-rate :model-value="rating.mine || 0" @change="rate" />
              </div>
            </div>
          </div>
        </aside>

        <article class="detail-article">
          <div class="detail-tag-row">
            <span v-for="tag in item.tags" :key="tag"># {{ tag }}</span>
          </div>
          <div class="detail-reading-card">
            <div>
              <span>观看线索</span>
              <p>不要只看“像不像”，还可以观察材料如何被使用、动作如何形成节奏，以及作品如何回应生活。</p>
            </div>
            <ul>
              <li v-for="focus in guide.focus" :key="focus">{{ focus }}</li>
            </ul>
          </div>
          <div v-if="item.publicRecord" class="detail-record-card">
            <span>公开记录</span>
            <p>{{ item.publicRecord }}</p>
            <small>登记信息为公开资料摘要，请以联合国教科文组织与文化和旅游部官方公布为准。</small>
          </div>
          <section>
            <div class="article-number">01</div>
            <h2>认识{{ item.title }}</h2>
            <p class="article-lead">{{ item.description }}</p>
          </section>
          <section>
            <div class="article-number">02</div>
            <h2>历史脉络</h2>
            <p>{{ item.history }}</p>
          </section>
          <blockquote>
            <span>“</span>
            {{ item.summary }}
          </blockquote>
          <section>
            <div class="article-number">03</div>
            <h2>当代传承</h2>
            <p>{{ item.inheritance }}</p>
          </section>
          <section class="reflection-section">
            <div class="article-number">04</div>
            <h2>带着问题离开展厅</h2>
            <div class="reflection-questions">
              <p v-for="(question, index) in guide.questions" :key="question">
                <span>0{{ index + 1 }}</span>
                {{ question }}
              </p>
            </div>
          </section>
          <div class="detail-end-mark">
            <span>见微</span>
            <p>见人 · 见物 · 见生活</p>
          </div>

          <section class="comment-section">
            <div class="comment-head">
              <div class="article-number">05</div>
              <h2>观展笔记 <small>{{ comments.length }} 条</small></h2>
            </div>
            <div class="comment-editor">
              <textarea
                v-model="commentText"
                maxlength="600"
                rows="3"
                :placeholder="authStore.user ? '写下你在这件非遗里看见的细节……' : '登录后可以留下你的观展笔记'"
              ></textarea>
              <div class="comment-editor-foot">
                <span>{{ commentText.length }} / 600</span>
                <button class="primary-button" :disabled="posting" @click="submitComment">
                  <el-icon><ChatDotRound /></el-icon>
                  {{ authStore.user ? '发布笔记' : '登录后发布' }}
                </button>
              </div>
            </div>
            <div v-if="comments.length" class="comment-list">
              <article v-for="comment in comments" :key="comment.id" class="comment-item">
                <span class="comment-avatar">{{ comment.userName.slice(0, 1) }}</span>
                <div class="comment-body">
                  <div class="comment-meta">
                    <strong>{{ comment.userName }}</strong>
                    <small>{{ comment.createdAt }}</small>
                    <button v-if="canDelete(comment)" class="comment-delete" @click="removeComment(comment)">删除</button>
                  </div>
                  <p>{{ comment.content }}</p>
                  <div class="comment-tools">
                    <button class="comment-tool" :class="{ active: comment.liked }" @click="toggleLike(comment)">
                      {{ comment.liked ? '已赞' : '赞' }} {{ comment.likeCount || 0 }}
                    </button>
                    <button class="comment-tool" @click="openReply(comment)">回复</button>
                    <span v-if="comment.replies?.length">{{ comment.replies.length }} 条回复</span>
                  </div>

                  <div v-if="comment.replies?.length" class="reply-list">
                    <div v-for="reply in comment.replies" :key="reply.id" class="reply-item">
                      <strong>{{ reply.userName }}</strong>
                      <p>{{ reply.content }}</p>
                    </div>
                  </div>

                  <div v-if="replyTo === comment.id" class="reply-editor">
                    <input v-model="replyText" maxlength="300" placeholder="回复这条笔记……" @keyup.enter="sendReply(comment)" />
                    <button class="comment-tool strong" @click="sendReply(comment)">发送</button>
                  </div>
                </div>
              </article>
            </div>
            <p v-else class="comment-empty">还没有人留下笔记，来做第一个吧。</p>
          </section>
        </article>
      </section>

      <section v-if="related.length" class="section related-section">
        <div class="container">
          <div class="section-heading split-heading">
            <div>
              <div class="eyebrow"><span></span>继续探索</div>
              <h2>同一条文化脉络</h2>
            </div>
          </div>
          <div class="related-grid">
            <HeritageCard v-for="(entry, index) in related" :key="entry.id" :item="entry" :index="index" />
          </div>
        </div>
      </section>
    </template>
  </main>
</template>
