<template>
  <view class="page">
    <view class="head-row">
      <text class="page-title">通知公告</text>
      <text v-if="total > 0" class="total-tip">共 {{ total }} 条</text>
    </view>

    <view v-if="loading" class="loading">
      <text class="loading-text">加载中...</text>
    </view>

    <EmptyState v-else-if="list.length === 0" text="暂无公告" />

    <view v-else class="notice-list">
      <view v-for="n in list" :key="n.id" class="notice-card" @click="toggle(n.id)">
        <view class="notice-head">
          <view class="notice-tag bubble">公</view>
          <view class="notice-main">
            <text class="notice-title">{{ n.title }}</text>
            <text class="notice-meta">{{ fmtTime(n.publishTime || n.createTime) }}</text>
          </view>
          <uni-icons :type="expanded === n.id ? 'top' : 'bottom'" :size="16" color="#B9B0C9" />
        </view>
        <view v-if="expanded === n.id" class="notice-body">
          <text class="notice-content">{{ n.content }}</text>
          <text class="notice-publisher">发布单位：{{ n.publisherName || '学校管理员' }}</text>
        </view>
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
import { getNotices } from '@/api/notice'
import { fmtTime } from '@/utils/dict'
import { guardPage } from '@/utils/guard'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const page = ref(1)
const size = 10
const hasMore = ref(true)
const expanded = ref(null)

async function load(reset) {
  if (reset) { page.value = 1; list.value = [] }
  loading.value = true
  try {
    const res = await getNotices({ page: page.value, size })
    const records = (res.data && res.data.records) || []
    total.value = Number((res.data && res.data.total) || 0)
    list.value = reset ? records : [...list.value, ...records]
    hasMore.value = records.length >= size && page.value * size < total.value
  } finally {
    loading.value = false
  }
}

function toggle(id) {
  expanded.value = expanded.value === id ? null : id
}

function loadMore() {
  if (!hasMore.value || loading.value) return
  page.value += 1
  load(false)
}

onShow(() => {
  if (!guardPage('/pages/notice/list')) return
  load(true)
})
onReachBottom(() => loadMore())
</script>

<style lang="scss" scoped>
.page {
  min-height: 100vh;
  padding: 24rpx 24rpx 60rpx;
}

.head-row {
  display: flex;
  align-items: baseline;
  justify-content: space-between;
  margin-bottom: 24rpx;
}
.page-title { font-size: 36rpx; font-weight: 700; color: $ink; }
.total-tip { font-size: 22rpx; color: $info; }

.notice-list { display: flex; flex-direction: column; gap: 20rpx; }
.notice-card {
  background: $card-bg;
  border-radius: $radius-card;
  padding: 26rpx 28rpx;
  box-shadow: $shadow-sm;
}
.notice-head { display: flex; align-items: center; gap: 20rpx; }
.notice-tag {
  width: 64rpx;
  height: 64rpx;
  background: linear-gradient(135deg, #C3ADE8, #AE96DC);
  color: #fff;
  font-size: 28rpx;
  font-weight: 700;
  flex-shrink: 0;
}
.notice-main { flex: 1; display: flex; flex-direction: column; gap: 6rpx; }
.notice-title { font-size: 28rpx; font-weight: 600; color: $ink; line-height: 1.4; }
.notice-meta { font-size: 21rpx; color: $info; }
.notice-body {
  margin-top: 18rpx;
  padding-top: 18rpx;
  border-top: 1rpx dashed rgba(174, 150, 220, 0.3);
  display: flex;
  flex-direction: column;
  gap: 12rpx;
}
.notice-content { font-size: 25rpx; color: $ink-2; line-height: 1.7; }
.notice-publisher { font-size: 22rpx; color: $info; }

.loading { padding: 120rpx 0; text-align: center; }
.loading-text { color: $info; font-size: 26rpx; }
.load-more { padding: 30rpx 0; text-align: center; }
.load-more-text { font-size: 25rpx; color: $primary-deep; }
</style>
