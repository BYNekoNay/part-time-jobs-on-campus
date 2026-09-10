import { createSSRApp } from 'vue'
import App from './App.vue'
import { guardPage } from './utils/guard'

// uni-app 编译器对部分页面 chunk 的 import 会偶发丢弃，导致页面内裸引用 guardPage；
// 提前挂到全局兜底，保证两种情况下守卫都可用
globalThis.guardPage = guardPage

export function createApp() {
  const app = createSSRApp(App)
  return { app }
}
