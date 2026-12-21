<template>
  <el-card shadow="never">
    <template #header>
      <div class="head">
        <span>工时申诉审核</span>
        <el-select v-model="statusFilter" placeholder="全部状态" clearable class="sel" @change="reload">
          <el-option label="待处理" value="PENDING_REVIEW" />
          <el-option label="已通过" value="APPROVED" />
          <el-option label="已驳回" value="REJECTED" />
        </el-select>
      </div>
    </template>

    <el-table v-loading="loading" :data="list" stripe>
      <el-table-column prop="studentName" label="学生" width="100" />
      <el-table-column prop="jobName" label="岗位" min-width="140" show-overflow-tooltip />
      <el-table-column prop="unitName" label="单位" min-width="130" show-overflow-tooltip />
      <el-table-column label="工时日期" width="120">
        <template #default="{ row }">{{ row.periodStart || '-' }}</template>
      </el-table-column>
      <el-table-column label="申诉后工时(h)" width="120">
        <template #default="{ row }">{{ row.expectedHours }}</template>
      </el-table-column>
      <el-table-column prop="reason" label="申诉理由" min-width="180" show-overflow-tooltip />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="appealStatus(row.status).type" size="small">{{ appealStatus(row.status).label }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="adminRemark" label="处理说明" min-width="150" show-overflow-tooltip>
        <template #default="{ row }">{{ row.adminRemark || '-' }}</template>
      </el-table-column>
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.status === 'PENDING_REVIEW'" size="small" type="primary" @click="openAudit(row)">处理</el-button>
        </template>
      </el-table-column>
    </el-table>

    <div class="pager" v-if="total > 0">
      <el-pagination background layout="total, prev, pager, next" :total="total" :current-page="pagination.current" :page-size="pagination.size" @current-change="onPage" />
    </div>

    <el-dialog v-model="auditVisible" title="处理工时申诉" width="460px" append-to-body>
      <el-form label-width="90px">
        <el-form-item label="学生">{{ target?.studentName }}</el-form-item>
        <el-form-item label="岗位">{{ target?.jobName }}</el-form-item>
        <el-form-item label="申诉理由">{{ target?.reason }}</el-form-item>
        <el-form-item label="目标工时">{{ target?.expectedHours }} 小时</el-form-item>
        <el-form-item label="处理说明" :required="!approved">
          <el-input v-model="adminRemark" type="textarea" :rows="3" maxlength="300" show-word-limit placeholder="驳回时必须填写处理说明" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="auditVisible = false">取消</el-button>
        <el-button type="danger" plain :loading="submitting" @click="doAudit(false)">驳回</el-button>
        <el-button type="success" :loading="submitting" @click="doAudit(true)">通过</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getWorkhourAppeals, auditWorkhourAppeal } from '@/api/workhour'
import { appealStatus } from '@/utils/constants'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const statusFilter = ref('PENDING_REVIEW')
const pagination = reactive({ current: 1, size: 10 })
const auditVisible = ref(false)
const target = ref(null)
const approved = ref(true)
const adminRemark = ref('')
const submitting = ref(false)

async function load() {
  loading.value = true
  try {
    const params = { page: pagination.current, size: pagination.size }
    if (statusFilter.value) params.status = statusFilter.value
    const res = await getWorkhourAppeals(params)
    list.value = res.data.records || []
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

function reload() { pagination.current = 1; load() }
function onPage(page) { pagination.current = page; load() }

function openAudit(row) {
  target.value = row
  adminRemark.value = ''
  auditVisible.value = true
}

async function doAudit(ok) {
  approved.value = ok
  if (!ok && !adminRemark.value.trim()) {
    return ElMessage.warning('驳回申诉时必须填写处理说明')
  }
  submitting.value = true
  try {
    await auditWorkhourAppeal(target.value.id, { approved: ok, adminRemark: adminRemark.value.trim() })
    ElMessage.success(ok ? '已通过，工时已按申诉值更新' : '已驳回')
    auditVisible.value = false
    load()
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; }
.sel { width: 150px; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
</style>