<template>
  <el-card shadow="never">
    <template #header>
      <div class="head">
        <span>工资结算管理</span>
        <div class="filters">
          <el-select v-model="statusFilter" placeholder="状态" clearable class="sel" @change="reload">
            <el-option v-for="(v, k) in SALARY_STATUS" :key="k" :label="v.label" :value="k" />
          </el-select>
          <el-button @click="doExport">导出 CSV</el-button>
          <el-button type="success" plain @click="doSelfRecharge">保证金充值（演示）</el-button>
        </div>
        <el-button type="primary" @click="openCreate">新增结算单</el-button>
      </div>
    </template>

    <el-table v-loading="loading" :data="list" stripe>
      <el-table-column prop="studentName" label="学生" width="100" />
      <el-table-column prop="jobName" label="岗位" min-width="140" show-overflow-tooltip />
      <el-table-column label="周期" min-width="170">
        <template #default="{ row }">{{ row.periodStart }} ~ {{ row.periodEnd }}</template>
      </el-table-column>
      <el-table-column label="工时(h)" width="90">
        <template #default="{ row }">{{ fmt(row.workHours) }}</template>
      </el-table-column>
      <el-table-column label="单价" width="80">
        <template #default="{ row }">¥{{ fmt(row.unitPrice) }}</template>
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
          <template v-if="row.status === 'PENDING_SUBMIT'">
            <el-button size="small" plain type="warning" @click="openEdit(row)">修改重提</el-button>
            <el-button size="small" type="primary" @click="doSubmit(row)">提交审核</el-button>
          </template>
          <span v-else class="muted">{{ salaryStatus(row.status).label }}</span>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager" v-if="total > 0">
      <el-pagination background layout="total, prev, pager, next" :total="total" :current-page="pagination.current" :page-size="pagination.size" @current-change="onPage" />
    </div>
  </el-card>

  <el-dialog v-model="createVisible" :title="editingId ? '修改并重新提交结算单' : '生成工资结算单'" width="500px" append-to-body>
    <el-form label-width="100px">
      <el-form-item label="雇佣岗位" required>
        <el-select v-model="createForm.employmentId" :disabled="!!editingId" placeholder="请选择生效中的学生岗位" style="width: 100%" filterable @change="onEmploymentChange">
          <el-option v-for="emp in activeEmployments" :key="emp.id" :label="`${emp.jobName} - ${emp.studentName}`" :value="emp.id" />
        </el-select>
      </el-form-item>
      <el-form-item v-if="createForm.employmentId" label="单价">
        <el-input v-model="createForm.unitPrice" disabled />
      </el-form-item>
      <el-form-item label="结算周期" required>
        <el-date-picker v-model="createForm.period" type="daterange" range-separator="至" start-placeholder="开始日期" end-placeholder="结束日期" value-format="YYYY-MM-DD" :disabled-date="disableFutureDate" style="width: 100%" />
      </el-form-item>
      <el-form-item label="扣除金额">
        <el-input-number v-model="createForm.deductionAmount" :min="0" :precision="2" style="width: 100%" />
      </el-form-item>
      <el-form-item label="扣除说明" required>
        <el-input v-model="createForm.deductionDetail" type="textarea" :rows="3" maxlength="300" show-word-limit placeholder="说明扣除原因" />
      </el-form-item>
    </el-form>
    <template #footer>
      <el-button @click="createVisible = false">取消</el-button>
      <el-button type="primary" :loading="submitting" :disabled="!createForm.employmentId || !createForm.period || !createForm.deductionDetail" @click="doCreate">{{ editingId ? '保存并重新提交' : '生成' }}</el-button>
    </template>
  </el-dialog>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getSalaries, createSalary, submitSalary } from '@/api/salary'
import { getEmployments } from '@/api/employment'
import { exportSalaries } from '@/api/salary'
import { selfRechargeDeposit } from '@/api/deposit'
import { salaryStatus, SALARY_STATUS } from '@/utils/constants'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const loadingEmps = ref(false)
const statusFilter = ref('')
const pagination = reactive({ current: 1, size: 10 })
const activeEmployments = ref([])
const createVisible = ref(false)
const submitting = ref(false)
const editingId = ref(null)
const createForm = reactive({
  employmentId: null,
  unitPrice: 0,
  period: [],
  deductionAmount: 0,
  deductionDetail: ''
})

