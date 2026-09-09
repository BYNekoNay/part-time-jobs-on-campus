<template>
  <view class="page">
    <view class="card placeholder">
      <text class="ph-text">考勤打卡（M2 实现）</text>
    </view>
    <TabBar current="attendance" />
  </view>
</template>

<script setup>
import TabBar from '@/components/TabBar.vue'
</script>

<style lang="scss" scoped>
.page {
  min-height: 100vh;
  padding: 24rpx 24rpx 160rpx;
}
.placeholder {
  padding: 120rpx 40rpx;
  text-align: center;
}
.ph-text {
  color: $info;
  font-size: 28rpx;
}
</style>
