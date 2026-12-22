<template>
  <view class="page">
    <view class="banner">
      <view class="banner-dots"></view>
      <view class="welcome">
        <text class="hi">你好，{{ nickname }}</text>
        <text class="sub">今天也要元气满满地工作呀</text>
      </view>
      <view class="role-badge">学生</view>
    </view>

    <view class="quick-grid">
      <view v-for="q in quickEntries" :key="q.key" class="quick-item" @click="go(q.path)">
        <view class="quick-icon bubble" :style="{ background: q.bg }">
          <view v-if="q.key === 'msg' && unread > 0" class="quick-badge">{{ unread > 99 ? '99+' : unread }}</view>
          <uni-icons :type="q.icon" :size="26" color="#fff" />
        </view>
        <text class="quick-text">{{ q.text }}</text>
      </view>
    </view>

    <SectionHeader title="通知公告" moreText="查看全部" @more="go('/pages/notice/list')" />

    <view v-if="loadingNotices" class="loading">
      <text class="loading-text">加载中...</text>
    </view>
    <view v-else-if="notices.length === 0" class="notice-empty">
      <text class="notice-empty-text">暂无公告</text>
    </view>
    <view v-else class="notice-list">
      <view v-for="n in notices" :key="n.id" class="notice-item" @click="go('/pages/notice/list')">
        <view class="notice-dot bubble"></view>
        <text class="notice-title">{{ n.title }}</text>
        <text class="notice-time">{{ fmtTime(n.publishTime || n.createTime) }}</text>
      </view>
    </view>

    <SectionHeader title="最新岗位" moreText="查看全部" @more="go('/pages/jobs/list')" />

    <view v-if="loadingJobs" class="loading">
      <text class="loading-text">加载中...</text>
    </view>
    <view v-else-if="jobs.length === 0">
      <EmptyState text="暂无最新岗位" />
    </view>
    <view v-else class="job-list">
      <JobCard v-for="job in jobs" :key="job.id" :job="job" :show-fav="false" />
    </view>

    <TabBar current="index" />
  </view>
</template>

<script setup>
import { computed, ref } from 'vue'
import { onShow } from '@dcloudio/uni-app'
import TabBar from '@/components/TabBar.vue'
import SectionHeader from '@/components/SectionHeader.vue'
import EmptyState from '@/components/EmptyState.vue'
import JobCard from '@/components/JobCard.vue'
import { getUserInfo } from '@/utils/auth'
import { searchJobs } from '@/api/job'
import { getNotices } from '@/api/notice'
import { getUnreadCount } from '@/api/message'
import { fmtTime } from '@/utils/dict'
import { guardPage } from '@/utils/guard'

const nickname = computed(() => (getUserInfo() || {}).nickname || '同学')

const quickEntries = [
  { key: 'jobs', text: '岗位广场', icon: 'list', bg: 'linear-gradient(135deg, #C3ADE8, #AE96DC)', path: '/pages/jobs/list' },
  { key: 'apply', text: '我的报名', icon: 'paperplane', bg: 'linear-gradient(135deg, #F0C987, #E7C783)', path: '/pages/applications/list' },
  { key: 'check', text: '考勤打卡', icon: 'calendar', bg: 'linear-gradient(135deg, #9CC7AE, #6FA383)', path: '/pages/attendance/check' },
  { key: 'leave', text: '请假申请', icon: 'paperclip', bg: 'linear-gradient(135deg, #9CC7AE, #6FA383)', path: '/pages/leave/list' },
  { key: 'wh', text: '我的工时', icon: 'clock', bg: 'linear-gradient(135deg, #B9A5E6, #9E86D6)', path: '/pages/workhours/query' },
  { key: 'salary', text: '我的工资', icon: 'wallet', bg: 'linear-gradient(135deg, #EF9E9A, #E2706A)', path: '/pages/salary/list' },
  { key: 'rep', text: '信誉评价', icon: 'medal', bg: 'linear-gradient(135deg, #E7C783, #D9A94E)', path: '/pages/reputation/index' },
  { key: 'dispute', text: '劳动纠纷', icon: 'help', bg: 'linear-gradient(135deg, #E89A95, #E2706A)', path: '/pages/dispute/list' },
  { key: 'msg', text: '消息中心', icon: 'chat', bg: 'linear-gradient(135deg, #8FC0E8, #6FA5D6)', path: '/pages/message/index' },
  { key: 'emp', text: '雇佣记录', icon: 'flag', bg: 'linear-gradient(135deg, #B9A5E6, #9E86D6)', path: '/pages/employments/list' }
]

const jobs = ref([])
const loadingJobs = ref(false)
const notices = ref([])
const loadingNotices = ref(false)
const unread = ref(0)

