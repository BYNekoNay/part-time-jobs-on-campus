<template>
  <view class="page">
    <view class="head-row">
      <text class="page-title">我的工时</text>
      <view class="period-tabs">
        <text
          v-for="p in periodOptions"
          :key="p.value"
          class="period-tab"
          :class="{ active: period === p.value }"
          @click="pickPeriod(p.value)"
        >{{ p.label }}</text>
      </view>
    </view>

    <view class="date-row">
      <picker mode="date" :value="refDate" @change="pickRefDate">
        <view class="date-picker">
          <text class="date-label">参考日期</text>
          <text class="date-value">{{ refDate || '今天' }}</text>
        </view>
      </picker>
      <text v-if="refDate" class="date-reset" @click="resetRefDate">回到今天</text>
    </view>

    <view v-if="loading" class="loading"><text class="loading-text">加载中...</text></view>
    <EmptyState v-else-if="list.length === 0" text="暂无工时记录" />
    <view v-else class="wh-list">
      <view v-for="row in list" :key="row.id || `${row.employmentId}-${row.periodStart}-${row.periodEnd}`" class="wh-card">
        <view class="wh-head">
          <text class="wh-job">{{ row.jobName }}</text>
          <text class="wh-tag" :class="'tag-' + whStatus(row.confirmStatus)">{{ whStatus(row.confirmStatus) }}</text>
        </view>
        <view class="wh-unit">{{ row.unitName }}</view>
        <view class="wh-body">
          <view class="wh-cell">
            <text class="wh-label">统计周期</text>
            <text class="wh-value">{{ row.statPeriod || `${row.periodStart} ~ ${row.periodEnd}` }}</text>
          </view>
          <view class="wh-cell">
            <text class="wh-label">确认工时</text>
            <text class="wh-value hl">{{ fmtHours(row.workHours) }} h</text>
          </view>
          <view class="wh-cell">
            <text class="wh-label">单价</text>
            <text class="wh-value">¥{{ fmt(row.unitPrice) }}</text>
          </view>
        </view>
        <view v-if="row.confirmStatus === 'CONFIRMED' && period === 'DAY' && row.id" class="wh-foot" @click="openAppeal(row)">
          <text class="wh-appeal">工时不符？去申诉</text>
        </view>
        <view v-else-if="row.confirmStatus === 'CONFIRMED'" class="wh-foot">
          <text class="wh-appeal muted">周/月为汇总行，请切换到「日」视图选择具体某天申诉</text>
        </view>
      </view>
    </view>
    <view v-if="list.length > 0 && hasMore" class="load-more" @click="loadMore">
      <text class="load-more-text">加载更多</text>
    </view>

    <view class="section-title-row">
      <text class="section-title">我的工时申诉</text>
    </view>
    <view v-if="appeals.length === 0" class="appeal-empty">
      <text class="appeal-empty-text">暂无申诉记录</text>
    </view>
    <view v-else class="appeal-list">
      <view v-for="a in appeals" :key="a.id" class="appeal-card">
        <view class="appeal-head">
          <text class="appeal-job">{{ a.jobName }}</text>
          <text class="appeal-tag" :class="'tag-' + appealStatus(a.status)">{{ appealStatus(a.status) }}</text>
        </view>
        <view class="appeal-reason">{{ a.reason }}</view>
        <view class="appeal-meta">
          <text class="appeal-meta-item">期望工时 {{ a.expectedHours != null ? fmtHours(a.expectedHours) + 'h' : '-' }}</text>
          <text class="appeal-meta-item">{{ fmtTime(a.createTime) }}</text>
        </view>
        <text v-if="a.adminRemark" class="appeal-remark">处理说明：{{ a.adminRemark }}</text>
      </view>
    </view>

    <!-- 申诉弹层 -->
    <view v-if="appealVisible" class="mask" @click="appealVisible = false">
      <view class="sheet" @click.stop>
        <view class="sheet-head">
          <text class="sheet-title">工时申诉</text>
          <text class="sheet-close" @click="appealVisible = false"><uni-icons type="closeempty" :size="20" color="#8B839B" /></text>
        </view>
        <view class="sheet-body">
          <view class="info-line">
            <text class="info-label">岗位</text>
            <text class="info-value">{{ appealTarget?.jobName }}</text>
          </view>
          <view class="info-line">
            <text class="info-label">当前工时</text>
            <text class="info-value">{{ appealTarget ? fmtHours(appealTarget.workHours) + ' h' : '-' }}</text>
          </view>
          <view class="field">
            <text class="field-label">期望工时（小时）</text>
            <input v-model="appealForm.expectedHours" class="field-input" type="digit" placeholder="填写你确认的工时数" />
          </view>
          <view class="field">
            <text class="field-label">申诉理由</text>
            <textarea v-model="appealForm.reason" class="field-input area" placeholder="请说明工时差异原因" maxlength="300" />
          </view>
        </view>
        <view class="sheet-foot">
          <view class="submit-btn" :class="{ disabled: submitting }" @click="submitAppeal">
            <text class="submit-btn-text">{{ submitting ? '提交中...' : '提交申诉' }}</text>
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
import { queryWorkhours, appealWorkhour, getWorkhourAppeals } from '@/api/workhour'
import { whStatus, appealStatus, fmtTime } from '@/utils/dict'
import { guardPage } from '@/utils/guard'

const periodOptions = [
  { value: 'DAY', label: '日' },
  { value: 'WEEK', label: '周' },
  { value: 'MONTH', label: '月' }
]

const period = ref('DAY')
const refDate = ref('')
const list = ref([])
const appeals = ref([])
const loading = ref(false)
const page = ref(1)
const size = 10
const hasMore = ref(true)

