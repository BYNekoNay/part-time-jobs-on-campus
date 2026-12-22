<template>
  <view class="page">
    <view class="head-row">
      <text class="page-title">工时与请假</text>
    </view>

    <view class="seg">
      <text class="seg-item" :class="{ active: tab === 'workhour' }" @click="tab = 'workhour'">工时确认</text>
      <text class="seg-item" :class="{ active: tab === 'leave' }" @click="tab = 'leave'">请假审核</text>
    </view>

    <!-- 工时确认 -->
    <block v-if="tab === 'workhour'">
      <view class="filter-row">
        <view class="period-tabs">
          <text
            v-for="p in periodOptions"
            :key="p.value"
            class="period-tab"
            :class="{ active: period === p.value }"
            @click="pickPeriod(p.value)"
          >{{ p.label }}</text>
        </view>
        <picker mode="date" :value="refDate" @change="pickRefDate">
          <view class="date-picker">
            <text class="date-label">参考日期</text>
            <text class="date-value">{{ refDate || '今天' }}</text>
          </view>
        </picker>
        <text v-if="refDate" class="date-reset" @click="resetRefDate">回到今天</text>
      </view>
      <view v-if="loadingWh" class="loading"><text class="loading-text">加载中...</text></view>
      <EmptyState v-else-if="whList.length === 0" text="暂无待确认工时" />
      <view v-else class="wh-list">
        <view v-for="row in whList" :key="row.id || `${row.employmentId}-${row.periodStart}-${row.periodEnd}`" class="wh-card">
          <view class="wh-head">
            <text class="wh-job">{{ row.jobName }}</text>
            <text class="wh-tag" :class="'tag-' + whStatus(row.confirmStatus)">{{ whStatus(row.confirmStatus) }}</text>
          </view>
          <view class="wh-student">{{ row.studentName }} · {{ row.unitName }}</view>
          <view class="wh-meta">
            <text class="wh-meta-item">周期 {{ row.statPeriod || `${row.periodStart} ~ ${row.periodEnd}` }}</text>
            <text class="wh-meta-item">工时 {{ fmtHours(row.workHours) }}h × ¥{{ fmt(row.unitPrice) }}</text>
          </view>
          <view v-if="row.confirmStatus === 'PENDING'" class="wh-actions">
            <view v-if="period === 'DAY'" class="wh-btn" @click="doConfirm(row)">
              <text class="wh-btn-text">确认工时</text>
            </view>
            <view v-else class="wh-btn" @click="doConfirmPeriod(row)">
              <text class="wh-btn-text">批量确认该周期</text>
            </view>
          </view>
        </view>
      </view>
      <view v-if="whList.length > 0 && hasMoreWh" class="load-more" @click="loadMoreWh">
        <text class="load-more-text">加载更多</text>
      </view>
    </block>

    <!-- 请假审核 -->
    <block v-else>
      <view v-if="loadingLv" class="loading"><text class="loading-text">加载中...</text></view>
      <EmptyState v-else-if="lvList.length === 0" text="暂无请假申请" />
      <view v-else class="lv-list">
        <view v-for="row in lvList" :key="row.id" class="lv-card">
          <view class="lv-head">
            <text class="lv-job">{{ row.jobName }}</text>
            <text class="lv-tag" :class="'tag-' + leaveStatus(row.status)">{{ leaveStatus(row.status) }}</text>
          </view>
          <view class="lv-student">{{ row.studentName }} · {{ leaveTypeLabel(row.leaveType) }}</view>
          <view class="lv-time">
            <uni-icons type="clock" :size="13" color="#8B839B" />
            <text class="lv-time-text">{{ fmtTime(row.startTime) }} ~ {{ fmtTime(row.endTime) }}</text>
          </view>
          <view class="lv-reason">
            <text class="lv-reason-label">原因</text>
            <text class="lv-reason-text">{{ row.reason }}</text>
          </view>
          <view v-if="row.status === 'PENDING_REVIEW'" class="lv-actions">
            <view class="lv-btn reject" @click="doAudit(row, false)">
              <text class="lv-btn-text">驳回</text>
            </view>
            <view class="lv-btn approve" @click="doAudit(row, true)">
              <text class="lv-btn-text">批准</text>
            </view>
          </view>
        </view>
      </view>
      <view v-if="lvList.length > 0 && hasMoreLv" class="load-more" @click="loadMoreLv">
        <text class="load-more-text">加载更多</text>
      </view>
    </block>

    <TabBar current="workhours" type="employer" />
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import TabBar from '@/components/TabBar.vue'
import EmptyState from '@/components/EmptyState.vue'
import { queryWorkhours, confirmWorkhour, confirmWorkhourPeriod } from '@/api/workhour'
import { getLeaves, auditLeave } from '@/api/leave'
import { whStatus, leaveStatus, leaveTypeLabel, fmtTime } from '@/utils/dict'
import { guardPage } from '@/utils/guard'

