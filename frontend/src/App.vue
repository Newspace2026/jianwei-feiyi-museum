<script setup>
import { computed } from 'vue'
import { useRoute } from 'vue-router'
import SiteHeader from './components/SiteHeader.vue'
import SiteFooter from './components/SiteFooter.vue'
import AiChatWidget from './components/AiChatWidget.vue'
import NoticeBar from './components/NoticeBar.vue'

const route = useRoute()
// 登录/注册页与管理后台走“纯净布局”：不显示站点页头、页脚和 AI 悬浮球
const hideChrome = computed(() => route.meta.hideChrome || route.name === 'admin')
</script>

<template>
  <div class="app-shell">
    <SiteHeader v-if="!hideChrome" />
    <NoticeBar v-if="!hideChrome" />
    <RouterView v-slot="{ Component }">
      <Transition name="page" mode="out-in">
        <component :is="Component" />
      </Transition>
    </RouterView>
    <SiteFooter v-if="!hideChrome" />
    <AiChatWidget v-if="!hideChrome" />
  </div>
</template>
