<script setup>
import { onMounted, reactive, ref, watch } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { Search } from '@element-plus/icons-vue'
import { api } from '../services/api'
import HeritageCard from '../components/HeritageCard.vue'

const route = useRoute()
const router = useRouter()
const loading = ref(true)
const items = ref([])
const categories = ref([])
const filters = reactive({
  category: route.query.category || '全部',
  q: route.query.q || ''
})
// 搜索辅助：热搜词、我的搜索历史、输入联想
const assist = ref({ hot: [], history: [], suggest: [] })
const showAssist = ref(false)

async function loadAssist(q = '') {
  try {
    assist.value = await api.searchAssist(q)
  } catch (error) {
    // 未登录或接口异常时静默失败，不影响主列表
  }
}

function useKeyword(word) {
  filters.q = word
  showAssist.value = false
  load()
}

async function load() {
  // 把当前筛选条件转成后端参数（“全部”不传），请求成功后同步回地址栏，便于刷新/分享保留筛选
  loading.value = true
  try {
    const params = {}
    if (filters.category !== '全部') params.category = filters.category
    if (filters.q.trim()) params.q = filters.q.trim()
    items.value = await api.listHeritage(params)
    router.replace({ query: { ...params } })
  } finally {
    loading.value = false
  }
}

function chooseCategory(category) {
  filters.category = category
  load()
}

let searchTimer
// 搜索输入防抖：停止输入 380ms 后才真正请求，避免每敲一个字都查库；同时拉一次输入联想
watch(
  () => filters.q,
  (value) => {
    clearTimeout(searchTimer)
    searchTimer = setTimeout(load, 380)
    if (value) loadAssist(value)
  }
)

onMounted(async () => {
  // 两个请求互不依赖，用 Promise.all 并行发，缩短首屏等待
  const [list, home] = await Promise.all([api.listHeritage(route.query), api.getHome()])
  items.value = list
  categories.value = home.categories
  loading.value = false
  loadAssist()
})
</script>

<template>
  <main class="archive-page">
    <section class="archive-hero">
      <div class="archive-rings" aria-hidden="true"></div>
      <div class="container archive-hero-inner">
        <div>
          <div class="eyebrow light"><span></span>COLLECTION · 数字馆藏</div>
          <h1>非遗馆藏</h1>
          <p>器以载道，艺以传心。沿着记忆的纹理，认识正在生长的文化。</p>
        </div>
        <div class="archive-chop">
          <span>见</span><span>微</span>
          <small>藏</small>
        </div>
      </div>
    </section>

    <section class="container archive-content">
      <div class="archive-toolbar">
        <div class="archive-categories">
          <button
            :class="{ active: filters.category === '全部' }"
            @click="chooseCategory('全部')"
          >
            全部
          </button>
          <button
            v-for="category in categories"
            :key="category.name"
            :class="{ active: filters.category === category.name }"
            @click="chooseCategory(category.name)"
          >
            {{ category.name }}
          </button>
        </div>
        <el-input
          v-model="filters.q"
          class="archive-search"
          placeholder="搜索非遗、地区或关键词"
          clearable
          :prefix-icon="Search"
          @keyup.enter="load"
          @clear="load"
          @focus="showAssist = true"
          @blur="showAssist = false"
        />
      </div>

      <div v-if="showAssist && (assist.hot?.length || assist.history?.length || assist.suggest?.length)" class="search-assist">
        <div v-if="assist.hot?.length" class="assist-row">
          <span>热搜</span>
          <button v-for="row in assist.hot.slice(0, 8)" :key="row.keyword" @mousedown.prevent="useKeyword(row.keyword)">
            {{ row.keyword }}
          </button>
        </div>
        <div v-if="assist.history?.length" class="assist-row">
          <span>我的</span>
          <button v-for="word in assist.history.slice(0, 6)" :key="word" @mousedown.prevent="useKeyword(word)">
            {{ word }}
          </button>
        </div>
        <div v-if="assist.suggest?.length" class="assist-row">
          <span>联想</span>
          <button v-for="row in assist.suggest" :key="row.id" @mousedown.prevent="useKeyword(row.title)">
            {{ row.title }}
          </button>
        </div>
      </div>

      <div class="archive-summary">
        <p>共找到 <strong>{{ items.length }}</strong> 项非遗</p>
        <span>每一条记录，都是一段仍在发生的生活</span>
      </div>

      <el-skeleton v-if="loading" :rows="8" animated />
      <div v-else-if="items.length" class="archive-grid">
        <HeritageCard v-for="(item, index) in items" :key="item.id" :item="item" :index="index" />
      </div>
      <el-empty v-else description="没有找到相关非遗，换个关键词试试">
        <button class="primary-button" @click="filters.q = ''; chooseCategory('全部')">查看全部馆藏</button>
      </el-empty>
    </section>
  </main>
</template>