const periodOptions = [
  { value: 'DAY', label: '日' },
  { value: 'WEEK', label: '周' },
  { value: 'MONTH', label: '月' }
]

const tab = ref('workhour')
const period = ref('DAY')
const refDate = ref('')

const whList = ref([])
const loadingWh = ref(false)
const whPage = ref(1)
const whSize = 10
const hasMoreWh = ref(true)

const lvList = ref([])
const loadingLv = ref(false)
const lvPage = ref(1)
const lvSize = 10
const hasMoreLv = ref(true)

const fmt = (v) => (v == null ? '0.00' : Number(v).toFixed(2))
const fmtHours = (v) => (v == null ? '0.00' : Number(v).toFixed(2))

async function loadWh(reset) {
  if (reset) { whPage.value = 1; whList.value = [] }
  loadingWh.value = true
  try {
    const params = { period: period.value, status: 'PENDING', page: whPage.value, size: whSize }
    if (refDate.value) params.date = refDate.value
    const res = await queryWorkhours(params)
    const records = res.data.records || []
    whList.value = reset ? records : [...whList.value, ...records]
    hasMoreWh.value = records.length >= whSize && whPage.value * whSize < Number(res.data.total)
  } finally {
    loadingWh.value = false
  }
}

async function loadLv(reset) {
  if (reset) { lvPage.value = 1; lvList.value = [] }
  loadingLv.value = true
  try {
    const res = await getLeaves({ status: 'PENDING_REVIEW', page: lvPage.value, size: lvSize })
    const records = res.data.records || []
    lvList.value = reset ? records : [...lvList.value, ...records]
    hasMoreLv.value = records.length >= lvSize && lvPage.value * lvSize < Number(res.data.total)
  } finally {
    loadingLv.value = false
  }
}

function pickPeriod(p) {
  if (period.value === p) return
  period.value = p
  loadWh(true)
}

function pickRefDate(e) {
  refDate.value = e.detail.value
  loadWh(true)
}

function resetRefDate() {
  refDate.value = ''
  loadWh(true)
}

function loadMoreWh() {
  whPage.value += 1
  loadWh(false)
}

function loadMoreLv() {
  lvPage.value += 1
  loadLv(false)
}

async function doConfirm(row) {
  uni.showModal({
    title: '确认工时',
    content: `确认「${row.studentName}」在「${row.jobName}」本期工时 ${fmtHours(row.workHours)}h 吗？`,
    confirmText: '确认',
    success: async (r) => {
      if (!r.confirm) return
      try {
        await confirmWorkhour(row.id)
        uni.showToast({ title: '已确认', icon: 'success' })
        loadWh(true)
      } catch (e) { /* toast 已抛 */ }
    }
  })
}

function doConfirmPeriod(row) {
  uni.showModal({
    title: '批量确认该周期',
    content: `将一次性确认「${row.studentName}」在 ${row.periodStart} ~ ${row.periodEnd} 的全部待确认日工时（合计 ${fmtHours(row.workHours)}h），确认吗？`,
    confirmText: '确认',
    success: async (r) => {
      if (!r.confirm) return
      try {
        const res = await confirmWorkhourPeriod({
          employmentId: row.employmentId,
          start: row.periodStart,
          end: row.periodEnd
        })
        uni.showToast({ title: `已确认 ${res.data ?? 0} 天`, icon: 'success' })
        loadWh(true)
      } catch (e) { /* toast 已抛 */ }
    }
  })
}

async function doAudit(row, approved) {
  uni.showModal({
    title: approved ? '批准请假' : '驳回请假',
    content: `确认${approved ? '批准' : '驳回'}「${row.studentName}」的请假申请吗？`,
    confirmText: approved ? '批准' : '驳回',
    confirmColor: approved ? '#6FA383' : '#E2706A',
    success: async (r) => {
      if (!r.confirm) return
      try {
        await auditLeave(row.id, { approved })
        uni.showToast({ title: '操作成功', icon: 'success' })
        loadLv(true)
      } catch (e) { /* toast 已抛 */ }
    }
  })
}

onShow(() => {
  if (!guardPage('/pages/employer/workhours')) return
  loadWh(true)
  loadLv(true)
})
</script>

<style lang="scss" scoped>
.page {
  min-height: 100vh;
  padding: 24rpx 24rpx 160rpx;
}

