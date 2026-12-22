import { createApp } from 'vue'
import { createPinia } from 'pinia'
import ElementPlus from 'element-plus'
import zhCn from 'element-plus/es/locale/lang/zh-cn'
import 'element-plus/dist/index.css'
import './styles/theme.css'
import {
  AlarmClock,
  Bell,
  Briefcase,
  Checked,
  Clock,
  Coin,
  DataAnalysis,
  Document,
  Location,
  Lock,
  Message,
  Odometer,
  OfficeBuilding,
  Plus,
  Postcard,
  Promotion,
  Refresh,
  School,
  Search,
  Stamp,
  Star,
  StarFilled,
  Tickets,
  TrendCharts,
  User,
  Wallet,
  Warning
} from '@element-plus/icons-vue'

import App from './App.vue'
import router from './router'

const app = createApp(App)

// 按需注册业务使用的图标，避免全量注册导致首屏主包偏大
const icons = {
  AlarmClock,
  Bell,
  Briefcase,
  Checked,
  Clock,
  Coin,
  DataAnalysis,
  Document,
  Location,
  Lock,
  Message,
  Odometer,
  OfficeBuilding,
  Plus,
  Postcard,
  Promotion,
  Refresh,
  School,
  Search,
  Stamp,
  Star,
  StarFilled,
  Tickets,
  TrendCharts,
  User,
  Wallet,
  Warning
}
for (const [key, component] of Object.entries(icons)) {
  app.component(key, component)
}

app.use(createPinia())
app.use(router)
app.use(ElementPlus, { locale: zhCn })
app.mount('#app')