<template>
  <view class="page">
    <!-- 信誉分概览 -->
    <view class="score-card">
      <view class="score-left">
        <view class="score-num-row">
          <text class="score-num">{{ fmtScore(currentScore) }}</text>
          <text class="score-total">/ 5.0</text>
        </view>
        <text class="score-label">当前信誉分</text>
      </view>
      <view class="score-tip">
        <text class="score-tip-line">完成雇佣后可双向评价（1-5 分）</text>
        <text class="score-tip-line">评分 ≥4 信誉 +2 ｜ 3 分不变 ｜ ≤2 信誉 -3</text>
      </view>
    </view>

    <!-- 快捷操作 -->
    <view class="quick-row">
      <view class="quick-item" @click="openEvaluate">
        <view class="bubble quick-bubble">
          <uni-icons type="star-filled" :size="22" color="#7B63B8" />
        </view>
        <text class="quick-text">去评价</text>
      </view>
      <view class="quick-item" @click="scrollTo('records')">
        <view class="bubble quick-bubble">
          <uni-icons type="paper" :size="22" color="#7B63B8" />
        </view>
        <text class="quick-text">变动明细</text>
      </view>
      <view class="quick-item" @click="scrollTo('evaluations')">
        <view class="bubble quick-bubble">
          <uni-icons type="chat" :size="22" color="#7B63B8" />
        </view>
        <text class="quick-text">收到的评价</text>
      </view>
      <view class="quick-item" @click="scrollTo('arbitrations')">
        <view class="bubble quick-bubble">
          <uni-icons type="flag" :size="22" color="#7B63B8" />
        </view>
        <text class="quick-text">我的仲裁</text>
      </view>
    </view>

    <!-- 变动明细 -->
    <view class="section" id="records">
      <view class="section-title-row">
        <text class="section-title">信誉变动明细</text>
      </view>
      <view v-if="records.length === 0" class="empty-box">
        <text class="empty-text">暂无变动记录</text>
      </view>
      <view v-else class="record-list">
        <view v-for="(r, i) in records.slice(0, 8)" :key="i" class="record-item">
          <view class="record-type">{{ reputationChange(r.changeType) }}</view>
          <text class="record-score" :class="r.changeScore < 0 ? 'down' : 'up'">
            {{ r.changeScore > 0 ? '+' : '' }}{{ fmtScore(r.changeScore) }}
          </text>
          <text class="record-after">{{ fmtScore(r.score) }}</text>
          <text class="record-time">{{ fmtTime(r.createTime) }}</text>
        </view>
      </view>
    </view>

    <!-- 我收到的评价 -->
    <view class="section" id="evaluations">
      <view class="section-title-row">
        <text class="section-title">我收到的评价</text>
      </view>
      <view v-if="evaluations.length === 0" class="empty-box">
        <text class="empty-text">暂无评价</text>
      </view>
      <view v-else class="eval-list">
        <view v-for="e in evaluations" :key="e.id" class="eval-card" @click="viewEval(e)">
          <view class="eval-head">
            <view class="eval-job-wrap">
              <text class="eval-job">{{ e.jobName }}</text>
              <text class="eval-from">{{ e.evaluatorName }}</text>
            </view>
            <view class="eval-right">
              <text class="eval-avg">{{ fmtScore(e.avgScore) }}</text>
              <text class="eval-tag" :class="'tag-' + evaluationStatus(e.status)">{{ evaluationStatus(e.status) }}</text>
            </view>
          </view>
          <text class="eval-content">{{ e.content || '（无评语）' }}</text>
        </view>
      </view>
    </view>

    <!-- 我发起的仲裁 -->
    <view class="section" id="arbitrations">
      <view class="section-title-row">
        <text class="section-title">我发起的仲裁</text>
      </view>
      <view v-if="arbitrations.length === 0" class="empty-box">
        <text class="empty-text">暂无仲裁记录</text>
      </view>
      <view v-else class="arb-list">
        <view v-for="a in arbitrations" :key="a.id" class="arb-card">
          <view class="arb-head">
            <text class="arb-job">{{ a.jobName }}</text>
            <text class="arb-tag" :class="'tag-' + arbitrationStatus(a.status)">{{ arbitrationStatus(a.status) }}</text>
          </view>
          <view class="arb-opponent">对方：{{ a.targetName }}</view>
          <text class="arb-reason">{{ a.reason }}</text>
          <text v-if="a.adminRemark" class="arb-remark">处理说明：{{ a.adminRemark }}</text>
        </view>
      </view>
    </view>

    <!-- 评价详情弹层 -->
    <view v-if="evalDetail" class="mask" @click="evalDetail = null">
      <view class="sheet" @click.stop>
        <view class="sheet-head">
          <text class="sheet-title">评价详情</text>
          <text class="sheet-close" @click="evalDetail = null"><uni-icons type="closeempty" :size="20" color="#8B839B" /></text>
        </view>
        <view class="sheet-body">
          <view class="detail-score">{{ fmtScore(evalDetail.avgScore) }}</view>
          <view v-for="d in dimsOf(evalDetail)" :key="d.label" class="dim-row">
            <text class="dim-label">{{ d.label }}</text>
            <view class="stars">
              <uni-icons
                v-for="s in 5"
                :key="s"
                :type="s <= d.value ? 'star-filled' : 'star'"
                :size="18"
                :color="s <= d.value ? '#E7C783' : '#D8D2E4'"
              />
            </view>
          </view>
          <view class="detail-content">{{ evalDetail.content || '（无评语）' }}</view>
        </view>
        <view class="sheet-foot">
          <view v-if="evalDetail.status === 'VALID'" class="submit-btn danger" @click="openArbitration">
            <text class="submit-btn-text">对此评价发起仲裁</text>
          </view>
          <view v-else class="submit-btn disabled">
            <text class="submit-btn-text">该评价不可仲裁</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 提交评价弹层 -->
    <view v-if="evalFormVisible" class="mask" @click="evalFormVisible = false">
      <view class="sheet" @click.stop>
        <view class="sheet-head">
          <text class="sheet-title">提交评价</text>
          <text class="sheet-close" @click="evalFormVisible = false"><uni-icons type="closeempty" :size="20" color="#8B839B" /></text>
        </view>
        <view class="sheet-body">
          <view class="field">
            <text class="field-label">选择雇佣</text>
            <picker :range="employments" range-key="jobName" @change="pickEmployment">
              <view class="picker-box">
                <text :class="{ placeholder: !evalForm.employmentId }">{{ employmentText }}</text>
                <uni-icons type="right" :size="14" color="#8B839B" />
              </view>
            </picker>
          </view>
          <view v-for="dim in evalDims" :key="dim.key" class="field">
            <text class="field-label">{{ dim.label }}</text>
            <view class="stars big">
              <uni-icons
                v-for="s in 5"
                :key="s"
                :type="s <= evalForm[dim.key] ? 'star-filled' : 'star'"
                :size="32"
                :color="s <= evalForm[dim.key] ? '#E7C783' : '#D8D2E4'"
                @click="evalForm[dim.key] = s"
              />
            </view>
          </view>
          <view class="field">
            <text class="field-label">评语</text>
            <textarea v-model="evalForm.content" class="field-input area" placeholder="写点评价内容（选填）" maxlength="200" />
          </view>
        </view>
        <view class="sheet-foot">
          <view class="submit-btn" :class="{ disabled: submitting }" @click="submitEvaluation">
            <text class="submit-btn-text">{{ submitting ? '提交中...' : '提交评价' }}</text>
          </view>
        </view>
      </view>
    </view>

    <!-- 仲裁弹层 -->
    <view v-if="arbVisible" class="mask" @click="arbVisible = false">
      <view class="sheet" @click.stop>
        <view class="sheet-head">
          <text class="sheet-title">发起仲裁</text>
          <text class="sheet-close" @click="arbVisible = false"><uni-icons type="closeempty" :size="20" color="#8B839B" /></text>
        </view>
        <view class="sheet-body">
          <view class="info-line">
            <text class="info-label">评价对象</text>
            <text class="info-value">{{ evalDetail ? evalDetail.jobName + ' · ' + evalDetail.evaluatorName : '-' }}</text>
          </view>
          <view class="field">
            <text class="field-label">仲裁理由</text>
            <textarea v-model="arbForm.reason" class="field-input area" placeholder="说明对该评价的异议" maxlength="300" />
          </view>
        </view>
        <view class="sheet-foot">
          <view class="submit-btn" :class="{ disabled: submitting }" @click="submitArbitration">
            <text class="submit-btn-text">{{ submitting ? '提交中...' : '提交仲裁' }}</text>
          </view>
        </view>
      </view>
    </view>
  </view>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import { getMyReputation, getEvaluations, createEvaluation, getArbitrations, createArbitration } from '@/api/reputation'
