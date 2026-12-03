<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight, Calendar, ChatDotRound, Location, VideoPlay } from '@element-plus/icons-vue'
import { api } from '../services/api'
import HeritageCard from '../components/HeritageCard.vue'

const router = useRouter()
const loading = ref(true)
const home = reactive({
  featured: [],
  categories: [],
  activities: [],
  stats: {}
})
const heroTransform = reactive({ x: 0, y: 0 })

// 首页只调用一个聚合接口，用 computed 把统计数字整理成 4 个展示项
const statItems = computed(() => [
  { value: home.stats.heritage || '—', label: '馆藏项目', suffix: '项' },
  { value: home.stats.categories || 6, label: '非遗类别', suffix: '类' },
  { value: home.stats.activities || '—', label: '岁时活动', suffix: '场' },
  { value: home.stats.views || '—', label: '文化足迹', suffix: '次' }
])

const readingSteps = [
  {
    number: '01',
    keyword: '材料',
    title: '先看它由什么做成',
    text: '一块木料、一缕丝线、一捧瓷土，都会决定技艺的动作方式。材料不是背景，它参与塑造每一道工序。'
  },
  {
    number: '02',
    keyword: '动作',
    title: '再看人如何与材料相处',
    text: '劈丝、拉坯、开榫、运腔，看似重复的动作里，保存着判断力道、节奏与误差的经验。'
  },
  {
    number: '03',
    keyword: '生活',
    title: '最后看它如何回到今天',
    text: '非遗并非远离日常的标本。它进入服饰、空间、教育与数字媒介，也持续回答今天的人如何生活。'
  }
]

const activityNotes = {
  2001: '从认识丝线与绷架开始，在绣娘示范下完成一枚属于自己的平针纹样。',
  2002: '跟随导赏走进古戏台，听一支曲牌、看一组身段，理解水磨调如何把字句唱成情绪。',
  2003: '触摸泥坯、认识青花料，在旋转的坯体上体验绘制、留白与烧成之间的取舍。'
}

function openAi() {
  // 首页没有直接引用 AI 组件：派发自定义事件，由 AiChatWidget 监听并打开抽屉
  window.dispatchEvent(new CustomEvent('open-ai-chat'))
}

function moveHero(event) {
  // 鼠标在 hero 区域内移动时计算相对中心的偏移，配合 translate3d 做轻微视差
  const rect = event.currentTarget.getBoundingClientRect()
  heroTransform.x = ((event.clientX - rect.left) / rect.width - 0.5) * 18
  heroTransform.y = ((event.clientY - rect.top) / rect.height - 0.5) * 14
}

function seasonLabel(date) {
  const value = new Date(date)
  return `${String(value.getMonth() + 1).padStart(2, '0')}.${String(value.getDate()).padStart(2, '0')}`
}

function activityNote(activity) {
  return activityNotes[activity.id] || '跟随在地讲解者认识项目背景、关键工序与当代传承。'
}

onMounted(async () => {
  try {
    // 首页数据（精选/类别/活动/统计）一次性拉取，再用 Object.assign 合并到响应式对象
    Object.assign(home, await api.getHome())
  } finally {
    // 无论成功失败都要关掉骨架屏
    loading.value = false
  }
})
</script>

