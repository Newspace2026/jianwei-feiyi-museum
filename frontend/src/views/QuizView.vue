<script setup>
import { computed, onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { api } from '../services/api'
import { authStore } from '../stores/auth'

// 知识闯关：随机抽 6 题，逐题选择，交卷后由服务端判分并返回解析
const loading = ref(true)
const paper = ref([])
const answers = ref({})
const result = ref(null)
const board = ref({ leaderboard: [], myRecords: [], best: 0 })
const submitting = ref(false)

const answeredCount = computed(() => Object.keys(answers.value).length)

async function load() {
  loading.value = true
  try {
    const [questions, boardData] = await Promise.all([api.quizStart(6), api.quizBoard()])
    paper.value = questions
    board.value = boardData
  } finally {
    loading.value = false
  }
}

async function submit() {
  if (!authStore.user) {
    ElMessage.warning('登录后才能交卷计分')
    return
  }
  if (answeredCount.value < paper.value.length) {
    ElMessage.warning(`还有 ${paper.value.length - answeredCount.value} 题没有作答`)
    return
  }
  submitting.value = true
  try {
    const payload = Object.entries(answers.value).map(([id, choice]) => ({ id: Number(id), choice }))
    result.value = await api.quizSubmit(payload)
    board.value = await api.quizBoard()
  } finally {
    submitting.value = false
  }
}

async function restart() {
  answers.value = {}
  result.value = null
  await load()
}

function verdictOf(id) {
  if (!result.value) return ''
  const row = result.value.review.find((item) => item.id === id)
  if (!row) return ''
  return row.correct ? 'is-right' : 'is-wrong'
}

function rightAnswerOf(id) {
  const row = result.value?.review.find((item) => item.id === id)
  return row ? row.answer : ''
}

onMounted(load)
</script>

<template>
  <main class="quiz-page">
    <section class="simple-page-hero">
      <div class="container">
        <div class="eyebrow light"><span></span>QUIZ · 一题一世界</div>
        <h1>知识闯关</h1>
        <p>六道题，考考你对这些手艺、唱腔与节令的了解。交卷后有逐题解析。</p>
      </div>
    </section>

    <section class="container quiz-body">
      <el-skeleton v-if="loading" :rows="8" animated />
      <template v-else>
        <div v-if="result" class="quiz-result">
          <div class="result-score">{{ result.score }}<small>分</small></div>
          <p>答对 {{ result.correct }} / {{ result.total }} 题，历史最好成绩 {{ result.best }} 分。每 10 分可兑换 1 点积分。</p>
          <el-button type="primary" @click="restart">再来一局</el-button>
        </div>

        <div class="quiz-list">
          <article v-for="(question, index) in paper" :key="question.id" class="quiz-item" :class="verdictOf(question.id)">
            <div class="quiz-question">
              <span class="quiz-no">{{ String(index + 1).padStart(2, '0') }}</span>
              <div>
                <strong>{{ question.question }}</strong>
                <small v-if="question.category">{{ question.category }}</small>
              </div>
            </div>
            <el-radio-group v-model="answers[question.id]" :disabled="!!result" class="quiz-options">
              <el-radio v-for="letter in ['A', 'B', 'C', 'D']" :key="letter" :value="letter" class="quiz-option">
                <em>{{ letter }}</em>
                {{ question['option' + letter] }}
              </el-radio>
            </el-radio-group>
            <div v-if="result" class="quiz-explain">
              正确答案：{{ rightAnswerOf(question.id) }}
              <template v-if="question.analysis">｜{{ question.analysis }}</template>
            </div>
          </article>
        </div>

        <div class="quiz-actions">
          <span>已作答 {{ answeredCount }} / {{ paper.length }}</span>
          <el-button v-if="!result" type="primary" :loading="submitting" @click="submit">交卷</el-button>
        </div>

        <div class="quiz-side">
          <h3>积分榜</h3>
          <div v-for="(row, index) in board.leaderboard" :key="row.userName" class="board-row">
            <span class="board-index" :class="{ top: index < 3 }">{{ index + 1 }}</span>
            <span>{{ row.userName }}</span>
            <strong>{{ row.score }} 分</strong>
          </div>
          <el-empty v-if="!board.leaderboard.length" description="还没有人上榜" :image-size="70" />
          <template v-if="board.myRecords?.length">
            <h3 style="margin-top: 26px">我的记录</h3>
            <div v-for="row in board.myRecords.slice(0, 5)" :key="row.id" class="board-row">
              <span>{{ row.createdAt?.slice(0, 10) }}</span>
              <strong>{{ row.score }} 分</strong>
            </div>
          </template>
        </div>
      </template>
    </section>
  </main>
</template>
