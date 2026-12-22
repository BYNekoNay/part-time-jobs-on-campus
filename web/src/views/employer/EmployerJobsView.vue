<template>
  <div>
    <div class="topbar">
      <el-card shadow="never" class="balance-card">
        <div class="balance">
          <div class="b-label">可用保证金余额</div>
          <div class="b-val">¥{{ fmt(balance) }}</div>
        </div>
      </el-card>
      <el-card shadow="never" class="tool-card">
        <div class="tool">
          <el-input v-model="kw" placeholder="搜索岗位名称" clearable class="kw" @keyup.enter="reload" @clear="reload" />
          <el-select v-model="statusFilter" placeholder="状态" clearable class="sel" @change="reload">
            <el-option v-for="(v, k) in JOB_STATUS" :key="k" :label="v.label" :value="k" />
          </el-select>
          <el-button type="primary" @click="openCreate"><el-icon><Plus /></el-icon>发布岗位</el-button>
        </div>
      </el-card>
    </div>

    <el-alert v-if="profileError" type="error" :title="profileError" :closable="false" show-icon class="mb">
      <template #default><el-button size="small" @click="retryProfile">重试</el-button></template>
    </el-alert>
    <el-card v-else shadow="never">
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="jobName" label="岗位名称" min-width="150" show-overflow-tooltip />
        <el-table-column label="工资标准" width="130">
          <template #default="{ row }">
            <span class="hl">¥{{ fmt(row.salaryStandard) }}</span> / {{ settle(row.settlementType).label }}
          </template>
        </el-table-column>
        <el-table-column prop="recruitCount" label="招募" width="70" />
        <el-table-column prop="hiredCount" label="已录用" width="80" />
        <el-table-column label="保证金" width="110">
          <template #default="{ row }">¥{{ fmt(row.depositAmount) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="jobStatus(row.status).type">{{ jobStatus(row.status).label }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="270" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'PENDING_REVIEW'" size="small" type="primary" plain @click="openEdit(row)">编辑</el-button>
            <el-button v-if="row.status === 'PUBLISHED'" size="small" type="warning" plain @click="offline(row)">下架</el-button>
            <el-button v-if="row.status === 'REJECTED'" size="small" plain @click="openEdit(row)">修改重发</el-button>
            <el-button v-if="['PENDING_REVIEW', 'REJECTED', 'OFFLINE'].includes(row.status)" size="small" type="danger" plain @click="removeJob(row)">删除</el-button>
            <el-button size="small" @click="viewDetail(row)">详情</el-button>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager" v-if="total > 0">
        <el-pagination background layout="total, prev, pager, next" :total="total" :current-page="pagination.current" :page-size="pagination.size" @current-change="onPage" />
      </div>
    </el-card>

    <el-dialog v-model="formVisible" :title="editingId ? '编辑岗位' : '发布岗位'" width="640px" append-to-body>
      <el-form ref="formRef" :model="form" :rules="rules" label-width="100px">
        <el-row :gutter="16">
          <el-col :span="12">
            <el-form-item label="岗位名称" prop="jobName"><el-input v-model="form.jobName" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="岗位分类" prop="categoryId">
              <el-select v-model="form.categoryId" placeholder="选择分类" style="width: 100%">
                <el-option v-for="c in categories" :key="c.id" :label="c.categoryName" :value="c.id" />
              </el-select>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="岗位类型">
              <el-input v-model="form.jobType" placeholder="如：校内岗 / 校外岗" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="招聘人数" prop="recruitCount">
              <el-input-number v-model="form.recruitCount" :min="1" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="工资标准" prop="salaryStandard">
              <el-input-number v-model="form.salaryStandard" :min="0.01" :precision="2" :step="1" style="width: 100%" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="结算方式" prop="settlementType">
              <el-radio-group v-model="form.settlementType">
                <el-radio label="HOURLY">按小时</el-radio>
                <el-radio label="PER_SHIFT">按班次</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="工作强度">
              <el-radio-group v-model="form.workIntensity">
                <el-radio label="LOW">轻松</el-radio>
                <el-radio label="MEDIUM">适中</el-radio>
                <el-radio label="HIGH">较重</el-radio>
              </el-radio-group>
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="工作地点" prop="workLocation"><el-input v-model="form.workLocation" /></el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="工作时间" prop="workTimeDesc"><el-input v-model="form.workTimeDesc" placeholder="例：每周一至周五 09:00-12:00" /></el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="工作内容" prop="workContent"><el-input v-model="form.workContent" type="textarea" :rows="3" /></el-form-item>
          </el-col>
          <el-col :span="24">
            <el-form-item label="任职要求">
              <el-input v-model="form.requirements" type="textarea" :rows="2" />
            </el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="适合专业"><el-input v-model="form.suitableMajor" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="技能标签"><el-input v-model="form.skillTags" placeholder="逗号分隔" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="性别要求"><el-input v-model="form.genderNote" /></el-form-item>
          </el-col>
          <el-col :span="12">
            <el-form-item label="环境描述"><el-input v-model="form.envDescription" /></el-form-item>
          </el-col>
        </el-row>
      </el-form>
      <div v-if="!editingId" class="deposit-tip">
        发布岗位将自动按单位信用等级与标准工资比例冻结保证金（当前余额 ¥{{ fmt(balance) }}）
      </div>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">保存</el-button>
      </template>
    </el-dialog>

    <el-dialog v-model="detailVisible" title="岗位详情" width="520px" append-to-body>
      <el-descriptions v-if="detail" :column="1" border>
        <el-descriptions-item label="岗位">{{ detail.jobName }}</el-descriptions-item>
        <el-descriptions-item label="分类">{{ detail.categoryName }}</el-descriptions-item>
        <el-descriptions-item label="工作地点">{{ detail.workLocation }}</el-descriptions-item>
        <el-descriptions-item label="工作时间">{{ detail.workTimeDesc }}</el-descriptions-item>
        <el-descriptions-item label="工资标准">¥{{ fmt(detail.salaryStandard) }} / {{ settle(detail.settlementType).label }}</el-descriptions-item>
        <el-descriptions-item label="状态">
          <el-tag :type="jobStatus(detail.status).type">{{ jobStatus(detail.status).label }}</el-tag>
          <span v-if="detail.status === 'REJECTED' && detail.rejectReason" class="danger">（{{ detail.rejectReason }}）</span>
        </el-descriptions-item>
        <el-descriptions-item label="工作内容">{{ detail.workContent }}</el-descriptions-item>
        <el-descriptions-item label="任职要求">{{ detail.requirements || '-' }}</el-descriptions-item>
      </el-descriptions>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { searchJobs, createJob, updateJob, offlineJob, deleteJob, listCategories, getJob } from '@/api/job'
