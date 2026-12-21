<template>
  <view class="page">
    <view class="head-row">
      <text class="page-title">报名审核</text>
    </view>

    <view class="status-tabs">
      <text
        v-for="t in statusTabs"
        :key="t.value"
        class="status-tab"
        :class="{ active: status === t.value }"
        @click="pickStatus(t.value)"
      >{{ t.label }}</text>
    </view>

    <view v-if="loading" class="loading"><text class="loading-text">加载中...</text></view>
    <EmptyState v-else-if="list.length === 0" text="暂无报名记录" />
    <view v-else class="app-list">
      <view v-for="row in list" :key="row.id" class="app-card">
        <view class="app-head">
          <view class="app-job-wrap">
            <text class="app-job">{{ row.jobName }}</text>
            <text class="app-tag" :class="'tag-' + appStatus(row.status)">{{ appStatus(row.status) }}</text>
          </view>
          <text class="app-time">{{ fmtTime(row.createTime) }}</text>
        </view>
        <view class="app-student">
          <view class="app-avatar bubble"><text class="app-avatar-text">{{ (row.studentName || '?').slice(0, 1) }}</text></view>
          <view class="app-student-info">
            <text class="app-student-name">{{ row.studentName }}</text>
            <text class="app-student-id">学号 {{ row.studentId || '-' }}</text>
          </view>
        </view>
        <view class="app-body">
          <view v-if="row.applyReason" class="app-line">
            <text class="app-line-label">申请理由</text>
            <text class="app-line-text">{{ row.applyReason }}</text>
          </view>
          <view v-if="row.personalStrengths" class="app-line">
            <text class="app-line-label">个人优势</text>
            <text class="app-line-text">{{ row.personalStrengths }}</text>
          </view>
          <view v-if="row.freeTime" class="app-line">
            <text class="app-line-label">可工作时间</text>
            <text class="app-line-text">{{ row.freeTime }}</text>
          </view>
          <view v-if="row.rejectReason" class="app-line">
            <text class="app-line-label reject">驳回原因</text>
            <text class="app-line-text reject">{{ row.rejectReason }}</text>
          </view>
        </view>
        <view v-if="row.status === 'PENDING_REVIEW'" class="app-actions">
          <view class="app-btn reject" @click="doReview(row, false)">
            <text class="app-btn-text">拒绝</text>
          </view>
          <view class="app-btn approve" @click="doReview(row, true)">
            <text class="app-btn-text">同意</text>
          </view>
        </view>
      </view>
    </view>
    <view v-if="list.length > 0 && hasMore" class="load-more" @click="loadMore">
      <text class="load-more-text">加载更多</text>
    </view>

    <TabBar current="applications" type="employer" />
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import TabBar from '@/components/TabBar.vue'
import EmptyState from '@/components/EmptyState.vue'
import { getApplications, reviewApplication } from '@/api/application'
import { appStatus, fmtTime } from '@/utils/dict'
import { guardPage } from '@/utils/guard'

const statusTabs = [
  { value: '', label: '全部' },
  { value: 'PENDING_REVIEW', label: '待审核' },
  { value: 'AWAIT_STUDENT_CONFIRM', label: '待学生确认' },
  { value: 'ACTIVE', label: '已录用' },
  { value: 'UNIT_REJECTED', label: '已拒绝' }
]

const status = ref('PENDING_REVIEW')
const list = ref([])
const loading = ref(false)
const page = ref(1)
const size = 10
const hasMore = ref(true)

async function load(reset) {
  if (reset) { page.value = 1; list.value = [] }
  loading.value = true
  try {
    const params = { page: page.value, size }
    if (status.value) params.status = status.value
    const res = await getApplications(params)
    const records = res.data.records || []
    list.value = reset ? records : [...list.value, ...records]
    hasMore.value = records.length >= size && page.value * size < Number(res.data.total)
  } finally {
    loading.value = false
  }
}

function pickStatus(s) {
  if (status.value === s) return
  status.value = s
  load(true)
}

function loadMore() {
  page.value += 1
  load(false)
}

function doReview(row, approved) {
  if (!approved) {
    uni.showModal({
      title: '拒绝报名',
      editable: true,
      placeholderText: '请输入拒绝原因（必填）',
      confirmText: '拒绝',
      confirmColor: '#E2706A',
      success: async (r) => {
        if (!r.confirm) return
        const reason = String(r.content || '').trim()
        if (!reason) {
          uni.showToast({ title: '请填写拒绝原因', icon: 'none' })
          return
        }
        await submitReview(row, approved, reason)
      }
    })
    return
  }
  uni.showModal({
    title: '同意报名',
    content: `确认同意「${row.studentName}」加入「${row.jobName}」吗？`,
    confirmText: '同意',
    success: async (r) => {
      if (!r.confirm) return
      await submitReview(row, true, '')
    }
  })
}

