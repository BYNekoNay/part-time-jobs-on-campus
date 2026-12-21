<template>
  <view class="page">
    <view v-if="loading" class="loading">
      <text class="loading-text">加载中...</text>
    </view>

    <view v-else-if="list.length === 0">
      <EmptyState text="暂无雇佣记录" />
    </view>

    <view v-else class="emp-list">
      <view v-for="emp in list" :key="emp.id" class="emp-card">
        <view class="emp-head">
          <text class="emp-name">{{ emp.jobName }}</text>
          <text class="emp-status" :class="statusClass(emp.status)">{{ empStatus(emp.status) }}</text>
        </view>
        <view class="emp-unit">
          <uni-icons type="flag" :size="14" color="#8B839B" />
          <text>{{ emp.unitName || '-' }}</text>
        </view>
        <view class="emp-meta">
          <view class="meta-item">
            <text class="meta-label">薪资标准</text>
            <text class="meta-value salary">¥{{ fmt(emp.salaryStandard) }}/{{ settleLabel(emp.settlementType) }}</text>
          </view>
          <view class="meta-item">
            <text class="meta-label">保障金</text>
            <text class="meta-value">{{ depositLabel(emp.depositStatus) }}</text>
          </view>
        </view>
        <view class="emp-time">
          <text class="time-label">任职时间</text>
          <text class="time-value">{{ fmtTime(emp.startTime) }} ~ {{ fmtTime(emp.endTime) }}</text>
        </view>
      </view>
    </view>

    <view v-if="list.length > 0 && hasMore" class="load-more" @click="loadMore">
      <text class="load-more-text">加载更多</text>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow, onReachBottom } from '@dcloudio/uni-app'
import EmptyState from '@/components/EmptyState.vue'
import { getEmployments } from '@/api/employment'
import { empStatus, settleLabel, fmtMoney, fmtTime } from '@/utils/dict'
import { guardPage } from '@/utils/guard'

const list = ref([])
const loading = ref(false)
const page = ref(1)
const total = ref(0)
const hasMore = ref(true)

const fmt = (v) => fmtMoney(v)

const depositLabel = (s) => {
  const map = { PAID: '已缴纳', REFUNDED: '已退还', UNPAID: '未缴纳' }
  return map[s] || s || '-'
}

const statusClass = (s) => {
  const map = { ACTIVE: 'ok', COMPLETED: 'muted', EXITED: 'muted' }
  return map[s] || 'warn'
}

onShow(() => {
  if (!guardPage('/pages/employments/list')) return
  refresh()
})

async function fetchList() {
  loading.value = true
  try {
    const res = await getEmployments({ page: page.value, size: 10 })
    const data = res.data || {}
    const records = data.records || []
    list.value = page.value === 1 ? records : list.value.concat(records)
    total.value = data.total || 0
    hasMore.value = list.value.length < total.value
  } catch (e) {
    list.value = []
    hasMore.value = false
  } finally {
    loading.value = false
  }
}

function refresh() {
  page.value = 1
  fetchList()
}

function loadMore() {
  if (!hasMore.value || loading.value) return
  page.value += 1
  fetchList()
}

onReachBottom(() => {
  loadMore()
})
</script>

<style lang="scss" scoped>
.page {
  min-height: 100vh;
  padding: 20rpx 24rpx 60rpx;
  background: $bg-page;
}

.emp-list {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.emp-card {
  background: #fff;
  border-radius: $radius-card;
  padding: 28rpx;
  box-shadow: 0 8rpx 30rpx rgba(90, 70, 140, 0.08);
}

.emp-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.emp-name {
  flex: 1;
  font-size: 30rpx;
  font-weight: 700;
  color: $ink;
}

.emp-status {
  font-size: 21rpx;
  border-radius: 999rpx;
  padding: 6rpx 18rpx;
}

.emp-status.ok {
  color: $vine;
  background: rgba(111, 163, 131, 0.12);
}

.emp-status.warn {
  color: $warning;
  background: rgba(217, 169, 78, 0.12);
}

.emp-status.muted {
  color: $info;
  background: rgba(139, 131, 155, 0.12);
}

.emp-unit {
  margin-top: 12rpx;
  display: flex;
  align-items: center;
  gap: 8rpx;
  font-size: 24rpx;
  color: $ink-2;
}

.emp-meta {
  margin-top: 18rpx;
  display: flex;
  gap: 40rpx;
  padding-top: 18rpx;
  border-top: 1rpx dashed rgba(123, 99, 184, 0.16);
}

.meta-item {
  display: flex;
  flex-direction: column;
  gap: 6rpx;
}

.meta-label {
  font-size: 21rpx;
  color: $info;
}

.meta-value {
  font-size: 25rpx;
  font-weight: 600;
  color: $ink;
}

.meta-value.salary {
  color: $cream-deep;
  font-weight: 800;
}

.emp-time {
  margin-top: 18rpx;
  display: flex;
  flex-direction: column;
  gap: 6rpx;
}

.time-label {
  font-size: 21rpx;
  color: $info;
}

.time-value {
  font-size: 24rpx;
  color: $ink-2;
}

.loading {
  padding: 120rpx 0;
  text-align: center;
}

.loading-text {
  color: $info;
  font-size: 26rpx;
}

.load-more {
  padding: 30rpx 0;
  text-align: center;
}

.load-more-text {
  color: $primary-deep;
  font-size: 25rpx;
}
</style>
