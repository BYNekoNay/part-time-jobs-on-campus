<template>
  <view class="page">
    <!-- 欢迎横幅 -->
    <view class="banner">
      <view class="banner-dots"></view>
      <text class="banner-title">{{ unitName }}，您好</text>
      <text class="banner-sub">管理你的岗位报名与用工结算</text>
    </view>

    <!-- 统计卡片 -->
    <view class="stats-grid">
      <view class="stat-card" @click="go('/pages/employer/applications')">
        <view class="stat-icon bubble"><uni-icons type="list" :size="22" color="#7B63B8" /></view>
        <text class="stat-num">{{ stats.jobPublished }}</text>
        <text class="stat-label">已发布岗位</text>
      </view>
      <view class="stat-card" @click="go('/pages/employer/applications')">
        <view class="stat-icon bubble"><uni-icons type="person" :size="22" color="#6FA383" /></view>
        <text class="stat-num">{{ stats.employmentActive }}</text>
        <text class="stat-label">在用学生</text>
      </view>
      <view class="stat-card" @click="go('/pages/employer/workhours')">
        <view class="stat-icon bubble"><uni-icons type="calendar" :size="22" color="#D9A94E" /></view>
        <text class="stat-num">{{ stats.workhourConfirmedDays }}</text>
        <text class="stat-label">已确认工日</text>
      </view>
      <view class="stat-card" @click="go('/pages/employer/salary')">
        <view class="stat-icon bubble"><uni-icons type="wallet" :size="22" color="#E2706A" /></view>
        <text class="stat-num">¥{{ fmt(stats.salaryPaidAmount) }}</text>
        <text class="stat-label">累计实发</text>
      </view>
    </view>

    <!-- 快速入口 -->
    <view class="section-title-row">
      <text class="section-title">快捷功能</text>
    </view>
    <view class="quick-grid">
      <view class="quick-item" @click="go('/pages/employer/applications')">
        <view class="quick-icon bubble"><uni-icons type="compose" :size="24" color="#7B63B8" /></view>
        <text class="quick-text">报名审核</text>
      </view>
      <view class="quick-item" @click="go('/pages/employer/workhours')">
        <view class="quick-icon bubble"><uni-icons type="calendar" :size="24" color="#7B63B8" /></view>
        <text class="quick-text">工时确认</text>
      </view>
      <view class="quick-item" @click="go('/pages/employer/salary')">
        <view class="quick-icon bubble"><uni-icons type="wallet" :size="24" color="#7B63B8" /></view>
        <text class="quick-text">工资结算</text>
      </view>
      <view class="quick-item" @click="go('/pages/reputation/index')">
        <view class="quick-icon bubble"><uni-icons type="star-filled" :size="24" color="#7B63B8" /></view>
        <text class="quick-text">信誉评价</text>
      </view>
      <view class="quick-item" @click="go('/pages/dispute/list')">
        <view class="quick-icon bubble"><uni-icons type="flag" :size="24" color="#7B63B8" /></view>
        <text class="quick-text">劳动纠纷</text>
      </view>
      <view class="quick-item" @click="go('/pages/message/index')">
        <view class="quick-icon bubble"><uni-icons type="chatbubble" :size="24" color="#7B63B8" /></view>
        <text class="quick-text">消息中心</text>
      </view>
    </view>

    <!-- 数据概览 -->
    <view class="section-title-row">
      <text class="section-title">经营概览</text>
    </view>
    <view class="card data-card">
      <view class="data-row">
        <text class="data-label">岗位总数</text>
        <text class="data-value">{{ stats.jobTotal }}</text>
      </view>
      <view class="data-row">
        <text class="data-label">雇佣记录</text>
        <text class="data-value">{{ stats.employmentTotal }}（在用 {{ stats.employmentActive }}）</text>
      </view>
      <view class="data-row">
        <text class="data-label">结算单</text>
        <text class="data-value">{{ stats.salaryTotal }}（已发放 {{ stats.salaryPaid }}）</text>
      </view>
      <view class="data-row">
        <text class="data-label">保证金余额</text>
        <text class="data-value hl">¥{{ fmt(stats.depositBalance) }}</text>
      </view>
      <view class="data-row">
        <text class="data-label">纠纷</text>
        <text class="data-value">{{ stats.disputeTotal }}（已解决 {{ stats.disputeResolved }}）</text>
      </view>
    </view>

    <TabBar current="workbench" type="employer" />
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import TabBar from '@/components/TabBar.vue'
import { getEmployerStats } from '@/api/stats'
import { getUserInfo } from '@/utils/auth'
import { guardPage } from '@/utils/guard'

