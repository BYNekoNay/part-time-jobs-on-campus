<template>
  <el-card shadow="never">
    <template #header>
      <div class="head">
        <span>考勤管理</span>
        <div class="filters">
          <el-select v-model="statusFilter" placeholder="状态" clearable class="sel" @change="reload">
            <el-option v-for="(v, k) in ATTENDANCE_STATUS" :key="k" :label="v.label" :value="k" />
          </el-select>
          <el-date-picker v-model="dateRange" type="daterange" value-format="YYYY-MM-DD" range-separator="至" start-placeholder="开始" end-placeholder="结束" class="date" @change="reload" />
          <el-button type="primary" @click="openManual">补录考勤</el-button>
        </div>
      </div>
    </template>

    <el-table v-loading="loading" :data="list" stripe>
      <el-table-column prop="workDate" label="日期" width="110" />
      <el-table-column prop="jobName" label="岗位" min-width="140" show-overflow-tooltip />
      <el-table-column prop="studentName" label="学生" width="100" />
      <el-table-column label="签到" width="150">
        <template #default="{ row }">{{ row.checkInTime ? dt(row.checkInTime) : '-' }}</template>
      </el-table-column>
      <el-table-column label="签退" width="150">
        <template #default="{ row }">{{ row.checkOutTime ? dt(row.checkOutTime) : '-' }}</template>
      </el-table-column>
      <el-table-column label="工时(h)" width="90">
        <template #default="{ row }">{{ fmtHours(row.workHours) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="attStatus(row.status).type">{{ attStatus(row.status).label }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="unitRemark" label="单位说明" min-width="120" show-overflow-tooltip>
        <template #default="{ row }">{{ row.unitRemark || '-' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button size="small" text type="primary" @click="openCorrect(row)">修正</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager" v-if="total > 0">
      <el-pagination background layout="total, prev, pager, next" :total="total" :current-page="pagination.current" :page-size="pagination.size" @current-change="onPage" />
    </div>

    <el-dialog v-model="manualVisible" title="补录考勤" width="480px" append-to-body>
      <el-form label-width="90px">
        <el-form-item label="雇佣记录" required>
          <el-select v-model="manualForm.employmentId" filterable style="width: 100%" placeholder="选择学生岗位">
            <el-option v-for="e in employments" :key="e.id" :label="e.jobName + ' - ' + (e.studentName || '')" :value="e.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="签到时间" required>
          <el-date-picker v-model="manualForm.checkInTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" style="width: 100%" />
        </el-form-item>
        <el-form-item label="签退时间">
          <el-date-picker v-model="manualForm.checkOutTime" type="datetime" value-format="YYYY-MM-DDTHH:mm:ss" style="width: 100%" />
        </el-form-item>
        <el-form-item label="状态">
          <el-select v-model="manualForm.status" clearable placeholder="自动判定（迟到/早退）" style="width: 100%">
            <el-option v-for="(v, k) in ATTENDANCE_STATUS" :key="k" :label="v.label" :value="k" />
          </el-select>
        </el-form-item>
        <el-form-item label="单位说明">
          <el-input v-model="manualForm.unitRemark" type="textarea" :rows="2" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="manualVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="doManual">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="correctVisible" title="修正考勤" width="440px" append-to-body>
      <el-form label-width="80px">
        <el-form-item label="学生">{{ target?.studentName }} · {{ target?.workDate }}</el-form-item>
        <el-alert type="info" :closable="false" show-icon title="仅当日工时为待确认时可修正考勤；已确认/申诉中的工时将被拦截，请走工时申诉，已结算的请走工资申诉" style="margin-bottom: 12px" />
        <el-form-item label="状态" required>
          <el-select v-model="form.status" style="width: 100%">
            <el-option v-for="(v, k) in ATTENDANCE_STATUS" :key="k" :label="v.label" :value="k" />
          </el-select>
        </el-form-item>
        <el-form-item label="单位说明">
          <el-input v-model="form.unitRemark" type="textarea" :rows="3" maxlength="300" show-word-limit placeholder="修正说明（留痕）" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="correctVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="doCorrect">保存修正</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getAttendances, correctAttendance, manualAttendance } from '@/api/attendance'
import { getEmployments } from '@/api/employment'
import { attStatus, ATTENDANCE_STATUS } from '@/utils/constants'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const statusFilter = ref('')
const dateRange = ref(null)
const pagination = reactive({ current: 1, size: 10 })
const correctVisible = ref(false)
const target = ref(null)
const submitting = ref(false)
const form = reactive({ status: 'NORMAL', unitRemark: '' })
const manualVisible = ref(false)
const employments = ref([])
const manualForm = reactive({ employmentId: null, checkInTime: '', checkOutTime: '', status: '', unitRemark: '' })

async function openManual() {
  Object.assign(manualForm, { employmentId: null, checkInTime: '', checkOutTime: '', status: '', unitRemark: '' })
  if (!employments.value.length) {
    const res = await getEmployments({ page: 1, size: 100 })
    employments.value = res.data.records || []
  }
  manualVisible.value = true
}

async function doManual() {
  if (!manualForm.employmentId || !manualForm.checkInTime) return ElMessage.warning('请选择雇佣记录并填写签到时间')
  submitting.value = true
  try {
    await manualAttendance({ ...manualForm, checkOutTime: manualForm.checkOutTime || null, status: manualForm.status || null })
    ElMessage.success('已补录')
    manualVisible.value = false
    load()
  } finally {
    submitting.value = false
  }
}

const fmtHours = (v) => (v == null ? '0.00' : Number(v).toFixed(2))
const dt = (s) => (s ? String(s).replace('T', ' ').slice(0, 19) : '-')

async function load() {
  loading.value = true
  try {
    const params = { page: pagination.current, size: pagination.size }
    if (statusFilter.value) params.status = statusFilter.value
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

function openCorrect(row) {
  target.value = row
  form.status = row.status
  form.unitRemark = row.unitRemark || ''
  correctVisible.value = true
}

async function doCorrect() {
  submitting.value = true
  try {
    await correctAttendance(target.value.id, { status: form.status, unitRemark: form.unitRemark })
    ElMessage.success('已修正')
    correctVisible.value = false
    reload()
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 12px; }
.filters { display: flex; gap: 12px; align-items: center; }
.sel { width: 140px; }
.date { width: 260px; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
</style>