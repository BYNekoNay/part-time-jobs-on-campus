<template>
  <view class="page">
    <view class="head-row">
      <text class="page-title">请假</text>
      <view class="btn-grad add-btn" @click="openApply">
        <uni-icons type="plusempty" :size="18" color="#fff" />
        <text class="add-btn-text">申请请假</text>
      </view>
    </view>

    <view v-if="loading" class="loading"><text class="loading-text">加载中...</text></view>
    <EmptyState v-else-if="list.length === 0" text="暂无请假记录" />
    <view v-else class="leave-list">
      <view v-for="row in list" :key="row.id" class="leave-card">
        <view class="leave-head">
          <text class="leave-job">{{ row.jobName }}</text>
          <text class="leave-tag" :class="'tag-' + leaveStatus(row.status)">{{ leaveStatus(row.status) }}</text>
        </view>
        <view class="leave-type">{{ leaveTypeLabel(row.leaveType) }} · {{ row.unitName }}</view>
        <view class="leave-time">
          <uni-icons type="clock" :size="13" color="#8B839B" />
          <text class="leave-time-text">{{ fmtTime(row.startTime) }} ~ {{ fmtTime(row.endTime) }}</text>
        </view>
        <view class="leave-reason">
          <text class="leave-reason-label">原因</text>
          <text class="leave-reason-text">{{ row.reason }}</text>
        </view>
        <text v-if="row.status === 'REJECTED'" class="leave-reject">审核不通过，请重新安排</text>
      </view>
    </view>
    <view v-if="list.length > 0 && hasMore" class="load-more" @click="loadMore">
      <text class="load-more-text">加载更多</text>
    </view>

    <!-- 申请弹层 -->
    <view v-if="applyVisible" class="mask" @click="closeApply">
      <view class="sheet" @click.stop>
        <view class="sheet-head">
          <text class="sheet-title">申请请假</text>
          <text class="sheet-close" @click="closeApply"><uni-icons type="closeempty" :size="20" color="#8B839B" /></text>
        </view>
        <view class="sheet-body">
          <view class="field">
            <text class="field-label">选择岗位</text>
            <picker :range="employments" range-key="jobName" @change="pickEmployment">
              <view class="picker-box">
                <text :class="{ placeholder: !form.employmentId }">{{ employmentText }}</text>
                <uni-icons type="right" :size="14" color="#8B839B" />
              </view>
            </picker>
          </view>
          <view class="field">
            <text class="field-label">请假类型</text>
            <picker :range="leaveTypeOptions" range-key="label" @change="pickLeaveType">
              <view class="picker-box">
                <text :class="{ placeholder: !form.leaveType }">{{ leaveTypeText }}</text>
                <uni-icons type="right" :size="14" color="#8B839B" />
              </view>
            </picker>
          </view>
          <view class="field">
            <text class="field-label">开始时间</text>
            <picker mode="multiSelector" :range="startRange" @change="onStartChange" @columnchange="onStartColumn">
              <view class="picker-box">
                <text :class="{ placeholder: !form.startTime }">{{ startText }}</text>
                <uni-icons type="right" :size="14" color="#8B839B" />
              </view>
            </picker>
          </view>
          <view class="field">
            <text class="field-label">结束时间</text>
            <picker mode="multiSelector" :range="endRange" @change="onEndChange" @columnchange="onEndColumn">
              <view class="picker-box">
                <text :class="{ placeholder: !form.endTime }">{{ endText }}</text>
                <uni-icons type="right" :size="14" color="#8B839B" />
              </view>
            </picker>
          </view>
          <view class="field">
            <text class="field-label">请假原因</text>
            <textarea v-model="form.reason" class="field-input area" placeholder="请说明请假原因" maxlength="200" />
          </view>
        </view>
        <view class="sheet-foot">
          <view class="submit-btn" :class="{ disabled: submitting }" @click="submitApply">
            <text class="submit-btn-text">{{ submitting ? '提交中...' : '提交申请' }}</text>
          </view>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import EmptyState from '@/components/EmptyState.vue'
import { getLeaves, createLeave } from '@/api/leave'
import { getEmployments } from '@/api/employment'
import { leaveStatus, leaveTypeLabel, fmtTime } from '@/utils/dict'
import { guardPage } from '@/utils/guard'

const list = ref([])
const loading = ref(false)
const page = ref(1)
const size = 10
const hasMore = ref(true)