.head-row { margin-bottom: 24rpx; }
.page-title { font-size: 36rpx; font-weight: 700; color: $ink; }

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

.filter-row { margin-bottom: 20rpx; display: flex; align-items: center; gap: 16rpx; flex-wrap: wrap; }
.date-picker {
  display: flex;
  align-items: center;
  gap: 12rpx;
  padding: 12rpx 20rpx;
  background: $card-bg;
  border-radius: $radius-round;
  box-shadow: $shadow-sm;
}
.date-label { font-size: 22rpx; color: $info; }
.date-value { font-size: 24rpx; color: $primary-deep; font-weight: 600; }
.date-reset { font-size: 22rpx; color: $info; padding: 4rpx 8rpx; }
.period-tabs {
  display: inline-flex;
  gap: 8rpx;
  padding: 6rpx;
  background: $primary-soft-2;
  border-radius: $radius-round;
}
.period-tab {
  padding: 10rpx 28rpx;
  font-size: 24rpx;
  color: $info;
  border-radius: $radius-round;
}
.period-tab.active {
  background: $card-bg;
  color: $primary-deep;
  font-weight: 600;
  box-shadow: $shadow-sm;
}

.wh-list { display: flex; flex-direction: column; gap: 20rpx; }
.wh-card {
  background: $card-bg;
  border-radius: $radius-card;
  padding: 24rpx 28rpx;
  box-shadow: $shadow-sm;
}
.wh-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.wh-job { font-size: 28rpx; font-weight: 600; color: $ink; }
.wh-tag { font-size: 22rpx; padding: 4rpx 14rpx; border-radius: $radius-round; }
.tag-待确认 { background: #FDF3DD; color: $cream-deep; }
.tag-已确认 { background: #E8F3EC; color: $vine; }
.tag-申诉中 { background: #FBE9E8; color: $danger; }
.wh-student { margin-top: 6rpx; font-size: 24rpx; color: $info; }
.wh-meta {
  margin-top: 14rpx;
  display: flex;
  flex-direction: column;
  gap: 6rpx;
  padding: 16rpx 20rpx;
  background: $primary-soft-2;
  border-radius: $radius-base;
}
.wh-meta-item { font-size: 24rpx; color: $ink-2; font-variant-numeric: tabular-nums; }
.wh-actions { margin-top: 18rpx; }
.wh-btn {
  height: 76rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #C3ADE8 0%, #AE96DC 100%);
  border-radius: $radius-round;
}
.wh-btn-text { font-size: 26rpx; color: #fff; letter-spacing: 2rpx; }

.lv-list { display: flex; flex-direction: column; gap: 20rpx; }
.lv-card {
  background: $card-bg;
  border-radius: $radius-card;
  padding: 24rpx 28rpx;
  box-shadow: $shadow-sm;
}
.lv-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.lv-job { font-size: 28rpx; font-weight: 600; color: $ink; }
.lv-tag { font-size: 22rpx; padding: 4rpx 14rpx; border-radius: $radius-round; }
.tag-待审批 { background: #FDF3DD; color: $cream-deep; }
.tag-已批准 { background: #E8F3EC; color: $vine; }
.tag-已驳回 { background: #FBE9E8; color: $danger; }
.lv-student { margin-top: 6rpx; font-size: 24rpx; color: $info; }
.lv-time {
  display: flex;
  align-items: center;
  gap: 8rpx;
  margin-top: 12rpx;
  font-size: 24rpx;
  color: $ink-2;
  font-variant-numeric: tabular-nums;
}
.lv-reason { margin-top: 12rpx; display: flex; gap: 12rpx; }
.lv-reason-label { font-size: 24rpx; color: $info; flex-shrink: 0; }
.lv-reason-text { font-size: 24rpx; color: $ink; line-height: 1.6; }
.lv-actions {
  display: flex;
  gap: 20rpx;
  margin-top: 20rpx;
}
.lv-btn {
  flex: 1;
  height: 76rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: $radius-round;
}
.lv-btn.reject { background: #FBE9E8; }
.lv-btn.reject .lv-btn-text { color: $danger; font-size: 26rpx; }
.lv-btn.approve { background: linear-gradient(135deg, #C3ADE8 0%, #AE96DC 100%); }
.lv-btn.approve .lv-btn-text { color: #fff; font-size: 26rpx; }

.loading { padding: 120rpx 0; text-align: center; }
.loading-text { color: $info; font-size: 26rpx; }
.load-more { padding: 24rpx 0; text-align: center; }
.load-more-text { font-size: 24rpx; color: $primary-deep; }
</style>
