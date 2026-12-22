<template>
  <view class="page" v-if="job">
    <view class="hero">
      <view class="hero-dots"></view>
      <view class="hero-cat">{{ job.categoryName || '未分类' }}</view>
      <view class="hero-name">{{ job.jobName }}</view>
      <view class="hero-unit">
        <uni-icons type="flag" :size="15" color="rgba(255,255,255,0.9)" />
        <text class="hero-unit-text">{{ job.unitName || '-' }}</text>
      </view>
    </view>

    <view class="card salary-card">
      <view class="salary-box">
        <text class="cur">¥</text>
        <text class="num">{{ fmt(job.salaryStandard) }}</text>
        <text class="unit2">/ {{ settleLabel(job.settlementType) }}</text>
      </view>
      <view class="salary-meta">
        <view class="sm-item">
          <text class="sm-label">招募人数</text>
          <text class="sm-value">{{ job.recruitCount }} 人</text>
        </view>
        <view class="sm-item">
          <text class="sm-label">已录用</text>
          <text class="sm-value">{{ job.hiredCount || 0 }} 人</text>
        </view>
        <view class="sm-item">
          <text class="sm-label">工作强度</text>
          <text class="sm-value">{{ intensityLabel(job.workIntensity) }}</text>
        </view>
      </view>
    </view>

    <view class="card info-card">
      <view class="info-row">
        <uni-icons type="location" :size="17" color="#7B63B8" />
        <text class="info-label">工作地点</text>
        <text class="info-value">{{ job.workLocation || '-' }}</text>
      </view>
      <view class="info-row">
        <uni-icons type="clock" :size="17" color="#7B63B8" />
        <text class="info-label">工作时间</text>
        <text class="info-value">{{ job.workTimeDesc || '-' }}</text>
      </view>
      <view class="info-row" v-if="job.genderNote">
        <uni-icons type="person" :size="17" color="#7B63B8" />
        <text class="info-label">性别要求</text>
        <text class="info-value">{{ job.genderNote }}</text>
      </view>
      <view class="info-row" v-if="job.suitableMajor">
        <uni-icons type="briefcase" :size="17" color="#7B63B8" />
        <text class="info-label">适合专业</text>
        <text class="info-value">{{ job.suitableMajor }}</text>
      </view>
      <view class="info-row" v-if="job.depositAmount">
        <uni-icons type="wallet" :size="17" color="#7B63B8" />
        <text class="info-label">保证金</text>
        <text class="info-value">¥{{ fmt(job.depositAmount) }}</text>
      </view>
    </view>

    <view class="card block-card" v-if="job.workContent">
      <text class="block-title">工作内容</text>
      <text class="block-text">{{ job.workContent }}</text>
    </view>

    <view class="card block-card" v-if="job.requirements">
      <text class="block-title">岗位要求</text>
      <text class="block-text">{{ job.requirements }}</text>
    </view>

    <view class="card block-card" v-if="job.skillTags">
      <text class="block-title">技能标签</text>
      <view class="tag-row">
        <text v-for="t in skillTags" :key="t" class="skill-tag">{{ t }}</text>
      </view>
    </view>

    <view class="card block-card" v-if="job.envDescription">
      <text class="block-title">环境描述</text>
      <text class="block-text">{{ job.envDescription }}</text>
    </view>

    <view class="bottom-bar">
      <view class="bar-fav" :class="{ faved: job.favorite }" @click="toggleFav">
        <uni-icons :type="job.favorite ? 'star-filled' : 'star'" :size="24" :color="job.favorite ? '#E7C783' : '#8B839B'" />
        <text class="bar-fav-text">{{ job.favorite ? '已收藏' : '收藏' }}</text>
      </view>
      <view v-if="canApply" class="bar-btn" @click="openApply">
        <text class="bar-btn-text">立即报名</text>
      </view>
      <view v-else class="bar-btn disabled">
        <text class="bar-btn-text">{{ applyBtnText }}</text>
      </view>
    </view>

    <!-- 报名弹层 -->
    <view v-if="applyVisible" class="mask" @click="closeApply">
      <view class="sheet" @click.stop>
        <view class="sheet-head">
          <text class="sheet-title">报名申请</text>
          <text class="sheet-close" @click="closeApply"><uni-icons type="closeempty" :size="20" color="#8B839B" /></text>
        </view>
        <view class="sheet-body">
          <view class="field">
            <text class="field-label">申请理由</text>
            <textarea v-model="applyForm.applyReason" class="field-input area" placeholder="简单介绍你为什么想应聘这个岗位" maxlength="200" />
          </view>
          <view class="field">
            <text class="field-label">个人优势</text>
            <textarea v-model="applyForm.personalStrengths" class="field-input area" placeholder="你的特长、经验或相关技能" maxlength="200" />
          </view>
          <view class="field">
            <text class="field-label">可工作时间</text>
            <input v-model="applyForm.freeTime" class="field-input" placeholder="例如：周一至周五下午 3 点后" maxlength="100" />
          </view>
        </view>
        <view class="sheet-foot">
          <view class="submit-btn" :class="{ disabled: submitting }" @click="submitApply">
            <text class="submit-btn-text">{{ submitting ? '提交中...' : '提交报名' }}</text>
          </view>
        </view>
      </view>
    </view>
  </view>

  <view v-else-if="loadError" class="loading-page">
    <text class="loading-text">{{ loadError }}</text>
    <view class="retry-btn" @click="loadDetail(jobId)"><text>重新加载</text></view>
  </view>
  <view v-else class="loading-page">
    <text class="loading-text">加载中...</text>
  </view>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { onLoad, onShow } from '@dcloudio/uni-app'
