<template>
  <view class="page">
    <view class="search-bar">
      <view class="search-box">
        <uni-icons type="search" :size="18" color="#8B839B" />
        <input
          v-model="keyword"
          class="search-input"
          placeholder="搜索岗位名称 / 工作内容"
          confirm-type="search"
          @confirm="onSearch"
        />
        <text v-if="keyword" class="clear" @click="onClear"><uni-icons type="closeempty" :size="16" color="#B9B0C9" /></text>
      </view>
      <text class="search-btn" @click="onSearch">搜索</text>
    </view>

    <scroll-view scroll-x class="chips" :show-scrollbar="false">
      <view class="chip-row">
        <view
          v-for="c in categories"
          :key="c.id"
          class="chip"
          :class="{ active: c.id === query.categoryId }"
          @click="pickCategory(c)"
        >
          {{ c.categoryName }}
        </view>
      </view>
    </scroll-view>

    <view class="settle-row">
      <view
        v-for="s in settleOptions"
        :key="s.value"
        class="settle-chip"
        :class="{ active: query.settlementType === s.value }"
        @click="pickSettle(s.value)"
      >
        {{ s.label }}
      </view>
      <view class="settle-chip more" :class="{ active: filterVisible || hasExtraFilter }" @click="filterVisible = !filterVisible">
        {{ filterVisible ? '收起筛选' : '地点/薪资筛选' }}
      </view>
    </view>

    <view v-if="filterVisible" class="filter-panel">
      <view class="filter-field">
        <text class="filter-label">工作地点</text>
        <input v-model="query.workLocation" class="filter-input" placeholder="如：图书馆 / 行政楼" confirm-type="search" @confirm="onSearch" />
      </view>
      <view class="filter-field">
        <text class="filter-label">薪资区间</text>
        <view class="salary-inputs">
          <input v-model="query.minSalary" class="filter-input num" type="digit" placeholder="最低" />
          <text class="filter-sep">—</text>
          <input v-model="query.maxSalary" class="filter-input num" type="digit" placeholder="最高" />
        </view>
      </view>
      <view class="filter-actions">
        <view class="filter-btn ghost" @click="clearExtra"><text class="filter-btn-text ghost-text">清空</text></view>
        <view class="filter-btn" @click="onSearch"><text class="filter-btn-text">应用筛选</text></view>
      </view>
    </view>

    <view v-if="loading" class="loading">
      <text class="loading-text">加载中...</text>
    </view>

    <view v-else-if="list.length === 0">
      <EmptyState text="暂无符合条件的岗位" />
    </view>

    <view v-else class="job-list">
      <JobCard v-for="job in list" :key="job.id" :job="job" @fav="toggleFav" />
    </view>

    <view v-if="list.length > 0 && hasMore" class="load-more" @click="loadMore">
      <text class="load-more-text">加载更多</text>
    </view>
    <view v-if="list.length > 0 && !hasMore" class="load-more">
      <text class="load-more-text muted">没有更多了</text>
    </view>

    <TabBar current="jobs" />
  </view>
</template>

<script setup>
import { computed, reactive, ref } from 'vue'
import { onLoad, onShow, onReachBottom } from '@dcloudio/uni-app'
import TabBar from '@/components/TabBar.vue'
import EmptyState from '@/components/EmptyState.vue'
import JobCard from '@/components/JobCard.vue'
import { listCategories, searchJobs, favJob, unfavJob } from '@/api/job'
import { guardPage } from '@/utils/guard'

const keyword = ref('')
const categories = ref([])
const list = ref([])
const loading = ref(false)
const page = ref(1)
const total = ref(0)
const hasMore = ref(true)

const query = reactive({
  categoryId: null,
  settlementType: null,
  workLocation: '',
  minSalary: '',
  maxSalary: ''
})

const filterVisible = ref(false)
const hasExtraFilter = computed(() => !!(query.workLocation.trim() || query.minSalary !== '' || query.maxSalary !== ''))

const settleOptions = [
  { label: '全部', value: null },
  { label: '按小时', value: 'HOURLY' },
  { label: '按班次', value: 'PER_SHIFT' }
]

onLoad(() => {
  loadCategories()
  refresh()
})

onShow(() => {
  if (!guardPage('/pages/jobs/list')) return
})

function loadCategories() {
  listCategories()
    .then((res) => {
      categories.value = res.data || []
    })
    .catch(() => {})
}

