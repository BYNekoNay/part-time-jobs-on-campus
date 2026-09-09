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
import { ElMessage } from 'element-plus'
import { getMessages, getUnreadCount, markAllRead, markMessageRead } from '@/api/notice'

const MSG_TYPES = {
  APPLICATION_REVIEW: { label: '报名审核', type: 'primary' },
  APPLICATION_APPEAL: { label: '报名申诉', type: 'primary' },
  SALARY: { label: '工资', type: 'success' },
  DISPUTE: { label: '纠纷', type: 'warning' },
  SYSTEM: { label: '系统', type: 'info' }
}

const list = ref([])
const total = ref(0)
const unread = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)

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
  if (item.isRead) return
  await markMessageRead(item.id)
  item.isRead = true
  unread.value = Math.max(0, unread.value - 1)
}

async function readAll() {
  await markAllRead()
  ElMessage.success('已全部标记为已读')
  list.value.forEach((i) => (i.isRead = true))
  unread.value = 0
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
