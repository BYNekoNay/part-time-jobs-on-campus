<template>
  <view class="page">
    <view class="head-row">
      <text class="page-title">工资结算</text>
      <view class="btn-grad add-btn" @click="openCreate">
        <uni-icons type="plusempty" :size="18" color="#fff" />
        <text class="add-btn-text">新建结算单</text>
      </view>
    </view>

    <view v-if="loading" class="loading"><text class="loading-text">加载中...</text></view>
    <EmptyState v-else-if="list.length === 0" text="暂无结算单" />
    <view v-else class="sal-list">
      <view v-for="row in list" :key="row.id" class="sal-card">
        <view class="sal-head">
          <view class="sal-job-wrap">
            <text class="sal-job">{{ row.jobName }}</text>
            <text class="sal-student">{{ row.studentName }}</text>
          </view>
          <text class="sal-tag" :class="'tag-' + salaryStatus(row.status)">{{ salaryStatus(row.status) }}</text>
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
        <view v-if="row.status === 'PENDING_SUBMIT'" class="sal-actions">
          <view class="sal-btn" @click="doSubmit(row)">
            <text class="sal-btn-text">提交审核</text>
          </view>
        </view>
      </view>
    </view>
    <view v-if="list.length > 0 && hasMore" class="load-more" @click="loadMore">
      <text class="load-more-text">加载更多</text>
    </view>

    <!-- 新建结算单弹层 -->
    <view v-if="createVisible" class="mask" @click="createVisible = false">
      <view class="sheet" @click.stop>
        <view class="sheet-head">
          <text class="sheet-title">新建结算单</text>
          <text class="sheet-close" @click="createVisible = false"><uni-icons type="closeempty" :size="20" color="#8B839B" /></text>
        </view>
        <view class="sheet-body">
          <view class="field">
            <text class="field-label">选择雇佣</text>
            <picker :range="employments" range-key="jobName" @change="pickEmployment">
              <view class="picker-box">
                <text :class="{ placeholder: !form.employmentId }">{{ employmentText }}</text>
                <uni-icons type="right" :size="14" color="#8B839B" />
              </view>
            </picker>
          </view>
          <view class="field">
            <text class="field-label">结算周期</text>
            <view class="period-row">
              <picker mode="date" :value="form.periodStart" :end="todayStr" @change="pickStart">
                <view class="picker-box half">
                  <text :class="{ placeholder: !form.periodStart }">{{ form.periodStart || '开始日期' }}</text>
                </view>
              </picker>
              <text class="period-sep">~</text>
              <picker mode="date" :value="form.periodEnd" :end="todayStr" @change="pickEnd">
                <view class="picker-box half">
                  <text :class="{ placeholder: !form.periodEnd }">{{ form.periodEnd || '结束日期' }}</text>
                </view>
              </picker>
            </view>
          </view>
          <view class="field">
            <text class="field-label">扣除金额（元）</text>
            <input v-model="form.deductionAmount" class="field-input" type="digit" placeholder="无扣除填 0" />
          </view>
          <view class="field">
            <text class="field-label">扣除明细</text>
            <input v-model="form.deductionDetail" class="field-input" placeholder="无扣除填「无」" maxlength="200" />
          </view>
        </view>
        <view class="sheet-foot">
          <view class="submit-btn" :class="{ disabled: submitting }" @click="submitCreate">
            <text class="submit-btn-text">{{ submitting ? '提交中...' : '创建结算单' }}</text>
          </view>
        </view>
      </view>
    </view>

    <TabBar current="salary" type="employer" />
  </view>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import TabBar from '@/components/TabBar.vue'
import EmptyState from '@/components/EmptyState.vue'
import { getSalaries, createSalary, submitSalary } from '@/api/salary'
import { getEmployments } from '@/api/employment'
import { salaryStatus, hasDeduction, deductionText } from '@/utils/dict'
import { guardPage } from '@/utils/guard'

const list = ref([])
const loading = ref(false)
const page = ref(1)
const size = 10
const hasMore = ref(true)

const employments = ref([])
const createVisible = ref(false)
const submitting = ref(false)

const form = reactive({
  employmentId: null,
  periodStart: '',
  periodEnd: '',
  deductionAmount: '0',
  deductionDetail: '无'
})

const fmt = (v) => (v == null ? '0.00' : Number(v).toFixed(2))