import { getEmployments } from '@/api/employment'
import { evaluationStatus, arbitrationStatus, fmtTime } from '@/utils/dict'
import { guardPage } from '@/utils/guard'

const currentScore = ref('5.0')
const records = ref([])
const evaluations = ref([])
const arbitrations = ref([])
const employments = ref([])

const evalDetail = ref(null)
const evalFormVisible = ref(false)
const arbVisible = ref(false)
const submitting = ref(false)

const evalForm = reactive({
  employmentId: null,
  dimWorkArrange: 5,
  dimSalaryTimely: 5,
  dimEnvironment: 5,
  dimCommunication: 5,
  content: ''
})

const arbForm = reactive({ reason: '' })

const STUDENT_DIMS = [
  { key: 'dimWorkArrange', label: '工作安排' },
  { key: 'dimSalaryTimely', label: '工资及时' },
  { key: 'dimEnvironment', label: '工作环境' },
  { key: 'dimCommunication', label: '沟通顺畅' }
]
const RECEIVED_DIMS = [
  { key: 'dimAttitude', label: '工作态度' },
  { key: 'dimAttendance', label: '出勤情况' },
  { key: 'dimQuality', label: '完成质量' }
]
const evalDims = STUDENT_DIMS

const fmtScore = (v) => (v == null ? '0.0' : Number(v).toFixed(1))

