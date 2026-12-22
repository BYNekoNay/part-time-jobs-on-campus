<template>
  <div>
    <el-card shadow="never" class="mb">
      <template #header>
        <div class="head">
          <span>系统总览</span>
          <el-button type="primary" :icon="Refresh" @click="load">刷新数据</el-button>
        </div>
      </template>

      <el-row :gutter="16">
        <el-col v-for="c in cards" :key="c.key" :xs="12" :sm="8" :md="6" class="mb">
          <div class="stat-card">
            <div class="num">{{ c.value }}</div>
            <div class="label">{{ c.label }}</div>
          </div>
        </el-col>
      </el-row>
    </el-card>

    <el-row :gutter="16">
      <!-- 岗位 / 报名 / 雇佣 -->
      <el-col :md="12">
        <el-card shadow="never" class="mb">
          <template #header>岗位与雇佣</template>
          <div class="ptitle">岗位</div>
          <el-row :gutter="12">
            <el-col :span="8"><mini :label="'岗位总数'" :value="s.jobTotal" /></el-col>
            <el-col :span="8"><mini label="已发布" :value="s.jobPublished" /></el-col>
            <el-col :span="8"><mini label="待审核" :value="s.jobPendingReview" /></el-col>
          </el-row>
          <div class="ptitle">报名与雇佣</div>
          <el-row :gutter="12">
            <el-col :span="6"><mini label="报名总数" :value="s.applicationTotal" /></el-col>
            <el-col :span="6"><mini label="在报状态" :value="s.applicationActive" /></el-col>
            <el-col :span="6"><mini label="生效雇佣" :value="s.employmentActive" /></el-col>
            <el-col :span="6"><mini label="雇佣总数" :value="s.employmentTotal" /></el-col>
          </el-row>
        </el-card>
      </el-col>

      <!-- 工资与保证金 -->
      <el-col :md="12">
        <el-card shadow="never" class="mb">
          <template #header>工资与保证金</template>
          <div class="ptitle">工资结算</div>
          <el-row :gutter="12">
            <el-col :span="8"><mini label="结算单数" :value="s.salaryTotal" /></el-col>
            <el-col :span="8"><mini label="已发放" :value="s.salaryPaid" /></el-col>
            <el-col :span="8"><mini label="实发(¥)" :value="fmtMoney(s.salaryPaidAmount)" /></el-col>
          </el-row>
          <div class="ptitle">单位保证金</div>
          <el-row :gutter="12">
            <el-col :span="12"><mini label="缴纳记录" :value="s.depositPaidRecords" /></el-col>
            <el-col :span="12"><mini label="保证金余额合计(¥)" :value="fmtMoney(s.depositTotalAmount)" /></el-col>
          <el-col :span="12"><mini label="冻结保证金(¥)" :value="fmtMoney(s.depositFrozenAmount)" /></el-col>
          <el-col :span="12"><mini label="已确认工时(h)" :value="fmtNum(s.workhourConfirmedHours)" /></el-col>
          </el-row>
        </el-card>
      </el-col>

      <!-- 考勤 / 纠纷 / 信誉 -->
      <el-col :md="12">
        <el-card shadow="never" class="mb">
          <template #header>考勤与纠纷</template>
          <div class="ptitle">考勤工时</div>
          <el-row :gutter="12">
            <el-col :span="8"><mini label="考勤记录" :value="s.attendanceTotal" /></el-col>
            <el-col :span="8"><mini label="已确认工时" :value="s.workhourConfirmedDays" /></el-col>
          </el-row>
          <div class="ptitle">劳动纠纷</div>
          <el-row :gutter="12">
            <el-col :span="12"><mini label="待受理" :value="s.disputePending" /></el-col>
            <el-col :span="12"><mini label="处理中" :value="s.disputeProcessing" /></el-col>
          </el-row>
        </el-card>
      </el-col>

      <!-- 信誉风险 -->
      <el-col :md="12">
        <el-card shadow="never" class="mb">
          <template #header>信誉风险</template>
          <el-row :gutter="12">
            <el-col :span="8"><mini label="低信誉单位" :value="s.lowReputationEmployers" /></el-col>
            <el-col :span="8"><mini label="低信誉学生" :value="s.lowReputationStudents" /></el-col>
            <el-col :span="8"><mini label="拟纳入黑名单" :value="s.lowReputationBelow60" /></el-col>
          </el-row>
        </el-card>
      </el-col>
    </el-row>

    <el-row :gutter="16">
      <el-col :md="12">
        <el-card shadow="never" class="mb">
          <template #header>岗位分类分布</template>
          <EChart v-if="distChart.option" :option="distChart.option" height="300px" />
          <el-empty v-else description="暂无岗位数据" :image-size="80" />
        </el-card>
      </el-col>
      <el-col :md="12">
        <el-card shadow="never" class="mb">
          <template #header>近 8 周工资发放趋势</template>
          <EChart v-if="trendChart.option" :option="trendChart.option" height="300px" />
          <el-empty v-else description="暂无工资数据" :image-size="80" />
        </el-card>
      </el-col>
    </el-row>
  </div>
