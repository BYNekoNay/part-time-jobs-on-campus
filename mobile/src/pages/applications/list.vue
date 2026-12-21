<template>
  <view class="page">
    <view class="tabs">
      <view
        v-for="t in statusTabs"
        :key="t.value"
        class="tab"
        :class="{ active: status === t.value }"
        @click="pickStatus(t.value)"
      >
        {{ t.label }}
      </view>
    </view>

    <view v-if="loading" class="loading">
      <text class="loading-text">加载中...</text>
    </view>

    <view v-else-if="list.length === 0">
      <EmptyState text="暂无报名记录" />
    </view>

    <view v-else class="app-list">
      <view v-for="app in list" :key="app.id" class="app-card">
        <view class="app-head">
          <text class="app-name">{{ app.jobName }}</text>
          <text class="app-status" :class="statusClass(app.status)">{{ appStatus(app.status) }}</text>
        </view>
        <view class="app-unit">
          <uni-icons type="flag" :size="14" color="#8B839B" />
          <text>{{ app.unitName || '-' }}</text>
        </view>
        <view class="app-meta">
          <text class="meta-item"><uni-icons type="location" :size="13" color="#8B839B" />{{ app.workLocation || '-' }}</text>
          <text class="meta-item"><uni-icons type="wallet" :size="13" color="#8B839B" />¥{{ fmt(app.salaryStandard) }}</text>
        </view>
        <view class="app-reason" v-if="app.applyReason">
          <text class="reason-label">申请理由</text>
          <text class="reason-text">{{ app.applyReason }}</text>
        </view>
        <view class="app-reason" v-if="app.rejectReason">
          <text class="reason-label">拒绝原因</text>
          <text class="reason-text danger-text">{{ app.rejectReason }}</text>
        </view>
        <view class="app-reason" v-if="app.status === 'AWAIT_STUDENT_CONFIRM' && app.confirmDeadline">
          <text class="reason-label">确认截止</text>
          <text class="reason-text">{{ fmtTime(app.confirmDeadline) }} 前确认，逾期自动释放名额</text>
        </view>
        <view class="app-foot">
          <text class="app-time">{{ fmtTime(app.createTime) }}</text>
          <view class="app-actions">
            <view
              v-if="app.status === 'PENDING_REVIEW'"
              class="action-btn ghost"
              @click="onCancel(app)"
            >
              <text class="action-text">撤销报名</text>
            </view>
            <template v-if="app.status === 'AWAIT_STUDENT_CONFIRM'">
              <view class="action-btn ghost danger" @click="onConfirm(app, false)">
                <text class="action-text">拒绝录用</text>
              </view>
              <view class="action-btn solid" @click="onConfirm(app, true)">
                <text class="action-text">确认录用</text>
              </view>
            </template>
            <view v-if="app.status === 'UNIT_REJECTED'" class="action-btn ghost" @click="onAppeal(app)">
              <text class="action-text">申诉</text>
            </view>
          </view>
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
import { getApplications, cancelApplication, confirmApplication, submitAppeal } from '@/api/application'
import { appStatus, fmtMoney, fmtTime } from '@/utils/dict'
import { guardPage } from '@/utils/guard'

const statusTabs = [
  { label: '全部', value: '' },
  { label: '待审核', value: 'PENDING_REVIEW' },
  { label: '待确认', value: 'AWAIT_STUDENT_CONFIRM' },
  { label: '已录用', value: 'ACTIVE' },
  { label: '被拒绝', value: 'UNIT_REJECTED' },
  { label: '申诉中', value: 'APPEALING' }
]

const status = ref('')
const list = ref([])
const loading = ref(false)
const page = ref(1)
const total = ref(0)
const hasMore = ref(true)

const fmt = (v) => fmtMoney(v)

const statusClass = (s) => {
  const map = {
    ACTIVE: 'ok',
    PENDING_REVIEW: 'warn',
    AWAIT_STUDENT_CONFIRM: 'warn',
    UNIT_REJECTED: 'bad',
    APPEALING: 'bad'
  }
  return map[s] || 'muted'
}

onShow(() => {
  if (!guardPage('/pages/applications/list')) return
  refresh()
})

