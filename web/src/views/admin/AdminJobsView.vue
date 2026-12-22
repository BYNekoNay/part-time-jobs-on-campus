<template>
  <el-card shadow="never">
    <template #header>
      <div class="head">
        <span>岗位审核</span>
        <div class="head-right">
          <el-select v-model="statusFilter" clearable class="sel" @change="reload">
            <el-option v-for="(v, k) in JOB_STATUS" :key="k" :label="v.label" :value="k" />
          </el-select>
          <el-button type="primary" plain :disabled="selection.length === 0" @click="doBatch">
            批量通过（{{ selection.length }}）
          </el-button>
        </div>
      </div>
    </template>

    <el-table v-loading="loading" :data="list" stripe @selection-change="(rows) => (selection = rows)">
      <el-table-column type="selection" width="46" :selectable="(row) => row.status === 'PENDING_REVIEW'" />
      <el-table-column prop="jobName" label="岗位名称" min-width="150" show-overflow-tooltip />
      <el-table-column prop="unitName" label="单位" min-width="130" show-overflow-tooltip />
      <el-table-column label="工资标准" width="130">
        <template #default="{ row }"><span class="hl">¥{{ fmt(row.salaryStandard) }}</span> / {{ settle(row.settlementType).label }}</template>
      </el-table-column>
      <el-table-column prop="recruitCount" label="招募" width="70" />
      <el-table-column label="保证金" width="110">
        <template #default="{ row }">¥{{ fmt(row.depositAmount) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="jobStatus(row.status).type">{{ jobStatus(row.status).label }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="驳回原因" min-width="140" show-overflow-tooltip>
        <template #default="{ row }"><span class="danger">{{ row.rejectReason || '-' }}</span></template>
      </el-table-column>
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <template v-if="row.status === 'PENDING_REVIEW'">
            <el-button size="small" type="success" @click="audit(row, 'APPROVE')">通过</el-button>
            <el-button size="small" type="danger" plain @click="openReject(row)">驳回</el-button>
          </template>
          <el-button size="small" @click="viewDetail(row)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager" v-if="total > 0">
      <el-pagination background layout="total, prev, pager, next" :total="total" :current-page="pagination.current" :page-size="pagination.size" @current-change="onPage" />
    </div>

    <el-dialog v-model="rejectVisible" title="驳回岗位" width="440px" append-to-body>
      <el-form label-width="80px">
        <el-form-item label="驳回原因" required>
          <el-input v-model="rejectReason" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="必填，将告知单位" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="submitting" :disabled="!rejectReason.trim()" @click="doReject">确认驳回</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="岗位详情" width="520px" append-to-body>
      <el-descriptions v-if="detail" :column="1" border>
        <el-descriptions-item label="岗位">{{ detail.jobName }}</el-descriptions-item>
        <el-descriptions-item label="单位">{{ detail.unitName }}</el-descriptions-item>
        <el-descriptions-item label="分类">{{ detail.categoryName }}</el-descriptions-item>
        <el-descriptions-item label="性别要求">
          <el-tag v-if="detail.genderNote" type="warning" size="small">{{ detail.genderNote }}</el-tag>
          <span v-else class="muted">不限</span>
        </el-descriptions-item>
        <el-descriptions-item label="工作地点">{{ detail.workLocation }}</el-descriptions-item>
        <el-descriptions-item label="工作时间">{{ detail.workTimeDesc }}</el-descriptions-item>
        <el-descriptions-item label="工资标准">¥{{ fmt(detail.salaryStandard) }} / {{ settle(detail.settlementType).label }}</el-descriptions-item>
        <el-descriptions-item label="工作内容">{{ detail.workContent }}</el-descriptions-item>
        <el-descriptions-item label="任职要求">{{ detail.requirements || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { searchJobs, auditJob, batchAuditJobs, getJob } from '@/api/job'
import { settle, jobStatus, JOB_STATUS } from '@/utils/constants'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const statusFilter = ref('PENDING_REVIEW')
const pagination = reactive({ current: 1, size: 10 })
const selection = ref([])
const rejectVisible = ref(false)
const rejectTarget = ref(null)
const rejectReason = ref('')
const submitting = ref(false)
const detailVisible = ref(false)
const detail = ref(null)

const fmt = (v) => (v == null ? '0.00' : Number(v).toFixed(2))

async function load() {
  loading.value = true
  try {
    const params = { page: pagination.current, size: pagination.size }
    if (statusFilter.value) params.status = statusFilter.value
    const res = await searchJobs(params)
    list.value = res.data.records || []
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

function reload() { pagination.current = 1; load() }
function onPage(page) { pagination.current = page; load() }

async function audit(row, action) {
  const txt = action === 'APPROVE' ? `确认通过岗位「${row.jobName}」吗？` : `确定驳回岗位「${row.jobName}」吗？`
  await ElMessageBox.confirm(txt, '提示', { type: action === 'APPROVE' ? 'info' : 'warning' })
  if (action === 'REJECT') return openReject(row)
  await auditJob(row.id, { action: 'APPROVE' })
  ElMessage.success('已通过，岗位发布成功')
  reload()
}

function openReject(row) {
  rejectTarget.value = row
  rejectReason.value = ''
  rejectVisible.value = true
}

async function doReject() {
  submitting.value = true
  try {
    await auditJob(rejectTarget.value.id, { action: 'REJECT', rejectReason: rejectReason.value.trim() })
    ElMessage.success('已驳回')
    rejectVisible.value = false
    reload()
  } finally {
    submitting.value = false
  }
}

async function doBatch() {
  if (selection.value.length === 0) return
  await ElMessageBox.confirm(`确认批量通过 ${selection.value.length} 个岗位吗？`, '提示', { type: 'info' })
  submitting.value = true
  try {
    await batchAuditJobs({ jobIds: selection.value.map((r) => r.id), action: 'APPROVE' })
    ElMessage.success('批量通过完成')
    reload()
  } finally {
    submitting.value = false
  }
}

async function viewDetail(row) {
  const res = await getJob(row.id)
  detail.value = res.data
  detailVisible.value = true
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; }
.head-right { display: flex; gap: 12px; }
.sel { width: 140px; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
.hl { color: var(--primary-deep); font-weight: 600; }
.danger { color: var(--el-color-danger); }
</style>