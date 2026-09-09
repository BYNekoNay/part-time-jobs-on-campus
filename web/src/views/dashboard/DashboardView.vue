<template>
  <div>
    <!-- 欢迎横幅 -->
    <el-card shadow="never" class="mb banner" v-if="userType">
      <div class="welcome">
        <div>
          <h2>{{ greeting }}，{{ nickname }}</h2>
          <p class="sub">欢迎使用高校勤工助学管理系统{{ roleDesc }}</p>
        </div>
        <el-tag :type="typeTag" effect="dark" size="large">{{ roleName }}</el-tag>
      </div>
    </el-card>

    <!-- 概览统计卡片（按角色） -->
    <el-row :gutter="16" class="mb" v-if="userType === 'ADMIN'">
      <el-col v-for="c in adminCards" :key="c.key" :xs="12" :sm="8" :md="4">
        <div class="stat-card" @click="goto(c)"><div class="num">{{ fmt(c.value) }}</div><div class="label">{{ c.label }}</div></div>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="mb" v-else-if="userType === 'EMPLOYER'">
      <el-col v-for="c in employerCards" :key="c.key" :xs="12" :sm="8" :md="4">
        <div class="stat-card" @click="goto(c)"><div class="num">{{ fmt(c.value) }}</div><div class="label">{{ c.label }}</div></div>
      </el-col>
    </el-row>

    <el-row :gutter="16" class="mb" v-else>
      <el-col v-for="c in studentCards" :key="c.key" :xs="12" :sm="8" :md="6">
        <div class="stat-card" @click="goto(c)"><div class="num">{{ fmt(c.value) }}</div><div class="label">{{ c.label }}</div></div>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <!-- 快捷入口 -->
      <el-col :md="12">
        <el-card shadow="never" class="mb">
          <template #header>快捷入口</template>
          <div class="quick">
            <div v-for="q in quickLinks" :key="q.to" class="quick-item" @click="router.push(q.to)">
              <el-icon class="qi" :size="20"><component :is="q.icon" /></el-icon>
              <span>{{ q.label }}</span>
            </div>
          </div>
        </el-card>
      </el-col>

      <!-- 待办/动态 -->
      <el-col :md="12">
        <el-card shadow="never" class="mb">
          <template #header>{{ todoTitle }}</template>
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
const typeTag = computed(() => ({ STUDENT: 'success', EMPLOYER: 'warning', ADMIN: 'danger' }[userType.value] || 'info'))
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
  { key: 'jobs', label: '岗位总数', value: overview.value.jobTotal, to: '/admin-jobs' },
  { key: 'emp', label: '生效雇佣', value: overview.value.employmentActive, to: '/admin-jobs' },
  { key: 'sal', label: '已发工资', value: overview.value.salaryPaid, to: '/admin-salary' },
  { key: 'dep', label: '保证金总额', value: money(overview.value.depositTotalAmount), to: '/admin-stats' },
  { key: 'dispute', label: '待受理纠纷', value: overview.value.disputePending, to: '/admin-dispute' },
  { key: 'audit', label: '岗位待审核', value: overview.value.jobPendingReview, to: '/admin-jobs' }
])

const employerCards = computed(() => [
  { key: 'job', label: '我的岗位', value: statsE.value.jobTotal, to: '/employer-jobs' },
  { key: 'jobPub', label: '已发布', value: statsE.value.jobPublished, to: '/employer-jobs' },
  { key: 'emp', label: '生效雇佣', value: statsE.value.employmentActive, to: '/employer-applications' },
  { key: 'sal', label: '已发工资', value: statsE.value.salaryPaid, to: '/employer-salary' },
  { key: 'dep', label: '保证金余额', value: money(statsE.value.depositBalance), to: '/employer-salary' },
  { key: 'dispute', label: '未结纠纷', value: (statsE.value.disputeTotal || 0) - (statsE.value.disputeResolved || 0), to: '/dispute' }
])

