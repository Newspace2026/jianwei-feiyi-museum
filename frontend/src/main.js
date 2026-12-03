import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'
import App from './App.vue'
import router from './router'
import './styles/main.css'

const app = createApp(App)

// 自定义指令 v-reveal：元素进入视口时加上 is-visible，配合 CSS 实现滚动淡入；绑定的数字表示延迟毫秒
app.directive('reveal', {
  mounted(element, binding) {
    element.classList.add('reveal-item')
    if (binding.value) element.style.setProperty('--reveal-delay', `${binding.value}ms`)
    if (!('IntersectionObserver' in window)) {
      element.classList.add('is-visible')
      return
    }
    // 不支持 IntersectionObserver 时直接显示；支持时只观察一次，出现即停止监听
    const observer = new IntersectionObserver(
      ([entry]) => {
        if (entry.isIntersecting) {
          element.classList.add('is-visible')
          observer.disconnect()
        }
      },
      { threshold: 0.12 }
    )
    observer.observe(element)
  }
})

app.use(router)
app.use(ElementPlus, { locale: zhCn })
app.mount('#app')
