<template>
  <view class="job-card" @click="goDetail">
    <view class="card-head">
      <text class="cat">{{ job.categoryName || '未分类' }}</text>
      <text
        v-if="showFav"
        class="fav"
        :class="{ faved: job.favorite }"
        @click.stop="toggleFav"
      >
        <uni-icons :type="job.favorite ? 'star-filled' : 'star'" :size="20" :color="job.favorite ? '#E7C783' : '#C9C0D8'" />
      </text>
    </view>
    <view class="job-name">{{ job.jobName }}</view>
    <view class="unit">
      <uni-icons type="flag" :size="14" color="#8B839B" />
      <text class="unit-text">{{ job.unitName || '-' }}</text>
    </view>
    <view class="meta">
      <text class="meta-item">
        <uni-icons type="location" :size="13" color="#8B839B" />{{ job.workLocation || '-' }}
      </text>
      <text class="meta-item">
        <uni-icons type="clock" :size="13" color="#8B839B" />{{ job.workTimeDesc || '-' }}
      </text>
    </view>
    <view class="foot">
      <view class="salary">
        <text class="cur">¥</text>
        <text class="num">{{ fmt(job.salaryStandard) }}</text>
        <text class="unit2">/{{ settleLabel(job.settlementType) }}</text>
      </view>
      <text class="tag">{{ intensityLabel(job.workIntensity) }}</text>
    </view>
    <view class="quota">
      招募 <text class="hl">{{ job.recruitCount }}</text> 人 · 已录用
      <text class="hl">{{ job.hiredCount || 0 }}</text> 人
    </view>
  </view>
</template>

<script setup>
import { fmtMoney, settleLabel, intensityLabel } from '@/utils/dict'

const props = defineProps({
  job: { type: Object, required: true },
  showFav: { type: Boolean, default: true }
})

const emit = defineEmits(['fav'])

const fmt = (v) => fmtMoney(v)

function goDetail() {
  uni.navigateTo({ url: `/pages/jobs/detail?id=${props.job.id}` })
}

function toggleFav() {
  emit('fav', props.job)
}
</script>

<style lang="scss" scoped>
.job-card {
  background: #fff;
  border-radius: $radius-card;
  padding: 28rpx;
  box-shadow: 0 8rpx 30rpx rgba(90, 70, 140, 0.08);
}

.card-head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.cat {
  font-size: 22rpx;
  color: $primary-deep;
  background: $primary-soft;
  border-radius: 999rpx;
  padding: 6rpx 20rpx;
}

.fav {
  display: flex;
  align-items: center;
  padding: 6rpx;
}

.job-name {
  margin-top: 18rpx;
  font-size: 32rpx;
  font-weight: 700;
  color: $ink;
  line-height: 1.4;
}

.unit {
  margin-top: 10rpx;
  display: flex;
  align-items: center;
  gap: 8rpx;
  color: $ink-2;
  font-size: 24rpx;
}

.unit-text {
  flex: 1;
}

.meta {
  margin-top: 14rpx;
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}

.meta-item {
  display: flex;
  align-items: center;
  gap: 6rpx;
  font-size: 23rpx;
  color: $info;
}

.foot {
  margin-top: 20rpx;
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding-top: 20rpx;
  border-top: 1rpx dashed rgba(123, 99, 184, 0.16);
}

.salary {
  display: flex;
  align-items: baseline;
}

.cur {
  font-size: 26rpx;
  font-weight: 700;
  color: $cream-deep;
}

.num {
  font-size: 40rpx;
  font-weight: 800;
  color: $cream-deep;
  font-variant-numeric: tabular-nums;
}

.unit2 {
  font-size: 22rpx;
  color: $info;
}

.tag {
  font-size: 22rpx;
  color: $vine;
  background: rgba(111, 163, 131, 0.12);
  border-radius: 999rpx;
  padding: 6rpx 20rpx;
}

.quota {
  margin-top: 16rpx;
  font-size: 22rpx;
  color: $info;
}

.hl {
  color: $primary-deep;
  font-weight: 600;
}
</style>
