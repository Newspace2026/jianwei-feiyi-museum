<script setup>
import { nextTick, onBeforeUnmount, onMounted, ref } from 'vue'
import { Close, Promotion, RefreshRight } from '@element-plus/icons-vue'
import { api } from '../services/api'

const open = ref(false)
const input = ref('')
const sending = ref(false)
const bodyRef = ref(null)
const messages = ref([
  {
    role: 'assistant',
    content:
      '你好，我是「见微」非遗导览员。你可以问我某项非遗的历史与技艺，也可以让我为你推荐一场文化体验。'
  }
])
const suggestions = ref(['推荐一项传统手作', '昆曲有什么特点？', '二十四节气是怎么来的？'])

function show() {
  open.value = true
  nextTick(scrollBottom)
}

async function send(text = input.value) {
  // 先本地插入用户气泡并清空输入，再请求后端；返回的 matchedItems 作为“参考档案”链接展示
  const question = String(text || '').trim()
  if (!question || sending.value) return
  messages.value.push({ role: 'user', content: question })
  input.value = ''
  sending.value = true
  suggestions.value = []
  await nextTick(scrollBottom)
  try {
    const result = await api.chat({ question })
    messages.value.push({
      role: 'assistant',
      content: result.reply,
      sources: result.matchedItems || []
    })
    suggestions.value = result.suggestions || []
  } catch (error) {
    messages.value.push({
      role: 'assistant',
      content: error.message || '暂时无法回答，请稍后再试。',
      error: true
    })
  } finally {
    sending.value = false
    await nextTick(scrollBottom)
  }
}

function reset() {
  messages.value = [
    {
      role: 'assistant',
      content: '新的对话已经开始。想从哪里认识非遗？'
    }
  ]
  suggestions.value = ['推荐馆藏精选', '有哪些表演类非遗？', '想看传统手工艺']
}

function scrollBottom() {
  if (bodyRef.value) bodyRef.value.scrollTop = bodyRef.value.scrollHeight
}

onMounted(() => window.addEventListener('open-ai-chat', show))
// 首页的“向 AI 导览员提问”等按钮通过 open-ai-chat 自定义事件打开这个抽屉
onBeforeUnmount(() => window.removeEventListener('open-ai-chat', show))
</script>

<template>
  <button class="ai-float-button" aria-label="打开 AI 非遗导览" @click="show">
    <span class="ai-orbit"><i></i></span>
    <span>问非遗</span>
  </button>

  <el-drawer
    v-model="open"
    direction="rtl"
    size="440px"
    :with-header="false"
    class="ai-drawer"
    append-to-body
  >
    <div class="ai-panel">
      <header class="ai-panel-head">
        <div class="ai-identity">
          <span class="ai-seal">微</span>
          <div>
            <strong>见微 · 非遗导览员</strong>
            <small><i></i> AI 在线</small>
          </div>
        </div>
        <div class="ai-head-actions">
          <button class="icon-button" title="新对话" @click="reset">
            <el-icon><RefreshRight /></el-icon>
          </button>
          <button class="icon-button" title="关闭" @click="open = false">
            <el-icon><Close /></el-icon>
          </button>
        </div>
      </header>

      <div ref="bodyRef" class="ai-messages">
        <div class="ai-date">今日 · 见微数字馆</div>
        <div
          v-for="(message, index) in messages"
          :key="index"
          class="chat-message"
          :class="[message.role, { 'is-error': message.error }]"
        >
          <span v-if="message.role === 'assistant'" class="message-avatar">微</span>
          <div class="message-bubble">
            {{ message.content }}
            <div v-if="message.sources && message.sources.length" class="chat-sources">
              <span>参考档案</span>
              <RouterLink
                v-for="source in message.sources"
                :key="source.id"
                :to="`/heritage/${source.id}`"
                @click="open = false"
              >{{ source.title }}</RouterLink>
            </div>
          </div>
        </div>
        <div v-if="sending" class="chat-message assistant">
          <span class="message-avatar">微</span>
          <div class="message-bubble typing"><i></i><i></i><i></i></div>
        </div>
        <div v-if="suggestions.length" class="ai-suggestions">
          <button v-for="item in suggestions" :key="item" @click="send(item)">{{ item }}</button>
        </div>
      </div>

      <div class="ai-composer">
        <el-input
          v-model="input"
          type="textarea"
          :autosize="{ minRows: 1, maxRows: 4 }"
          maxlength="1000"
          placeholder="问一项非遗，或说说你想体验什么……"
          resize="none"
          @keydown.enter.exact.prevent="send()"
        />
        <button class="send-button" :disabled="sending || !input.trim()" @click="send()">
          <el-icon><Promotion /></el-icon>
        </button>
        <p>AI 内容仅供参考，重要信息请以官方资料为准</p>
      </div>
    </div>
  </el-drawer>
</template>
