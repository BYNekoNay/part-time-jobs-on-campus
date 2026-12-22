<template>
  <div>
    <el-card shadow="never" class="mb">
      <template #header>
        <div class="head">
          <span>工资结算审核</span>
          <div class="filters">
            <el-select v-model="statusFilter" placeholder="状态" clearable class="sel" @change="reload">
              <el-option v-for="(v, k) in SALARY_STATUS" :key="k" :label="v.label" :value="k" />
            </el-select>
          </div>
          <el-button @click="doExport">导出 CSV</el-button>
        </div>
      </template>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="studentName" label="学生" width="100" />
        <el-table-column prop="jobName" label="岗位" min-width="140" show-overflow-tooltip />
        <el-table-column prop="unitName" label="单位" min-width="130" show-overflow-tooltip />
        <el-table-column label="周期" min-width="170">
          <template #default="{ row }">{{ row.periodStart }} ~ {{ row.periodEnd }}</template>
        </el-table-column>
        <el-table-column label="工时(h)" width="80">
          <template #default="{ row }">{{ fmt(row.workHours) }}</template>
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
        <el-table-column label="实发" width="90">
          <template #default="{ row }"><span class="hl">¥{{ fmt(row.netAmount) }}</span></template>
        </el-table-column>
        <el-table-column label="状态" width="120">
          <template #default="{ row }">
            <el-tag :type="salaryStatus(row.status).type" size="small">{{ salaryStatus(row.status).label }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 'PENDING_ADMIN_REVIEW'">
              <el-button size="small" type="success" @click="audit(row, true)">通过</el-button>
              <el-button size="small" type="danger" plain @click="audit(row, false)">驳回</el-button>
            </template>
            <template v-else-if="row.status === 'APPROVED'">
              <el-button size="small" type="primary" @click="openPay(row)">发放</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager" v-if="total > 0">
        <el-pagination background layout="total, prev, pager, next" :total="total" :current-page="pagination.current" :page-size="pagination.size" @current-change="onPage" />
      </div>
    </el-card>

    <el-card shadow="never">
      <template #header>工资申诉处理</template>
      <el-table v-loading="loadingAppeal" :data="appeals" stripe>
        <el-table-column prop="studentName" label="学生" width="100" />
        <el-table-column prop="jobName" label="岗位" min-width="130" show-overflow-tooltip />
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
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 'PENDING_REVIEW'">
              <el-button size="small" type="primary" @click="openAuditAppeal(row)">处理</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>
    </el-card>

    <el-dialog v-model="payVisible" title="发放工资" width="440px" append-to-body>
      <el-form label-width="80px">
        <el-form-item label="学生">{{ payTarget?.studentName }}</el-form-item>
        <el-form-item label="实发金额">¥{{ payTarget ? fmt(payTarget.netAmount) : '-' }}</el-form-item>
        <el-form-item label="凭证编号">
          <el-input v-model="payForm.voucherId" placeholder="填写发放凭证编号（必填，正整数）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="payVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="doPayConfirm">确认发放</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="auditAppealVisible" title="处理工资申诉" width="440px" append-to-body>
      <el-form label-width="90px">
        <el-form-item label="学生">{{ appealTarget?.studentName }}</el-form-item>
        <el-form-item label="申诉理由">{{ appealTarget?.reason }}</el-form-item>
        <el-form-item label="处理说明">
          <el-input v-model="auditAppealForm.adminRemark" type="textarea" :rows="3" maxlength="300" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="auditAppealVisible = false">取消</el-button>
        <el-button type="danger" plain @click="auditAppealTarget(false)">驳回</el-button>
        <el-button type="success" @click="auditAppealTarget(true)">同意</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getSalaries, auditSalary, paySalary, getSalaryAppeals, auditSalaryAppeal, exportSalaries } from '@/api/salary'
import { salaryStatus, salaryAppealType, appealStatus, SALARY_STATUS } from '@/utils/constants'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const statusFilter = ref('')
const pagination = reactive({ current: 1, size: 10 })
const appeals = ref([])
const loadingAppeal = ref(false)
const submitting = ref(false)
const payVisible = ref(false)
const payTarget = ref(null)
const payForm = reactive({ voucherId: '' })
const auditAppealVisible = ref(false)
const appealTarget = ref(null)
const auditAppealForm = reactive({ adminRemark: '' })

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

async function audit(row, approved) {
  await ElMessageBox.confirm(approved ? `通过「${row.studentName}」的工资结算单吗？` : '确定驳回该结算单？', '审核', { type: approved ? 'info' : 'warning' })
  await auditSalary(row.id, { approved })
  ElMessage.success(approved ? '已通过' : '已驳回')
  reload()
}

function openPay(row) {
  payTarget.value = row
  payForm.voucherId = ''
  payVisible.value = true
}

async function doPayConfirm() {
  if (!/^[1-9]\d*$/.test(String(payForm.voucherId || '').trim())) {
    return ElMessage.warning('请填写有效的凭证编号（正整数）')
  }
  submitting.value = true
  try {
    await paySalary(payTarget.value.id, { voucherId: Number(String(payForm.voucherId).trim()) })
    ElMessage.success('已发放')
    payVisible.value = false
    reload()
  } finally {
    submitting.value = false
  }
}

function openAuditAppeal(row) {
  appealTarget.value = row
  auditAppealForm.adminRemark = ''
  auditAppealVisible.value = true
}

async function auditAppealTarget(approved) {
  if (!approved && !String(auditAppealForm.adminRemark || '').trim()) {
    return ElMessage.warning('驳回申诉时必须填写处理说明')
  }
  await auditSalaryAppeal(appealTarget.value.id, { approved, adminRemark: auditAppealForm.adminRemark })
  ElMessage.success(approved ? '已同意' : '已驳回')
  auditAppealVisible.value = false
  loadAppeals()
  reload()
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