const stats = ref({})
const unitName = ref('')

function go(url) {
  uni.navigateTo({ url })
}

const fmt = (v) => (v == null ? '0.00' : Number(v).toFixed(2))

onShow(() => {
  if (!guardPage('/pages/employer/index')) return
  unitName.value = getUserInfo()?.nickname || ''
  getEmployerStats()
    .then((res) => { stats.value = res.data || {} })
    .catch(() => { /* toast 已抛 */ })
})
</script>

<style lang="scss" scoped>
.page {
  min-height: 100vh;
  padding: 24rpx 24rpx 160rpx;
}

.banner {
  position: relative;
  overflow: hidden;
  padding: 40rpx 36rpx;
  background: linear-gradient(135deg, #C3ADE8 0%, #AE96DC 100%);
  border-radius: 28rpx;
  box-shadow: 0 12rpx 40rpx rgba(174, 150, 220, 0.35);
}
.banner-dots {
  position: absolute;
  right: -30rpx;
  top: -40rpx;
  width: 220rpx;
  height: 220rpx;
  background: radial-gradient(rgba(255, 255, 255, 0.25) 6rpx, transparent 6rpx) 0 0 / 44rpx 44rpx;
}
.banner-title { position: relative; display: block; font-size: 36rpx; font-weight: 700; color: #fff; }
.banner-sub { position: relative; display: block; margin-top: 10rpx; font-size: 24rpx; color: rgba(255, 255, 255, 0.85); }

.stats-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
  margin-top: 20rpx;
}
.stat-card {
  width: calc(50% - 8rpx);
  display: flex;
  align-items: center;
  gap: 18rpx;
  padding: 24rpx;
  background: $card-bg;
  border-radius: $radius-card;
  box-shadow: $shadow-sm;
}
.stat-icon {
  width: 76rpx;
  height: 76rpx;
  background: $primary-soft;
  flex-shrink: 0;
}
.stat-num { font-size: 34rpx; font-weight: 700; color: $ink; font-variant-numeric: tabular-nums; }
.stat-label { display: block; font-size: 22rpx; color: $info; margin-top: 2rpx; }

.section-title-row { margin: 32rpx 4rpx 16rpx; }
.section-title { font-size: 30rpx; font-weight: 700; color: $ink; }

.quick-grid {
  display: flex;
  flex-wrap: wrap;
  gap: 16rpx;
}
.quick-item {
  width: calc(33.33% - 11rpx);
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12rpx;
  padding: 28rpx 0;
  background: $card-bg;
  border-radius: $radius-card;
  box-shadow: $shadow-sm;
}
.quick-icon {
  width: 84rpx;
  height: 84rpx;
  background: $primary-soft;
}
.quick-text { font-size: 24rpx; color: $ink-2; }

.data-card { padding: 12rpx 28rpx; }
.data-row {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 22rpx 0;
  border-bottom: 1rpx solid rgba(174, 150, 220, 0.1);
}
.data-row:last-child { border-bottom: none; }
.data-label { font-size: 26rpx; color: $info; }
.data-value { font-size: 26rpx; color: $ink; font-weight: 500; font-variant-numeric: tabular-nums; }
.data-value.hl { color: $primary-deep; font-weight: 700; }
</style>