const studentCards = computed(() => [
  { key: 'app', label: '我的报名', value: studentCounts.value.app, to: '/my-applications' },
  { key: 'wh', label: '工时记录', value: studentCounts.value.wh, to: '/workhour-query' },
  { key: 'sal', label: '工资单', value: studentCounts.value.sal, to: '/my-salary' },
  { key: 'rep', label: '信誉分', value: Math.round(reputation.value.currentScore || 100), to: '/reputation' }
])

// ===== 快捷入口 =====
const quickLinks = computed(() => {
  if (userType.value === 'ADMIN') {
    return [
      { label: '岗位审核', to: '/admin-jobs', icon: 'Stamp' },
      { label: '单位审核', to: '/admin-employers', icon: 'OfficeBuilding' },
      { label: '工资审核', to: '/admin-salary', icon: 'Wallet' },
      { label: '信誉仲裁', to: '/admin-reputation', icon: 'Star' },
      { label: '纠纷处理', to: '/admin-dispute', icon: 'Warning' },
      { label: '统计看板', to: '/admin-stats', icon: 'TrendCharts' }
    ]
  }
  if (userType.value === 'EMPLOYER') {
    return [
      { label: '岗位管理', to: '/employer-jobs', icon: 'Postcard' },
      { label: '报名审核', to: '/employer-applications', icon: 'Checked' },
      { label: '工时确认', to: '/employer-workhours', icon: 'DataAnalysis' },
      { label: '工资结算', to: '/employer-salary', icon: 'Wallet' },
      { label: '业务统计', to: '/employer-stats', icon: 'TrendCharts' },
      { label: '劳动纠纷', to: '/dispute', icon: 'Warning' }
    ]
  }
  return [
    { label: '岗位浏览', to: '/jobs', icon: 'Search' },
    { label: '我的报名', to: '/my-applications', icon: 'Document' },
    { label: '考勤打卡', to: '/attendance-check', icon: 'AlarmClock' },
    { label: '我的工时', to: '/workhour-query', icon: 'DataAnalysis' },
    { label: '我的工资', to: '/my-salary', icon: 'Wallet' },
    { label: '信誉与评价', to: '/reputation', icon: 'Star' }
  ]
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
      if ((reputation.value.currentScore || 100) < 100) list.push({ text: `当前信誉分 ${Math.round(reputation.value.currentScore)}，请留意', tag: { label: '查看', type: 'warning' }, to: '/reputation` })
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
      try { const d = await getDepositBalance(); statsE.value.depositBalance = d.data } catch (e) { /* ignore */ }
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
.banner { background: linear-gradient(135deg, #1d2b3a 0%, #2b4a6f 100%); border: none; color: #fff; }
.banner :deep(.el-card__body) { padding: 20px 24px; }
.welcome { display: flex; justify-content: space-between; align-items: center; }
.welcome h2 { margin: 0 0 6px; font-size: 22px; color: #fff; }
.welcome .sub { margin: 0; color: rgba(255, 255, 255, 0.85); font-size: 14px; }
.stat-card { background: #fff; border: 1px solid #ebeef5; border-radius: 10px; padding: 16px 12px; text-align: center; cursor: pointer; transition: all .2s; margin-bottom: 8px; }
.stat-card:hover { transform: translateY(-3px); box-shadow: 0 6px 16px rgba(31,45,61,.12); border-color: #409eff; }
.stat-card .num { font-size: 24px; font-weight: 700; color: #303133; }
.stat-card .label { font-size: 13px; color: #909399; margin-top: 6px; }
.quick { display: flex; flex-wrap: wrap; gap: 12px; }
.quick-item { flex: 1 1 30%; min-width: 120px; display: flex; align-items: center; gap: 10px; padding: 14px; border: 1px solid #ebeef5; border-radius: 8px; cursor: pointer; transition: all .2s; }
.quick-item:hover { border-color: #409eff; background: #f0f7ff; color: #409eff; }
.qi { color: #409eff; }
.todo-text { font-size: 14px; }
</style>