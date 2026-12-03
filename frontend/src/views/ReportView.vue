<script setup>
import { onMounted, ref } from 'vue'
import { api } from '../services/api'
import { authStore } from '../stores/auth'

// 年度观展报告：把个人足迹、偏好与成长数据汇总成一份可截图的年度总结
const loading = ref(true)
const data = ref(null)

onMounted(async () => {
  try {
    data.value = await api.report()
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <main class="report-page">
    <section class="simple-page-hero">
      <div class="container">
        <div class="eyebrow light"><span></span>MY YEAR IN MUSEUM</div>
        <h1>我的观展报告</h1>
        <p>{{ authStore.user?.username }} 的年度非遗足迹</p>
      </div>
    </section>

    <section class="container report-body">
      <el-skeleton v-if="loading" :rows="8" animated />
      <template v-else-if="data">
        <div class="report-hero-card">
          <small>年度称号</small>
          <h2>{{ data.level }}</h2>
          <p v-if="data.firstDay">
            从 {{ data.firstDay }} 第一次打开档案，到 {{ data.lastDay }}，你一共回访了 {{ data.views }} 次。
          </p>
          <p v-else>今年还没有观展记录，去馆藏里挑一件喜欢的开始吧。</p>
        </div>

        <div class="report-grid">
          <div class="report-card"><span>浏览档案</span><strong>{{ data.views }}</strong><small>次</small></div>
          <div class="report-card"><span>收藏</span><strong>{{ data.favorites }}</strong><small>项</small></div>
          <div class="report-card"><span>观展笔记</span><strong>{{ data.comments }}</strong><small>条</small></div>
          <div class="report-card"><span>活动预约</span><strong>{{ data.signups }}</strong><small>场</small></div>
          <div class="report-card"><span>打过分</span><strong>{{ data.ratings }}</strong><small>项</small></div>
          <div class="report-card"><span>签到</span><strong>{{ data.checkinDays }}</strong><small>天</small></div>
          <div class="report-card"><span>积分</span><strong>{{ data.points }}</strong><small>分</small></div>
          <div class="report-card"><span>徽章</span><strong>{{ data.badges }}</strong><small>枚</small></div>
        </div>

        <div class="report-split">
          <div class="report-block">
            <h3>你偏爱的类别</h3>
            <div v-for="row in data.categories" :key="row.category" class="report-line">
              <span>{{ row.category }}</span><strong>{{ row.count }} 次</strong>
            </div>
            <el-empty v-if="!data.categories?.length" description="还没有浏览记录" :image-size="60" />
          </div>
          <div class="report-block">
            <h3>你走过的地方</h3>
            <div v-for="row in data.regions" :key="row.region" class="report-line">
              <span>{{ row.region }}</span><strong>{{ row.count }} 次</strong>
            </div>
            <el-empty v-if="!data.regions?.length" description="还没有浏览记录" :image-size="60" />
          </div>
        </div>

        <div class="report-block">
          <h3>闯关最好成绩</h3>
          <p class="report-quiz">{{ data.bestQuiz }} 分</p>
        </div>
      </template>
    </section>
  </main>
</template>
