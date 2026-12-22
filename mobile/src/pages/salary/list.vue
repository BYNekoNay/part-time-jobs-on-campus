<template>
  <view class="page">
    <view class="head-row">
      <text class="page-title">我的工资</text>
    </view>

    <view v-if="loading" class="loading"><text class="loading-text">加载中...</text></view>
    <EmptyState v-else-if="list.length === 0" text="暂无工资结算记录" />
    <view v-else class="sal-list">
      <view v-for="row in list" :key="row.id" class="sal-card">
        <view class="sal-head">
          <view class="sal-job-wrap">
            <text class="sal-job">{{ row.jobName }}</text>
            <text class="sal-unit">{{ row.unitName }}</text>
          </view>
          <view class="sal-status">
            <text class="sal-tag" :class="'tag-' + salaryStatus(row.status)">{{ salaryStatus(row.status) }}</text>
            <text class="sal-confirm" :class="{ done: row.confirmStatus === 'CONFIRMED' }">
              {{ salaryConfirm(row.confirmStatus) }}
            </text>
          </view>
        </view>
        <view class="sal-period">{{ row.periodStart }} ~ {{ row.periodEnd }}</view>
        <view class="sal-amount">
          <view class="sal-amount-main">
            <text class="sal-amount-cur">¥</text>
            <text class="sal-amount-num">{{ fmt(row.netAmount) }}</text>
            <text class="sal-amount-label">实发</text>
          </view>
          <view class="sal-amount-sub">
            <text class="sal-sub-item">工时 {{ fmt(row.workHours) }}h × ¥{{ fmt(row.unitPrice) }}</text>
            <text class="sal-sub-item">应发 ¥{{ fmt(row.grossAmount) }} · 扣除 ¥{{ fmt(row.deductionAmount) }}</text>
            <text class="sal-sub-item" :class="{ ded: hasDeduction(row) }">扣除明细：{{ deductionText(row) }}</text>
          </view>
        </view>
        <view class="sal-actions">
          <template v-if="row.status === 'PAID' && row.confirmStatus !== 'CONFIRMED'">
            <view class="sal-btn sal-btn-confirm" @click="doConfirm(row)">
              <text class="sal-btn-text">确认收款</text>
            </view>
          </template>
          <view v-if="row.status === 'APPROVED' || row.status === 'PAID'" class="sal-btn sal-btn-appeal" @click="openAppeal(row)">
            <text class="sal-btn-text appeal">申诉</text>
          </view>
        </view>
      </view>
    </view>
    <view v-if="list.length > 0 && hasMore" class="load-more" @click="loadMore">
      <text class="load-more-text">加载更多</text>
    </view>

    <TabBar current="salary" />

    <view class="section-title-row">
      <text class="section-title">我的工资申诉</text>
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
        <view class="appeal-type">{{ salaryAppealType(a.appealType) }} · {{ fmtTime(a.createTime) }}</view>
        <view class="appeal-reason">{{ a.reason }}</view>
        <text v-if="a.adminRemark" class="appeal-remark">处理说明：{{ a.adminRemark }}</text>
      </view>
    </view>

    <!-- 申诉弹层 -->
    <view v-if="appealVisible" class="mask" @click="appealVisible = false">
      <view class="sheet" @click.stop>
        <view class="sheet-head">
          <text class="sheet-title">工资申诉</text>
          <text class="sheet-close" @click="appealVisible = false"><uni-icons type="closeempty" :size="20" color="#8B839B" /></text>
        </view>
        <view class="sheet-body">
          <view class="info-line">
            <text class="info-label">岗位</text>
            <text class="info-value">{{ appealTarget?.jobName }}</text>
          </view>
          <view class="info-line">
            <text class="info-label">实发金额</text>
            <text class="info-value hl">¥{{ appealTarget ? fmt(appealTarget.netAmount) : '-' }}</text>
          </view>
          <view class="field">
            <text class="field-label">申诉类型</text>
            <picker :range="appealTypeOptions" range-key="label" @change="pickAppealType">
              <view class="picker-box">
                <text>{{ appealTypeText }}</text>
                <uni-icons type="right" :size="14" color="#8B839B" />
              </view>
            </picker>
          </view>
          <view class="field">
            <text class="field-label">申诉理由</text>
            <textarea v-model="appealForm.reason" class="field-input area" placeholder="请说明申诉原因" maxlength="300" />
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
import TabBar from '@/components/TabBar.vue'
import { getSalaries, confirmSalary, appealSalary, getSalaryAppeals } from '@/api/salary'
import { salaryStatus, salaryConfirm, salaryAppealType, appealStatus, fmtTime, hasDeduction, deductionText } from '@/utils/dict'
import { guardPage } from '@/utils/guard'

const APPEAL_TYPES = [
  { value: 'TIMELINESS', label: '及时性' },
  { value: 'ACCURACY', label: '准确性' }
]

const list = ref([])
const appeals = ref([])
const loading = ref(false)
const page = ref(1)
const size = 10
const hasMore = ref(true)

const appealVisible = ref(false)
const appealTarget = ref(null)
const submitting = ref(false)
const appealForm = reactive({ appealType: 'ACCURACY', reason: '' })

const fmt = (v) => (v == null ? '0.00' : Number(v).toFixed(2))

const appealTypeOptions = APPEAL_TYPES
const appealTypeText = computed(() => APPEAL_TYPES.find((x) => x.value === appealForm.appealType)?.label || '-')

