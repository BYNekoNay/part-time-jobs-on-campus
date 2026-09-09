<template>
  <div>
    <el-card shadow="never" class="mb">
      <template #header>今日打卡</template>
      <el-empty v-if="!loading && todayList.length === 0" description="暂无生效中的雇佣岗位" />
      <el-row :gutter="16">
        <el-col :xs="24" :sm="12" :md="8" v-for="item in todayList" :key="item.employmentId">
          <div class="clk-card">
            <div class="clk-head">
              <span class="job">{{ item.jobName }}</span>
              <el-tag :type="!item.attendanceId ? 'info' : item.checkOutTime ? 'success' : 'primary'" size="small">
                {{ item.checkOutTime ? '已完成' : item.attendanceId ? '已签到' : '未签到' }}
              </el-tag>
            </div>
            <div class="unit">{{ item.unitName }} · 单价 ¥{{ fmt(item.salaryStandard) }}</div>
            <div class="times">
              <div class="t"><label>签到</label><span>{{ item.checkInTime ? dt(item.checkInTime) : '-' }}</span></div>
              <div class="t"><label>签退</label><span>{{ item.checkOutTime ? dt(item.checkOutTime) : '-' }}</span></div>
            </div>
            <div class="actions">
              <el-button v-if="!item.attendanceId" type="primary" :loading="acting === item.employmentId" @click="doCheckIn(item)">
                签到
              </el-button>
              <el-button v-else-if="!item.checkOutTime" type="warning" :loading="acting === item.employmentId" @click="doCheckOut(item)">
                签退
              </el-button>
              <el-button v-else disabled>今日已完成</el-button>
            </div>
          </div>
        </el-col>
      </el-row>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div class="head">
          <span>考勤记录</span>
          <div class="filters">
            <el-date-picker
              v-model="dateRange"
              type="daterange"
              value-format="YYYY-MM-DD"
              range-separator="至"
              start-placeholder="开始日期"
              end-placeholder="结束日期"
              class="date"
              @change="reload"
            />
            <el-button @click="resetRange">重置</el-button>
          </div>
        </div>
      </template>
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="workDate" label="日期" width="120" />
        <el-table-column prop="jobName" label="岗位" min-width="150" show-overflow-tooltip />
        <el-table-column prop="unitName" label="单位" min-width="130" show-overflow-tooltip />
        <el-table-column label="签到" width="160">
          <template #default="{ row }">{{ row.checkInTime ? dt(row.checkInTime) : '-' }}</template>
        </el-table-column>
        <el-table-column label="签退" width="160">
          <template #default="{ row }">{{ row.checkOutTime ? dt(row.checkOutTime) : '-' }}</template>
        </el-table-column>
        <el-table-column label="工时" width="90">
          <template #default="{ row }">{{ fmtHours(row.workHours) }} h</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="attStatus(row.status).type">{{ attStatus(row.status).label }}</el-tag>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager" v-if="total > 0">
        <el-pagination background layout="total, prev, pager, next" :total="total" :current-page="pagination.current" :page-size="pagination.size" @current-change="onPage" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getTodayAttendance, checkIn, checkOut, getAttendances } from '@/api/attendance'
import { attStatus } from '@/utils/constants'

const todayList = ref([])
const list = ref([])
const total = ref(0)
const loading = ref(false)
const acting = ref(null)
const dateRange = ref(null)
const pagination = reactive({ current: 1, size: 10 })

const fmt = (v) => (v == null ? '-' : Number(v).toFixed(2))
const fmtHours = (v) => (v == null ? '0.00' : Number(v).toFixed(2))
const dt = (s) => (s ? String(s).replace('T', ' ').slice(0, 19) : '-')

async function loadToday() {
  const res = await getTodayAttendance()
  todayList.value = res.data || []
}

async function load() {
  loading.value = true
  try {
    const params = { page: pagination.current, size: pagination.size }
    if (dateRange.value && dateRange.value.length === 2) {
      params.startDate = dateRange.value[0]
      params.endDate = dateRange.value[1]
    }
    const res = await getAttendances(params)
    list.value = res.data.records || []
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

function reload() { pagination.current = 1; load() }
function onPage(page) { pagination.current = page; load() }
function resetRange() { dateRange.value = null; reload() }

async function doCheckIn(item) {
  acting.value = item.employmentId
  try {
    await checkIn({ employmentId: item.employmentId })
    ElMessage.success('签到成功')
    loadToday()
  } finally {
    acting.value = null
  }
}

async function doCheckOut(item) {
  acting.value = item.employmentId
  try {
    await checkOut({ attendanceId: item.attendanceId })
    ElMessage.success('签退成功，已生成工时')
    loadToday()
    load()
  } finally {
    acting.value = null
  }
}

onMounted(() => {
  loadToday()
  load()
})
</script>

<style scoped>
.mb { margin-bottom: 16px; }
.clk-card { border: 1px solid var(--el-border-color-lighter); border-radius: 12px; padding: 16px; margin-bottom: 16px; }
.clk-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 6px; }
.job { font-size: 15px; font-weight: 600; color: var(--ink); }
.unit { color: var(--el-text-color-regular); font-size: 13px; margin-bottom: 12px; }
.times { display: flex; gap: 24px; margin-bottom: 14px; }
.t { display: flex; flex-direction: column; gap: 2px; }
.t label { color: var(--el-text-color-regular); font-size: 12px; }
.t span { color: var(--ink); font-size: 14px; font-family: monospace; }
.actions { text-align: right; }
.head { display: flex; justify-content: space-between; align-items: center; }
.filters { display: flex; gap: 12px; }
.date { width: 260px; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
</style>