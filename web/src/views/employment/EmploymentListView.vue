<template>
  <el-card shadow="never">
    <template #header>
      <div class="head">
        <span>雇佣管理</span>
        <el-select v-model="statusFilter" placeholder="全部状态" clearable class="sel" @change="reload">
          <el-option label="生效中" value="ACTIVE" />
          <el-option label="退出待审批" value="EXIT_PENDING" />
          <el-option label="已退出" value="EXITED" />
          <el-option label="已完成" value="COMPLETED" />
        </el-select>
      </div>
    </template>

    <el-table v-loading="loading" :data="list" stripe>
      <el-table-column prop="jobName" label="岗位" min-width="160" show-overflow-tooltip />
      <el-table-column prop="unitName" label="单位" min-width="130" show-overflow-tooltip />
      <el-table-column v-if="userType !== 'STUDENT'" prop="studentName" label="学生" width="100" />
      <el-table-column label="薪资标准" width="120">
        <template #default="{ row }">¥{{ fmt(row.salaryStandard) }}/{{ settleLabel(row.settlementType) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="110">
        <template #default="{ row }">
          <el-tag :type="statusMeta(row.status).type" size="small">{{ statusMeta(row.status).label }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="开始时间" width="160">
        <template #default="{ row }">{{ dt(row.startTime) }}</template>
      </el-table-column>
      <el-table-column label="结束时间" width="160">
        <template #default="{ row }">{{ row.endTime ? dt(row.endTime) : '-' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <el-button
            v-if="userType === 'STUDENT' && row.status === 'ACTIVE'"
            size="small" type="warning" plain @click="doExit(row)"
          >申请退出</el-button>
          <template v-if="userType === 'EMPLOYER' && row.status === 'EXIT_PENDING'">
            <el-button size="small" type="success" @click="doAuditExit(row, true)">同意退出</el-button>
            <el-button size="small" type="danger" plain @click="doAuditExit(row, false)">拒绝</el-button>
          </template>
          <el-button
            v-if="userType === 'EMPLOYER' && row.status === 'ACTIVE'"
            size="small" type="danger" plain @click="doTerminate(row)"
          >结束雇佣</el-button>
          <span v-if="(userType === 'STUDENT' && row.status === 'ACTIVE') || (userType === 'EMPLOYER' && (row.status === 'ACTIVE' || row.status === 'EXIT_PENDING'))" />
          <span v-else class="muted">-</span>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager" v-if="total > 0">
      <el-pagination background layout="total, prev, pager, next" :total="total" :current-page="pagination.current" :page-size="pagination.size" @current-change="onPage" />
    </div>
  </el-card>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getEmployments, requestExitEmployment, auditExitEmployment, terminateEmployment } from '@/api/employment'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const userType = computed(() => userStore.userType)

const list = ref([])
const total = ref(0)
const loading = ref(false)
const statusFilter = ref('')
const pagination = reactive({ current: 1, size: 10 })

const STATUS_META = {
  ACTIVE: { label: '生效中', type: 'success' },
  EXIT_PENDING: { label: '退出待审批', type: 'warning' },
  EXITED: { label: '已退出', type: 'info' },
  COMPLETED: { label: '已完成', type: 'info' }
}
const statusMeta = (s) => STATUS_META[s] || { label: s || '-', type: 'info' }
const settleLabel = (s) => ({ HOURLY: '时', DAILY: '日', MONTHLY: '月', PIECE: '件' }[s] || '次')
const fmt = (v) => (v == null ? '0.00' : Number(v).toFixed(2))
const dt = (s) => (s ? String(s).replace('T', ' ').slice(0, 16) : '-')

async function load() {
  loading.value = true
  try {
    const params = { page: pagination.current, size: pagination.size }
    if (statusFilter.value) params.status = statusFilter.value
    const res = await getEmployments(params)
    list.value = res.data.records || []
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

function reload() { pagination.current = 1; load() }
function onPage(page) { pagination.current = page; load() }

async function doExit(row) {
  const { value } = await ElMessageBox.prompt('请填写退出原因', '申请退出', {
    confirmButtonText: '提交',
    cancelButtonText: '取消',
    inputPlaceholder: '例如：课程冲突、个人原因等',
    inputValidator: (v) => (v && v.trim() ? true : '请填写退出原因')
  })
  await requestExitEmployment(row.id, value.trim())
  ElMessage.success('退出申请已提交')
  reload()
}

async function doAuditExit(row, approved) {
  await ElMessageBox.confirm(approved ? '同意该学生的退出申请？报名记录将标记为已取消' : '确定拒绝该退出申请？雇佣保持生效', '退出审批', { type: 'warning' })
  await auditExitEmployment(row.id, approved)
  ElMessage.success(approved ? '已同意退出' : '已拒绝退出')
  reload()
}

async function doTerminate(row) {
  await ElMessageBox.confirm(`确定结束与「${row.studentName}」的雇佣关系吗？报名记录将标记为已取消`, '结束雇佣', { type: 'warning' })
  await terminateEmployment(row.id)
  ElMessage.success('雇佣已结束')
  reload()
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; }
.sel { width: 150px; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
.muted { color: var(--el-text-color-regular); font-size: 13px; }
</style>