import { getJob, favJob, unfavJob } from '@/api/job'
import { createApplication } from '@/api/application'
import { fmtMoney, settleLabel, intensityLabel, appStatus as appStatusLabel } from '@/utils/dict'
import { guardPage } from '@/utils/guard'

const job = ref(null)
const loadError = ref('')
const applyVisible = ref(false)
const submitting = ref(false)

const applyForm = reactive({
  applyReason: '',
  personalStrengths: '',
  freeTime: ''
})

const fmt = (v) => fmtMoney(v)

const skillTags = computed(() => {
  if (!job.value || !job.value.skillTags) return []
  return String(job.value.skillTags).split(/[,，、\s]+/).filter(Boolean)
})

const REAPPLICABLE = ['CANCELLED', 'UNIT_REJECTED']

const isFull = computed(() => {
  if (!job.value) return false
  return Number(job.value.hiredCount || 0) >= Number(job.value.recruitCount || 0)
})

const canApply = computed(() => {
  if (!job.value) return false
  if (job.value.status !== 'PUBLISHED' || isFull.value) return false
  return !job.value.applyStatus || REAPPLICABLE.includes(job.value.applyStatus)
})

const applyBtnText = computed(() => {
  if (!job.value) return '报名'
  if (job.value.status !== 'PUBLISHED') return '该岗位已下线'
  if (isFull.value) return '名额已满'
  if (!job.value.applyStatus) return '立即报名'
  if (REAPPLICABLE.includes(job.value.applyStatus)) return '重新报名'
  if (job.value.applyStatus === 'APPEALING') return '申诉中'
  return appStatusLabel(job.value.applyStatus) || '已报名'
})

const jobId = ref(null)
onLoad((options) => {
  jobId.value = options && options.id
})

onShow(() => {
  if (!guardPage('/pages/jobs/detail')) return
  if (jobId.value) loadDetail(jobId.value)
})

async function loadDetail(id) {
  loadError.value = ''
  if (!id) { loadError.value = '岗位不存在'; return }
  try {
    const res = await getJob(id)
    job.value = res.data
  } catch (e) {
    loadError.value = '岗位加载失败，请重试'
  }
}

async function toggleFav() {
  if (!job.value) return
  try {
    if (job.value.favorite) {
      await unfavJob(job.value.id)
      job.value.favorite = false
    } else {
      await favJob({ jobId: job.value.id })
      job.value.favorite = true
    }
    uni.showToast({ title: job.value.favorite ? '已收藏' : '已取消收藏', icon: 'none' })
  } catch (e) {
    /* toast 已抛出 */
  }
}

function openApply() {
  applyVisible.value = true
}

function closeApply() {
  applyVisible.value = false
}

async function submitApply() {
  if (!applyForm.applyReason.trim()) {
    return uni.showToast({ title: '请填写申请理由', icon: 'none' })
  }
  submitting.value = true
  try {
    await createApplication({
      jobId: job.value.id,
      applyReason: applyForm.applyReason.trim(),
      personalStrengths: applyForm.personalStrengths.trim() || null,
      freeTime: applyForm.freeTime.trim() || null
    })
    uni.showToast({ title: '报名成功', icon: 'success' })
    applyVisible.value = false
    applyForm.applyReason = ''
    applyForm.personalStrengths = ''
    applyForm.freeTime = ''
    loadDetail(job.value.id)
  } catch (e) {
    /* toast 已抛出 */
  } finally {
    submitting.value = false
  }
}
</script>

<style lang="scss" scoped>
.page {
  min-height: 100vh;
  padding-bottom: 160rpx;
  background: $bg-page;
}

