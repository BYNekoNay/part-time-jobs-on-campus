<template>
  <view class="section-head">
    <view class="bar"></view>
    <text class="title">{{ title }}</text>
    <text v-if="moreText" class="more" @click="$emit('more')">{{ moreText }}</text>
  </view>
</template>

<script setup>
defineProps({
  title: { type: String, required: true },
  moreText: { type: String, default: '' }
})

defineEmits(['more'])
</script>

<style lang="scss" scoped>
.section-head {
  display: flex;
  align-items: center;
  margin: 32rpx 0 20rpx;
}

.bar {
  width: 10rpx;
  height: 32rpx;
  border-radius: 999rpx;
  background: linear-gradient(180deg, #C3ADE8 0%, #AE96DC 100%);
  margin-right: 14rpx;
}

.title {
  flex: 1;
  font-size: 30rpx;
  font-weight: 700;
  color: $ink;
}

.more {
  font-size: 24rpx;
  color: $info;
}
</style>
