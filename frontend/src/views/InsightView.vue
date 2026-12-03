<script setup>
import { computed, onMounted, ref } from 'vue'
import { api } from '../services/api'

// 数据洞察：把后台的观看趋势、类别构成、活动热度集中展示成一屏
const loading = ref(true)
const data = ref({ totals: {}, categories: [], regions: [], viewTrend: [], userTrend: [], signupRank: [], topRated: [] })

const maxView = computed(() => {
  const list = data.value.viewTrend || []
  return list.length ? Math.max(...list.map((item) => Number(item.count) || 0), 1) : 1
})

const maxUser = computed(() => {
  const list = data.value.userTrend || []
  return list.length ? Math.max(...list.map((item) => Number(item.count) || 0), 1) : 1
})

const maxSignup = computed(() => {
  const list = data.value.signupRank || []
  return list.length ? Math.max(...list.map((item) => Number(item.count) || 0), 1) : 1
})

function height(value, max) {
  return Math.max(6, Math.round((Number(value) / max) * 100)) + '%'
}

onMounted(async () => {
  try {
    data.value = await api.dashboard()
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <main class="insight-page">
    <section class="simple-page-hero">
      <div class="container">
        <div class="eyebrow light"><span></span>DATA · 让热度被看见</div>
        <h1>数据洞察</h1>
        <p>馆藏、观众、活动与口碑的实时分布。数据来自馆内真实行为记录。</p>
      </div>
    </section>

    <section class="container insight-body">
      <el-skeleton v-if="loading" :rows="10" animated />
      <template v-else>
        <div class="stat-grid">
          <div class="stat-card">
            <span>馆藏项目</span><strong>{{ data.totals.heritage }}</strong>
          </div>
          <div class="stat-card">
            <span>注册观众</span><strong>{{ data.totals.users }}</strong>
          </div>
          <div class="stat-card">
            <span>活动场次</span><strong>{{ data.totals.activities }}</strong>
          </div>
          <div class="stat-card">
            <span>预约人次</span><strong>{{ data.totals.signups }}</strong>
          </div>
          <div class="stat-card">
            <span>已核销</span><strong>{{ data.totals.checked }}</strong>
          </div>
          <div class="stat-card">
            <span>观展笔记</span><strong>{{ data.totals.comments }}</strong>
          </div>
          <div class="stat-card">
            <span>收藏总数</span><strong>{{ data.totals.favorites }}</strong>
          </div>
          <div class="stat-card">
            <span>答题次数</span><strong>{{ data.totals.quiz }}</strong>
          </div>
        </div>

        <div class="chart-grid">
          <div class="chart-card">
            <h3>近七日浏览趋势</h3>
            <div class="bar-chart">
              <div v-for="item in data.viewTrend" :key="item.day" class="bar-col">
                <span class="bar-value">{{ item.count }}</span>
                <i :style="{ height: height(item.count, maxView) }"></i>
                <small>{{ item.day?.slice(5) }}</small>
              </div>
              <el-empty v-if="!data.viewTrend.length" description="暂无浏览记录" :image-size="60" />
            </div>
          </div>
          <div class="chart-card">
            <h3>近七日新增观众</h3>
            <div class="bar-chart">
              <div v-for="item in data.userTrend" :key="item.day" class="bar-col">
                <span class="bar-value">{{ item.count }}</span>
                <i :style="{ height: height(item.count, maxUser) }"></i>
                <small>{{ item.day?.slice(5) }}</small>
              </div>
              <el-empty v-if="!data.userTrend.length" description="暂无新增记录" :image-size="60" />
            </div>
          </div>
        </div>

        <div class="chart-grid">
          <div class="chart-card">
            <h3>活动预约排行</h3>
            <div v-for="row in data.signupRank" :key="row.title" class="rank-line">
              <span>{{ row.title }}</span>
              <div class="rank-bar"><i :style="{ width: height(row.count, maxSignup) }"></i></div>
              <strong>{{ row.count }}</strong>
            </div>
            <el-empty v-if="!data.signupRank.length" description="暂无预约数据" :image-size="60" />
          </div>
          <div class="chart-card">
            <h3>观众口碑榜</h3>
            <RouterLink v-for="row in data.topRated" :key="row.id" :to="`/heritage/${row.id}`" class="rank-line link">
              <span>{{ row.title }}</span>
              <div class="rank-bar gold"><i :style="{ width: (Number(row.average) / 5 * 100) + '%' }"></i></div>
              <strong>{{ Number(row.average).toFixed(1) }}</strong>
            </RouterLink>
            <el-empty v-if="!data.topRated.length" description="还没有评分" :image-size="60" />
          </div>
        </div>
      </template>
    </section>
  </main>
</template>
