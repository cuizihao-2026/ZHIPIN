/**
 * 智能招聘职位推荐系统 - Vue 3 应用入口
 * 技术栈：Vue 3 + Element Plus + Vue Router 4 + TypeScript
 */

// 全局覆盖常见滚动/触摸事件为 passive，消除 Chrome 性能警告（Violation）
// 放在最前面执行，确保在第三方库注册监听器之前生效
;(function patchPassiveEvents() {
  const origAddEventListener = EventTarget.prototype.addEventListener
  EventTarget.prototype.addEventListener = function (
    type: string,
    listener: EventListenerOrEventListenerObject | null,
    options?: boolean | AddEventListenerOptions
  ) {
    let opts = options
    if (!opts && (type === 'wheel' || type === 'mousewheel' || type === 'touchmove' || type === 'touchstart')) {
      opts = { passive: true } as AddEventListenerOptions
    }
    return origAddEventListener.call(this, type, listener, opts)
  }
})()

import { createApp } from 'vue'
import ElementPlus from 'element-plus'
import 'element-plus/dist/index.css'
import zhCn from 'element-plus/es/locale/lang/zh-cn'

import App from './App.vue'
import router from './router'

// 导入全局样式
import './assets/styles.css'

// 创建 Vue 应用实例
const app = createApp(App)

// 注册 Element Plus（中文语言包）
app.use(ElementPlus, {
  locale: zhCn,
  size: 'default',
  zIndex: 3000,
})

// 注册路由
app.use(router)

// 全局错误处理：捕获未处理的 Promise 拒绝
window.addEventListener('unhandledrejection', (event: PromiseRejectionEvent) => {
  console.error('[全局错误捕获]', event.reason)
})

// 挂载应用
app.mount('#app')

console.log('[系统] 智能招聘职位推荐系统已启动')