// 结算周期不可包含未来日期（与后端校验一致）
const todayStr = new Date().toLocaleDateString('sv-SE')

const employmentText = computed(() => {
  const e = employments.value.find((x) => x.id === form.employmentId)
  return e ? `${e.jobName} · ${e.studentName}` : '请选择雇佣记录'
})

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

function loadMore() {
  page.value += 1
  load(false)
}

async function openCreate() {
  try {
    const res = await getEmployments({ status: 'ACTIVE', page: 1, size: 50 })
    employments.value = res.data.records || []
    if (!employments.value.length) {
      return uni.showToast({ title: '暂无生效中的雇佣记录', icon: 'none' })
    }
    form.employmentId = employments.value[0].id
    form.periodStart = ''
    form.periodEnd = ''
    form.deductionAmount = '0'
    form.deductionDetail = '无'
    createVisible.value = true
  } catch (e) { /* toast 已抛 */ }
}

function pickEmployment(e) {
  form.employmentId = employments.value[e.detail.value]?.id || null
}

function pickStart(e) {
  form.periodStart = e.detail.value
}

function pickEnd(e) {
  form.periodEnd = e.detail.value
}

async function submitCreate() {
  if (!form.employmentId) {
    return uni.showToast({ title: '请选择雇佣记录', icon: 'none' })
  }
  if (!form.periodStart || !form.periodEnd) {
    return uni.showToast({ title: '请选择结算周期', icon: 'none' })
  }
  if (form.periodEnd < form.periodStart) {
    return uni.showToast({ title: '结束日期需晚于开始日期', icon: 'none' })
  }
  if (form.periodEnd > todayStr) {
    return uni.showToast({ title: '结算周期不能包含未来日期', icon: 'none' })
  }
  if (!form.deductionDetail.trim()) {
    return uni.showToast({ title: '请填写扣除明细（无扣除填「无」）', icon: 'none' })
  }
  submitting.value = true
  try {
    await createSalary({
      employmentId: form.employmentId,
      periodStart: form.periodStart,
      periodEnd: form.periodEnd,
      deductionAmount: Number(form.deductionAmount || 0),
      deductionDetail: form.deductionDetail.trim()
    })
    uni.showToast({ title: '结算单已创建', icon: 'success' })
    createVisible.value = false
    load(true)
  } catch (e) { /* toast 已抛 */ } finally {
    submitting.value = false
  }
}

function doSubmit(row) {
  uni.showModal({
    title: '提交审核',
    content: `确认将「${row.jobName} · ${row.studentName}」结算单提交管理员审核吗？`,
    confirmText: '提交',
    success: async (r) => {
      if (!r.confirm) return
      try {
        await submitSalary(row.id)
        uni.showToast({ title: '已提交审核', icon: 'success' })
        load(true)
      } catch (e) { /* toast 已抛 */ }
    }
  })
}

onShow(() => {
  if (!guardPage('/pages/employer/salary')) return
  load(true)
})
</script>

<style lang="scss" scoped>
.page {
  min-height: 100vh;
  padding: 24rpx 24rpx 160rpx;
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
.sal-student { display: block; margin-top: 6rpx; font-size: 24rpx; color: $info; }
.sal-tag { font-size: 22rpx; padding: 4rpx 14rpx; border-radius: $radius-round; }
.tag-待提交, .tag-待管理员审核 { background: #FDF3DD; color: $cream-deep; }
.tag-已审核待发放 { background: $primary-soft; color: $primary-deep; }
.tag-已发放 { background: #E8F3EC; color: $vine; }
.tag-申诉中 { background: #FBE9E8; color: $danger; }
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
.sal-actions { margin-top: 18rpx; }
.sal-btn {
  height: 76rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #C3ADE8 0%, #AE96DC 100%);
  border-radius: $radius-round;
}
.sal-btn-text { font-size: 26rpx; color: #fff; letter-spacing: 2rpx; }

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
.picker-box.half { flex: 1; }
.period-row { display: flex; align-items: center; gap: 16rpx; }
.period-sep { font-size: 26rpx; color: $info; }
.field-input {
  background: $card-bg;
  border: 1rpx solid rgba(174, 150, 220, 0.15);
  border-radius: $radius-base;
  padding: 20rpx 24rpx;
  font-size: 26rpx;
  color: $ink;
}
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
