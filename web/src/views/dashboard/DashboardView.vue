<template>
  <div>
    <!-- 欢迎横幅：波点纹理 + 香芋渐变 -->
    <div class="banner mb" v-if="userType">
      <div class="banner-dots"></div>
      <div class="welcome">
        <div>
          <h2>{{ greeting }}，{{ nickname }}</h2>
          <p class="sub">欢迎使用高校勤工助学管理系统{{ roleDesc }}</p>
        </div>
        <span class="role-badge">{{ roleName }}</span>
      </div>
    </div>

    <!-- 概览统计卡片（按角色） -->
    <el-row :gutter="16" class="mb overview-row" v-if="userType === 'ADMIN'">
      <el-col v-for="c in adminCards" :key="c.key" :xs="12" :sm="8" :md="4">
        <div class="stat-card" @click="goto(c)">
          <div class="stat-icon" :class="'q' + c.c"><el-icon :size="20"><component :is="c.icon" /></el-icon></div>
          <div class="stat-num num">{{ fmt(c.value) }}</div>
          <div class="stat-label">{{ c.label }}</div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="mb overview-row" v-else-if="userType === 'EMPLOYER'">
      <el-col v-for="c in employerCards" :key="c.key" :xs="12" :sm="8" :md="4">
        <div class="stat-card" @click="goto(c)">
          <div class="stat-icon" :class="'q' + c.c"><el-icon :size="20"><component :is="c.icon" /></el-icon></div>
          <div class="stat-num num">{{ fmt(c.value) }}</div>
          <div class="stat-label">{{ c.label }}</div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="mb overview-row" v-else>
      <el-col v-for="c in studentCards" :key="c.key" :xs="12" :sm="8" :md="6">
        <div class="stat-card" @click="goto(c)">
          <div class="stat-icon" :class="'q' + c.c"><el-icon :size="20"><component :is="c.icon" /></el-icon></div>
          <div class="stat-num num">{{ fmt(c.value) }}</div>
          <div class="stat-label">{{ c.label }}</div>
        </div>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <!-- 快捷入口 -->
      <el-col :md="12">
        <el-card shadow="never" class="panel mb">
          <template #header><span class="panel-title">快捷入口</span></template>
          <div class="quick">
            <div v-for="q in quickLinks" :key="q.to" class="quick-item" @click="router.push(q.to)">
              <div class="qi-bubble" :class="'q' + q.c"><el-icon :size="18"><component :is="q.icon" /></el-icon></div>
              <span>{{ q.label }}</span>
            </div>
          </div>
        </el-card>
      </el-col>

      <!-- 待办/动态 -->
      <el-col :md="12">
        <el-card shadow="never" class="panel mb">
          <template #header><span class="panel-title">{{ todoTitle }}</span></template>
          <el-table v-loading="todoLoading" :data="todos" size="small" stripe>
            <el-table-column label="内容" min-width="180">
              <template #default="{ row }"><span class="todo-text">{{ row.text }}</span></template>
            </el-table-column>
            <el-table-column label="状态" width="80">
              <template #default="{ row }">
                <el-tag :type="row.tag.type" size="small">{{ row.tag.label }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="" width="60" align="center">
              <template #default="{ row }">
                <el-button v-if="row.to" link type="primary" size="small" @click="router.push(row.to)">去处理</el-button>
              </template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!todos.length" description="暂无待办事项" :image-size="60" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { ref, computed, onMounted } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { getOverview, getEmployerStats } from '@/api/stats'
import { getMyReputation } from '@/api/reputation'
import { getApplications } from '@/api/application'
import { queryWorkhours } from '@/api/workhour'
import { getSalaries } from '@/api/salary'
import { getDepositBalance } from '@/api/deposit'

const router = useRouter()
const userStore = useUserStore()

const userType = computed(() => userStore.userType)
const nickname = computed(() => userStore.nickname || '同学')
const roleName = computed(() => ({ STUDENT: '学生', EMPLOYER: '雇佣单位', ADMIN: '管理员' }[userType.value] || ''))
const roleDesc = computed(() => ({ STUDENT: '，祝你早日找到心仪的勤工助学岗位。', EMPLOYER: '，请及时处理报名与工时确认。', ADMIN: '，请关注待审核事项与纠纷。' }[userType.value] || ''))
const greeting = computed(() => {
  const h = new Date().getHours()
  if (h < 6) return '夜深了'
  if (h < 12) return '早上好'
  if (h < 18) return '下午好'
  return '晚上好'
})

const overview = ref({})
const statsE = ref({})
const reputation = ref({})
const studentCounts = ref({ app: 0, wh: 0, sal: 0 })

const fmt = (v) => {
  if (v === null || v === undefined) return '0'
  if (typeof v === 'number') return v.toLocaleString('zh-CN')
  return String(v)
}

const money = (v) => (v === null || v === undefined ? '0.00' : Number(v).toFixed(2))

// ===== 概览卡片 =====
const adminCards = computed(() => [
  { key: 'jobs', label: '岗位总数', value: overview.value.jobTotal, to: '/admin-jobs', icon: 'Stamp', c: 0 },
  { key: 'emp', label: '生效雇佣', value: overview.value.employmentActive, to: '/admin-jobs', icon: 'Checked', c: 1 },
  { key: 'sal', label: '已发工资', value: overview.value.salaryPaid, to: '/admin-salary', icon: 'Wallet', c: 2 },
  { key: 'dep', label: '保证金总额', value: money(overview.value.depositTotalAmount), to: '/admin-stats', icon: 'Coin', c: 2 },
  { key: 'dispute', label: '待受理纠纷', value: overview.value.disputePending, to: '/admin-dispute', icon: 'Warning', c: 3 },
  { key: 'audit', label: '岗位待审核', value: overview.value.jobPendingReview, to: '/admin-jobs', icon: 'AlarmClock', c: 0 }
])

const employerCards = computed(() => [
  { key: 'job', label: '我的岗位', value: statsE.value.jobTotal, to: '/employer-jobs', icon: 'Postcard', c: 0 },
  { key: 'jobPub', label: '已发布', value: statsE.value.jobPublished, to: '/employer-jobs', icon: 'Promotion', c: 0 },
  { key: 'emp', label: '生效雇佣', value: statsE.value.employmentActive, to: '/employer-applications', icon: 'Checked', c: 1 },
  { key: 'sal', label: '已发工资', value: statsE.value.salaryPaid, to: '/employer-salary', icon: 'Wallet', c: 2 },
  { key: 'dep', label: '保证金余额', value: money(statsE.value.depositBalance), to: '/employer-salary', icon: 'Coin', c: 2 },
  { key: 'dispute', label: '未结纠纷', value: (statsE.value.disputeTotal || 0) - (statsE.value.disputeResolved || 0), to: '/dispute', icon: 'Warning', c: 3 }
])

const studentCards = computed(() => [
  { key: 'app', label: '我的报名', value: studentCounts.value.app, to: '/my-applications', icon: 'Document', c: 0 },
  { key: 'wh', label: '工时记录', value: studentCounts.value.wh, to: '/workhour-query', icon: 'DataAnalysis', c: 1 },
  { key: 'sal', label: '工资单', value: studentCounts.value.sal, to: '/my-salary', icon: 'Wallet', c: 2 },
  { key: 'rep', label: '信誉分', value: Math.round(reputation.value.currentScore || 100), to: '/reputation', icon: 'Star', c: 3 }
])

// ===== 快捷入口 =====
const quickLinks = computed(() => {
  let base
  if (userType.value === 'ADMIN') {
    base = [
      { label: '岗位审核', to: '/admin-jobs', icon: 'Stamp' },
      { label: '单位审核', to: '/admin-employers', icon: 'OfficeBuilding' },
      { label: '工资审核', to: '/admin-salary', icon: 'Wallet' },
      { label: '信誉仲裁', to: '/admin-reputation', icon: 'Star' },
      { label: '纠纷处理', to: '/admin-dispute', icon: 'Warning' },
      { label: '统计看板', to: '/admin-stats', icon: 'TrendCharts' }
    ]
  } else if (userType.value === 'EMPLOYER') {
    base = [
      { label: '岗位管理', to: '/employer-jobs', icon: 'Postcard' },
      { label: '报名审核', to: '/employer-applications', icon: 'Checked' },
      { label: '工时确认', to: '/employer-workhours', icon: 'DataAnalysis' },
      { label: '工资结算', to: '/employer-salary', icon: 'Wallet' },
      { label: '业务统计', to: '/employer-stats', icon: 'TrendCharts' },
      { label: '劳动纠纷', to: '/dispute', icon: 'Warning' }
    ]
  } else {
    base = [
      { label: '岗位浏览', to: '/jobs', icon: 'Search' },
      { label: '我的报名', to: '/my-applications', icon: 'Document' },
      { label: '考勤打卡', to: '/attendance-check', icon: 'AlarmClock' },
      { label: '我的工时', to: '/workhour-query', icon: 'DataAnalysis' },
      { label: '我的工资', to: '/my-salary', icon: 'Wallet' },
      { label: '信誉与评价', to: '/reputation', icon: 'Star' }
    ]
  }
  return base.map((q, i) => ({ ...q, c: i % 4 }))
})

// ===== 待办 =====
const todos = ref([])
const todoLoading = ref(false)
const todoTitle = computed(() => ({ STUDENT: '我的待办', EMPLOYER: '待处理事项', ADMIN: '待审核/待办事项' }[userType.value] || '待办'))

async function buildTodos() {
  todoLoading.value = true
  try {
    const list = []
    if (userType.value === 'ADMIN') {
      if (overview.value.jobPendingReview > 0) list.push({ text: `${overview.value.jobPendingReview} 个岗位待审核`, tag: { label: '待审核', type: 'warning' }, to: '/admin-jobs' })
      if (overview.value.disputePending > 0) list.push({ text: `${overview.value.disputePending} 起纠纷待受理`, tag: { label: '待受理', type: 'danger' }, to: '/admin-dispute' })
      if (overview.value.disputeProcessing > 0) list.push({ text: `${overview.value.disputeProcessing} 起纠纷处理中`, tag: { label: '处理中', type: 'primary' }, to: '/admin-dispute' })
      if (!list.length) list.push({ text: '所有待办均已处理，可查看统计看板', tag: { label: '已完成', type: 'success' }, to: '/admin-stats' })
    } else if (userType.value === 'EMPLOYER') {
      if (statsE.value.depositBalance === 0) list.push({ text: '保证金余额为 0，发布岗位前请充值', tag: { label: '注意', type: 'warning' }, to: '/employer-salary' })
      if (!list.length) list.push({ text: `当前有 ${statsE.value.jobPublished || 0} 个在招岗位`, tag: { label: '正常', type: 'success' }, to: '/employer-jobs' })
    } else {
      if ((reputation.value.currentScore || 100) < 100) list.push({ text: `当前信誉分 ${Math.round(reputation.value.currentScore)}，请留意`, tag: { label: '查看', type: 'warning' }, to: '/reputation' })
      if (!list.length) list.push({ text: '暂无待办，去浏览岗位开启勤工生活吧', tag: { label: '加油', type: 'success' }, to: '/jobs' })
    }
    todos.value = list
  } finally {
    todoLoading.value = false
  }
}

function goto(c) { if (c.to) router.push(c.to) }

onMounted(async () => {
  try {
    if (userType.value === 'ADMIN') {
      const r = await getOverview(); overview.value = r.data || {}
    } else if (userType.value === 'EMPLOYER') {
      const r = await getEmployerStats(); statsE.value = r.data || {}
      try {
  const d = await getDepositBalance()
  const bal = d.data && typeof d.data === 'object' ? Number(d.data.available || 0) : Number(d.data || 0)
  statsE.value.depositBalance = Number.isFinite(bal) ? bal : 0
} catch (e) { /* ignore */ }
    } else {
      await Promise.all([
        getMyReputation().then((r) => { reputation.value = r.data || {} }).catch(() => {}),
        getApplications({ page: 1, size: 1 }).then((r) => { studentCounts.value.app = Number(r.data.total) }).catch(() => {}),
        queryWorkhours({ page: 1, size: 1 }).then((r) => { studentCounts.value.wh = Number(r.data.total) }).catch(() => {}),
        getSalaries({ page: 1, size: 1 }).then((r) => { studentCounts.value.sal = Number(r.data.total) }).catch(() => {})
      ])
    }
  } catch (e) { /* ignore */ }
  await buildTodos()
})
</script>

<style scoped>
.mb { margin-bottom: 16px; }

/* ===== 欢迎横幅：香芋渐变 + 右侧波点晕染 ===== */
.banner {
  position: relative;
  overflow: hidden;
  border-radius: var(--radius-card);
  background: linear-gradient(120deg, #C9B4EA 0%, #AE96DC 55%, #B99FDD 100%);
  color: #fff;
  box-shadow: var(--shadow-md);
  animation: rise 0.45s ease both;
}

.banner-dots {
  position: absolute;
  inset: 0;
  background-image: radial-gradient(rgba(255, 255, 255, 0.30) 2.5px, transparent 2.5px);
  background-size: 22px 22px;
  -webkit-mask-image: linear-gradient(to left, rgba(0, 0, 0, 0.85), transparent 68%);
  mask-image: linear-gradient(to left, rgba(0, 0, 0, 0.85), transparent 68%);
  pointer-events: none;
}

.welcome {
  position: relative;
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 22px 26px;
}

.welcome h2 {
  margin: 0 0 8px;
  font-size: 22px;
  font-weight: 700;
  letter-spacing: 1px;
}

.welcome .sub {
  margin: 0;
  color: rgba(255, 255, 255, 0.88);
  font-size: 14px;
}

.role-badge {
  flex-shrink: 0;
  background: rgba(255, 255, 255, 0.92);
  color: var(--primary-deep);
  font-size: 14px;
  font-weight: 600;
  letter-spacing: 2px;
  padding: 7px 18px;
  border-radius: 999px;
}

/* ===== 统计卡片：气泡图标底 + 数字 + 标签 ===== */
.overview-row :deep(.el-col) {
  animation: rise 0.45s ease both;
}

.overview-row :deep(.el-col:nth-child(1)) { animation-delay: 0.03s; }
.overview-row :deep(.el-col:nth-child(2)) { animation-delay: 0.08s; }
.overview-row :deep(.el-col:nth-child(3)) { animation-delay: 0.13s; }
.overview-row :deep(.el-col:nth-child(4)) { animation-delay: 0.18s; }
.overview-row :deep(.el-col:nth-child(5)) { animation-delay: 0.23s; }
.overview-row :deep(.el-col:nth-child(6)) { animation-delay: 0.28s; }

.stat-card {
  background: #fff;
  border: 1px solid var(--el-border-color-extra-light);
  border-radius: 16px;
  padding: 18px 16px;
  margin-bottom: 8px;
  cursor: pointer;
  display: flex;
  flex-direction: column;
  gap: 10px;
  transition: transform 0.18s ease, box-shadow 0.18s ease;
}

.stat-card:hover {
  transform: translateY(-3px);
  box-shadow: var(--shadow-lg);
}

.stat-icon {
  width: 42px;
  height: 42px;
  border-radius: 40% 60% 55% 45% / 50% 45% 55% 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  transform: rotate(-4deg);
  transition: transform 0.18s ease;
}

.stat-card:hover .stat-icon {
  transform: rotate(2deg) scale(1.06);
}

.stat-num {
  font-size: 26px;
  font-weight: 700;
  color: var(--ink);
  line-height: 1.1;
}

.stat-label {
  font-size: 13px;
  color: var(--ink-2);
}

/* ===== 面板卡片 ===== */
.panel {
  border-radius: var(--radius-card);
}

.panel :deep(.el-card__header) {
  padding: 16px 20px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.panel-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--ink);
  letter-spacing: 1px;
  display: flex;
  align-items: center;
  gap: 8px;
}

.panel-title::before {
  content: '';
  width: 5px;
  height: 16px;
  border-radius: 999px;
  background: linear-gradient(180deg, var(--primary-deep), var(--cream));
}

/* ===== 快捷入口 ===== */
.quick {
  display: flex;
  flex-wrap: wrap;
  gap: 12px;
}

.quick-item {
  flex: 1 1 30%;
  min-width: 130px;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 14px 16px;
  border: 1px solid var(--el-border-color-extra-light);
  border-radius: 14px;
  background: #fff;
  cursor: pointer;
  transition: transform 0.18s ease, border-color 0.18s ease, box-shadow 0.18s ease;
}

.quick-item:hover {
  transform: translateY(-2px);
  border-color: var(--el-color-primary-light-5);
  box-shadow: var(--shadow-md);
}

.quick-item:hover .qi-bubble {
  transform: scale(1.08) rotate(-6deg);
}

.qi-bubble {
  width: 38px;
  height: 38px;
  border-radius: 12px;
  display: flex;
  align-items: center;
  justify-content: center;
  flex-shrink: 0;
  transition: transform 0.18s ease;
}

.quick-item span {
  font-size: 14px;
  font-weight: 500;
  color: var(--ink);
}

/* ===== 四色语义循环 ===== */
.stat-icon.q0, .qi-bubble.q0 { background: var(--primary-soft); color: var(--primary-deep); }
.stat-icon.q1, .qi-bubble.q1 { background: var(--el-color-success-light-9); color: var(--vine); }
.stat-icon.q2, .qi-bubble.q2 { background: var(--el-color-warning-light-9); color: var(--cream-deep); }
.stat-icon.q3, .qi-bubble.q3 { background: var(--el-color-danger-light-9); color: var(--el-color-danger); }

.todo-text { font-size: 14px; }

@keyframes rise {
  from { opacity: 0; transform: translateY(12px); }
  to { opacity: 1; transform: translateY(0); }
}
</style>
