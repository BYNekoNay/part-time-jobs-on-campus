<template>
  <div>
    <el-card shadow="never" class="mb">
      <template #header>
        <div class="head">
          <span>工资结算</span>
          <div class="filters">
            <el-select v-model="statusFilter" placeholder="状态" clearable class="sel" @change="reload">
              <el-option v-for="(v, k) in SALARY_STATUS" :key="k" :label="v.label" :value="k" />
            </el-select>
          </div>
          <el-button @click="doExport">导出 CSV</el-button>
        </div>
      </template>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="jobName" label="岗位" min-width="140" show-overflow-tooltip />
        <el-table-column prop="unitName" label="单位" min-width="130" show-overflow-tooltip />
        <el-table-column label="周期" min-width="170">
          <template #default="{ row }">{{ row.periodStart }} ~ {{ row.periodEnd }}</template>
        </el-table-column>
        <el-table-column label="工时(h)" width="90">
          <template #default="{ row }">{{ fmt(row.workHours) }}</template>
        </el-table-column>
        <el-table-column label="单价" width="80">
          <template #default="{ row }">¥{{ fmt(row.unitPrice) }}</template>
        </el-table-column>
        <el-table-column label="应发" width="90">
          <template #default="{ row }">¥{{ fmt(row.grossAmount) }}</template>
        </el-table-column>
        <el-table-column label="扣除" width="90">
          <template #default="{ row }">¥{{ fmt(row.deductionAmount) }}</template>
        </el-table-column>
        <el-table-column label="已发" width="90">
          <template #default="{ row }">¥{{ fmt(row.paidAmount) }}</template>
        </el-table-column>
        <el-table-column label="实发" width="100">
          <template #default="{ row }"><span class="hl">¥{{ fmt(row.netAmount) }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="salaryStatus(row.status).type" size="small">{{ salaryStatus(row.status).label }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="收款确认" width="90">
          <template #default="{ row }">
            <el-tag :type="salaryConfirm(row.confirmStatus).type" size="small">{{ salaryConfirm(row.confirmStatus).label }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 'PAID' && row.confirmStatus !== 'CONFIRMED'">
              <el-button size="small" type="success" @click="doConfirm(row)">确认收款</el-button>
            </template>
            <el-button v-if="row.status === 'APPROVED' || row.status === 'PAID'" size="small" text type="danger" @click="openAppeal(row)">申诉</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager" v-if="total > 0">
        <el-pagination background layout="total, prev, pager, next" :total="total" :current-page="pagination.current" :page-size="pagination.size" @current-change="onPage" />
      </div>
    </el-card>

    <el-card shadow="never">
      <template #header>我的工资申诉</template>
      <el-table v-loading="loadingAppeal" :data="appeals" stripe>
        <el-table-column prop="jobName" label="岗位" min-width="140" show-overflow-tooltip />
        <el-table-column label="类型" width="90">
          <template #default="{ row }">
            <el-tag :type="salaryAppealType(row.appealType).type" size="small">{{ salaryAppealType(row.appealType).label }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="reason" label="申诉理由" min-width="180" show-overflow-tooltip />
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="appealStatus(row.status).type" size="small">{{ appealStatus(row.status).label }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="adminRemark" label="处理说明" min-width="140" show-overflow-tooltip />
      </el-table>
    </el-card>

    <el-dialog v-model="appealVisible" title="工资申诉" width="440px" append-to-body>
      <el-form label-width="90px">
        <el-form-item label="岗位">{{ appealTarget?.jobName }}</el-form-item>
        <el-form-item label="实发金额">{{ appealTarget ? `¥${fmt(appealTarget.netAmount)}` : '-' }}</el-form-item>
        <el-form-item label="申诉类型">
          <el-select v-model="appealForm.appealType" style="width: 100%">
            <el-option v-for="(v, k) in SALARY_APPEAL_TYPE" :key="k" :label="v.label" :value="k" />
          </el-select>
        </el-form-item>
        <el-form-item label="申诉理由" required>
          <el-input v-model="appealForm.reason" type="textarea" :rows="3" maxlength="300" show-word-limit placeholder="说明申诉原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="appealVisible = false">取消</el-button>
        <el-button type="danger" :loading="submitting" :disabled="!appealForm.reason.trim()" @click="doAppeal">提交申诉</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getSalaries, confirmSalary, appealSalary, getSalaryAppeals, exportSalaries } from '@/api/salary'
import { salaryStatus, salaryConfirm, salaryAppealType, appealStatus, SALARY_STATUS, SALARY_APPEAL_TYPE } from '@/utils/constants'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const statusFilter = ref('')
const pagination = reactive({ current: 1, size: 10 })
const appeals = ref([])
const loadingAppeal = ref(false)
const appealVisible = ref(false)
const appealTarget = ref(null)
const submitting = ref(false)
const appealForm = reactive({ reason: '', appealType: 'ACCURACY' })

const fmt = (v) => (v == null ? '0.00' : Number(v).toFixed(2))

async function load() {
  loading.value = true
  try {
    const params = { page: pagination.current, size: pagination.size }
    if (statusFilter.value) params.status = statusFilter.value
    const res = await getSalaries(params)
    list.value = res.data.records || []
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

async function doExport() {
  try {
    const params = {}
    if (statusFilter.value) params.status = statusFilter.value
    const blob = await exportSalaries(params)
    const url = window.URL.createObjectURL(new Blob([blob]))
    const a = document.createElement('a')
    a.href = url
    a.download = '工资结算单.csv'
    document.body.appendChild(a)
    a.click()
    a.remove()
    window.URL.revokeObjectURL(url)
  } catch (e) {
    ElMessage.error('导出失败，请稍后重试')
  }
}
function reload() { pagination.current = 1; load() }
function onPage(page) { pagination.current = page; load() }

async function loadAppeals() {
  loadingAppeal.value = true
  try {
    const res = await getSalaryAppeals({ page: 1, size: 50 })
    appeals.value = res.data.records || []
  } finally {
    loadingAppeal.value = false
  }
}

async function doConfirm(row) {
  await ElMessageBox.confirm(`确认已收到「${row.jobName}」本期工资 ¥${fmt(row.netAmount)} 吗？`, '确认收款', { type: 'success' })
  await confirmSalary(row.id)
  ElMessage.success('已确认收款')
  reload()
}

function openAppeal(row) {
  appealTarget.value = row
  appealForm.reason = ''
  appealForm.appealType = 'ACCURACY'
  appealVisible.value = true
}

async function doAppeal() {
  submitting.value = true
  try {
    await appealSalary(appealTarget.value.id, { ...appealForm })
    ElMessage.success('申诉已提交，等待处理')
    appealVisible.value = false
    load()
    loadAppeals()
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  load()
  loadAppeals()
})
</script>

<style scoped>
.mb { margin-bottom: 16px; }
.head { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 12px; }
.filters { display: flex; gap: 12px; align-items: center; }
.sel { width: 150px; }
.hl { color: var(--el-color-success); font-weight: 600; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
</style>