<template>
  <div>
    <el-card shadow="never" class="mb">
      <template #header>
        <div class="head">
          <span>劳动纠纷</span>
          <div class="filters">
            <el-select v-model="status" placeholder="状态" clearable class="sel" @change="reload">
              <el-option v-for="(v, k) in DISPUTE_STATUS" :key="k" :label="v.label" :value="k" />
            </el-select>
            <el-button type="primary" :icon="Plus" @click="openCreate">发起纠纷</el-button>
          </div>
        </div>
      </template>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="jobName" label="岗位" min-width="120" show-overflow-tooltip />
        <el-table-column label="纠纷类型" width="110">
          <template #default="{ row }">{{ disputeTypeLabel(row.disputeType) }}</template>
        </el-table-column>
        <el-table-column prop="initiatorName" label="发起方" width="100" />
        <el-table-column prop="counterpartName" label="对方" width="100" />
        <el-table-column prop="description" label="纠纷描述" min-width="180" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="disputeStatus(row.status).type" size="small">{{ disputeStatus(row.status).label }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="对方说明" width="90">
          <template #default="{ row }">
            <el-tag v-if="row.partyStatement" type="success" size="small">已提交</el-tag>
            <el-tag v-else type="info" size="small">未提交</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="createTime" label="发起时间" width="160">
          <template #default="{ row }">{{ fmtTime(row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button size="small" link type="primary" @click="viewDetail(row)">详情</el-button>
            <el-button
              v-if="isCounterpart(row) && ['PENDING', 'PROCESSING'].includes(row.status) && !row.partyStatement"
              size="small" link type="warning" @click="openStatement(row)">提交说明</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager" v-if="total > 0">
        <el-pagination background layout="total, prev, pager, next" :total="total" :current-page="page" :page-size="size" @current-change="onPage" />
      </div>
    </el-card>

    <!-- 详情抽屉 -->
    <el-drawer v-model="detailVisible" title="纠纷详情" size="420px">
      <div v-if="detail" class="detail">
        <p><span>关联岗位：</span>{{ detail.jobName || '-' }}</p>
        <p><span>纠纷类型：</span>{{ disputeTypeLabel(detail.disputeType) }}</p>
        <p><span>发起方：</span>{{ detail.initiatorName }}（{{ detail.initiatorType === 'STUDENT' ? '学生' : '单位' }}）</p>
        <p><span>对方：</span>{{ detail.counterpartName }}</p>
        <p><span>状态：</span><el-tag :type="disputeStatus(detail.status).type" size="small">{{ disputeStatus(detail.status).label }}</el-tag></p>
        <p><span>保证金冻结：</span>{{ detail.depositFrozen ? '是' : '否' }}</p>
        <p class="block"><span>纠纷描述：</span></p>
        <div class="box">{{ detail.description }}</div>
        <p v-if="detail.partyStatement" class="block"><span>对方说明：</span></p>
        <div v-if="detail.partyStatement" class="box">{{ detail.partyStatement }}</div>
        <p v-if="detail.mediationRecord" class="block"><span>调解记录：</span></p>
        <div v-if="detail.mediationRecord" class="box">{{ detail.mediationRecord }}</div>
        <p v-if="detail.resolution" class="block"><span>处理结论：</span>
          <el-tag :type="disputeResolution(detail.resolution).type" size="small">{{ disputeResolution(detail.resolution).label }}</el-tag>
        </p>
      </div>
    </el-drawer>

    <!-- 发起纠纷 -->
    <el-dialog v-model="createVisible" title="发起纠纷" width="520px">
      <el-form :model="form" label-width="90px">
        <el-form-item label="关联岗位">
          <el-select v-model="form.employmentId" placeholder="选择本次纠纷关联的雇佣记录" filterable class="full">
            <el-option v-for="e in employments" :key="e.id" :label="e.jobName" :value="e.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="纠纷类型" required>
          <el-select v-model="form.disputeType" placeholder="请选择" class="full">
            <el-option v-for="(v, k) in DISPUTE_TYPE" :key="k" :label="v.label" :value="k" />
          </el-select>
        </el-form-item>
        <el-form-item label="纠纷描述" required>
          <el-input v-model="form.description" type="textarea" :rows="4" placeholder="请详细描述纠纷情况" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="createVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitCreate">提交</el-button>
      </template>
    </el-dialog>

    <!-- 提交说明 -->
    <el-dialog v-model="stmtVisible" :title="`提交说明 - ${stmtJobName || ''}`" width="520px">
      <el-input v-model="statement" type="textarea" :rows="5" placeholder="请输入对方说明/反驳意见" />
      <template #footer>
        <el-button @click="stmtVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitStmt">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted, computed } from 'vue'