const appealVisible = ref(false)
const appealTarget = ref(null)
const submitting = ref(false)
const appealForm = reactive({ expectedHours: '', reason: '' })

const fmt = (v) => (v == null ? '0.00' : Number(v).toFixed(2))
const fmtHours = (v) => (v == null ? '0.00' : Number(v).toFixed(2))

async function load(reset) {
  if (reset) { page.value = 1; list.value = [] }
  loading.value = true
  try {
    const params = { period: period.value, page: page.value, size }
    if (refDate.value) params.date = refDate.value
    const res = await queryWorkhours(params)
    const records = res.data.records || []
    list.value = reset ? records : [...list.value, ...records]
    hasMore.value = records.length >= size && page.value * size < Number(res.data.total)
  } finally {
    loading.value = false
  }
}

async function loadAppeals() {
  const res = await getWorkhourAppeals({ page: 1, size: 50 })
  appeals.value = res.data.records || []
}

function pickPeriod(p) {
  if (period.value === p) return
  period.value = p
  load(true)
}

function pickRefDate(e) {
  refDate.value = e.detail.value
  load(true)
}

function resetRefDate() {
  refDate.value = ''
  load(true)
}

function loadMore() {
  page.value += 1
  load(false)
}

function openAppeal(row) {
  appealTarget.value = row
  appealForm.expectedHours = ''
  appealForm.reason = ''
  appealVisible.value = true
}

async function submitAppeal() {
  if (!appealForm.reason.trim()) {
    return uni.showToast({ title: '请填写申诉理由', icon: 'none' })
  }
  if (appealForm.expectedHours !== '' && appealForm.expectedHours != null) {
    const h = Number(appealForm.expectedHours)
    if (Number.isNaN(h) || h < 0 || h > 24) {
      return uni.showToast({ title: '期望工时须在 0~24 小时内', icon: 'none' })
    }
  }
  submitting.value = true
  try {
    await appealWorkhour(appealTarget.value.id, {
      reason: appealForm.reason,
      expectedHours: appealForm.expectedHours ? Number(appealForm.expectedHours) : null
    })
    uni.showToast({ title: '申诉已提交', icon: 'success' })
    appealVisible.value = false
    load(true)
    loadAppeals()
  } catch (e) { /* toast 已抛 */ } finally {
    submitting.value = false
  }
}

onShow(() => {
  if (!guardPage('/pages/workhours/query')) return
  load(true)
  loadAppeals()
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
.period-tabs {
  display: flex;
  gap: 8rpx;
  padding: 6rpx;
  background: $primary-soft-2;
  border-radius: $radius-round;
}
.period-tab {
  padding: 10rpx 24rpx;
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

.date-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 20rpx;
  padding: 16rpx 24rpx;
  background: $card-bg;
  border-radius: $radius-card;
  box-shadow: $shadow-sm;
}
.date-picker { display: flex; align-items: center; gap: 16rpx; }
.date-label { font-size: 24rpx; color: $info; }
.date-value { font-size: 26rpx; color: $primary-deep; font-weight: 600; }
.date-reset { font-size: 24rpx; color: $info; padding: 4rpx 12rpx; }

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
.wh-unit { margin-top: 6rpx; font-size: 24rpx; color: $info; }
.wh-body {
  display: flex;
  margin-top: 16rpx;
  padding: 18rpx 0;
  border-top: 1rpx dashed rgba(174, 150, 220, 0.3);
  border-bottom: 1rpx dashed rgba(174, 150, 220, 0.3);
}
.wh-cell { flex: 1; }
.wh-label { display: block; font-size: 22rpx; color: $info; }
.wh-value { display: block; margin-top: 6rpx; font-size: 26rpx; color: $ink; font-variant-numeric: tabular-nums; }
.wh-value.hl { color: $primary-deep; font-weight: 600; }
.wh-foot { margin-top: 14rpx; text-align: right; }
.wh-appeal.muted { color: $info; font-size: 22rpx; }
.wh-appeal { font-size: 24rpx; color: $danger; }

.section-title-row { margin: 32rpx 4rpx 16rpx; }
.section-title { font-size: 30rpx; font-weight: 700; color: $ink; }
.appeal-empty {
  padding: 48rpx 0;
  text-align: center;
}
.appeal-empty-text { font-size: 24rpx; color: $info; }
.appeal-list { display: flex; flex-direction: column; gap: 16rpx; }
.appeal-card {
  background: $card-bg;
  border-radius: $radius-card;
  padding: 22rpx 26rpx;
  box-shadow: $shadow-sm;
}
.appeal-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.appeal-job { font-size: 26rpx; font-weight: 600; color: $ink; }
.appeal-tag { font-size: 22rpx; padding: 4rpx 14rpx; border-radius: $radius-round; }
.appeal-reason { margin-top: 10rpx; font-size: 24rpx; color: $ink-2; line-height: 1.6; }
.appeal-meta { margin-top: 10rpx; display: flex; gap: 24rpx; }
.appeal-meta-item { font-size: 22rpx; color: $info; font-variant-numeric: tabular-nums; }
.appeal-remark { display: block; margin-top: 10rpx; font-size: 22rpx; color: $warning; }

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
.info-line { display: flex; gap: 16rpx; }
.info-label { font-size: 26rpx; color: $info; flex-shrink: 0; width: 140rpx; }
.info-value { font-size: 26rpx; color: $ink; }
.field { display: flex; flex-direction: column; gap: 12rpx; }
.field-label { font-size: 26rpx; color: $ink-2; font-weight: 500; }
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
