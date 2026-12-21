<template>
  <view class="page">
    <view class="head-row">
      <text class="page-title">劳动纠纷</text>
      <view class="btn-grad add-btn" @click="openCreate">
        <uni-icons type="plusempty" :size="18" color="#fff" />
        <text class="add-btn-text">发起纠纷</text>
      </view>
    </view>

    <view v-if="loading" class="loading"><text class="loading-text">加载中...</text></view>
    <EmptyState v-else-if="list.length === 0" text="暂无纠纷记录" />
    <view v-else class="dp-list">
      <view v-for="row in list" :key="row.id" class="dp-card" @click="toggleDetail(row.id)">
        <view class="dp-head">
          <view class="dp-job-wrap">
            <text class="dp-job">{{ row.jobName || '未关联岗位' }}</text>
            <text class="dp-type">{{ disputeTypeLabel(row.disputeType) }}</text>
          </view>
          <text class="dp-tag" :class="'tag-' + disputeStatus(row.status)">{{ disputeStatus(row.status) }}</text>
        </view>
        <view class="dp-opponent">对方：{{ row.counterpartName || '-' }}</view>
        <text class="dp-desc">{{ row.description }}</text>
        <view class="dp-meta">
          <text class="dp-meta-item">{{ fmtTime(row.createTime) }}</text>
          <text v-if="row.depositFrozen" class="dp-frozen">保证金已冻结</text>
        </view>

        <!-- 详情 -->
        <view v-if="expanded === row.id" class="dp-detail">
          <view v-if="row.partyStatement" class="dp-block">
            <text class="dp-block-label">对方说明</text>
            <text class="dp-block-text">{{ row.partyStatement }}</text>
          </view>
          <view v-if="row.mediationRecord" class="dp-block">
            <text class="dp-block-label">调解记录</text>
            <text class="dp-block-text">{{ row.mediationRecord }}</text>
          </view>
          <view v-if="row.resolution" class="dp-block">
            <text class="dp-block-label">处理结论</text>
            <text class="dp-block-text">{{ disputeResolutionLabel(row.resolution) }}</text>
          </view>
          <view
            v-if="canStatement(row)"
            class="btn-grad statement-btn"
            @click.stop="openStatement(row)"
          >
            <text class="statement-btn-text">提交我的说明</text>
          </view>
        </view>
      </view>
    </view>
    <view v-if="list.length > 0 && hasMore" class="load-more" @click="loadMore">
      <text class="load-more-text">加载更多</text>
    </view>

    <!-- 发起纠纷弹层 -->
    <view v-if="createVisible" class="mask" @click="createVisible = false">
      <view class="sheet" @click.stop>
        <view class="sheet-head">
          <text class="sheet-title">发起纠纷</text>
          <text class="sheet-close" @click="createVisible = false"><uni-icons type="closeempty" :size="20" color="#8B839B" /></text>
        </view>
        <view class="sheet-body">
          <view class="field">
            <text class="field-label">关联雇佣（可选）</text>
            <picker :range="employments" range-key="jobName" @change="pickEmployment">
              <view class="picker-box">
                <text :class="{ placeholder: !form.employmentId }">{{ employmentText }}</text>
                <uni-icons type="right" :size="14" color="#8B839B" />
              </view>
            </picker>
          </view>
          <view class="field">
            <text class="field-label">纠纷类型</text>
            <picker :range="typeOptions" range-key="label" @change="pickType">
              <view class="picker-box">
                <text :class="{ placeholder: !form.disputeType }">{{ typeText }}</text>
                <uni-icons type="right" :size="14" color="#8B839B" />
              </view>
            </picker>
          </view>
          <view class="field">
            <text class="field-label">纠纷描述</text>
            <textarea v-model="form.description" class="field-input area" placeholder="请描述纠纷情况" maxlength="500" />
          </view>
        </view>
        <view class="sheet-foot">
          <view class="submit-btn" :class="{ disabled: submitting }" @click="submitCreate">
            <text class="submit-btn-text">{{ submitting ? '提交中...' : '提交纠纷' }}</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 提交说明弹层 -->
    <view v-if="statementVisible" class="mask" @click="statementVisible = false">
      <view class="sheet" @click.stop>
        <view class="sheet-head">
          <text class="sheet-title">提交说明</text>
          <text class="sheet-close" @click="statementVisible = false"><uni-icons type="closeempty" :size="20" color="#8B839B" /></text>
        </view>
        <view class="sheet-body">
          <view class="field">
            <text class="field-label">我的说明</text>
            <textarea v-model="statementText" class="field-input area" placeholder="请说明你的情况" maxlength="500" />
          </view>
        </view>
        <view class="sheet-foot">
          <view class="submit-btn" :class="{ disabled: submitting }" @click="doSubmitStatement">
              <text class="submit-btn-text">{{ submitting ? '提交中...' : '提交说明' }}</text>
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
import { listDisputes, createDispute, submitStatement } from '@/api/dispute'
import { getEmployments } from '@/api/employment'
import { getUserInfo } from '@/utils/auth'
import { disputeStatus, disputeTypeLabel, fmtTime, disputeResolutionLabel } from '@/utils/dict'
import { guardPage } from '@/utils/guard'