const REPUTATION_CHANGE_MAP = {
  INIT: '初始',
  EVALUATION: '评价变动',
  ARBITRATION_PASS: '仲裁通过',
  ADMIN_ADJUST: '管理员调整',
  PENALTY: '违规惩罚'
}
const reputationChange = (s) => REPUTATION_CHANGE_MAP[s] || s || '-'

const employmentText = computed(() => {
  const e = employments.value.find((x) => x.id === evalForm.employmentId)
  return e ? `${e.jobName} · ${e.unitName}` : '请选择雇佣记录'
})

function dimsOf(e) {
  return RECEIVED_DIMS.filter((d) => e[d.key] != null).map((d) => ({ label: d.label, value: e[d.key] }))
}

async function load() {
  try {
    const [repRes, evalRes, arbRes] = await Promise.all([
      getMyReputation(),
      getEvaluations({ page: 1, size: 50 }),
      getArbitrations({ page: 1, size: 50 })
    ])
    const rep = repRes.data || {}
    currentScore.value = fmtScore(rep.currentScore)
    records.value = rep.records || []
    evaluations.value = evalRes.data.records || []
    arbitrations.value = arbRes.data.records || []
  } catch (e) { /* toast 已抛 */ }
}

async function openEvaluate() {
  try {
    const res = await getEmployments({ page: 1, size: 100 })
    employments.value = res.data.records || []
    if (!employments.value.length) {
      return uni.showToast({ title: '暂无可以评价的雇佣记录', icon: 'none' })
    }
    evalForm.employmentId = employments.value[0].id
    evalForm.dimWorkArrange = 5
    evalForm.dimSalaryTimely = 5
    evalForm.dimEnvironment = 5
    evalForm.dimCommunication = 5
    evalForm.content = ''
    evalFormVisible.value = true
  } catch (e) { /* toast 已抛 */ }
}

function pickEmployment(e) {
  evalForm.employmentId = employments.value[e.detail.value]?.id || null
}

async function submitEvaluation() {
  if (!evalForm.employmentId) {
    return uni.showToast({ title: '请选择雇佣记录', icon: 'none' })
  }
  submitting.value = true
  try {
    await createEvaluation({ ...evalForm })
    uni.showToast({ title: '评价已提交', icon: 'success' })
    evalFormVisible.value = false
    load()
  } catch (e) { /* toast 已抛 */ } finally {
    submitting.value = false
  }
}

function viewEval(e) {
  evalDetail.value = e
  arbForm.reason = ''
}

function openArbitration() {
  evalDetail.value = null
  arbVisible.value = true
}

async function submitArbitration() {
  if (!arbForm.reason.trim()) {
    return uni.showToast({ title: '请填写仲裁理由', icon: 'none' })
  }
  submitting.value = true
  try {
    await createArbitration({ evaluationId: evalDetail.value.id, reason: arbForm.reason })
    uni.showToast({ title: '仲裁已提交', icon: 'success' })
    arbVisible.value = false
    evalDetail.value = null
    load()
  } catch (e) { /* toast 已抛 */ } finally {
    submitting.value = false
  }
}

function scrollTo(id) {
  uni.pageScrollTo({ selector: `#${id}`, duration: 300 })
}

onShow(() => {
  if (!guardPage('/pages/reputation/index')) return
  load()
})
</script>

<style lang="scss" scoped>
.page {
  min-height: 100vh;
  padding: 24rpx 24rpx 60rpx;
}