async function loadUnread() {
  try {
    const res = await getUnreadCount({}, { silent: true })
    unread.value = Number(res.data || 0) || 0
  } catch (e) {
    unread.value = 0
  }
}

function go(path) {
  uni.navigateTo({ url: path })
}

async function loadNotices() {
  loadingNotices.value = true
  try {
    const res = await getNotices({ page: 1, size: 3 })
    notices.value = (res.data && res.data.records) || []
  } catch (e) {
    notices.value = []
  } finally {
    loadingNotices.value = false
  }
}

async function loadJobs() {
  loadingJobs.value = true
  try {
    const res = await searchJobs({ page: 1, size: 4, status: 'PUBLISHED' })
    jobs.value = (res.data && res.data.records) || []
  } catch (e) {
    jobs.value = []
  } finally {
    loadingJobs.value = false
  }
}

onShow(() => {
  if (!guardPage('/pages/index/index')) return
  loadJobs()
  loadNotices()
  loadUnread()
})
</script>

<style lang="scss" scoped>
.page {
  min-height: 100vh;
  padding: 24rpx 24rpx 160rpx;
  background: $bg-page;
}

.banner {
  position: relative;
  overflow: hidden;
  border-radius: $radius-card;
  background: linear-gradient(120deg, #C9B4EA 0%, #AE96DC 55%, #B99FDD 100%);
  padding: 48rpx 40rpx;
  color: #fff;
  box-shadow: 0 12rpx 32rpx rgba(174, 150, 220, 0.32);
}

.banner-dots {
  position: absolute;
  inset: 0;
  background-image: radial-gradient(rgba(255, 255, 255, 0.30) 3rpx, transparent 3rpx);
  background-size: 44rpx 44rpx;
  -webkit-mask-image: linear-gradient(to left, rgba(0, 0, 0, 0.85), transparent 68%);
  mask-image: linear-gradient(to left, rgba(0, 0, 0, 0.85), transparent 68%);
  pointer-events: none;
}

.welcome {
  position: relative;
  display: flex;
  flex-direction: column;
  gap: 8rpx;
}

.hi {
  font-size: 40rpx;
  font-weight: 700;
}

.sub {
  font-size: 24rpx;
  opacity: 0.92;
}

.role-badge {
  position: absolute;
  right: 8rpx;
  top: 0;
  font-size: 22rpx;
  padding: 8rpx 24rpx;
  background: rgba(255, 255, 255, 0.22);
  border-radius: 999rpx;
}

.quick-grid {
  margin-top: 28rpx;
  background: #fff;
  border-radius: $radius-card;
  padding: 30rpx 12rpx 20rpx;
  display: grid;
  grid-template-columns: repeat(5, 1fr);
  row-gap: 26rpx;
  box-shadow: 0 8rpx 30rpx rgba(90, 70, 140, 0.08);
}

.quick-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12rpx;
}

.quick-icon {
  position: relative;
  width: 84rpx;
  height: 84rpx;
  color: #fff;
  box-shadow: 0 8rpx 20rpx rgba(90, 70, 140, 0.18);
}

.quick-text {
  font-size: 22rpx;
  color: $ink-2;
}

.job-list {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.notice-empty {
  background: #fff;
  border-radius: $radius-card;
  padding: 24rpx;
  text-align: center;
}
.notice-empty-text { font-size: 24rpx; color: $info; }
.notice-list {
  background: #fff;
  border-radius: $radius-card;
  padding: 6rpx 28rpx;
  box-shadow: 0 8rpx 30rpx rgba(90, 70, 140, 0.08);
}
.notice-item {
  display: flex;
  align-items: center;
  gap: 16rpx;
  padding: 22rpx 0;
  border-bottom: 1rpx solid rgba(174, 150, 220, 0.1);
}
.notice-item:last-child { border-bottom: none; }
.notice-dot {
  width: 16rpx;
  height: 16rpx;
  background: linear-gradient(135deg, #C3ADE8, #AE96DC);
  flex-shrink: 0;
}
.notice-title {
  flex: 1;
  font-size: 26rpx;
  color: $ink;
  overflow: hidden;
  white-space: nowrap;
  text-overflow: ellipsis;
}
.notice-time { font-size: 21rpx; color: $info; flex-shrink: 0; }

.loading {
  padding: 80rpx 0;
  text-align: center;
}

.loading-text {
  color: $info;
  font-size: 26rpx;
}
.quick-badge {
  position: absolute;
  top: -10rpx;
  right: -12rpx;
  min-width: 32rpx;
  height: 32rpx;
  line-height: 32rpx;
  text-align: center;
  padding: 0 8rpx;
  border-radius: 999rpx;
  background: #E2706A;
  color: #fff;
  font-size: 18rpx;
  box-sizing: border-box;
}
</style>

