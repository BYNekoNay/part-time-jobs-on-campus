<template>
  <div>
    <el-card shadow="never">
      <template #header>
        <div class="head">
          <div class="head-left">
            <span>消息中心</span>
            <el-badge v-if="unread > 0" :value="unread" type="danger" class="unread-badge" />
          </div>
          <el-button size="small" :disabled="unread === 0" @click="readAll">全部已读</el-button>
        </div>
      </template>

      <div v-loading="loading">
        <el-empty v-if="!loading && list.length === 0" description="暂无消息" />
        <div v-for="item in list" :key="item.id" class="msg-item" :class="{ unread: !item.isRead }" @click="readOne(item)">
          <div class="msg-dot" v-if="!item.isRead" />
          <div class="msg-body">
            <div class="msg-head">
              <span class="msg-title">{{ item.title }}</span>
              <el-tag size="small" :type="msgType(item.msgType).type">{{ msgType(item.msgType).label }}</el-tag>
            </div>
            <div class="msg-content">{{ item.content }}</div>
            <div class="msg-time">{{ fmtTime(item.createTime) }}</div>
          </div>
        </div>
      </div>

      <div class="pager" v-if="total > 0">
        <el-pagination background layout="total, prev, pager, next" :total="total" :current-page="page" :page-size="size" @current-change="onPage" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { useRouter } from 'vue-router'
import { useUserStore } from '@/stores/user'
import { ElMessage } from 'element-plus'
import { getMessages, getUnreadCount, markAllRead, markMessageRead } from '@/api/notice'

const MSG_TYPES = {
  APPLICATION: { label: '报名', type: 'primary' },
  APPLICATION_REVIEW: { label: '报名审核', type: 'primary' },
  APPLICATION_APPEAL: { label: '报名申诉', type: 'primary' },
  SALARY: { label: '工资', type: 'success' },
  SALARY_APPEAL: { label: '工资申诉', type: 'success' },
  WORKHOUR: { label: '工时', type: 'primary' },
  WORKHOUR_APPEAL: { label: '工时申诉', type: 'primary' },
  ATTENDANCE: { label: '考勤', type: 'primary' },
  LEAVE: { label: '请假', type: 'primary' },
  EMPLOYMENT: { label: '雇佣', type: 'primary' },
  EMPLOYMENT_EXIT: { label: '退出', type: 'warning' },
  EMPLOYER_AUDIT: { label: '单位审核', type: 'warning' },
  JOB: { label: '岗位', type: 'warning' },
  NOTICE: { label: '公告', type: 'info' },
  DISPUTE: { label: '纠纷', type: 'warning' },
  ARBITRATION: { label: '信誉仲裁', type: 'warning' },
  REPUTATION: { label: '信誉', type: 'warning' },
  SYSTEM: { label: '系统', type: 'info' }
}

const list = ref([])
const total = ref(0)
const unread = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const router = useRouter()
const userStore = useUserStore()

function routeOf(msgType) {
  const role = userStore.userType
  if (msgType === 'NOTICE') return role === 'ADMIN' ? '/admin-notices' : '/notices'
  const student = {
    APPLICATION: '/my-applications', APPLICATION_REVIEW: '/my-applications', APPLICATION_APPEAL: '/my-applications',
    SALARY: '/my-salary', SALARY_APPEAL: '/my-salary', DISPUTE: '/dispute', ARBITRATION: '/reputation',
    EMPLOYMENT: '/employments', EMPLOYMENT_EXIT: '/employments', WORKHOUR: '/workhour-query',
    WORKHOUR_APPEAL: '/workhour-query', ATTENDANCE: '/workhour-query', LEAVE: '/leave-apply'
  }
  const employer = {
    APPLICATION: '/employer-applications', APPLICATION_REVIEW: '/employer-applications', APPLICATION_APPEAL: '/employer-applications',
    SALARY: '/employer-salary', SALARY_APPEAL: '/employer-salary', DISPUTE: '/dispute',
    EMPLOYMENT: '/employments', EMPLOYMENT_EXIT: '/employments', WORKHOUR: '/employer-workhours',
    WORKHOUR_APPEAL: '/employer-workhours', ATTENDANCE: '/employer-attendance', LEAVE: '/employer-leaves',
    EMPLOYER_AUDIT: '/employer-profile'
  }
  const admin = {
    APPLICATION_APPEAL: '/admin-application-appeals', WORKHOUR_APPEAL: '/admin-workhour-appeals',
    SALARY: '/admin-salary', SALARY_APPEAL: '/admin-salary', JOB: '/admin-jobs',
    EMPLOYER_AUDIT: '/admin-employers', ARBITRATION: '/admin-reputation', REPUTATION: '/admin-reputation',
    DISPUTE: '/admin-dispute', NOTICE: '/admin-notices'
  }
  const map = role === 'ADMIN' ? admin : role === 'EMPLOYER' ? employer : student
  return map[msgType] || '' 
}

const fmtTime = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '-')
const msgType = (t) => MSG_TYPES[t] || MSG_TYPES.SYSTEM

async function load() {
  loading.value = true
  try {
    const res = await getMessages({ page: page.value, size: size.value })
    list.value = res.data.records || []
    total.value = Number(res.data.total || 0)
    const un = await getUnreadCount()
    unread.value = Number(un.data || 0)
  } finally {
    loading.value = false
  }
}

function onPage(p) {
  page.value = p
  load()
}

async function readOne(item) {
  if (!item.isRead) {
    await markMessageRead(item.id)
    item.isRead = true
    unread.value = Math.max(0, unread.value - 1)
    window.dispatchEvent(new Event('messages-updated'))
  }
  const target = routeOf(item.msgType)
  if (target) router.push(target)
}

async function readAll() {
  await markAllRead()
  ElMessage.success('已全部标记为已读')
  list.value.forEach((i) => (i.isRead = true))
  unread.value = 0
  window.dispatchEvent(new Event('messages-updated'))
}

onMounted(load)
</script>

<style scoped>
.head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.head-left {
  display: flex;
  align-items: center;
  gap: 10px;
}

.unread-badge {
  transform: translateY(-2px);
}

.msg-item {
  display: flex;
  gap: 10px;
  padding: 14px 4px;
  border-bottom: 1px dashed var(--el-border-color-lighter);
  cursor: pointer;
  transition: background 0.18s ease;
}

.msg-item:hover {
  background: var(--el-fill-color-lighter);
}

.msg-item.unread {
  background: var(--el-color-primary-light-9);
}

.msg-dot {
  width: 8px;
  height: 8px;
  border-radius: 50%;
  background: var(--el-color-danger);
  flex-shrink: 0;
  margin-top: 8px;
}

.msg-body {
  flex: 1;
  min-width: 0;
}

.msg-head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.msg-title {
  font-size: 14px;
  font-weight: 600;
  color: var(--ink);
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.msg-content {
  margin-top: 5px;
  font-size: 13px;
  color: var(--ink-2);
  line-height: 1.7;
}

.msg-time {
  margin-top: 6px;
  font-size: 12px;
  color: var(--el-text-color-placeholder);
}

.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