async function fetchList() {
  loading.value = true
  try {
    const params = { page: page.value, size: 10 }
    if (status.value) params.status = status.value
    const res = await getApplications(params)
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

function pickStatus(v) {
  if (status.value === v) return
  status.value = v
  refresh()
}

function onCancel(app) {
  uni.showModal({
    title: '撤销报名',
    content: `确定撤销对「${app.jobName}」的报名吗？`,
    success: async (res) => {
      if (!res.confirm) return
      try {
        await cancelApplication(app.id)
        uni.showToast({ title: '已撤销', icon: 'success' })
        refresh()
      } catch (e) {
        /* toast 已抛出 */
      }
    }
  })
}

function onConfirm(app, confirmed) {
  const title = confirmed ? '确认录用' : '拒绝录用'
  const content = confirmed
    ? `确定接受「${app.jobName}」的录用吗？`
    : `确定拒绝「${app.jobName}」的录用吗？`
  uni.showModal({
    title,
    content,
    success: async (res) => {
      if (!res.confirm) return
      try {
        await confirmApplication(app.id, confirmed)
        uni.showToast({ title: confirmed ? '已确认录用' : '已拒绝', icon: 'success' })
        refresh()
      } catch (e) {
        /* toast 已抛出 */
      }
    }
  })
}

function onAppeal(app) {
  uni.showModal({
    title: '报名申诉',
    editable: true,
    placeholderText: '请说明被拒情况或申诉理由（必填）',
    confirmText: '提交申诉',
    success: async (r) => {
      if (!r.confirm) return
      const reason = String(r.content || '').trim()
      if (!reason) {
        uni.showToast({ title: '请填写申诉理由', icon: 'none' })
        return
      }
      try {
        await submitAppeal({ applicationId: app.id, reason })
        uni.showToast({ title: '申诉已提交', icon: 'success' })
        refresh()
      } catch (e) { /* toast 已抛 */ }
    }
  })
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

.tabs {
  display: flex;
  gap: 20rpx;
  overflow-x: auto;
  white-space: nowrap;
  padding: 4rpx 2rpx 16rpx;
}

.tab {
  font-size: 25rpx;
  color: $info;
  padding: 12rpx 26rpx;
  background: #fff;
  border-radius: 999rpx;
  box-shadow: 0 4rpx 14rpx rgba(90, 70, 140, 0.06);
}

.tab.active {
  color: #fff;
  font-weight: 600;
  background: linear-gradient(135deg, #C3ADE8, #AE96DC);
}

.app-list {
  margin-top: 8rpx;
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.app-card {
  background: #fff;
  border-radius: $radius-card;
  padding: 28rpx;
  box-shadow: 0 8rpx 30rpx rgba(90, 70, 140, 0.08);
}

.app-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.app-name {
  flex: 1;
  font-size: 30rpx;
  font-weight: 700;
  color: $ink;
}

.app-status {
  font-size: 21rpx;
  border-radius: 999rpx;
  padding: 6rpx 18rpx;
}

.app-status.ok {
  color: $vine;
  background: rgba(111, 163, 131, 0.12);
}

.app-status.warn {
  color: $warning;
  background: rgba(217, 169, 78, 0.12);
}

.app-status.bad {
  color: $danger;
  background: rgba(226, 112, 106, 0.12);
}

.app-status.muted {
  color: $info;
  background: rgba(139, 131, 155, 0.12);
}

.app-unit {
  margin-top: 12rpx;
  display: flex;
  align-items: center;
  gap: 8rpx;
  font-size: 24rpx;
  color: $ink-2;
}

.app-meta {
  margin-top: 12rpx;
  display: flex;
  gap: 30rpx;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 6rpx;
  font-size: 23rpx;
  color: $info;
}

.app-reason {
  margin-top: 16rpx;
  background: $bg-page;
  border-radius: $radius-base;
  padding: 16rpx 20rpx;
  display: flex;
  flex-direction: column;
  gap: 6rpx;
}

.reason-label {
  font-size: 21rpx;
  color: $info;
}

.reason-text {
  font-size: 24rpx;
  color: $ink-2;
  line-height: 1.6;
}

.app-foot {
  margin-top: 18rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.app-time {
  font-size: 22rpx;
  color: $info;
}

.app-actions {
  display: flex;
  gap: 16rpx;
}

.action-btn {
  border-radius: 999rpx;
  padding: 12rpx 30rpx;
}

.action-btn.ghost {
  border: 1rpx solid rgba(123, 99, 184, 0.35);
}

.action-btn.ghost.danger {
  border-color: rgba(226, 112, 106, 0.4);
}

.action-btn.solid {
  background: linear-gradient(135deg, #C3ADE8, #AE96DC);
  box-shadow: 0 6rpx 18rpx rgba(174, 150, 220, 0.32);
}

.action-text {
  font-size: 24rpx;
}

.action-btn.ghost .action-text {
  color: $primary-deep;
}

.action-btn.ghost.danger .action-text {
  color: $danger;
}

.action-btn.solid .action-text {
  color: #fff;
  font-weight: 600;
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

.danger-text { color: $danger; }