async function load(reset) {
  if (reset) { page.value = 1; list.value = [] }
  loading.value = true
  try {
    const res = await getSalaries({ page: page.value, size })
    const records = res.data.records || []
    list.value = reset ? records : [...list.value, ...records]
    hasMore.value = records.length >= size && page.value * size < Number(res.data.total)
  } finally {
    loading.value = false
  }
}

async function loadAppeals() {
  const res = await getSalaryAppeals({ page: 1, size: 50 })
  appeals.value = res.data.records || []
}

function loadMore() {
  page.value += 1
  load(false)
}

function doConfirm(row) {
  uni.showModal({
    title: '确认收款',
    content: `确认已收到「${row.jobName}」本期工资 ¥${fmt(row.netAmount)} 吗？`,
    confirmText: '确认收款',
    success: async (r) => {
      if (!r.confirm) return
      try {
        await confirmSalary(row.id)
        uni.showToast({ title: '已确认收款', icon: 'success' })
        load(true)
      } catch (e) { /* toast 已抛 */ }
    }
  })
}

function openAppeal(row) {
  appealTarget.value = row
  appealForm.appealType = 'ACCURACY'
  appealForm.reason = ''
  appealVisible.value = true
}

function pickAppealType(e) {
  appealForm.appealType = APPEAL_TYPES[e.detail.value]?.value || 'ACCURACY'
}

async function submitAppeal() {
  if (!appealForm.reason.trim()) {
    return uni.showToast({ title: '请填写申诉理由', icon: 'none' })
  }
  submitting.value = true
  try {
    await appealSalary(appealTarget.value.id, {
      appealType: appealForm.appealType,
      reason: appealForm.reason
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
  if (!guardPage('/pages/salary/list')) return
  load(true)
  loadAppeals()
})
</script>

<style lang="scss" scoped>
.page {
  min-height: 100vh;
  padding: 24rpx 24rpx 180rpx;
}

.head-row { margin-bottom: 24rpx; }
.page-title { font-size: 36rpx; font-weight: 700; color: $ink; }

.sal-list { display: flex; flex-direction: column; gap: 20rpx; }
.sal-card {
  background: $card-bg;
  border-radius: $radius-card;
  padding: 24rpx 28rpx;
  box-shadow: $shadow-sm;
}
.sal-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16rpx;
}
.sal-job-wrap { flex: 1; }
.sal-job { font-size: 28rpx; font-weight: 600; color: $ink; }
.sal-unit { display: block; margin-top: 6rpx; font-size: 24rpx; color: $info; }
.sal-status { display: flex; flex-direction: column; align-items: flex-end; gap: 8rpx; }
.sal-tag { font-size: 22rpx; padding: 4rpx 14rpx; border-radius: $radius-round; }
.tag-待提交, .tag-待管理员审核 { background: #FDF3DD; color: $cream-deep; }
.tag-已审核待发放 { background: $primary-soft; color: $primary-deep; }
.tag-已发放 { background: #E8F3EC; color: $vine; }
.tag-申诉中 { background: #FBE9E8; color: $danger; }
.sal-confirm { font-size: 22rpx; color: $info; }
.sal-confirm.done { color: $vine; }
.sal-period { margin-top: 8rpx; font-size: 22rpx; color: $info; font-variant-numeric: tabular-nums; }
.sal-amount {
  margin-top: 16rpx;
  padding: 20rpx 0;
  border-top: 1rpx dashed rgba(174, 150, 220, 0.3);
  border-bottom: 1rpx dashed rgba(174, 150, 220, 0.3);
}
.sal-amount-main { display: flex; align-items: baseline; gap: 8rpx; }
.sal-amount-cur { font-size: 30rpx; color: $primary-deep; font-weight: 600; }
.sal-amount-num { font-size: 52rpx; font-weight: 700; color: $primary-deep; font-variant-numeric: tabular-nums; }
.sal-amount-label { font-size: 22rpx; color: $info; }
.sal-amount-sub { margin-top: 12rpx; display: flex; flex-direction: column; gap: 6rpx; }
.sal-sub-item { font-size: 22rpx; color: $info; font-variant-numeric: tabular-nums; }
.sal-sub-item.ded { color: $warning; }
.sal-actions {
  display: flex;
  justify-content: flex-end;
  gap: 16rpx;
  margin-top: 18rpx;
}
.sal-btn {
  padding: 14rpx 32rpx;
  border-radius: $radius-round;
}
.sal-btn-confirm { background: linear-gradient(135deg, #C3ADE8 0%, #AE96DC 100%); }
.sal-btn-confirm .sal-btn-text { color: #fff; font-size: 24rpx; }
.sal-btn-appeal { background: #FBE9E8; }
.sal-btn-text.appeal { color: $danger; font-size: 24rpx; }

.section-title-row { margin: 32rpx 4rpx 16rpx; }
.section-title { font-size: 30rpx; font-weight: 700; color: $ink; }
.appeal-empty { padding: 48rpx 0; text-align: center; }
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
.tag-待处理 { background: #FDF3DD; color: $cream-deep; }
.tag-已同意 { background: #E8F3EC; color: $vine; }
.tag-已驳回 { background: #FBE9E8; color: $danger; }
.appeal-type { margin-top: 8rpx; font-size: 22rpx; color: $info; }
.appeal-reason { margin-top: 8rpx; font-size: 24rpx; color: $ink-2; line-height: 1.6; }
.appeal-remark { display: block; margin-top: 8rpx; font-size: 22rpx; color: $warning; }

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
.info-value.hl { color: $primary-deep; font-weight: 600; }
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

