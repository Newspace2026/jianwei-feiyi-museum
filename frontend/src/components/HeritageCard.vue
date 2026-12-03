<script setup>
import { computed } from 'vue'
import { useRouter } from 'vue-router'
import { ArrowRight } from '@element-plus/icons-vue'

const props = defineProps({
  item: { type: Object, required: true },
  index: { type: Number, default: 0 },
  large: { type: Boolean, default: false }
})

const router = useRouter()
// 封面缺失时回退到默认苏绣插画，保证卡片布局不塌陷
const cover = computed(() => props.item.coverUrl || '/assets/heritage/suxiu.svg')

function open() {
  // 整张卡片可点击/可回车，跳转到对应档案详情页
  router.push(`/heritage/${props.item.id}`)
}
</script>

<template>
  <article
    v-reveal="index * 80"
    class="heritage-card"
    :class="[`accent-${item.accent || 'cinnabar'}`, { 'is-large': large }]"
    tabindex="0"
    @click="open"
    @keydown.enter="open"
  >
    <div class="heritage-cover">
      <img :src="cover" :alt="`${item.title}视觉封面`" loading="lazy" />
      <span class="category-pill">{{ item.category }}</span>
      <span class="card-glyph">{{ item.glyph }}</span>
    </div>
    <div class="heritage-card-body">
      <div class="card-meta">
        <span>{{ item.region }}</span>
        <span>{{ item.era }}</span>
      </div>
      <h3>{{ item.title }}</h3>
      <p>{{ item.summary }}</p>
      <button class="card-link" type="button" @click.stop="open">
        走进非遗
        <el-icon><ArrowRight /></el-icon>
      </button>
    </div>
  </article>
</template>