.hero {
  position: relative;
  overflow: hidden;
  padding: 48rpx 40rpx 56rpx;
  background: linear-gradient(120deg, #C9B4EA 0%, #AE96DC 55%, #B99FDD 100%);
  color: #fff;
}

.hero-dots {
  position: absolute;
  inset: 0;
  background-image: radial-gradient(rgba(255, 255, 255, 0.28) 3rpx, transparent 3rpx);
  background-size: 44rpx 44rpx;
  -webkit-mask-image: linear-gradient(to left, rgba(0, 0, 0, 0.85), transparent 70%);
  mask-image: linear-gradient(to left, rgba(0, 0, 0, 0.85), transparent 70%);
  pointer-events: none;
}

.hero-cat {
  position: relative;
  display: inline-block;
  font-size: 22rpx;
  background: rgba(255, 255, 255, 0.22);
  border-radius: 999rpx;
  padding: 6rpx 20rpx;
}

.hero-name {
  position: relative;
  margin-top: 20rpx;
  font-size: 42rpx;
  font-weight: 800;
  line-height: 1.35;
}

.hero-unit {
  position: relative;
  margin-top: 14rpx;
  display: flex;
  align-items: center;
  gap: 8rpx;
  font-size: 25rpx;
  opacity: 0.94;
}

.hero-unit-text {
  flex: 1;
}

.card {
  margin: 20rpx 24rpx 0;
  background: #fff;
  border-radius: $radius-card;
  padding: 30rpx;
  box-shadow: 0 8rpx 30rpx rgba(90, 70, 140, 0.08);
}

.salary-card {
  display: flex;
  justify-content: space-between;
  align-items: center;
}

.salary-box {
  display: flex;
  align-items: baseline;
}

.cur {
  font-size: 30rpx;
  font-weight: 700;
  color: $cream-deep;
}

.num {
  font-size: 52rpx;
  font-weight: 800;
  color: $cream-deep;
  font-variant-numeric: tabular-nums;
}

.unit2 {
  font-size: 24rpx;
  color: $info;
}

.salary-meta {
  display: flex;
  gap: 26rpx;
}

.sm-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 6rpx;
}

.sm-label {
  font-size: 21rpx;
  color: $info;
}

.sm-value {
  font-size: 25rpx;
  font-weight: 700;
  color: $ink;
}

.info-row {
  display: flex;
  align-items: center;
  gap: 12rpx;
  padding: 12rpx 0;
}

.info-label {
  width: 130rpx;
  font-size: 25rpx;
  color: $info;
}

.info-value {
  flex: 1;
  font-size: 25rpx;
  color: $ink;
}

.block-card {
  display: flex;
  flex-direction: column;
  gap: 14rpx;
}

.block-title {
  font-size: 28rpx;
  font-weight: 700;
  color: $ink;
}

.block-text {
  font-size: 25rpx;
  color: $ink-2;
  line-height: 1.7;
  white-space: pre-wrap;
}

.tag-row {
  display: flex;
  flex-wrap: wrap;
  gap: 14rpx;
}

.skill-tag {
  font-size: 22rpx;
  color: $primary-deep;
  background: $primary-soft;
  border-radius: 999rpx;
  padding: 8rpx 22rpx;
}

.bottom-bar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 90;
  display: flex;
  align-items: center;
  gap: 24rpx;
  background: #fff;
  padding: 20rpx 30rpx calc(20rpx + env(safe-area-inset-bottom));
  border-top: 1rpx solid rgba(123, 99, 184, 0.10);
  box-shadow: 0 -4rpx 30rpx rgba(90, 70, 140, 0.06);
}

.bar-fav {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4rpx;
  padding: 0 16rpx;
}

.bar-fav-text {
  font-size: 20rpx;
  color: $info;
}

.bar-fav.faved .bar-fav-text {
  color: $cream-deep;
}

.bar-btn {
  flex: 1;
  height: 88rpx;
  border-radius: 999rpx;
  background: linear-gradient(135deg, #C3ADE8 0%, #AE96DC 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 8rpx 24rpx rgba(174, 150, 220, 0.35);
}

.bar-btn.disabled {
  background: #E4DEEF;
  box-shadow: none;
}

.bar-btn-text {
  color: #fff;
  font-size: 30rpx;
  font-weight: 700;
}

.bar-btn.disabled .bar-btn-text {
  color: #B9B0C9;
}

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
  background: #fff;
  border-radius: 36rpx 36rpx 0 0;
  padding: 30rpx 32rpx calc(30rpx + env(safe-area-inset-bottom));
}

.sheet-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 26rpx;
}

.sheet-title {
  font-size: 32rpx;
  font-weight: 700;
  color: $ink;
}

.sheet-close {
  padding: 8rpx;
}

.field {
  margin-bottom: 24rpx;
}

.field-label {
  display: block;
  font-size: 25rpx;
  color: $ink-2;
  font-weight: 600;
  margin-bottom: 12rpx;
}

.field-input {
  width: 100%;
  box-sizing: border-box;
  background: $bg-page;
  border: 1rpx solid rgba(123, 99, 184, 0.14);
  border-radius: $radius-base;
  padding: 20rpx;
  font-size: 26rpx;
  color: $ink;
}

.field-input.area {
  height: 150rpx;
}

.sheet-foot {
  margin-top: 8rpx;
}

.submit-btn {
  height: 88rpx;
  border-radius: 999rpx;
  background: linear-gradient(135deg, #C3ADE8 0%, #AE96DC 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  box-shadow: 0 8rpx 24rpx rgba(174, 150, 220, 0.35);
}

.submit-btn.disabled {
  opacity: 0.6;
}

.submit-btn-text {
  color: #fff;
  font-size: 30rpx;
  font-weight: 700;
}

.loading-page {
  min-height: 100vh;
  display: flex;
  align-items: center;
  justify-content: center;
}

.loading-text {
  color: $info;
  font-size: 26rpx;
}
</style>

<style scoped>.retry-btn { margin-top: 24rpx; padding: 16rpx 40rpx; border-radius: 999rpx; background: #7B63B8; color: #fff; display: inline-block; }
</style>