async function fetchList() {
  loading.value = true
  try {
    const params = {
      page: page.value,
      size: 10,
      status: 'PUBLISHED'
    }
    if (keyword.value.trim()) params.keyword = keyword.value.trim()
    if (query.categoryId) params.categoryId = query.categoryId
    if (query.settlementType) params.settlementType = query.settlementType
    if (query.workLocation.trim()) params.workLocation = query.workLocation.trim()
    if (query.minSalary !== '' && query.minSalary != null) params.minSalary = Number(query.minSalary)
    if (query.maxSalary !== '' && query.maxSalary != null) params.maxSalary = Number(query.maxSalary)
    const res = await searchJobs(params)
    const data = res.data || {}
    const records = data.records || []
    list.value = page.value === 1 ? records : list.value.concat(records)
    total.value = data.total || 0
    hasMore.value = list.value.length < total.value
  } catch (e) {
    list.value = []
    hasMore.value = false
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

function onSearch() {
  const min = query.minSalary === '' ? null : Number(query.minSalary)
  const max = query.maxSalary === '' ? null : Number(query.maxSalary)
  if ((min != null && (Number.isNaN(min) || min < 0)) || (max != null && (Number.isNaN(max) || max < 0))) {
    return uni.showToast({ title: '薪资须为非负数字', icon: 'none' })
  }
  if (min != null && max != null && min > max) {
    return uni.showToast({ title: '最低薪资不能大于最高薪资', icon: 'none' })
  }
  refresh()
}

function clearExtra() {
  query.workLocation = ''
  query.minSalary = ''
  query.maxSalary = ''
  refresh()
}

function onClear() {
  keyword.value = ''
  refresh()
}

function pickCategory(c) {
  query.categoryId = query.categoryId === c.id ? null : c.id
  refresh()
}

function pickSettle(v) {
  query.settlementType = v
  refresh()
}

async function toggleFav(job) {
  try {
    if (job.favorite) {
      await unfavJob(job.id)
      job.favorite = false
    } else {
      await favJob({ jobId: job.id })
      job.favorite = true
    }
    uni.showToast({ title: job.favorite ? '已收藏' : '已取消收藏', icon: 'none' })
  } catch (e) {
    /* toast 已抛出 */
  }
}

onReachBottom(() => {
  loadMore()
})
</script>

<style lang="scss" scoped>
.page {
  min-height: 100vh;
  padding: 20rpx 24rpx 160rpx;
  background: $bg-page;
}

.search-bar {
  display: flex;
  align-items: center;
  gap: 16rpx;
}

.search-box {
  flex: 1;
  display: flex;
  align-items: center;
  gap: 10rpx;
  background: #fff;
  border-radius: 999rpx;
  padding: 0 26rpx;
  height: 76rpx;
  box-shadow: 0 6rpx 20rpx rgba(90, 70, 140, 0.07);
}

.search-input {
  flex: 1;
  font-size: 26rpx;
  color: $ink;
}

.search-btn {
  font-size: 26rpx;
  color: $primary-deep;
  font-weight: 600;
  padding: 12rpx 8rpx;
}

.chips {
  margin-top: 22rpx;
  white-space: nowrap;
}

.chip-row {
  display: inline-flex;
  gap: 16rpx;
  padding: 4rpx 2rpx;
}

.chip {
  display: inline-block;
  font-size: 24rpx;
  color: $ink-2;
  background: #fff;
  border-radius: 999rpx;
  padding: 12rpx 28rpx;
  box-shadow: 0 4rpx 14rpx rgba(90, 70, 140, 0.06);
}

.chip.active {
  color: #fff;
  background: linear-gradient(135deg, #C3ADE8, #AE96DC);
  font-weight: 600;
}

.settle-row {
  margin-top: 20rpx;
  display: flex;
  gap: 16rpx;
}

.settle-chip {
  font-size: 24rpx;
  color: $info;
  padding: 8rpx 4rpx;
  border-bottom: 4rpx solid transparent;
}

.settle-chip.active {
  color: $primary-deep;
  font-weight: 700;
  border-bottom-color: $primary;
}

.settle-chip.more { margin-left: auto; }

.filter-panel {
  margin-top: 16rpx;
  padding: 24rpx;
  background: #fff;
  border-radius: 20rpx;
  box-shadow: 0 6rpx 20rpx rgba(90, 70, 140, 0.07);
  display: flex;
  flex-direction: column;
  gap: 20rpx;
}
.filter-field { display: flex; align-items: center; gap: 16rpx; }
.filter-label { font-size: 24rpx; color: $info; flex-shrink: 0; width: 120rpx; }
.filter-input {
  flex: 1;
  background: $bg-page;
  border-radius: 12rpx;
  padding: 14rpx 20rpx;
  font-size: 26rpx;
  color: $ink;
}
.salary-inputs { flex: 1; display: flex; align-items: center; gap: 12rpx; }
.filter-input.num { text-align: center; }
.filter-sep { color: $info; }
.filter-actions { display: flex; gap: 16rpx; }
.filter-btn {
  flex: 1;
  height: 72rpx;
  display: flex;
  align-items: center;
  justify-content: center;
  background: linear-gradient(135deg, #C3ADE8, #AE96DC);
  border-radius: 999rpx;
}
.filter-btn.ghost { background: $primary-soft-2; }
.filter-btn-text { font-size: 26rpx; color: #fff; }
.filter-btn-text.ghost-text { color: $primary-deep; }

.job-list {
  margin-top: 24rpx;
  display: flex;
  flex-direction: column;
  gap: 20rpx;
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
  padding: 30rpx 0 10rpx;
  text-align: center;
}

.load-more-text {
  color: $primary-deep;
  font-size: 25rpx;
}

.load-more-text.muted {
  color: $info;
}
</style>