</template>

<script setup>
import { h, ref, computed, onMounted } from 'vue'
import { Refresh } from '@element-plus/icons-vue'
import { getOverview, getJobDistribution, getSalaryTrend } from '@/api/stats'
import EChart from '@/components/EChart.vue'

const CHART_COLORS = ['#AE96DC', '#6FA383', '#D9A94E', '#E2706A', '#8B839B', '#C2B0E5']

const Mini = (props) =>
  h('div', { class: 'mini' }, [
    h('div', { class: 'mini-num' }, props.value ?? 0),
    h('div', { class: 'mini-label' }, props.label)
  ])
Mini.props = ['label', 'value']

const s = ref({})
const distChart = ref({})
const trendChart = ref({})

function buildDistChart(data) {
  if (!data || data.length === 0) {
    distChart.value = {}
    return
  }
  distChart.value = {
    option: {
      color: CHART_COLORS,
      tooltip: { trigger: 'item', formatter: '{b}：{c} 个（{d}%）' },
      legend: { bottom: 0, icon: 'circle', textStyle: { color: '#8B839B' } },
      series: [
        {
          type: 'pie',
          radius: ['38%', '62%'],
          center: ['50%', '44%'],
          avoidLabelOverlap: true,
          itemStyle: { borderRadius: 8, borderColor: '#fff', borderWidth: 2 },
          label: { color: '#5F5873', formatter: '{b}\n{c}' },
          data: data.map((d) => ({ name: d.categoryName, value: d.count }))
        }
      ]
    }
  }
}

function buildTrendChart(data) {
  if (!data || data.length === 0) {
    trendChart.value = {}
    return
  }
  trendChart.value = {
    option: {
      color: ['#AE96DC'],
      tooltip: { trigger: 'axis', valueFormatter: (v) => `¥${Number(v).toFixed(2)}` },
      grid: { left: 56, right: 16, top: 30, bottom: 28 },
      xAxis: {
        type: 'category',
        data: data.map((d) => d.weekLabel),
        axisLine: { lineStyle: { color: '#E3DCEF' } },
        axisLabel: { color: '#8B839B' }
      },
      yAxis: {
        type: 'value',
        axisLabel: { color: '#8B839B', formatter: '¥{value}' },
        splitLine: { lineStyle: { color: '#F0EBF6' } }
      },
      series: [
        {
          type: 'bar',
          data: data.map((d) => Number(d.amount)),
          barWidth: 26,
          itemStyle: { borderRadius: [8, 8, 0, 0] },
          label: { show: true, position: 'top', color: '#5F5873', formatter: (p) => Number(p.value).toFixed(0) }
        }
      ]
    }
  }
}

const cards = computed(() => [
  { key: 'jobTotal', label: '岗位总数', value: s.value.jobTotal },
  { key: 'employmentActive', label: '生效雇佣', value: s.value.employmentActive },
  { key: 'salaryPaid', label: '已发工资单', value: s.value.salaryPaid },
  { key: 'depositPaidRecords', label: '保证金记录', value: s.value.depositPaidRecords },
  { key: 'attendanceTotal', label: '考勤记录', value: s.value.attendanceTotal },
  { key: 'disputePending', label: '待受理纠纷', value: s.value.disputePending }
])

function fmtNum(v) { return v == null ? '0.00' : Number(v).toFixed(2) }
function fmtMoney(v) {
  if (v === null || v === undefined) return '0.00'
  return Number(v).toLocaleString('zh-CN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })
}

async function load() {
  try {
    const res = await getOverview()
    s.value = res.data || {}
  } catch (e) { /* 请求失败由拦截器提示 */ }
  try {
    const dist = await getJobDistribution()
    buildDistChart(dist.data)
  } catch (e) { /* 图表接口失败不阻塞 */ }
  try {
    const trend = await getSalaryTrend(8)
    buildTrendChart(trend.data)
  } catch (e) { /* 图表接口失败不阻塞 */ }
}

onMounted(load)
</script>

<style scoped>
.mb { margin-bottom: 16px; }
.head { display: flex; justify-content: space-between; align-items: center; }
.stat-card { background: linear-gradient(135deg, #C9B4EA 0%, #AE96DC 55%, #B99FDD 100%); border-radius: 16px; color: #fff; padding: 20px; text-align: center; box-shadow: var(--shadow-sm); }
.num { font-size: 28px; font-weight: 700; }
.label { font-size: 13px; opacity: 0.9; margin-top: 6px; }
.ptitle { font-size: 13px; color: var(--el-text-color-regular); margin: 12px 0 8px; }
.mini { background: var(--el-fill-color-light); border-radius: 10px; padding: 12px; text-align: center; margin-bottom: 8px; }
.mini-num { font-size: 20px; font-weight: 700; color: var(--ink); }
.mini-label { font-size: 12px; color: var(--el-text-color-regular); margin-top: 4px; }
</style>