const employments = ref([])
const applyVisible = ref(false)
const submitting = ref(false)

const LEAVE_TYPES = [
  { value: 'SICK', label: '病假' },
  { value: 'PERSONAL', label: '事假' },
  { value: 'OTHER', label: '其他' }
]
const leaveTypeOptions = LEAVE_TYPES

const form = reactive({
  employmentId: null,
  leaveType: '',
  reason: '',
  startTime: '',
  endTime: ''
})

/* 日期时间选择器（年/月/日/时/分） */
const now = new Date()
const today = `${now.getFullYear()}-${String(now.getMonth() + 1).padStart(2, '0')}-${String(now.getDate()).padStart(2, '0')}`

const startIdx = { date: 0, time: 0 }
const endIdx = { date: 0, time: 0 }

const dateRange = computed(() => {
  const arr = []
  for (let i = 0; i < 30; i++) {
    const d = new Date(now.getFullYear(), now.getMonth(), now.getDate() + i)
    arr.push(`${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, '0')}-${String(d.getDate()).padStart(2, '0')}`)
  }
  return arr
})

const timeRange = ['00:00', '01:00', '02:00', '03:00', '04:00', '05:00', '06:00', '07:00', '08:00', '09:00', '10:00', '11:00', '12:00', '13:00', '14:00', '15:00', '16:00', '17:00', '18:00', '19:00', '20:00', '21:00', '22:00', '23:00']

const startRange = computed(() => [dateRange.value, timeRange])
const endRange = computed(() => [dateRange.value, timeRange])

function fmtIdx(idx) {
  return { date: dateRange.value[idx.date] || today, time: timeRange[idx.time] || '09:00' }
}

const startText = computed(() => (form.startTime ? form.startTime.replace('T', ' ') : '请选择开始时间'))
const endText = computed(() => (form.endTime ? form.endTime.replace('T', ' ') : '请选择结束时间'))

function onStartColumn(e) {
  startIdx[e.detail.column] = e.detail.value
}
function onEndColumn(e) {
  endIdx[e.detail.column] = e.detail.value
}
function onStartChange(e) {
  const [di, ti] = e.detail.value
  const d = dateRange.value[di]
  form.startTime = `${d} ${timeRange[ti]}:00`
}
function onEndChange(e) {
  const [di, ti] = e.detail.value
  const d = dateRange.value[di]
  form.endTime = `${d} ${timeRange[ti]}:00`
}

const employmentText = computed(() => {
  const e = employments.value.find((x) => x.id === form.employmentId)
  return e ? e.jobName : '请选择岗位'
})

const leaveTypeText = computed(() => {
  const t = LEAVE_TYPES.find((x) => x.value === form.leaveType)
  return t ? t.label : '请选择类型'
})

function pickEmployment(e) {
  form.employmentId = employments.value[e.detail.value]?.id || null
}
function pickLeaveType(e) {
  form.leaveType = LEAVE_TYPES[e.detail.value]?.value || ''
}

async function load() {
  loading.value = true
  try {
    const res = await getLeaves({ page: page.value, size })
    const records = res.data.records || []
    list.value = page.value === 1 ? records : [...list.value, ...records]
    hasMore.value = records.length >= size && page.value * size < Number(res.data.total)
  } finally {
    loading.value = false
  }
}

function loadMore() {
  page.value += 1
  load()
}

async function openApply() {
  try {
    const res = await getEmployments({ status: 'ACTIVE', page: 1, size: 50 })
    employments.value = res.data.records || []
    if (!employments.value.length) {
      return uni.showToast({ title: '暂无生效中的雇佣岗位', icon: 'none' })
    }
    form.employmentId = employments.value[0].id
    form.leaveType = 'PERSONAL'
    applyVisible.value = true
  } catch (e) { /* toast 已抛 */ }
}

function closeApply() {
  applyVisible.value = false
}

async function submitApply() {
  if (!form.employmentId || !form.leaveType) {
    return uni.showToast({ title: '请选择岗位和请假类型', icon: 'none' })
  }
  if (!form.startTime || !form.endTime) {
    return uni.showToast({ title: '请选择请假时间', icon: 'none' })
  }
  if (!form.reason.trim()) {
    return uni.showToast({ title: '请填写请假原因', icon: 'none' })
  }
  if (form.endTime <= form.startTime) {
    return uni.showToast({ title: '结束时间需晚于开始时间', icon: 'none' })
  }
  submitting.value = true
  try {
    await createLeave({ ...form })
    uni.showToast({ title: '申请成功', icon: 'success' })
    applyVisible.value = false
    page.value = 1
    load()
  } catch (e) { /* toast 已抛 */ } finally {
    submitting.value = false
  }
}

