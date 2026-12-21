<template>
  <el-card shadow="never">
    <template #header>
      <div class="head">
        <span>我的报名</span>
        <el-select v-model="statusFilter" placeholder="全部状态" clearable class="sel" @change="reload">
          <el-option v-for="(v, k) in APPLICATION_STATUS" :key="k" :label="v.label" :value="k" />
        </el-select>
      </div>
    </template>

    <el-table v-loading="loading" :data="list" stripe>
      <el-table-column prop="jobName" label="岗位" min-width="160" show-overflow-tooltip />
      <el-table-column prop="unitName" label="用人单位" min-width="140" show-overflow-tooltip />
      <el-table-column label="工资标准" width="110">
        <template #default="{ row }">¥{{ fmt(row.salaryStandard) }}</template>
      </el-table-column>
      <el-table-column label="状态" width="120">
        <template #default="{ row }">
          <el-tag :type="appStatus(row.status).type">{{ appStatus(row.status).label }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="freeTime" label="空闲时段" min-width="140" show-overflow-tooltip />
      <el-table-column label="确认截止" width="160">
        <template #default="{ row }">{{ row.confirmDeadline ? dt(row.confirmDeadline) : '-' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="220" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.status === 'PENDING_REVIEW'" size="small" type="danger" plain @click="cancel(row)">
            撤销报名
          </el-button>
          <template v-if="row.status === 'AWAIT_STUDENT_CONFIRM'">
            <el-button size="small" type="success" @click="confirm(row, true)">确认录用</el-button>
            <el-button size="small" type="danger" plain @click="confirm(row, false)">拒绝</el-button>
          </template>
          <el-button v-if="row.status === 'UNIT_REJECTED'" size="small" type="warning" plain @click="openAppeal(row)">申诉</el-button>
          <el-button size="small" @click="viewDetail(row)">详情</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager" v-if="total > 0">
      <el-pagination
        background
        layout="total, prev, pager, next"
        :total="total"
        :current-page="pagination.current"
        :page-size="pagination.size"
        @current-change="onPage"
      />
    </div>

    <el-dialog v-model="detailVisible" title="报名详情" width="520px" append-to-body>
      <el-descriptions v-if="detail" :column="1" border>
        <el-descriptions-item label="岗位">{{ detail.jobName }}</el-descriptions-item>
        <el-descriptions-item label="单位">{{ detail.unitName }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="appStatus(detail.status).type">{{ appStatus(detail.status).label }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="报名理由">{{ detail.applyReason || '-' }}</el-descriptions-item>
        <el-descriptions-item label="个人优势">{{ detail.personalStrengths || '-' }}</el-descriptions-item>
        <el-descriptions-item label="空闲时段">{{ detail.freeTime || '-' }}</el-descriptions-item>
        <el-descriptions-item v-if="detail.rejectReason" label="失败原因">
          <span class="danger">{{ detail.rejectReason }}</span>
        </el-descriptions-item>
        <el-descriptions-item label="报名时间">{{ dt(detail.createTime) }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
    <el-dialog v-model="appealVisible" title="报名申诉" width="460px" append-to-body>
      <el-form label-width="90px">
        <el-form-item label="岗位">{{ appealTarget?.jobName }}</el-form-item>
        <el-form-item label="申诉理由" required>
          <el-input v-model="appealReason" type="textarea" :rows="3" maxlength="300" show-word-limit placeholder="说明被拒情况或申诉理由" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="appealVisible = false">取消</el-button>
        <el-button type="primary" :disabled="!appealReason.trim()" :loading="appealSubmitting" @click="doAppeal">提交申诉</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getApplications, cancelApplication, confirmApplication, getApplication, submitAppeal } from '@/api/application'
import { appStatus, APPLICATION_STATUS } from '@/utils/constants'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const statusFilter = ref('')
const pagination = reactive({ current: 1, size: 10 })
const detailVisible = ref(false)
const detail = ref(null)
const appealVisible = ref(false)
const appealTarget = ref(null)
const appealReason = ref('')
const appealSubmitting = ref(false)

const fmt = (v) => (v == null ? '-' : Number(v).toFixed(2))
const dt = (s) => (s ? String(s).replace('T', ' ').slice(0, 16) : '-')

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

function reload() {
  pagination.current = 1
  load()
}

function onPage(page) {
  pagination.current = page
  load()
}

async function cancel(row) {
  await ElMessageBox.confirm('确定撤销该报名吗？名额将释放', '提示', { type: 'warning' })
  await cancelApplication(row.id)
  ElMessage.success('已撤销报名')
  reload()
}

async function confirm(row, accepted) {
  const txt = accepted ? '确认录用该岗位？' : '确定拒绝录用？名额将释放。'
  await ElMessageBox.confirm(txt, '提示', { type: accepted ? 'info' : 'warning' })
  await confirmApplication(row.id, accepted)
  ElMessage.success(accepted ? '已确认录用' : '已拒绝录用')
  reload()
}

function openAppeal(row) {
  appealTarget.value = row
  appealReason.value = ''
  appealVisible.value = true
}

async function doAppeal() {
  appealSubmitting.value = true
  try {
    await submitAppeal({ applicationId: appealTarget.value.id, reason: appealReason.value.trim() })
    ElMessage.success('申诉已提交，等待管理员处理')
    appealVisible.value = false
    reload()
  } finally {
    appealSubmitting.value = false
  }
}

async function viewDetail(row) {
  const res = await getApplication(row.id)
  detail.value = res.data
  detailVisible.value = true
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; }
.sel { width: 160px; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
.danger { color: var(--el-color-danger); }
</style>