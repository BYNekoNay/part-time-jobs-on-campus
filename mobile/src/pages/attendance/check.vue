<template>
  <view class="page">
    <view class="seg">
      <text class="seg-item" :class="{ active: tab === 'today' }" @click="tab = 'today'">今日打卡</text>
      <text class="seg-item" :class="{ active: tab === 'history' }" @click="tab = 'history'">考勤记录</text>
    </view>

    <!-- 今日打卡 -->
    <block v-if="tab === 'today'">
      <view v-if="loading" class="loading"><text class="loading-text">加载中...</text></view>
      <EmptyState v-else-if="todayList.length === 0" text="暂无生效中的雇佣岗位" />
      <view v-else class="clk-list">
        <view v-for="item in todayList" :key="item.employmentId" class="clk-card">
          <view class="clk-head">
            <text class="clk-job">{{ item.jobName }}</text>
            <text class="clk-tag" :class="stateClass(item)">
              {{ item.checkOutTime ? '已完成' : item.attendanceId ? '已签到' : '未签到' }}
            </text>
          </view>
          <view class="clk-unit">{{ item.unitName }} · ¥{{ fmt(item.salaryStandard) }}/{{ settleLabel(item.settlementType) }}</view>
          <view class="clk-times">
            <view class="clk-t">
              <text class="clk-t-label">签到</text>
              <text class="clk-t-val">{{ item.checkInTime ? fmtTime(item.checkInTime) : '-' }}</text>
            </view>
            <view class="clk-t">
              <text class="clk-t-label">签退</text>
              <text class="clk-t-val">{{ item.checkOutTime ? fmtTime(item.checkOutTime) : '-' }}</text>
            </view>
          </view>
          <view class="clk-actions">
            <view v-if="!item.attendanceId" class="btn-grad clk-btn" @click="doCheckIn(item)">
              <text class="clk-btn-text">签 到</text>
            </view>
            <view v-else-if="!item.checkOutTime" class="clk-btn clk-btn-out" @click="doCheckOut(item)">
              <text class="clk-btn-text">签 退</text>
            </view>
            <view v-else class="clk-btn clk-btn-done" @click="goWorkhour">
              <text class="clk-btn-text">查看工时</text>
            </view>
          </view>
        </view>
      </view>

      <view class="quick-row">
        <view class="quick-item" @click="goLeave">
          <uni-icons type="paperplane" :size="22" color="#7B63B8" />
          <text class="quick-text">请假申请</text>
        </view>
        <view class="quick-item" @click="goWorkhour">
          <uni-icons type="calendar" :size="22" color="#7B63B8" />
          <text class="quick-text">我的工时</text>
        </view>
      </view>
    </block>

    <!-- 考勤记录 -->
    <block v-else>
      <view v-if="loadingHist" class="loading"><text class="loading-text">加载中...</text></view>
      <EmptyState v-else-if="histList.length === 0" text="暂无考勤记录" />
      <view v-else class="hist-list">
        <view v-for="row in histList" :key="row.id" class="hist-card">
          <view class="hist-head">
            <text class="hist-date">{{ row.workDate }}</text>
            <text class="hist-tag" :class="'tag-' + attStatus(row.status)">{{ attStatus(row.status) }}</text>
          </view>
          <view class="hist-job">{{ row.jobName }} · {{ row.unitName }}</view>
          <view class="hist-meta">
            <text class="hist-meta-item">签到 {{ row.checkInTime ? fmtTime(row.checkInTime) : '-' }}</text>
            <text class="hist-meta-item">签退 {{ row.checkOutTime ? fmtTime(row.checkOutTime) : '-' }}</text>
            <text class="hist-meta-item">工时 {{ fmtHours(row.workHours) }}h</text>
          </view>
          <text v-if="row.unitRemark" class="hist-remark">单位说明：{{ row.unitRemark }}</text>
        </view>
      </view>
      <view v-if="histList.length > 0 && hasMore" class="load-more" @click="loadMoreHist">
        <text class="load-more-text">加载更多</text>
      </view>
      <view v-if="histList.length > 0 && !hasMore" class="load-more">
        <text class="load-more-text muted">没有更多了</text>
      </view>
    </block>

    <TabBar current="attendance" />
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import TabBar from '@/components/TabBar.vue'
import EmptyState from '@/components/EmptyState.vue'
import { getTodayAttendance, checkIn, checkOut, getAttendances } from '@/api/attendance'
import { fmtMoney, fmtTime, attStatus, settleLabel } from '@/utils/dict'
import { guardPage } from '@/utils/guard'

const tab = ref('today')
const loading = ref(false)
const loadingHist = ref(false)
const todayList = ref([])
const histList = ref([])
const page = ref(1)
const size = 10
const hasMore = ref(true)

const fmt = fmtMoney
const fmtHours = (v) => (v == null ? '0.00' : Number(v).toFixed(2))

function stateClass(item) {
  if (item.checkOutTime) return 'tag-done'
  if (item.attendanceId) return 'tag-ongoing'
  return 'tag-todo'
}

async function loadToday() {
  loading.value = true
  try {
    const res = await getTodayAttendance()
    todayList.value = res.data || []
  } finally {
    loading.value = false
  }
}

