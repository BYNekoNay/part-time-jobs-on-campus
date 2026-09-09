<template>
  <view class="empty">
    <view class="empty-bubble">
      <view class="petal p1"></view>
      <view class="petal p2"></view>
      <view class="petal p3"></view>
      <view class="petal p4"></view>
      <view class="petal p5"></view>
    </view>
    <text class="empty-text">{{ text }}</text>
    <slot />
  </view>
</template>

<script setup>
defineProps({
  text: { type: String, default: '暂无数据' }
})
</script>

<style lang="scss" scoped>
.empty {
  display: flex;
  flex-direction: column;
  align-items: center;
  padding: 120rpx 40rpx;
}

.empty-bubble {
  position: relative;
  width: 128rpx;
  height: 128rpx;
  border-radius: 42% 58% 50% 50% / 55% 42% 58% 45%;
  background: linear-gradient(135deg, #F0EBFA 0%, #E4D9F5 100%);
  display: flex;
  align-items: center;
  justify-content: center;
  margin-bottom: 28rpx;
  box-shadow: 0 12rpx 30rpx rgba(174, 150, 220, 0.18);
}

.petal {
  position: absolute;
  width: 22rpx;
  height: 30rpx;
  background: rgba(174, 150, 220, 0.55);
  border-radius: 60% 40% 55% 45% / 55% 45% 60% 40%;
}

.p1 { transform: translate(0, -34rpx) rotate(0deg); }
.p2 { transform: translate(30rpx, -16rpx) rotate(72deg); }
.p3 { transform: translate(20rpx, 26rpx) rotate(144deg); }
.p4 { transform: translate(-20rpx, 26rpx) rotate(216deg); }
.p5 { transform: translate(-30rpx, -16rpx) rotate(288deg); }

.empty-text {
  font-size: 26rpx;
  color: $info;
}
</style>