onShow(() => {
  if (!guardPage('/pages/leave/list')) return
  page.value = 1
  load()
})
</script>

<style lang="scss" scoped>
.page {
  min-height: 100vh;
  padding: 24rpx 24rpx 60rpx;
}

.head-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 24rpx;
}
.page-title { font-size: 36rpx; font-weight: 700; color: $ink; }
.add-btn {
  display: flex;
  align-items: center;
  gap: 6rpx;
  padding: 14rpx 26rpx;
}
.add-btn-text { font-size: 24rpx; color: #fff; }

.leave-list { display: flex; flex-direction: column; gap: 20rpx; }
.leave-card {
  background: $card-bg;
  border-radius: $radius-card;
  padding: 24rpx 28rpx;
  box-shadow: $shadow-sm;
}
.leave-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.leave-job { font-size: 28rpx; font-weight: 600; color: $ink; }
.leave-tag { font-size: 22rpx; padding: 4rpx 14rpx; border-radius: $radius-round; }
.tag-待审批 { background: #FDF3DD; color: $cream-deep; }
.tag-已批准 { background: #E8F3EC; color: $vine; }
.tag-已驳回 { background: #FBE9E8; color: $danger; }
.leave-type { margin-top: 8rpx; font-size: 24rpx; color: $info; }
.leave-time {
  display: flex;
  align-items: center;
  gap: 8rpx;
  margin-top: 12rpx;
  font-size: 24rpx;
  color: $ink-2;
  font-variant-numeric: tabular-nums;
}
.leave-reason { margin-top: 12rpx; display: flex; gap: 12rpx; }
.leave-reason-label { font-size: 24rpx; color: $info; flex-shrink: 0; }
.leave-reason-text { font-size: 24rpx; color: $ink; line-height: 1.6; }
.leave-reject { display: block; margin-top: 12rpx; font-size: 22rpx; color: $danger; }

.loading { padding: 120rpx 0; text-align: center; }
.loading-text { color: $info; font-size: 26rpx; }
.load-more { padding: 24rpx 0; text-align: center; }
.load-more-text { font-size: 24rpx; color: $primary-deep; }

.mask {
  position: fixed;
  inset: 0;
  z-index: 200;
  background: rgba(74, 63, 92, 0.45);
  display: flex;
  align-items: flex-end;
}
.sheet {
  width: 100%;
  background: $bg-page;
  border-radius: 32rpx 32rpx 0 0;
  padding: 32rpx 32rpx calc(40rpx + env(safe-area-inset-bottom));
  max-height: 82vh;
  overflow-y: auto;
}
.sheet-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 28rpx;
}
.sheet-title { font-size: 32rpx; font-weight: 700; color: $ink; }
.sheet-close { padding: 8rpx; }
.sheet-body { display: flex; flex-direction: column; gap: 24rpx; }
.field { display: flex; flex-direction: column; gap: 12rpx; }
.field-label { font-size: 26rpx; color: $ink-2; font-weight: 500; }
.picker-box {
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 84rpx;
  padding: 0 24rpx;
  background: $card-bg;
  border: 1rpx solid rgba(174, 150, 220, 0.15);
  border-radius: $radius-base;
  font-size: 26rpx;
  color: $ink;
}
.picker-box .placeholder { color: $info; }
.field-input {
  background: $card-bg;
  border: 1rpx solid rgba(174, 150, 220, 0.15);
  border-radius: $radius-base;
  padding: 20rpx 24rpx;
  font-size: 26rpx;
  color: $ink;
}
.field-input.area { min-height: 140rpx; }
.sheet-foot { margin-top: 32rpx; }
.submit-btn {
  height: 88rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #C3ADE8 0%, #AE96DC 100%);
  border-radius: $radius-round;
  box-shadow: 0 6rpx 24rpx rgba(174, 150, 220, 0.35);
}
.submit-btn.disabled { opacity: 0.6; }
.submit-btn-text { font-size: 30rpx; color: #fff; letter-spacing: 4rpx; }
</style>