import { getDepositBalance } from '@/api/deposit'
import { getProfile } from '@/api/auth'
import { settle, jobStatus, JOB_STATUS } from '@/utils/constants'

const list = ref([])
const total = ref(0)
const loading = ref(false)
const balance = ref(0)
const employerId = ref(null)
const categories = ref([])
const kw = ref('')
const statusFilter = ref('')
const pagination = reactive({ current: 1, size: 10 })
const formVisible = ref(false)
const editingId = ref(null)
const submitting = ref(false)
const formRef = ref()
const detailVisible = ref(false)
const detail = ref(null)

const emptyForm = () => ({
  categoryId: null,
  jobName: '',
  jobType: '',
  workContent: '',
  workLocation: '',
  workTimeDesc: '',
  recruitCount: 1,
  salaryStandard: null,
  settlementType: 'HOURLY',
  requirements: '',
  suitableMajor: '',
  skillTags: '',
  workIntensity: 'MEDIUM',
  envDescription: '',
  genderNote: ''
})
const form = reactive(emptyForm())
const profileError = ref('')

const rules = {
  jobName: [{ required: true, message: '请输入岗位名称', trigger: 'blur' }],
  categoryId: [{ required: true, message: '请选择分类', trigger: 'change' }],
  workContent: [{ required: true, message: '请输入工作内容', trigger: 'blur' }],
  workLocation: [{ required: true, message: '请输入工作地点', trigger: 'blur' }],
  workTimeDesc: [{ required: true, message: '请输入工作时间', trigger: 'blur' }],
  recruitCount: [{ required: true, message: '请输入招聘人数', trigger: 'change' }],
  salaryStandard: [{ required: true, message: '请输入工资标准', trigger: 'change' }],
  settlementType: [{ required: true, message: '请选择结算方式', trigger: 'change' }]
}

const fmt = (v) => (v == null ? '0.00' : Number(v).toFixed(2))