const DISPUTE_TYPES = [
  { value: 'WAGE_ARREARS', label: '工资拖欠' },
  { value: 'JOB_MISMATCH', label: '岗位不符' },
  { value: 'WORK_TIME_ABNORMAL', label: '工时异常' },
  { value: 'MALICIOUS_EVAL', label: '恶意评价' },
  { value: 'OTHER', label: '其他' }
]

const myRole = getUserInfo()?.userType || ''

const list = ref([])
const loading = ref(false)
const page = ref(1)
const size = 10
const hasMore = ref(true)
const expanded = ref(null)

const employments = ref([])
const createVisible = ref(false)
const statementVisible = ref(false)
const submitting = ref(false)
const statementTarget = ref(null)
const statementText = ref('')

const form = reactive({
  employmentId: null,
  disputeType: '',
  description: ''
})

const typeOptions = DISPUTE_TYPES
const typeText = computed(() => DISPUTE_TYPES.find((x) => x.value === form.disputeType)?.label || '请选择类型')
const employmentText = computed(() => {
  const e = employments.value.find((x) => x.id === form.employmentId)
  return e ? e.jobName : '不关联（选填）'
})

function canStatement(row) {
  if (row.status !== 'PENDING' && row.status !== 'PROCESSING') return false
  if (row.partyStatement) return false
  if (!row.employmentId) return false
  if (myRole === 'STUDENT' && row.initiatorType === 'EMPLOYER') return true
  if (myRole === 'EMPLOYER' && row.initiatorType === 'STUDENT') return true
  return false
}

function toggleDetail(id) {
  expanded.value = expanded.value === id ? null : id
}

async function load(reset) {
  if (reset) { page.value = 1; list.value = [] }
  loading.value = true
  try {
    const res = await listDisputes({ page: page.value, size })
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
    const res = await getEmployments({ page: 1, size: 100 })
    employments.value = res.data.records || []
    form.employmentId = employments.value[0]?.id || null
    form.disputeType = 'WAGE_ARREARS'
    form.description = ''
    createVisible.value = true
  } catch (e) { /* toast 已抛 */ }
}

function pickEmployment(e) {
  form.employmentId = employments.value[e.detail.value]?.id || null
}

function pickType(e) {
  form.disputeType = DISPUTE_TYPES[e.detail.value]?.value || ''
}

async function submitCreate() {
  if (!form.disputeType) {
    return uni.showToast({ title: '请选择纠纷类型', icon: 'none' })
  }
  if (!form.description.trim()) {
    return uni.showToast({ title: '请填写纠纷描述', icon: 'none' })
  }
  submitting.value = true
  try {
    await createDispute({ ...form })
    uni.showToast({ title: '纠纷已提交', icon: 'success' })
    createVisible.value = false
    load(true)
  } catch (e) { /* toast 已抛 */ } finally {
    submitting.value = false
  }
}

function openStatement(row) {
  statementTarget.value = row
  statementText.value = ''
  statementVisible.value = true
}

async function doSubmitStatement() {
  if (!statementText.value.trim()) {
    return uni.showToast({ title: '请填写说明内容', icon: 'none' })
  }
  submitting.value = true
  try {
    await submitStatement(statementTarget.value.id, { partyStatement: statementText.value })
    uni.showToast({ title: '说明已提交', icon: 'success' })
    statementVisible.value = false
    load(true)
  } catch (e) { /* toast 已抛 */ } finally {
    submitting.value = false
  }
}

onShow(() => {
  if (!guardPage('/pages/dispute/list')) return
  load(true)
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

.dp-list { display: flex; flex-direction: column; gap: 20rpx; }
.dp-card {
  background: $card-bg;
  border-radius: $radius-card;
  padding: 24rpx 28rpx;
  box-shadow: $shadow-sm;
}
.dp-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16rpx;
}
.dp-job-wrap { flex: 1; }
.dp-job { font-size: 28rpx; font-weight: 600; color: $ink; }
.dp-type { margin-left: 12rpx; font-size: 22rpx; color: $info; }
.dp-tag { font-size: 22rpx; padding: 4rpx 14rpx; border-radius: $radius-round; }
.tag-待受理 { background: #FDF3DD; color: $cream-deep; }
.tag-处理中 { background: $primary-soft; color: $primary-deep; }
.tag-已解决 { background: #E8F3EC; color: $vine; }
.dp-opponent { margin-top: 8rpx; font-size: 24rpx; color: $info; }
.dp-desc { display: block; margin-top: 10rpx; font-size: 26rpx; color: $ink; line-height: 1.6; }
.dp-meta {
  margin-top: 12rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.dp-meta-item { font-size: 22rpx; color: $info; }
.dp-frozen { font-size: 22rpx; color: $danger; }
.dp-detail {
  margin-top: 16rpx;
  padding-top: 16rpx;
  border-top: 1rpx dashed rgba(174, 150, 220, 0.3);
  display: flex;
  flex-direction: column;
  gap: 14rpx;
}
.dp-block { display: flex; flex-direction: column; gap: 6rpx; }
.dp-block-label { font-size: 22rpx; color: $info; }
.dp-block-text { font-size: 24rpx; color: $ink-2; line-height: 1.6; }
.statement-btn {
  height: 72rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  margin-top: 6rpx;
}
.statement-btn-text { font-size: 26rpx; color: #fff; letter-spacing: 2rpx; }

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
