<script setup>
import { onMounted, ref } from 'vue'
import { Star, View } from '@element-plus/icons-vue'
import { api } from '../services/api'

const loading = ref(true)
const mostViewed = ref([])
const mostFavorited = ref([])
const topRated = ref([])

onMounted(async () => {
  try {
    // 一个接口拿回三个榜单：浏览量榜、收藏榜与口碑榜
    const data = await api.ranking()
    mostViewed.value = data.mostViewed || []
    mostFavorited.value = data.mostFavorited || []
    topRated.value = data.topRated || []
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <main class="ranking-page">
    <section class="simple-page-hero">
      <div class="container">
        <div class="eyebrow light"><span></span>MOST READ · MOST LOVED</div>
        <h1>热门榜单</h1>
        <p>数据来自馆内真实浏览与收藏，每周随观展热度自然变化。</p>
      </div>
    </section>

    <section class="container ranking-content">
      <el-skeleton v-if="loading" :rows="10" animated />
      <div v-else class="ranking-grid">
        <div class="ranking-column">
          <div class="ranking-head">
            <span class="ranking-badge"><el-icon><View /></el-icon></span>
            <div>
              <h2>浏览最多</h2>
              <p>被反复打开的档案</p>
            </div>
          </div>
          <RouterLink
            v-for="(entry, index) in mostViewed"
            :key="entry.id"
            :to="`/heritage/${entry.id}`"
            class="ranking-row"
          >
            <span class="ranking-index" :class="{ top: index < 3 }">{{ index + 1 }}</span>
            <img :src="entry.coverUrl" :alt="entry.title" />
            <div class="ranking-info">
              <strong>{{ entry.title }}</strong>
              <small>{{ entry.region }} · {{ entry.category }}</small>
            </div>
            <span class="ranking-value">{{ entry.viewCount }} <em>次</em></span>
          </RouterLink>
        </div>

        <div class="ranking-column">
          <div class="ranking-head">
            <span class="ranking-badge gold"><el-icon><Star /></el-icon></span>
            <div>
              <h2>收藏最多</h2>
              <p>被观众留在身边的项目</p>
            </div>
          </div>
          <RouterLink
            v-for="(entry, index) in mostFavorited"
            :key="entry.item.id"
            :to="`/heritage/${entry.item.id}`"
            class="ranking-row"
          >
            <span class="ranking-index" :class="{ top: index < 3 }">{{ index + 1 }}</span>
            <img :src="entry.item.coverUrl" :alt="entry.item.title" />
            <div class="ranking-info">
              <strong>{{ entry.item.title }}</strong>
              <small>{{ entry.item.region }} · {{ entry.item.category }}</small>
            </div>
            <span class="ranking-value">{{ entry.favoriteCount }} <em>人</em></span>
          </RouterLink>
        </div>

        <div class="ranking-column">
          <div class="ranking-head">
            <span class="ranking-badge ink"><el-icon><Star /></el-icon></span>
            <div>
              <h2>口碑最好</h2>
              <p>观众打分最高的项目</p>
            </div>
          </div>
          <RouterLink
            v-for="(entry, index) in topRated"
            :key="entry.id"
            :to="`/heritage/${entry.id}`"
            class="ranking-row"
          >
            <span class="ranking-index" :class="{ top: index < 3 }">{{ index + 1 }}</span>
            <img :src="entry.coverUrl" :alt="entry.title" />
            <div class="ranking-info">
              <strong>{{ entry.title }}</strong>
              <small>{{ entry.region }} · {{ entry.total }} 人评</small>
            </div>
            <span class="ranking-value">{{ Number(entry.average).toFixed(1) }} <em>星</em></span>
          </RouterLink>
          <el-empty v-if="!topRated.length" description="还没有观众打分" :image-size="70" />
        </div>
      </div>
    </section>
  </main>
</template>