async function loadBalance() {
  try {
    const res = await getDepositBalance()
    balance.value = Number(res.data || 0)
  } catch (e) {
    /* 无余额卡片也不影响主流程 */
  }
}

async function loadProfile() {
  profileError.value = ''
  try {
    const res = await getProfile()
    const id = res.data?.profile?.id
    if (!id) throw new Error('no profile')
    employerId.value = id
  } catch (e) {
    employerId.value = null
    profileError.value = '单位档案加载失败，无法确定您的岗位范围，请重试'
  }
}

async function retryProfile() {
  await loadProfile()
  if (!profileError.value) load()
}

async function load() {
  if (profileError.value || !employerId.value) return
  loading.value = true
  try {
    const params = { page: pagination.current, size: pagination.size }
    if (kw.value) params.keyword = kw.value
    if (statusFilter.value) params.status = statusFilter.value
    if (employerId.value) params.employerId = employerId.value
    const res = await searchJobs(params)
    list.value = res.data.records || []
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

function reload() { pagination.current = 1; load() }
function onPage(page) { pagination.current = page; load() }

async function loadCategories() {
  const res = await listCategories()
  categories.value = res.data || []
}

function openCreate() {
  editingId.value = null
  Object.assign(form, emptyForm())
  formVisible.value = true
}

function openEdit(row) {
  editingId.value = row.id
  Object.assign(form, {
    categoryId: row.categoryId,
    jobName: row.jobName,
    jobType: row.jobType,
    workContent: row.workContent,
    workLocation: row.workLocation,
    workTimeDesc: row.workTimeDesc,
    recruitCount: row.recruitCount,
    salaryStandard: Number(row.salaryStandard),
    settlementType: row.settlementType,
    requirements: row.requirements,
    suitableMajor: row.suitableMajor,
    skillTags: row.skillTags,
    workIntensity: row.workIntensity,
    envDescription: row.envDescription,
    genderNote: row.genderNote
  })
  formVisible.value = true
}

async function submit() {
  await formRef.value.validate()
  submitting.value = true
  try {
    // 要发送完整表单字段，剔除空字符串以贴合后端校验
    const payload = { ...form }
    if (editingId.value) {
      await updateJob(editingId.value, payload)
      ElMessage.success('岗位已更新，待重新审核')
    } else {
      await createJob(payload)
      ElMessage.success('岗位已提交，等待管理员审核并冻结保证金')
    }
    formVisible.value = false
    reload()
    loadBalance()
  } catch (e) {
    /* 提示已处理 */
  } finally {
    submitting.value = false
  }
}

async function offline(row) {
  await ElMessageBox.confirm(`确定下架岗位「${row.jobName}」吗？`, '提示', { type: 'warning' })
  await offlineJob(row.id)
  ElMessage.success('已下架')
  reload()
}

async function removeJob(row) {
  await ElMessageBox.confirm(
    `确定删除岗位「${row.jobName}」吗？删除后不可恢复，已缴保证金将退回可用余额；存在在途报名或生效雇佣的岗位无法删除。`,
    '删除岗位',
    { type: 'warning', confirmButtonText: '删除', confirmButtonClass: 'el-button--danger' }
  )
  await deleteJob(row.id)
  ElMessage.success('岗位已删除，保证金已退回')
  reload()
  loadBalance()
}

async function viewDetail(row) {
  const res = await getJob(row.id)
  detail.value = res.data
  detailVisible.value = true
}

onMounted(async () => {
  loadBalance()
  loadCategories()
  await loadProfile()
  if (!profileError.value) load()
})
</script>

<style scoped>
.topbar { display: flex; gap: 16px; margin-bottom: 16px; }
.balance-card { flex: 0 0 auto; }
.tool-card { flex: 1; }
.balance { display: flex; flex-direction: column; }
.b-label { color: var(--el-text-color-regular); font-size: 13px; margin-bottom: 6px; }
.b-val { color: var(--el-color-warning-dark-2); font-size: 26px; font-weight: 700; }
.tool { display: flex; gap: 12px; align-items: center; }
.kw { width: 220px; }
.sel { width: 140px; }
.hl { color: var(--primary-deep); font-weight: 600; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
.deposit-tip { color: var(--el-text-color-regular); font-size: 12px; }
.mb { margin-bottom: 16px; }
.danger { color: var(--el-color-danger); }
</style>