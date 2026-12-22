<template>
  <view class="page">
    <view class="toolbar">
      <text class="toolbar-tip" v-if="unread > 0">你有 {{ unread }} 条未读消息</text>
      <text class="toolbar-tip" v-else>全部消息已读</text>
      <text v-if="list.length > 0" class="read-all" @click="onReadAll">全部已读</text>
    </view>

    <view v-if="loading" class="loading">
      <text class="loading-text">加载中...</text>
    </view>

    <view v-else-if="list.length === 0">
      <EmptyState :text="emptyText" />
    </view>

    <view v-else class="msg-list">
      <view
        v-for="m in list"
        :key="m.id"
        class="msg-card"
        :class="{ unread: !m.isRead }"
        @click="onRead(m)"
      >
        <view class="msg-head">
          <view class="msg-icon bubble" :style="{ background: typeBg(m.messageType) }">
            <uni-icons :type="typeIcon(m.messageType)" :size="20" color="#fff" />
          </view>
          <view class="msg-main">
            <view class="msg-title-row">
              <text class="msg-title">{{ m.title }}</text>
              <text v-if="!m.isRead" class="dot"></text>
            </view>
            <text class="msg-time">{{ fmtTime(m.createTime) }}</text>
          </view>
        </view>
        <text class="msg-content">{{ m.content }}</text>
      </view>
    </view>

    <view v-if="list.length > 0 && hasMore" class="load-more" @click="loadMore">
      <text class="load-more-text">加载更多</text>
    </view>
  </view>
</template>

<script setup>
import { ref } from 'vue'
import { onShow, onReachBottom } from '@dcloudio/uni-app'
import EmptyState from '@/components/EmptyState.vue'
import { getMessages, getUnreadCount, readMessage, readAllMessages } from '@/api/message'
import { fmtTime } from '@/utils/dict'
import { guardPage } from '@/utils/guard'
import { getUserInfo } from '@/utils/auth'

const list = ref([])
const unread = ref(0)
const loading = ref(false)
const page = ref(1)
const total = ref(0)
const hasMore = ref(true)
const backendReady = ref(true)
const emptyText = ref('暂无消息')

const typeIcon = (t) => {
  const map = {
    APPLICATION: 'paperplane', APPLICATION_REVIEW: 'paperplane', APPLICATION_APPEAL: 'paperplane',
    SALARY: 'wallet', SALARY_APPEAL: 'wallet', WORKHOUR: 'clock', WORKHOUR_APPEAL: 'clock',
    ATTENDANCE: 'calendar', LEAVE: 'calendar', DISPUTE: 'help', ARBITRATION: 'medal', REPUTATION: 'medal',
    EMPLOYMENT: 'flag', EMPLOYMENT_EXIT: 'flag', EMPLOYER_AUDIT: 'shop', JOB: 'list',
    NOTICE: 'notification', SYSTEM: 'notification'
  }
  return map[t] || 'chat'
}

function routeOf(msgType) {
  const role = (getUserInfo() || {}).userType
  if (msgType === 'NOTICE') return '/pages/notice/list'
  if (role === 'EMPLOYER') {
    const map = {
      APPLICATION: '/pages/employer/applications', APPLICATION_REVIEW: '/pages/employer/applications', APPLICATION_APPEAL: '/pages/employer/applications',
      SALARY: '/pages/employer/salary', SALARY_APPEAL: '/pages/employer/salary', WORKHOUR: '/pages/employer/workhours',
      WORKHOUR_APPEAL: '/pages/employer/workhours', EMPLOYMENT: '/pages/employments/list', EMPLOYMENT_EXIT: '/pages/employments/list',
      DISPUTE: '/pages/dispute/list', EMPLOYER_AUDIT: '/pages/employer/profile'
    }
    return map[msgType] || ''
  }
  const map = {
    APPLICATION: '/pages/applications/list', APPLICATION_REVIEW: '/pages/applications/list', APPLICATION_APPEAL: '/pages/applications/list',
    SALARY: '/pages/salary/list', SALARY_APPEAL: '/pages/salary/list', WORKHOUR: '/pages/workhours/query', WORKHOUR_APPEAL: '/pages/workhours/query',
    ATTENDANCE: '/pages/attendance/check', LEAVE: '/pages/leave/list', EMPLOYMENT: '/pages/employments/list',
    EMPLOYMENT_EXIT: '/pages/employments/list', DISPUTE: '/pages/dispute/list', ARBITRATION: '/pages/reputation/index', REPUTATION: '/pages/reputation/index'
  }
  return map[msgType] || ''
}