.score-card {
  display: flex;
  align-items: center;
  gap: 32rpx;
  padding: 36rpx 32rpx;
  background: linear-gradient(135deg, #C3ADE8 0%, #AE96DC 100%);
  border-radius: 28rpx;
  box-shadow: 0 12rpx 40rpx rgba(174, 150, 220, 0.35);
}
.score-left { flex-shrink: 0; }
.score-num-row { display: flex; align-items: baseline; }
.score-num { font-size: 72rpx; font-weight: 700; color: #fff; font-variant-numeric: tabular-nums; }
.score-total { font-size: 26rpx; color: rgba(255, 255, 255, 0.8); }
.score-label { margin-top: 4rpx; font-size: 22rpx; color: rgba(255, 255, 255, 0.9); }
.score-tip { display: flex; flex-direction: column; gap: 8rpx; }
.score-tip-line { font-size: 22rpx; color: rgba(255, 255, 255, 0.92); line-height: 1.5; }

.quick-row {
  display: flex;
  gap: 16rpx;
  margin: 24rpx 0;
}
.quick-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 10rpx;
  padding: 24rpx 0;
  background: $card-bg;
  border-radius: $radius-card;
  box-shadow: $shadow-sm;
}
.quick-bubble {
  width: 76rpx;
  height: 76rpx;
  background: $primary-soft;
}
.quick-text { font-size: 22rpx; color: $ink-2; }

.section { margin-top: 8rpx; }
.section-title-row { margin: 24rpx 4rpx 16rpx; }
.section-title { font-size: 30rpx; font-weight: 700; color: $ink; }
.empty-box { padding: 48rpx 0; text-align: center; }
.empty-text { font-size: 24rpx; color: $info; }

.record-list { display: flex; flex-direction: column; }
.record-item {
  display: flex;
  align-items: center;
  gap: 16rpx;
  padding: 20rpx 24rpx;
  background: $card-bg;
  border-radius: $radius-base;
  margin-bottom: 12rpx;
  box-shadow: $shadow-sm;
}
.record-type { flex: 1; font-size: 24rpx; color: $ink; }
.record-score { font-size: 26rpx; font-weight: 700; font-variant-numeric: tabular-nums; }
.record-score.up { color: $vine; }
.record-score.down { color: $danger; }
.record-after { font-size: 24rpx; color: $info; font-variant-numeric: tabular-nums; }
.record-time { font-size: 22rpx; color: $info; }

.eval-list { display: flex; flex-direction: column; gap: 16rpx; }
.eval-card {
  background: $card-bg;
  border-radius: $radius-card;
  padding: 24rpx 28rpx;
  box-shadow: $shadow-sm;
}
.eval-head {
  display: flex;
  align-items: flex-start;
  justify-content: space-between;
  gap: 16rpx;
}
.eval-job-wrap { flex: 1; }
.eval-job { font-size: 28rpx; font-weight: 600; color: $ink; }
.eval-from { display: block; margin-top: 6rpx; font-size: 22rpx; color: $info; }
.eval-right { display: flex; flex-direction: column; align-items: flex-end; gap: 8rpx; }
.eval-avg { font-size: 32rpx; font-weight: 700; color: $cream-deep; font-variant-numeric: tabular-nums; }
.eval-tag { font-size: 20rpx; padding: 4rpx 12rpx; border-radius: $radius-round; }
.tag-有效 { background: #E8F3EC; color: $vine; }
.tag-无效 { background: #F1EEF5; color: $info; }
.tag-仲裁中 { background: #FDF3DD; color: $cream-deep; }
.eval-content { display: block; margin-top: 14rpx; font-size: 24rpx; color: $ink-2; line-height: 1.6; }

.arb-list { display: flex; flex-direction: column; gap: 16rpx; }
.arb-card {
  background: $card-bg;
  border-radius: $radius-card;
  padding: 24rpx 28rpx;
  box-shadow: $shadow-sm;
}
.arb-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}
.arb-job { font-size: 26rpx; font-weight: 600; color: $ink; }
.arb-tag { font-size: 20rpx; padding: 4rpx 12rpx; border-radius: $radius-round; }
.tag-待审核 { background: #FDF3DD; color: $cream-deep; }
.tag-通过 { background: #E8F3EC; color: $vine; }
.tag-驳回 { background: #FBE9E8; color: $danger; }
.arb-opponent { margin-top: 8rpx; font-size: 22rpx; color: $info; }
.arb-reason { display: block; margin-top: 8rpx; font-size: 24rpx; color: $ink-2; line-height: 1.6; }
.arb-remark { display: block; margin-top: 8rpx; font-size: 22rpx; color: $warning; }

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
.detail-score { text-align: center; font-size: 64rpx; font-weight: 700; color: $cream-deep; }
.dim-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 14rpx 20rpx;
  background: $card-bg;
  border-radius: $radius-base;
}
.dim-label { font-size: 26rpx; color: $ink-2; }
.stars { display: flex; gap: 6rpx; }
.stars.big { gap: 12rpx; }
.detail-content { font-size: 26rpx; color: $ink; line-height: 1.6; }
.info-line { display: flex; gap: 16rpx; }
.info-label { font-size: 26rpx; color: $info; flex-shrink: 0; width: 140rpx; }
.info-value { font-size: 26rpx; color: $ink; }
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
.submit-btn.danger { background: linear-gradient(135deg, #F0B5B0 0%, #E2706A 100%); }
.submit-btn.disabled { opacity: 0.6; }
.submit-btn-text { font-size: 30rpx; color: #fff; letter-spacing: 4rpx; }
</style>