<template>
  <main>
    <section class="hero-section" @mousemove="moveHero">
      <div class="hero-wash"></div>
      <div class="hero-lines" aria-hidden="true"></div>
      <div class="container hero-grid">
        <div class="hero-copy">
          <div class="eyebrow hero-eyebrow">
            <span></span>
            数字非遗 · 见人见物见生活
          </div>
          <h1>
            让千年技艺<br />
            在今天<span class="brush-circle">被看见</span>
          </h1>
          <p class="hero-lead">
            非遗不只是陈列在时间里的记忆。它是指尖的针脚、舞台上的水袖、窑火中的釉色，
            也是一代代人认真生活的答案。
          </p>
          <div class="hero-actions">
            <button class="primary-button hero-primary" @click="router.push('/heritage')">
              探索非遗馆藏
              <el-icon><ArrowRight /></el-icon>
            </button>
            <button class="text-button" @click="openAi">
              <span class="play-seal"><el-icon><ChatDotRound /></el-icon></span>
              向 AI 导览员提问
            </button>
          </div>
          <div class="hero-proof">
            <div class="proof-avatars">
              <span>绣</span><span>曲</span><span>瓷</span>
            </div>
            <p><strong>从一件作品开始</strong><br />读懂它背后的人与时代</p>
          </div>
        </div>

        <div class="hero-visual" :style="{ transform: `translate3d(${heroTransform.x}px, ${heroTransform.y}px, 0)` }">
          <div class="hero-art-frame">
            <img src="/assets/hero-ink.svg" alt="山水与非遗纹样组成的艺术画面" />
            <div class="hero-art-caption">
              <span>THE LIVING HERITAGE</span>
              <strong>见微知著</strong>
            </div>
          </div>
          <div class="orbit orbit-one"></div>
          <div class="orbit orbit-two"></div>
          <div class="hero-float-card card-season">
            <span class="float-icon">节</span>
            <div><small>今日节气</small><strong>霜降 · 秋暮</strong></div>
          </div>
          <div class="hero-float-card card-archive">
            <span class="float-number">08</span>
            <p>馆藏非遗<br /><strong>正在生长</strong></p>
          </div>
          <div class="hero-vertical-note">见 · 人 · 见 · 物 · 见 · 生 · 活</div>
        </div>
      </div>
      <div class="hero-scroll">
        <span>向下探索</span>
        <i></i>
      </div>
    </section>

    <section class="stats-section">
      <div class="container stats-grid">
        <div v-for="(stat, index) in statItems" :key="stat.label" v-reveal="index * 80" class="stat-item">
          <span class="stat-index">0{{ index + 1 }}</span>
          <p><strong>{{ stat.value }}</strong><small>{{ stat.suffix }}</small></p>
          <span>{{ stat.label }}</span>
        </div>
      </div>
    </section>

    <section class="section categories-section">
      <div class="container">
        <div class="section-heading split-heading">
          <div>
            <div class="eyebrow"><span></span>六艺万象</div>
            <h2>沿着文化的脉络，<br />找到你想认识的非遗</h2>
          </div>
          <p>
            从手作到戏曲，从节令到医药，每一类非遗都连接着不同的生活智慧。
            选择一种兴趣，开始今天的文化漫游。
          </p>
        </div>
        <div class="category-grid">
          <RouterLink
            v-for="(category, index) in home.categories"
            :key="category.name"
            v-reveal="index * 60"
            :to="{ path: '/heritage', query: { category: category.name } }"
            class="category-card"
          >
            <span class="category-number">0{{ index + 1 }}</span>
            <span class="category-icon">{{ category.icon }}</span>
            <h3>{{ category.name }}</h3>
            <p>{{ category.note }}</p>
            <span class="category-arrow">↗</span>
          </RouterLink>
        </div>
      </div>
    </section>

    <section class="section featured-section">
      <div class="featured-ornament" aria-hidden="true">遗</div>
      <div class="container">
        <div class="section-heading centered-heading">
          <div class="eyebrow"><span></span>馆藏精选<span></span></div>
          <h2>时间留下的，不只是技艺</h2>
          <p>在器物、唱腔与节令中，读懂中国人对美、秩序与生活的理解。</p>
        </div>
        <el-skeleton v-if="loading" :rows="7" animated />
        <div v-else class="featured-grid">
          <HeritageCard
            v-for="(item, index) in home.featured"
            :key="item.id"
            :item="item"
            :index="index"
            :large="index === 0"
          />
        </div>
        <div class="section-more">
          <button class="line-button" @click="router.push('/heritage')">
            查看全部馆藏
            <span>{{ home.stats.heritage || '' }}</span>
          </button>
        </div>
      </div>
    </section>

    <section class="section reading-section">
      <div class="container">
        <div class="section-heading split-heading reading-heading">
          <div>
            <div class="eyebrow"><span></span>观看有法</div>
            <h2>从“看见”，<br />到真正读懂一项非遗</h2>
          </div>
          <p>
            不急着记住所有年代和术语。沿着材料、动作与生活三条线索，
            会发现每一项技艺都有自己的观看方法。
          </p>
        </div>
        <div class="reading-steps">
          <article v-for="(step, index) in readingSteps" :key="step.number" v-reveal="index * 90">
            <div class="reading-step-number">{{ step.number }}</div>
            <span>{{ step.keyword }}</span>
            <h3>{{ step.title }}</h3>
            <p>{{ step.text }}</p>
          </article>
        </div>
        <div class="reading-note">
          <span>策展札记</span>
          <p>
            数字档案能保存图像与文字，却无法替代真实的材料温度、舞台气息和手作时间。
            因此，线上观看是入口，回到现场、尊重在地生活，才是理解非遗的下一站。
          </p>
          <button @click="router.push('/heritage')">带着问题去看馆藏 <b>→</b></button>
        </div>
      </div>
    </section>

    <section id="about" class="story-section">
      <div class="container story-grid">
        <div class="story-visual" v-reveal>
          <div class="story-image-wrap">
            <img src="/assets/heritage/suxiu.svg" alt="苏绣艺术意象" />
          </div>
          <div class="story-stamp">
            <span>见</span>
            <span>微</span>
          </div>
          <div class="story-caption">一针 · 一线 · 一生</div>
        </div>
        <div class="story-copy" v-reveal="120">
          <div class="eyebrow"><span></span>见微 · 见生活</div>
          <h2>真正的传承，<br />发生在每一次真实地相遇里</h2>
          <p class="story-lead">
            我们以数字档案保存非遗的知识与细节，也希望通过故事、活动和智能导览，
            让它们从“被观看”走向“被理解”。
          </p>
          <blockquote>
            “我们不是在保护过去，<br />而是在为未来保存更多可能。”
          </blockquote>
          <div class="story-points">
            <div><strong>01</strong><span>记录技艺与历史脉络</span></div>
            <div><strong>02</strong><span>连接传承人与当代生活</span></div>
            <div><strong>03</strong><span>让每个人都能参与传播</span></div>
          </div>
        </div>
      </div>
    </section>

    <section id="activities" class="section activities-section">
      <div class="container">
        <div class="section-heading split-heading">
          <div>
            <div class="eyebrow"><span></span>岁时雅集</div>
            <h2>在四时流转中，<br />亲手触摸非遗</h2>
          </div>
          <div class="season-mark">
            <span>霜降</span>
            <p>秋暮露成霜<br />人间好时节</p>
          </div>
        </div>
        <div class="activity-list">
          <article
            v-for="(activity, index) in home.activities"
            :key="activity.id"
            v-reveal="index * 90"
            class="activity-card"
          >
            <div class="activity-date">
              <span>{{ seasonLabel(activity.activityDate) }}</span>
              <small>{{ activity.season }}</small>
            </div>
            <div class="activity-main">
              <span class="activity-type">{{ activity.category }}</span>
              <h3>{{ activity.title }}</h3>
              <p class="activity-desc">{{ activityNote(activity) }}</p>
              <p>
                <el-icon><Location /></el-icon>
                {{ activity.location }}
              </p>
            </div>
            <div class="activity-action">
              <span><el-icon><Calendar /></el-icon> 尚余 {{ activity.seats }} 席</span>
              <button @click="router.push('/activities')">查看与预约 <span>→</span></button>
            </div>
          </article>
        </div>
      </div>
    </section>

    <section class="ai-invite-section">
      <div class="container ai-invite">
        <div class="ai-invite-copy" v-reveal>
          <div class="eyebrow light"><span></span>AI 非遗导览</div>
          <h2>有些问题，<br />不妨问问这座数字馆</h2>
          <p>从一项技艺的历史，到一场体验的推荐，AI 导览员会把馆藏内容讲得更清楚。</p>
          <button class="light-button" @click="openAi">
            开始对话
            <el-icon><ArrowRight /></el-icon>
          </button>
        </div>
        <div class="ai-demo" v-reveal="120">
          <div class="ai-demo-head">
            <span class="ai-small-seal">微</span>
            <div><strong>见微 · 非遗导览员</strong><small>正在聆听</small></div>
            <i></i>
          </div>
          <div class="ai-demo-messages">
            <div class="demo-question">苏绣为什么讲究“劈丝”？</div>
            <div class="demo-answer">
              劈丝是把一根丝线分成更细的丝缕。丝越细，绣面便越能表现光影与肌理的微妙变化……
            </div>
            <div class="demo-wave"><i v-for="n in 18" :key="n" :style="{ height: `${8 + ((n * 7) % 24)}px` }"></i></div>
          </div>
          <button class="demo-input" @click="openAi">
            继续问我关于非遗的问题
            <el-icon><VideoPlay /></el-icon>
          </button>
        </div>
      </div>
    </section>
  </main>
</template>
