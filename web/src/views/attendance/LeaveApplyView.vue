<template>
  <div class="grid">
    <el-card shadow="never" class="form-card">
      <template #header>提交请假</template>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="90px" @submit.prevent>
        <el-form-item label="请假岗位" prop="employmentId">
          <el-select v-model="form.employmentId" placeholder="选择生效中的岗位" style="width: 100%">
            <el-option v-for="e in employments" :key="e.id" :label="`${e.jobName}（${e.unitName}）`" :value="e.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="请假类型" prop="leaveType">
          <el-radio-group v-model="form.leaveType">
            <el-radio v-for="(v, k) in LEAVE_TYPE" :key="k" :value="k">{{ v.label }}</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="开始时间" prop="startTime">
          <el-date-picker v-model="form.startTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="请假开始" style="width: 100%" />
        </el-form-item>
        <el-form-item label="结束时间" prop="endTime">
          <el-date-picker v-model="form.endTime" type="datetime" value-format="YYYY-MM-DD HH:mm:ss" placeholder="请假结束" style="width: 100%" />
        </el-form-item>
        <el-form-item label="请假原因" prop="reason">
          <el-input v-model="form.reason" type="textarea" :rows="3" maxlength="300" show-word-limit placeholder="请说明请假原因" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="submitting" @click="submit">提交申请</el-button>
        </el-form-item>
      </el-form>
    </el-card>

    <el-card shadow="never" class="list-card">
      <template #header>我的请假</template>
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="jobName" label="岗位" min-width="130" show-overflow-tooltip />
        <el-table-column label="类型" width="80">
          <template #default="{ row }">
            <el-tag :type="leaveTypeLabel(row.leaveType).type" size="small">{{ leaveTypeLabel(row.leaveType).label }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="时间段" min-width="200">
          <template #default="{ row }">{{ dt(row.startTime) }} ~ {{ dt(row.endTime) }}</template>
        </el-table-column>
        <el-table-column prop="reason" label="原因" min-width="140" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="leaveStatus(row.status).type" size="small">{{ leaveStatus(row.status).label }}</el-tag>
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
import { createLeave, getLeaves } from '@/api/leave'
import { getEmployments } from '@/api/employment'
import { leaveTypeLabel, leaveStatus, LEAVE_TYPE } from '@/utils/constants'

const employments = ref([])
const list = ref([])
const total = ref(0)
const loading = ref(false)
const submitting = ref(false)
const formRef = ref()
const pagination = reactive({ current: 1, size: 10 })
const form = reactive({ employmentId: null, leaveType: 'SICK', startTime: null, endTime: null, reason: '' })
const rules = {
  employmentId: [{ required: true, message: '请选择岗位', trigger: 'change' }],
  leaveType: [{ required: true, message: '请选择类型', trigger: 'change' }],
  startTime: [{ required: true, message: '请选择开始时间', trigger: 'change' }],
  endTime: [{ required: true, message: '请选择结束时间', trigger: 'change' }],
  reason: [{ required: true, message: '请填写原因', trigger: 'blur' }]
}

const dt = (s) => (s ? String(s).replace('T', ' ').slice(0, 16) : '-')

async function loadEmployments() {
  const res = await getEmployments({ status: 'ACTIVE', page: 1, size: 100 })
  employments.value = res.data.records || []
}

async function load() {
  loading.value = true
  try {
    const res = await getLeaves({ page: pagination.current, size: pagination.size })
    list.value = res.data.records || []
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

function reload() { pagination.current = 1; load() }
function onPage(page) { pagination.current = page; load() }

async function submit() {
  await formRef.value.validate()
  if (form.endTime <= form.startTime) {
    ElMessage.warning('结束时间必须晚于开始时间')
    return
  }
  submitting.value = true
  try {
    await createLeave({ ...form })
    ElMessage.success('请假申请已提交')
    form.employmentId = null
    form.startTime = null
    form.endTime = null
    form.reason = ''
    reload()
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  loadEmployments()
  load()
})
</script>

<style scoped>
.grid { display: grid; grid-template-columns: 380px 1fr; gap: 16px; align-items: start; }
.form-card {}
.list-card { min-width: 0; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
@media (max-width: 900px) { .grid { grid-template-columns: 1fr; } }
</style>