const fmt = (v) => (v == null ? '0.00' : Number(v).toFixed(2))

// 结算周期不可包含未来日期（与后端校验一致），防止月中按整月结算锁死剩余工时
const disableFutureDate = (d) => d.getTime() > Date.now()

function onEmploymentChange(id) {
  const emp = activeEmployments.value.find(e => e.id === id)
  createForm.unitPrice = emp ? Number(emp.salaryStandard) : 0
}

async function loadEmployments() {
  loadingEmps.value = true
  try {
    const res = await getEmployments({ page: 1, size: 100 })
    activeEmployments.value = res.data.records || []
  } finally {
    loadingEmps.value = false
  }
}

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

async function doSelfRecharge() {
  await ElMessageBox.confirm(
    '毕业设计演示环境不对接真实支付渠道，确认后将模拟充值并直接计入保证金可用余额。',
    '模拟充值说明',
    { confirmButtonText: '继续充值', cancelButtonText: '取消', type: 'info' }
  )
  const { value } = await ElMessageBox.prompt('请输入模拟充值金额（元）', '保证金充值（演示）', {
    inputPattern: /^\d+(\.\d{1,2})?$/,
    inputErrorMessage: '请输入正确的金额',
    inputPlaceholder: '例如 100'
  })
  const biz = 'SELF_' + (globalThis.crypto?.randomUUID?.() || `${Date.now()}_${Math.random().toString(36).slice(2, 8)}`)
  await selfRechargeDeposit({ amount: Number(value), relateBiz: biz, remark: '单位自助充值（毕业设计演示，模拟支付）' })
  ElMessage.success('模拟充值成功')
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
function openCreate() {
  editingId.value = null
  createForm.employmentId = null
  createForm.unitPrice = 0
  createForm.period = []
  createForm.deductionAmount = 0
  createForm.deductionDetail = ''
  createVisible.value = true
  if (!activeEmployments.value.length) {
    loadEmployments()
  }
}

function openEdit(row) {
  editingId.value = row.id
  if (!activeEmployments.value.some(e => e.id === row.employmentId)) {
    activeEmployments.value.unshift({
      id: row.employmentId,
      jobName: row.jobName,
      studentName: row.studentName,
      salaryStandard: row.unitPrice
    })
  }
  createForm.employmentId = row.employmentId
  createForm.unitPrice = row.unitPrice
  createForm.period = [row.periodStart, row.periodEnd]
  createForm.deductionAmount = Number(row.deductionAmount || 0)
  createForm.deductionDetail = row.deductionDetail || (Number(row.deductionAmount || 0) > 0 ? '' : '无')
  createVisible.value = true
}

async function doCreate() {
  const [periodStart, periodEnd] = createForm.period
  const req = {
    employmentId: createForm.employmentId,
    periodStart, periodEnd,
    deductionAmount: createForm.deductionAmount || 0,
    deductionDetail: createForm.deductionDetail
  }
  submitting.value = true
  try {
    const res = await createSalary(req)
    if (editingId.value) {
      const newId = res && res.data ? res.data : editingId.value
      await submitSalary(newId)
      ElMessage.success('已保存修改并重新提交审核')
    } else {
      ElMessage.success('生成成功')
    }
    createVisible.value = false
    reload()
  } finally {
    submitting.value = false
  }
}

async function doSubmit(row) {
  await ElMessageBox.confirm(`确定提交「${row.jobName} - ${row.studentName}」的结算单送管理员审核吗？提交后不可修改`, '提交审核', { type: 'warning' })
  await submitSalary(row.id)
  ElMessage.success('已提交审核')
  reload()
}

onMounted(() => {
  load()
})
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 12px; }
.filters { display: flex; gap: 12px; align-items: center; }
.sel { width: 150px; }
.hl { color: var(--primary-deep); font-weight: 600; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
.muted { color: var(--el-text-color-regular); font-size: 13px; }
</style>