const typeBg = (t) => {
  const map = {
    APPLICATION: 'linear-gradient(135deg, #C3ADE8, #AE96DC)',
    SALARY: 'linear-gradient(135deg, #F0C987, #E7C783)',
    DISPUTE: 'linear-gradient(135deg, #EF9E9A, #E2706A)',
    EMPLOYMENT: 'linear-gradient(135deg, #9CC7AE, #6FA383)',
    SYSTEM: 'linear-gradient(135deg, #8FC0E8, #6FA5D6)'
  }
  return map[t] || 'linear-gradient(135deg, #C3ADE8, #AE96DC)'
}

onShow(() => {
  if (!guardPage('/pages/message/index')) return
  refresh()
  loadUnread()
})

async function loadUnread() {
  try {
    const res = await getUnreadCount({}, { silent: true })
    unread.value = Number(res.data || 0) || 0
  } catch (e) {
    unread.value = 0
  }
}

async function fetchList() {
  loading.value = true
  try {
    const res = await getMessages({ page: page.value, size: 10 }, { silent: true })
    const data = res.data || {}
    const records = data.records || []
    list.value = page.value === 1 ? records : list.value.concat(records)
    total.value = data.total || 0
    hasMore.value = list.value.length < total.value
    backendReady.value = true
  } catch (e) {
    backendReady.value = false
    list.value = []
    hasMore.value = false
    emptyText.value = '消息中心建设中，敬请期待'
  } finally {
    loading.value = false
  }
}

function refresh() {
  page.value = 1
  fetchList()
}

function loadMore() {
  if (!hasMore.value || loading.value) return
  page.value += 1
  fetchList()
}

async function onRead(m) {
  if (!m.isRead) {
    try {
      await readMessage(m.id, {}, { silent: true })
      m.isRead = true
      unread.value = Math.max(0, unread.value - 1)
    } catch (e) {
      /* 静默失败 */
    }
  }
  const target = routeOf(m.msgType)
  if (target) uni.navigateTo({ url: target })
}

function onReadAll() {
  uni.showModal({
    title: '全部已读',
    content: '确定将所有消息标记为已读吗？',
    success: async (res) => {
      if (!res.confirm) return
      try {
        await readAllMessages({}, { silent: true })
        list.value.forEach((m) => { m.isRead = true })
        unread.value = 0
      } catch (e) {
        /* 静默失败 */
      }
    }
  })
}

onReachBottom(() => {
  loadMore()
})
</script>

<style lang="scss" scoped>
.page {
  min-height: 100vh;
  padding: 20rpx 24rpx 60rpx;
  background: $bg-page;
}

.toolbar {
  display: flex;
  align-items: center;
  justify-content: space-between;
  padding: 8rpx 6rpx 20rpx;
}

.toolbar-tip {
  font-size: 24rpx;
  color: $info;
}

.read-all {
  font-size: 24rpx;
  color: $primary-deep;
  font-weight: 600;
}

.msg-list {
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}

.msg-card {
  background: #fff;
  border-radius: $radius-card;
  padding: 26rpx;
  box-shadow: 0 8rpx 30rpx rgba(90, 70, 140, 0.08);
}

.msg-card.unread {
  background: linear-gradient(180deg, #FFFFFF 0%, #F7F3FD 100%);
  border-left: 6rpx solid $primary;
}

.msg-head {
  display: flex;
  gap: 20rpx;
}

.msg-icon {
  width: 68rpx;
  height: 68rpx;
  flex-shrink: 0;
}

.msg-main {
  flex: 1;
  display: flex;
  flex-direction: column;
  gap: 6rpx;
}

.msg-title-row {
  display: flex;
  align-items: center;
  gap: 10rpx;
}

.msg-title {
  font-size: 28rpx;
  font-weight: 700;
  color: $ink;
  flex: 1;
}

.dot {
  width: 14rpx;
  height: 14rpx;
  border-radius: 50%;
  background: $danger;
  box-shadow: 0 0 0 6rpx rgba(226, 112, 106, 0.15);
}

.msg-time {
  font-size: 21rpx;
  color: $info;
}

.msg-content {
  display: block;
  margin-top: 16rpx;
  font-size: 24rpx;
  color: $ink-2;
  line-height: 1.65;
  background: $bg-page;
  border-radius: $radius-base;
  padding: 16rpx 20rpx;
}

.loading {
  padding: 120rpx 0;
  text-align: center;
}

.loading-text {
  color: $info;
  font-size: 26rpx;
}

.load-more {
  padding: 30rpx 0;
  text-align: center;
}

.load-more-text {
  color: $primary-deep;
  font-size: 25rpx;
}
</style>
