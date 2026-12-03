<script setup>
import { onMounted, ref } from 'vue'
import { Collection } from '@element-plus/icons-vue'
import { api } from '../services/api'
import HeritageCard from '../components/HeritageCard.vue'

const loading = ref(true)
const items = ref([])

onMounted(async () => {
  try {
    // 收藏页受路由守卫保护，进入时直接拉取当前用户的收藏列表
    items.value = await api.favorites()
  } finally {
    loading.value = false
  }
})
</script>

<template>
  <main class="favorites-page">
    <section class="simple-page-hero">
      <div class="container">
        <div class="eyebrow light"><span></span>MY COLLECTION</div>
        <h1>我的收藏</h1>
        <p>把心动的非遗留在这里，待下一次继续相遇。</p>
      </div>
    </section>
    <section class="container favorites-content">
      <el-skeleton v-if="loading" :rows="8" animated />
      <div v-else-if="items.length" class="archive-grid">
        <HeritageCard v-for="(item, index) in items" :key="item.id" :item="item" :index="index" />
      </div>
      <el-empty v-else description="收藏夹还是空的">
        <template #image>
          <div class="empty-seal"><el-icon><Collection /></el-icon></div>
        </template>
        <RouterLink to="/heritage" class="primary-button">去发现非遗</RouterLink>
      </el-empty>
    </section>
  </main>
</template>
