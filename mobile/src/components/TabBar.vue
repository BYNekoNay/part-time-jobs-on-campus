<template>
  <view class="tabbar">
    <view
      v-for="t in tabs"
      :key="t.key"
      class="tab-item"
      :class="{ active: t.key === current }"
      @click="go(t)"
    >
      <view class="tab-icon">
        <uni-icons :type="t.key === current ? t.activeIcon : t.icon" :size="24" :color="t.key === current ? '#7B63B8' : '#8B839B'" />
      </view>
      <text class="tab-text" :class="{ 'tab-text-active': t.key === current }">{{ t.text }}</text>
    </view>
  </view>
</template>

<script setup>
import { computed } from 'vue'

const props = defineProps({
  current: { type: String, default: '' },
  type: { type: String, default: 'student' }
})

const STUDENT_TABS = [
  { key: 'index', text: '首页', icon: 'home', activeIcon: 'home-filled', path: '/pages/index/index' },
  { key: 'jobs', text: '岗位', icon: 'list', activeIcon: 'list-filled', path: '/pages/jobs/list' },
  { key: 'attendance', text: '考勤', icon: 'calendar', activeIcon: 'calendar-filled', path: '/pages/attendance/check' },
  { key: 'salary', text: '工资', icon: 'wallet', activeIcon: 'wallet-filled', path: '/pages/salary/list' },
  { key: 'profile', text: '我的', icon: 'person', activeIcon: 'person-filled', path: '/pages/profile/index' }
]

const EMPLOYER_TABS = [
  { key: 'workbench', text: '工作台', icon: 'home', activeIcon: 'home-filled', path: '/pages/employer/index' },
  { key: 'applications', text: '报名', icon: 'list', activeIcon: 'list-filled', path: '/pages/employer/applications' },
  { key: 'workhours', text: '工时', icon: 'calendar', activeIcon: 'calendar-filled', path: '/pages/employer/workhours' },
  { key: 'salary', text: '工资', icon: 'wallet', activeIcon: 'wallet-filled', path: '/pages/employer/salary' },
  { key: 'profile', text: '我的', icon: 'person', activeIcon: 'person-filled', path: '/pages/employer/profile' }
]

const tabs = computed(() => (props.type === 'employer' ? EMPLOYER_TABS : STUDENT_TABS))

function go(t) {
  if (t.key === props.current) return
  uni.reLaunch({ url: t.path })
}
</script>

<style lang="scss" scoped>
.tabbar {
  position: fixed;
  left: 0;
  right: 0;
  bottom: 0;
  z-index: 100;
  display: flex;
  background: #ffffff;
  border-top: 1rpx solid rgba(123, 99, 184, 0.10);
  padding-bottom: env(safe-area-inset-bottom);
  box-shadow: 0 -4rpx 30rpx rgba(90, 70, 140, 0.06);
}

.tab-item {
  flex: 1;
  display: flex;
  flex-direction: column;
  align-items: center;
  justify-content: center;
  padding: 12rpx 0 10rpx;
}

.tab-icon {
  width: 64rpx;
  height: 64rpx;
  border-radius: 40% 60% 55% 45% / 50% 45% 55% 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: background 0.2s ease;
}

.tab-item.active .tab-icon {
  background: $primary-soft;
}

.tab-text {
  margin-top: 2rpx;
  font-size: 20rpx;
  color: $info;
  line-height: 1.2;
}

.tab-text-active {
  color: $primary-deep;
  font-weight: 600;
}
</style>
