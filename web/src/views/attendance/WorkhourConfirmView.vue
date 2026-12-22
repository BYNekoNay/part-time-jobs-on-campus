<template>
  <el-card shadow="never">
    <template #header>
      <div class="head">
        <span>工时确认</span>
        <div class="filters">
          <el-radio-group v-model="period" @change="reload">
            <el-radio-button value="DAY">按日</el-radio-button>
            <el-radio-button value="WEEK">按周</el-radio-button>
            <el-radio-button value="MONTH">按月</el-radio-button>
          </el-radio-group>
          <el-select v-model="statusFilter" placeholder="状态" clearable class="sel" @change="reload">
            <el-option v-for="(v, k) in WORKHOUR_CONFIRM" :key="k" :label="v.label" :value="k" />
          </el-select>
          <el-date-picker v-model="refDate" type="date" value-format="YYYY-MM-DD" placeholder="参考日期(默认今天)" class="date" @change="reload" />
        </div>
      </div>
    </template>

    <el-table v-loading="loading" :data="list" stripe>
      <el-table-column prop="studentName" label="学生" width="100" />
      <el-table-column prop="jobName" label="岗位" min-width="140" show-overflow-tooltip />
      <el-table-column prop="periodStart" label="周期开始" width="110" />
      <el-table-column prop="periodEnd" label="周期结束" width="110" />
      <el-table-column label="工时(h)" width="110">
        <template #default="{ row }"><span class="hl">{{ fmt(row.workHours) }}</span></template>
      </el-table-column>
      <el-table-column label="单价" width="100">
        <template #default="{ row }">¥{{ fmt(row.unitPrice) }}</template>
      </el-table-column>
      <el-table-column label="应发" width="100">
        <template #default="{ row }">
          <span v-if="row.estimatedAmount != null">¥{{ fmt(row.estimatedAmount) }}</span>
          <span v-else-if="row.workHours != null && row.unitPrice != null">¥{{ fmt(Number(row.workHours) * Number(row.unitPrice)) }}</span>
        </template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="whStatus(row.confirmStatus).type" size="small">{{ whStatus(row.confirmStatus).label }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="110" fixed="right">
        <template #default="{ row }">
          <template v-if="period === 'DAY'">
            <el-button v-if="row.confirmStatus === 'PENDING' && row.id" size="small" type="primary" @click="doConfirm(row)">确认</el-button>
            <span v-else class="muted">{{ whStatus(row.confirmStatus).label }}</span>
          </template>
          <template v-else>
            <el-button v-if="row.confirmStatus === 'PENDING'" size="small" type="primary" plain @click="doConfirmPeriod(row)">确认该周期</el-button>
            <span v-else class="muted">{{ whStatus(row.confirmStatus).label }}</span>
          </template>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager" v-if="total > 0">
      <el-pagination background layout="total, prev, pager, next" :total="total" :current-page="pagination.current" :page-size="pagination.size" @current-change="onPage" />
    </div>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { queryWorkhours, confirmWorkhour, confirmWorkhourPeriod } from '@/api/workhour'
import { whStatus, WORKHOUR_CONFIRM } from '@/utils/constants'

const period = ref('DAY')
const statusFilter = ref('PENDING')
const refDate = ref('')
const list = ref([])
const total = ref(0)
const loading = ref(false)
const pagination = reactive({ current: 1, size: 10 })

const fmt = (v) => (v == null ? '0.00' : Number(v).toFixed(2))

async function load() {
  loading.value = true
  try {
    const params = { period: period.value, page: pagination.current, size: pagination.size }
    if (statusFilter.value) params.status = statusFilter.value
    if (refDate.value) params.date = refDate.value
    const res = await queryWorkhours(params)
    list.value = res.data.records || []
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

function reload() { pagination.current = 1; load() }
function onPage(page) { pagination.current = page; load() }

async function doConfirm(row) {
  if (!row.id) return ElMessage.warning('聚合行无法单条确认，请使用「确认该周期」或切换到按日视图')
  await ElMessageBox.confirm(`确认学生「${row.studentName}」${row.periodStart} 的日工时 ${fmt(row.workHours)}h 吗？`, '工时确认', { type: 'info' })
  await confirmWorkhour(row.id)
  ElMessage.success('已确认')
  reload()
}

async function doConfirmPeriod(row) {
  await ElMessageBox.confirm(
    `将一次性确认学生「${row.studentName}」在 ${row.periodStart} ~ ${row.periodEnd} 期间所有待确认的日工时（合计 ${fmt(row.workHours)}h），确认继续吗？`,
    '按周期批量确认',
    { type: 'info' }
  )
  const res = await confirmWorkhourPeriod({
    employmentId: row.employmentId,
    start: row.periodStart,
    end: row.periodEnd
  })
  ElMessage.success(`已确认 ${res.data ?? 0} 天日工时`)
  reload()
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 12px; }
.filters { display: flex; gap: 12px; align-items: center; }
.sel { width: 140px; }
.date { width: 180px; }
.hl { color: var(--primary-deep); font-weight: 600; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
.muted { color: var(--el-text-color-regular); font-size: 13px; }
</style>