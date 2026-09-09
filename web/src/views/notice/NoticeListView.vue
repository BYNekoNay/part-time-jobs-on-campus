<template>
  <div>
    <el-card shadow="never">
      <template #header>
        <div class="head">
          <span>通知公告</span>
          <el-badge :value="total" :hidden="total === 0" type="primary" class="count-badge">
            <span class="count-text">共 {{ total }} 条</span>
          </el-badge>
        </div>
      </template>

      <div v-loading="loading">
        <el-empty v-if="!loading && list.length === 0" description="暂无公告" />
        <div v-for="item in list" :key="item.id" class="notice-item" @click="viewDetail(item)">
          <div class="notice-head">
            <span class="notice-title">{{ item.title }}</span>
            <el-tag size="small" :type="targetType(item.targetType).type" class="target-tag">
              {{ targetType(item.targetType).label }}
            </el-tag>
          </div>
          <div class="notice-content">{{ item.content }}</div>
          <div class="notice-meta">
            <span>{{ item.publisherName }}</span>
            <span>{{ fmtTime(item.publishTime || item.createTime) }}</span>
          </div>
        </div>
      </div>

      <div class="pager" v-if="total > 0">
        <el-pagination background layout="total, prev, pager, next" :total="total" :current-page="page" :page-size="size" @current-change="onPage" />
      </div>
    </el-card>

    <el-drawer v-model="detailVisible" :title="detail?.title" size="480px">
      <div v-if="detail" class="detail">
        <div class="detail-meta">
          <el-tag size="small" :type="targetType(detail.targetType).type">{{ targetType(detail.targetType).label }}</el-tag>
          <span>{{ detail.publisherName }}</span>
          <span>{{ fmtTime(detail.publishTime || detail.createTime) }}</span>
        </div>
        <div class="detail-content">{{ detail.content }}</div>
      </div>
    </el-drawer>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { getNotices } from '@/api/notice'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const detailVisible = ref(false)
const detail = ref(null)

const fmtTime = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '-')
const targetType = (t) => ({ ALL: { label: '全体', type: 'primary' }, STUDENT: { label: '学生', type: 'success' }, EMPLOYER: { label: '单位', type: 'warning' } }[t] || { label: t, type: 'info' })

async function load() {
  loading.value = true
  try {
    const res = await getNotices({ page: page.value, size: size.value })
    list.value = res.data.records || []
    total.value = Number(res.data.total || 0)
  } finally {
    loading.value = false
  }
}

function onPage(p) {
  page.value = p
  load()
}

function viewDetail(item) {
  detail.value = item
  detailVisible.value = true
}

onMounted(load)
</script>

<style scoped>
.head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.count-badge {
  margin-right: 10px;
}

.count-text {
  font-size: 13px;
  color: var(--ink-2);
}

.notice-item {
  padding: 14px 4px;
  border-bottom: 1px dashed var(--el-border-color-lighter);
  cursor: pointer;
  transition: background 0.18s ease;
}

.notice-item:hover {
  background: var(--el-fill-color-lighter);
}

.notice-head {
  display: flex;
  align-items: center;
  gap: 8px;
}

.notice-title {
  font-size: 15px;
  font-weight: 600;
  color: var(--ink);
  flex: 1;
  overflow: hidden;
  text-overflow: ellipsis;
  white-space: nowrap;
}

.notice-content {
  margin-top: 6px;
  font-size: 13px;
  color: var(--ink-2);
  line-height: 1.7;
  display: -webkit-box;
  -webkit-line-clamp: 2;
  -webkit-box-orient: vertical;
  overflow: hidden;
}

.notice-meta {
  margin-top: 8px;
  display: flex;
  justify-content: space-between;
  font-size: 12px;
  color: var(--el-text-color-placeholder);
}

.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}

.detail-meta {
  display: flex;
  align-items: center;
  gap: 10px;
  font-size: 13px;
  color: var(--ink-2);
  margin-bottom: 14px;
}

.detail-content {
  font-size: 14px;
  color: var(--ink);
  line-height: 1.9;
  white-space: pre-wrap;
}
</style>
