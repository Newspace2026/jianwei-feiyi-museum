<script setup>
import { computed, onBeforeUnmount, onMounted, ref } from 'vue'
import { Bell, Close } from '@element-plus/icons-vue'
import { api } from '../services/api'

const notices = ref([])
const index = ref(0)
const dialogVisible = ref(false)
const closed = ref(false)
let timer = null

const current = computed(() => notices.value[index.value] || null)

onMounted(async () => {
  // 公告条只取最近 5 条，逐条轮播；接口失败时整条隐藏，不影响页面其他内容
  try {
    notices.value = await api.notices(5)
  } catch {
    notices.value = []
  }
  if (notices.value.length > 1) {
    timer = setInterval(() => {
      index.value = (index.value + 1) % notices.value.length
    }, 6000)
  }
})

onBeforeUnmount(() => timer && clearInterval(timer))

function openList() {
  dialogVisible.value = true
}
</script>

<template>
  <div v-if="notices.length && !closed" class="notice-bar">
    <div class="container notice-inner">
      <span class="notice-label"><el-icon><Bell /></el-icon> 馆内公告</span>
      <button class="notice-text" :class="{ important: current?.level === 'notice' }" @click="openList">
        {{ current?.title }}
        <em>{{ current?.content }}</em>
      </button>
      <button class="notice-more" @click="openList">全部 {{ notices.length }} 条</button>
      <button class="notice-close" title="关闭公告条" @click="closed = true"><el-icon><Close /></el-icon></button>
    </div>
  </div>

  <el-dialog v-model="dialogVisible" title="馆内公告" width="520px" class="notice-dialog">
    <article v-for="notice in notices" :key="notice.id" class="notice-item">
      <div class="notice-item-head">
        <strong>{{ notice.title }}</strong>
        <span>{{ notice.createdAt }}</span>
      </div>
      <p>{{ notice.content }}</p>
    </article>
    <el-empty v-if="!notices.length" description="暂无公告" />
  </el-dialog>
</template>