async function loadHist(reset) {
  if (reset) { page.value = 1; histList.value = [] }
  loadingHist.value = true
  try {
    const res = await getAttendances({ page: page.value, size })
    const records = res.data.records || []
    histList.value = reset ? records : [...histList.value, ...records]
    hasMore.value = records.length >= size && page.value * size < Number(res.data.total)
  } finally {
    loadingHist.value = false
  }
}

function loadMoreHist() {
  page.value += 1
  loadHist(false)
}

async function doCheckIn(item) {
  try {
    await checkIn({ employmentId: item.employmentId })
    uni.showToast({ title: '签到成功', icon: 'success' })
    loadToday()
  } catch (e) { /* toast 已抛 */ }
}

async function doCheckOut(item) {
  try {
    await checkOut({ attendanceId: item.attendanceId })
    uni.showToast({ title: '签退成功', icon: 'success' })
    loadToday()
  } catch (e) { /* toast 已抛 */ }
}

function goLeave() {
  uni.navigateTo({ url: '/pages/leave/list' })
}

function goWorkhour() {
  uni.navigateTo({ url: '/pages/workhours/query' })
}

onShow(() => {
  if (!guardPage('/pages/attendance/check')) return
  loadToday()
  if (tab.value === 'history') loadHist(true)
})
</script>

<style lang="scss" scoped>
.page {
  min-height: 100vh;
  padding: 24rpx 24rpx 160rpx;
}

.seg {
  display: flex;
  gap: 16rpx;
  margin-bottom: 24rpx;
}
.seg-item {
  flex: 1;
  text-align: center;
  padding: 16rpx 0;
  font-size: 26rpx;
  color: $info;
  background: $primary-soft-2;
  border-radius: $radius-round;
}
.seg-item.active {
  color: $primary-deep;
  font-weight: 600;
  background: $primary-soft;
}

.clk-list { display: flex; flex-direction: column; gap: 20rpx; }
.clk-card {
  background: $card-bg;
  border-radius: $radius-card;
  padding: 28rpx;
  box-shadow: $shadow-sm;
}
.clk-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.clk-job { font-size: 30rpx; font-weight: 600; color: $ink; }
.clk-tag {
  font-size: 22rpx;
  padding: 6rpx 16rpx;
  border-radius: $radius-round;
}
.tag-todo { background: $primary-soft; color: $primary-deep; }
.tag-ongoing { background: #FDF3DD; color: $cream-deep; }
.tag-done { background: #E8F3EC; color: $vine; }
.clk-unit { margin-top: 8rpx; font-size: 24rpx; color: $info; }
.clk-times {
  display: flex;
  gap: 24rpx;
  margin-top: 20rpx;
  padding: 18rpx 24rpx;
  background: $primary-soft-2;
  border-radius: $radius-base;
}
.clk-t { flex: 1; }
.clk-t-label { font-size: 22rpx; color: $info; }
.clk-t-val { display: block; margin-top: 4rpx; font-size: 26rpx; color: $ink; font-variant-numeric: tabular-nums; }
.clk-actions { margin-top: 20rpx; }
.clk-btn {
  height: 76rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: $radius-round;
}
.clk-btn-out { background: #FDF3DD; }
.clk-btn-out .clk-btn-text { color: $cream-deep; font-weight: 600; }
.clk-btn-done { background: $primary-soft-2; }
.clk-btn-done .clk-btn-text { color: $info; }
.clk-btn-text { font-size: 28rpx; color: #fff; letter-spacing: 4rpx; }

.quick-row {
  display: flex;
  gap: 20rpx;
  margin-top: 24rpx;
}
.quick-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8rpx;
  padding: 28rpx 0;
  background: $card-bg;
  border-radius: $radius-card;
  box-shadow: $shadow-sm;
}
.quick-text { font-size: 24rpx; color: $ink-2; }

.hist-list { display: flex; flex-direction: column; gap: 20rpx; }
.hist-card {
  background: $card-bg;
  border-radius: $radius-card;
  padding: 24rpx 28rpx;
  box-shadow: $shadow-sm;
}
.hist-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.hist-date { font-size: 28rpx; font-weight: 600; color: $ink; }
.hist-tag { font-size: 22rpx; padding: 4rpx 14rpx; border-radius: $radius-round; }
.hist-job { margin-top: 10rpx; font-size: 24rpx; color: $ink-2; }
.hist-meta { margin-top: 12rpx; display: flex; flex-wrap: wrap; gap: 8rpx 24rpx; }
.hist-meta-item { font-size: 22rpx; color: $info; font-variant-numeric: tabular-nums; }
.hist-remark { display: block; margin-top: 12rpx; font-size: 22rpx; color: $warning; }

.loading { padding: 120rpx 0; text-align: center; }
.loading-text { color: $info; font-size: 26rpx; }
.load-more { padding: 24rpx 0; text-align: center; }
.load-more-text { font-size: 24rpx; color: $primary-deep; }
.load-more-text.muted { color: $info; }

.tag-正常 { background: #E8F3EC; color: $vine; }
.tag-迟到, .tag-早退 { background: #FDF3DD; color: $cream-deep; }
.tag-缺勤 { background: #FBE9E8; color: $danger; }
.tag-请假 { background: $primary-soft; color: $primary-deep; }
</style>