import { Plus } from '@element-plus/icons-vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listDisputes, createDispute, submitStatement } from '@/api/dispute'
import { getEmployments } from '@/api/employment'
import { DISPUTE_STATUS, DISPUTE_TYPE, disputeStatus, disputeTypeLabel, disputeResolution } from '@/utils/constants'
import { useUserStore } from '@/stores/user'

const userStore = useUserStore()
const userType = computed(() => userStore.userType)

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const status = ref('')
const loading = ref(false)

const employments = ref([])
const createVisible = ref(false)
const submitting = ref(false)
const form = ref({ employmentId: null, disputeType: '', description: '' })

const detailVisible = ref(false)
const detail = ref(null)

const stmtVisible = ref(false)
const statement = ref('')
const stmtId = ref(null)
const stmtJobName = ref('')

function isCounterpart(row) {
  const mine = userType.value
  const theirs = row.initiatorType
  return mine !== theirs
}

function fmtTime(t) {
  if (!t) return '-'
  return String(t).replace('T', ' ').substring(0, 16)
}

async function load() {
  loading.value = true
  try {
    const params = { page: page.value, size: size.value }
    if (status.value) params.status = status.value
    const res = await listDisputes(params)
    list.value = res.data.records || []
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}
function reload() { page.value = 1; load() }
function onPage(p) { page.value = p; load() }

async function loadEmployments() {
  try {
    const res = await getEmployments({ page: 1, size: 100 })
    employments.value = res.data.records || []
  } catch (e) { /* 忽略 */ }
}

function viewDetail(row) {
  detail.value = row
  detailVisible.value = true
}

async function openCreate() {
  await loadEmployments()
  form.value = { employmentId: null, disputeType: '', description: '' }
  createVisible.value = true
}

async function submitCreate() {
  if (!form.value.disputeType) return ElMessage.warning('请选择纠纷类型')
  if (!form.value.description.trim()) return ElMessage.warning('请填写纠纷描述')
  submitting.value = true
  try {
    await createDispute(form.value)
    ElMessage.success('纠纷已提交')
    createVisible.value = false
    reload()
  } finally {
    submitting.value = false
  }
}

function openStatement(row) {
  stmtId.value = row.id
  stmtJobName.value = row.jobName
  statement.value = ''
  stmtVisible.value = true
}

async function submitStmt() {
  if (!statement.value.trim()) return ElMessage.warning('请填写说明内容')
  submitting.value = true
  try {
    await submitStatement(stmtId.value, { partyStatement: statement.value })
    ElMessage.success('说明已提交')
    stmtVisible.value = false
    reload()
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.mb { margin-bottom: 16px; }
.head { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 12px; }
.filters { display: flex; gap: 12px; align-items: center; }
.sel { width: 130px; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
.full { width: 100%; }
.detail p { margin: 6px 0; font-size: 14px; }
.detail p span { color: var(--el-text-color-regular); }
.detail .block { margin-top: 12px; }
.box { background: var(--el-fill-color-light); padding: 10px; border-radius: 8px; font-size: 13px; color: var(--el-text-color-regular); line-height: 1.6; white-space: pre-wrap; }
</style>