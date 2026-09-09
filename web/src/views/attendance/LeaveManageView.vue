<template>
  <el-card shadow="never">
    <template #header>
      <div class="head">
        <span>请假审核</span>
        <el-select v-model="statusFilter" placeholder="全部状态" clearable class="sel" @change="reload">
          <el-option v-for="(v, k) in LEAVE_STATUS" :key="k" :label="v.label" :value="k" />
        </el-select>
      </div>
    </template>

    <el-table v-loading="loading" :data="list" stripe>
      <el-table-column prop="studentName" label="学生" width="100" />
      <el-table-column prop="jobName" label="岗位" min-width="140" show-overflow-tooltip />
      <el-table-column label="类型" width="80">
        <template #default="{ row }">
          <el-tag :type="leaveTypeLabel(row.leaveType).type" size="small">{{ leaveTypeLabel(row.leaveType).label }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="时间段" min-width="210">
        <template #default="{ row }">{{ dt(row.startTime) }} ~ {{ dt(row.endTime) }}</template>
      </el-table-column>
      <el-table-column prop="reason" label="原因" min-width="150" show-overflow-tooltip />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="leaveStatus(row.status).type">{{ leaveStatus(row.status).label }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="160" fixed="right">
        <template #default="{ row }">
          <template v-if="row.status === 'PENDING_REVIEW'">
            <el-button size="small" type="success" @click="audit(row, true)">批准</el-button>
            <el-button size="small" type="danger" plain @click="audit(row, false)">驳回</el-button>
          </template>
          <span v-else class="muted">{{ leaveStatus(row.status).label }}</span>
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
import { getLeaves, auditLeave } from '@/api/leave'
import { leaveTypeLabel, leaveStatus, LEAVE_STATUS } from '@/utils/constants'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const statusFilter = ref('')
const pagination = reactive({ current: 1, size: 10 })

const dt = (s) => (s ? String(s).replace('T', ' ').slice(0, 16) : '-')

async function load() {
  loading.value = true
  try {
    const params = { page: pagination.current, size: pagination.size }
    if (statusFilter.value) params.status = statusFilter.value
    const res = await getLeaves(params)
    list.value = res.data.records || []
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

function reload() { pagination.current = 1; load() }
function onPage(page) { pagination.current = page; load() }

async function audit(row, approved) {
  await ElMessageBox.confirm(approved ? `批准学生「${row.studentName}」的请假吗？` : `确定驳回该请假吗？`, '提示', { type: approved ? 'info' : 'warning' })
  await auditLeave(row.id, { approved })
  ElMessage.success(approved ? '已批准' : '已驳回')
  reload()
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; }
.sel { width: 140px; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
.muted { color: var(--el-text-color-regular); font-size: 13px; }
</style>