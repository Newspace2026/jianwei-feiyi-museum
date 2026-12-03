<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { api } from '../services/api'
import { authStore } from '../stores/auth'

// 文化探索：四个视图共用一页 —— 非遗地图 / 历史时间轴 / 专题合集 / 心愿墙
const active = ref('map')
const loading = ref(true)
const mapData = ref({ regions: [], provinces: {}, categories: [] })
const timeline = ref([])
const topics = ref([])
const wishes = ref([])

const wishDialog = ref(false)
const wishForm = ref({ title: '', region: '', reason: '' })

const maxProvince = computed(() => {
  const values = Object.values(mapData.value.provinces || {})
  return values.length ? Math.max(...values) : 1
})

function widthOf(count) {
  return Math.max(8, Math.round((count / maxProvince.value) * 100)) + '%'
}

async function loadAll() {
  loading.value = true
  try {
    const [map, line, topicList, wishList] = await Promise.all([
      api.heritageMap(),
      api.timeline(),
      api.topics(),
      api.wishes()
    ])
    mapData.value = map
    timeline.value = line
    topics.value = topicList
    wishes.value = wishList
  } finally {
    loading.value = false
  }
}

async function support(wish) {
  if (!authStore.user) {
    ElMessage.warning('登录后才能附议')
    return
  }
  try {
    const data = await api.supportWish(wish.id)
    wish.supportCount = data.supportCount
    ElMessage.success('已附议，这条心愿更有机会被收录')
  } catch (error) {
    // http 层已经弹过提示，这里不再重复
  }
}

async function submitWish() {
  if (!wishForm.value.title.trim()) {
    ElMessage.warning('请填写想看的非遗项目名称')
    return
  }
  await api.createWish(wishForm.value)
  ElMessage.success('许愿已提交，审核通过后会出现在心愿墙')
  wishDialog.value = false
  wishForm.value = { title: '', region: '', reason: '' }
  wishes.value = await api.wishes()
}

onMounted(loadAll)
</script>

<template>
  <main class="explore-page">
    <section class="simple-page-hero">
      <div class="container">
        <div class="eyebrow light"><span></span>EXPLORE · 山河 · 年代 · 策展</div>
        <h1>文化探索</h1>
        <p>把散落的非遗放回地理、年代与主题里，看见它们彼此之间的关系。</p>
      </div>
    </section>

    <section class="container explore-body">
      <el-tabs v-model="active" class="explore-tabs">
        <el-tab-pane label="非遗地图" name="map">
          <el-skeleton v-if="loading" :rows="6" animated />
          <div v-else class="map-grid">
            <div class="map-panel">
              <h3>按省份分布</h3>
              <div v-for="(count, province) in mapData.provinces" :key="province" class="map-row">
                <span class="map-name">{{ province }}</span>
                <div class="map-bar"><i :style="{ width: widthOf(count) }"></i></div>
                <span class="map-count">{{ count }} 项</span>
              </div>
            </div>
            <div class="map-panel">
              <h3>具体产地</h3>
              <div v-for="item in mapData.regions" :key="item.region" class="map-region">
                <strong>{{ item.region }}</strong>
                <small>{{ item.count }} 项 · 累计 {{ item.views }} 次浏览</small>
              </div>
              <h3 style="margin-top: 28px">类别构成</h3>
              <div v-for="item in mapData.categories" :key="item.category" class="map-row">
                <span class="map-name">{{ item.category }}</span>
                <div class="map-bar"><i :style="{ width: widthOf(item.count) }"></i></div>
                <span class="map-count">{{ item.count }}</span>
              </div>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="历史时间轴" name="timeline">
          <el-skeleton v-if="loading" :rows="6" animated />
          <div v-else class="timeline">
            <div v-for="(node, index) in timeline" :key="node.id + '-' + index" class="timeline-item">
              <div class="timeline-mark">
                <span>{{ node.dynasty }}</span>
                <small>{{ node.yearLabel }}</small>
              </div>
              <RouterLink :to="`/heritage/${node.id}`" class="timeline-card">
                <img :src="node.coverUrl" :alt="node.title" />
                <div>
                  <strong>{{ node.title }}</strong>
                  <small>{{ node.category }} · {{ node.region }}</small>
                  <p>{{ node.note || node.summary }}</p>
                </div>
              </RouterLink>
            </div>
          </div>
        </el-tab-pane>

        <el-tab-pane label="专题合集" name="topics">
          <el-skeleton v-if="loading" :rows="6" animated />
          <div v-else class="topic-list">
            <article v-for="topic in topics" :key="topic.id" class="topic-block">
              <img :src="topic.coverUrl" :alt="topic.title" />
              <div class="topic-copy">
                <h3>{{ topic.title }}</h3>
                <p>{{ topic.subtitle }}</p>
                <div class="topic-items">
                  <RouterLink v-for="item in topic.items" :key="item.id" :to="`/heritage/${item.id}`" class="topic-chip">
                    {{ item.title }}
                  </RouterLink>
                </div>
                <small>共 {{ topic.count }} 项馆藏</small>
              </div>
            </article>
            <el-empty v-if="!topics.length" description="策展人还在筹备专题" />
          </div>
        </el-tab-pane>

        <el-tab-pane label="心愿墙" name="wishes">
          <div class="wish-head">
            <p>想看而馆里还没有的非遗？写下来，附议的人越多越容易被收录。</p>
            <el-button type="primary" @click="authStore.user ? (wishDialog = true) : ElMessage.warning('登录后才能许愿')">
              我要许愿
            </el-button>
          </div>
          <el-skeleton v-if="loading" :rows="5" animated />
          <div v-else class="wish-grid">
            <article v-for="wish in wishes" :key="wish.id" class="wish-card">
              <div class="wish-top">
                <strong>{{ wish.title }}</strong>
                <span v-if="wish.region">{{ wish.region }}</span>
              </div>
              <p>{{ wish.reason || '希望能在这里看到它。' }}</p>
              <div class="wish-foot">
                <small>来自 {{ wish.userName }}</small>
                <el-button size="small" round @click="support(wish)">
                  附议 {{ wish.supportCount }}
                </el-button>
              </div>
            </article>
            <el-empty v-if="!wishes.length" description="还没有人许愿，来做第一个" />
          </div>
        </el-tab-pane>
      </el-tabs>
    </section>

    <el-dialog v-model="wishDialog" title="写下你的心愿" width="480px">
      <el-form label-position="top">
        <el-form-item label="项目名称">
          <el-input v-model="wishForm.title" maxlength="80" placeholder="例如：南京云锦" />
        </el-form-item>
        <el-form-item label="所属地区（可选）">
          <el-input v-model="wishForm.region" maxlength="40" placeholder="例如：江苏 · 南京" />
        </el-form-item>
        <el-form-item label="想看它的理由（可选）">
          <el-input v-model="wishForm.reason" type="textarea" :rows="3" maxlength="300" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="wishDialog = false">再想想</el-button>
        <el-button type="primary" @click="submitWish">提交心愿</el-button>
      </template>
    </el-dialog>
  </main>
</template>
