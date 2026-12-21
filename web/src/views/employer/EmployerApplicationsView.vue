<template>
  <el-card shadow="never">
    <template #header>
      <div class="head">
        <span>报名审核</span>
        <div class="head-right">
          <el-select v-model="statusFilter" placeholder="全部状态" clearable class="sel" @change="reload">
            <el-option v-for="(v, k) in APPLICATION_STATUS" :key="k" :label="v.label" :value="k" />
          </el-select>
          <el-button type="primary" plain :disabled="selection.length === 0" @click="batchDialog = true">
            批量审核（{{ selection.length }}）
          </el-button>
        </div>
      </div>
    </template>

    <el-table v-loading="loading" :data="list" stripe @selection-change="(rows) => (selection = rows)">
      <el-table-column type="selection" width="46" :selectable="(row) => row.status === 'PENDING_REVIEW'" />
      <el-table-column prop="studentName" label="学生" width="110" />
      <el-table-column prop="jobName" label="岗位" min-width="150" show-overflow-tooltip />
      <el-table-column prop="applyReason" label="报名理由" min-width="180" show-overflow-tooltip />
      <el-table-column prop="freeTime" label="空闲时段" min-width="120" show-overflow-tooltip />
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="appStatus(row.status).type">{{ appStatus(row.status).label }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="200" fixed="right">
        <template #default="{ row }">
          <template v-if="row.status === 'PENDING_REVIEW'">
            <el-button size="small" type="success" @click="review(row, true)">同意</el-button>
            <el-button size="small" type="danger" plain @click="openReject(row)">拒绝</el-button>
          </template>
          <span v-else class="muted">{{ appStatus(row.status).label }}</span>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager" v-if="total > 0">
      <el-pagination background layout="total, prev, pager, next" :total="total" :current-page="pagination.current" :page-size="pagination.size" @current-change="onPage" />
    </div>

    <!-- 单个拒绝 -->
    <el-dialog v-model="rejectVisible" title="拒绝报名" width="440px" append-to-body>
      <el-form label-width="80px">
        <el-form-item label="拒绝原因" required>
          <el-input v-model="rejectReason" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="必填，将告知学生" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="rejectVisible = false">取消</el-button>
        <el-button type="danger" :loading="submitting" :disabled="!rejectReason.trim()" @click="doReject">确认拒绝</el-button>
      </template>
    </el-dialog>

    <!-- 批量审核 -->
    <el-dialog v-model="batchDialog" title="批量审核" width="440px" append-to-body>
      <el-form label-width="90px">
        <el-form-item label="审核结果" required>
          <el-radio-group v-model="batchAction">
            <el-radio :label="true">同意</el-radio>
            <el-radio :label="false">拒绝</el-radio>
          </el-radio-group>
        </el-form-item>
        <el-form-item v-if="batchAction === false" label="拒绝原因" required>
          <el-input v-model="batchReason" type="textarea" :rows="3" maxlength="200" show-word-limit placeholder="必填，将告知学生" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="batchDialog = false">取消</el-button>
        <el-button type="primary" :loading="submitting" :disabled="batchAction === false && !batchReason.trim()" @click="doBatch">确定</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getApplications, reviewApplication, batchReviewApplications } from '@/api/application'
import { appStatus, APPLICATION_STATUS } from '@/utils/constants'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const statusFilter = ref('')
const pagination = reactive({ current: 1, size: 10 })
const selection = ref([])

const rejectVisible = ref(false)
const rejectTarget = ref(null)
const rejectReason = ref('')
const batchDialog = ref(false)
const batchAction = ref(true)
const batchReason = ref('')
const submitting = ref(false)

async function load() {
  loading.value = true
  try {
    const res = await getApplications({ status: statusFilter.value || undefined, page: pagination.current, size: pagination.size })
    list.value = res.data.records || []
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

function reload() { pagination.current = 1; load() }
function onPage(page) { pagination.current = page; load() }

async function review(row, approved) {
  if (!approved) {
    return openReject(row)
  }
  await ElMessageBox.confirm(`录取学生「${row.studentName}」后将进入学生确认期，是否继续？`, '提示', { type: 'info' })
  await reviewApplication({ applicationId: row.id, approved: true })
  ElMessage.success('已同意并进入学生确认期')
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
    await reviewApplication({ applicationId: rejectTarget.value.id, approved: false, rejectReason: rejectReason.value.trim() })
    ElMessage.success('已拒绝')
    rejectVisible.value = false
    reload()
  } finally {
    submitting.value = false
  }
}

async function doBatch() {
  if (batchAction.value === false && !batchReason.value.trim()) {
    ElMessage.warning('批量拒绝必须填写拒绝原因')
    return
  }
  submitting.value = true
  try {
    await batchReviewApplications({
      applicationIds: selection.value.map((r) => r.id),
      approved: batchAction.value,
      rejectReason: batchAction.value === false ? batchReason.value.trim() : undefined
    })
    ElMessage.success('批量审核完成')
    batchDialog.value = false
    reload()
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; }
.head-right { display: flex; gap: 12px; }
.sel { width: 160px; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
.muted { color: var(--el-text-color-regular); font-size: 13px; }
</style>