async function submitReview(row, approved, rejectReason) {
  try {
    await reviewApplication(row.id, { approved, rejectReason })
    uni.showToast({ title: approved ? '已同意' : '已拒绝', icon: 'success' })
    load(true)
  } catch (e) { /* toast 已抛 */ }
}

onShow(() => {
  if (!guardPage('/pages/employer/applications')) return
  load(true)
})
</script>

<style lang="scss" scoped>
.page {
  min-height: 100vh;
  padding: 24rpx 24rpx 160rpx;
}

.head-row { margin-bottom: 24rpx; }
.page-title { font-size: 36rpx; font-weight: 700; color: $ink; }

.status-tabs {
  display: flex;
  gap: 12rpx;
  margin-bottom: 24rpx;
  overflow-x: auto;
  white-space: nowrap;
}
.status-tab {
  flex-shrink: 0;
  padding: 12rpx 26rpx;
  font-size: 24rpx;
  color: $info;
  background: $primary-soft-2;
  border-radius: $radius-round;
}
.status-tab.active {
  background: $primary-soft;
  color: $primary-deep;
  font-weight: 600;
}

.app-list { display: flex; flex-direction: column; gap: 20rpx; }
.app-card {
  background: $card-bg;
  border-radius: $radius-card;
  padding: 24rpx 28rpx;
  box-shadow: $shadow-sm;
}
.app-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16rpx;
}
.app-job-wrap { flex: 1; display: flex; align-items: center; gap: 12rpx; flex-wrap: wrap; }
.app-job { font-size: 28rpx; font-weight: 600; color: $ink; }
.app-tag { font-size: 20rpx; padding: 4rpx 12rpx; border-radius: $radius-round; }
.tag-待审核 { background: #FDF3DD; color: $cream-deep; }
.tag-单位已同意, .tag-待确认录用 { background: $primary-soft; color: $primary-deep; }
.tag-已录用 { background: #E8F3EC; color: $vine; }
.tag-已被拒绝 { background: #FBE9E8; color: $danger; }
.tag-已取消 { background: #F1EEF5; color: $info; }
.tag-申诉中 { background: #FBE9E8; color: $danger; }
.app-time { font-size: 22rpx; color: $info; flex-shrink: 0; }

.app-student {
  display: flex;
  align-items: center;
  gap: 16rpx;
  margin-top: 18rpx;
  padding: 16rpx 20rpx;
  background: $primary-soft-2;
  border-radius: $radius-base;
}
.app-avatar {
  width: 64rpx;
  height: 64rpx;
  background: $primary-soft;
  flex-shrink: 0;
}
.app-avatar-text { font-size: 28rpx; font-weight: 600; color: $primary-deep; }
.app-student-info { display: flex; flex-direction: column; gap: 4rpx; }
.app-student-name { font-size: 26rpx; font-weight: 600; color: $ink; }
.app-student-id { font-size: 22rpx; color: $info; }

.app-body { margin-top: 14rpx; display: flex; flex-direction: column; gap: 10rpx; }
.app-line { display: flex; gap: 14rpx; }
.app-line-label { font-size: 24rpx; color: $info; flex-shrink: 0; width: 140rpx; }
.app-line-label.reject { color: $danger; }
.app-line-text { font-size: 24rpx; color: $ink-2; line-height: 1.6; flex: 1; }
.app-line-text.reject { color: $danger; }

.app-actions {
  display: flex;
  gap: 20rpx;
  margin-top: 20rpx;
}
.app-btn {
  flex: 1;
  height: 76rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: $radius-round;
}
.app-btn.reject { background: #FBE9E8; }
.app-btn.reject .app-btn-text { color: $danger; font-size: 26rpx; }
.app-btn.approve { background: linear-gradient(135deg, #C3ADE8 0%, #AE96DC 100%); }
.app-btn.approve .app-btn-text { color: #fff; font-size: 26rpx; }

.loading { padding: 120rpx 0; text-align: center; }
.loading-text { color: $info; font-size: 26rpx; }
.load-more { padding: 24rpx 0; text-align: center; }
.load-more-text { font-size: 24rpx; color: $primary-deep; }
</style>

