<template>
  <el-card shadow="never">
    <template #header>
      <div class="head">
        <span>单位审核</span>
        <el-select v-model="statusFilter" clearable class="sel" placeholder="全部状态" @change="reload">
          <el-option v-for="(v, k) in EMPLOYER_STATUS" :key="k" :label="v.label" :value="k" />
        </el-select>
      </div>
    </template>

    <el-table v-loading="loading" :data="list" stripe>
      <el-table-column prop="unitName" label="单位名称" min-width="160" show-overflow-tooltip />
      <el-table-column prop="unitType" label="单位类型" width="110" show-overflow-tooltip />
      <el-table-column prop="category" label="经营分类" width="120" show-overflow-tooltip>
        <template #default="{ row }">{{ row.category || '-' }}</template>
      </el-table-column>
      <el-table-column prop="contactName" label="负责人" width="90" />
      <el-table-column prop="contactPhone" label="联系电话" width="130" />
      <el-table-column label="信誉" width="120">
        <template #default="{ row }">
          <span class="hl">{{ row.reputationLevel || '-' }}</span>
          <span class="score"> ({{ fmt(row.reputationScore) }})</span>
        </template>
      </el-table-column>
      <el-table-column label="注册时间" width="105">
        <template #default="{ row }">{{ date(row.createTime) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="95">
        <template #default="{ row }">
          <el-tag :type="employerStatus(row.status).type">{{ employerStatus(row.status).label }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="驳回原因" min-width="130" show-overflow-tooltip>
        <template #default="{ row }"><span class="danger">{{ row.rejectReason || '-' }}</span></template>
      </el-table-column>
      <el-table-column label="操作" width="150" fixed="right">
        <template #default="{ row }">
          <template v-if="row.status === 'PENDING_REVIEW'">
            <el-button size="small" type="success" @click="doApprove(row)">通过</el-button>
            <el-button size="small" type="danger" plain @click="openReject(row)">驳回</el-button>
          </template>
          <span v-else class="muted">-</span>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager" v-if="total > 0">
      <el-pagination background layout="total, prev, pager, next" :total="total" :current-page="pagination.current" :page-size="pagination.size" @current-change="onPage" />
    </div>

    <el-dialog v-model="rejectVisible" title="驳回单位" width="440px" append-to-body>
      <el-form label-width="90px">
        <el-form-item label="注销单位" class="no-margin">
          <el-text>{{ rejectTarget?.unitName }}</el-text>
        </el-form-item>
        <el-form-item label="驳回原因" required>
          <el-input v-model="rejectReason" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="必填，将告知单位" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="submitting" :disabled="!rejectReason.trim()" @click="doReject">确认驳回</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getEmployers, auditEmployer } from '@/api/employerAdmin'
import { employerStatus, EMPLOYER_STATUS } from '@/utils/constants'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const statusFilter = ref('PENDING_REVIEW')
const pagination = reactive({ current: 1, size: 10 })
const rejectVisible = ref(false)
const rejectTarget = ref(null)
const rejectReason = ref('')
const submitting = ref(false)

const fmt = (v) => (v == null ? '0.00' : Number(v).toFixed(2))
const date = (d) => (d ? String(d).slice(0, 10) : '-')

async function load() {
  loading.value = true
  try {
    const params = { page: pagination.current, size: pagination.size }
    if (statusFilter.value) params.status = statusFilter.value
    const res = await getEmployers(params)
    list.value = res.data.records || []
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

function reload() { pagination.current = 1; load() }
function onPage(page) { pagination.current = page; load() }

async function doApprove(row) {
  await ElMessageBox.confirm(`确认通过单位「${row.unitName}」的入驻申请吗？通过后该单位可发布岗位。`, '提示', { type: 'info' })
  submitting.value = true
  try {
    await auditEmployer(row.id, { approved: true })
    ElMessage.success('审核通过，单位已可入驻')
    reload()
  } finally {
    submitting.value = false
  }
}

function openReject(row) {
  rejectTarget.value = row
  rejectReason.value = ''
  rejectVisible.value = true
}

async function doReject() {
  submitting.value = true
  try {
    await auditEmployer(rejectTarget.value.id, { approved: false, rejectReason: rejectReason.value.trim() })
    ElMessage.success('已驳回')
    rejectVisible.value = false
    reload()
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; }
.sel { width: 140px; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
.hl { color: var(--primary-deep); font-weight: 600; }
.score { color: var(--el-text-color-regular); font-size: 12px; }
.danger { color: var(--el-color-danger); }
.muted, .no-margin :deep(.el-form-item__content) { color: var(--el-text-color-regular); }
</style>