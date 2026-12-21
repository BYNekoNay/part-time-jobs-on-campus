<template>
  <div>
    <el-card shadow="never">
      <template #header>
        <div class="head">
          <span>纠纷处理</span>
          <div class="filters">
            <el-select v-model="status" placeholder="状态" clearable class="sel" @change="reload">
              <el-option v-for="(v, k) in DISPUTE_STATUS" :key="k" :label="v.label" :value="k" />
            </el-select>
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
        <el-table-column label="操作" width="150" fixed="right">
          <template #default="{ row }">
            <el-button size="small" link type="primary" @click="viewDetail(row)">详情</el-button>
            <el-button v-if="row.status === 'PENDING'" size="small" link type="success" @click="accept(row)">受理</el-button>
            <el-button v-if="row.status === 'PROCESSING'" size="small" link type="warning" @click="resolve(row)">调解</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager" v-if="total > 0">
        <el-pagination background layout="total, prev, pager, next" :total="total" :current-page="page" :page-size="size" @current-change="onPage" />
      </div>
    </el-card>

    <!-- 详情 -->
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

    <!-- 受理 -->
    <el-dialog v-model="acceptVisible" title="受理纠纷" width="480px">
      <p class="tip">当前纠纷：{{ acceptTarget?.jobName }}</p>
      <el-checkbox v-model="freezeDeposit">受理时冻结相关单位保证金</el-checkbox>
      <div v-if="freezeDeposit" class="freeze-row">
        <span>冻结金额（元）：</span>
        <el-input-number v-model="freezeAmount" :min="1" :precision="2" />
      </div>
      <template #footer>
        <el-button @click="acceptVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitAccept">确认受理</el-button>
      </template>
    </el-dialog>

    <!-- 调解 -->
    <el-dialog v-model="resolveVisible" title="纠纷调解" width="520px">
      <el-form :model="resolveForm" label-width="90px">
        <el-form-item label="处理结论" required>
          <el-select v-model="resolveForm.resolution" placeholder="请选择" class="full">
            <el-option v-for="(v, k) in DISPUTE_RESOLUTION" :key="k" :label="v.label" :value="k" />
          </el-select>
        </el-form-item>
        <el-form-item v-if="resolveForm.resolution === 'DEDUCT'" label="扣减金额">
          <el-input-number v-model="resolveForm.refundAmount" :min="1" :precision="2" class="full" />
        </el-form-item>
        <el-form-item label="调解记录" required>
          <el-input v-model="resolveForm.mediationRecord" type="textarea" :rows="4" placeholder="请填写调解过程与结果" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="resolveVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitResolve">提交结果</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { listDisputes, acceptDispute, resolveDispute } from '@/api/dispute'
import { DISPUTE_STATUS, DISPUTE_RESOLUTION, disputeStatus, disputeTypeLabel, disputeResolution } from '@/utils/constants'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const status = ref('')
const loading = ref(false)

const detailVisible = ref(false)
const detail = ref(null)
const submitting = ref(false)

const acceptVisible = ref(false)
const acceptTarget = ref(null)
const freezeDeposit = ref(false)
const freezeAmount = ref(null)

const resolveVisible = ref(false)
const resolveTarget = ref(null)
const resolveForm = ref({ resolution: '', refundAmount: null, mediationRecord: '' })

function fmtTime(t) { return t ? String(t).replace('T', ' ').substring(0, 16) : '-' }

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

function viewDetail(row) {
  detail.value = row
  detailVisible.value = true
}

function accept(row) {
  acceptTarget.value = row
  freezeDeposit.value = false
  freezeAmount.value = null
  acceptVisible.value = true
}
async function submitAccept() {
  submitting.value = true
  try {
    if (freezeDeposit.value && !(Number(freezeAmount.value) > 0)) {
    return ElMessage.warning('冻结保证金时必须填写大于 0 的冻结金额')
  }
  await acceptDispute(acceptTarget.value.id, {
    freezeDeposit: freezeDeposit.value,
    freezeAmount: freezeDeposit.value ? Number(freezeAmount.value) : null
  })
    ElMessage.success('已受理')
    acceptVisible.value = false
    reload()
  } finally {
    submitting.value = false
  }
}

function resolve(row) {
  resolveTarget.value = row
  resolveForm.value = { resolution: '', refundAmount: null, mediationRecord: '' }
  resolveVisible.value = true
}
async function submitResolve() {
  if (!resolveForm.value.resolution) return ElMessage.warning('请选择处理结论')
  if (!resolveForm.value.mediationRecord.trim()) return ElMessage.warning('请填写调解记录')
  if (resolveForm.value.resolution === 'DEDUCT' && !(Number(resolveForm.value.refundAmount) > 0)) {
    return ElMessage.warning('扣款结论必须填写大于 0 的扣款金额')
  }
  submitting.value = true
  try {
    const f = resolveForm.value
    await resolveDispute(resolveTarget.value.id, {
      resolution: f.resolution,
      mediationRecord: f.mediationRecord,
      deductAmount: f.resolution === 'DEDUCT' ? Number(f.refundAmount) : null,
      refundAmount: f.resolution === 'REFUND' ? Number(f.refundAmount) : null
    })
    ElMessage.success('调解结果已提交')
    resolveVisible.value = false
    reload()
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 12px; }
.filters { display: flex; gap: 12px; align-items: center; }
.sel { width: 130px; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
.full { width: 100%; }
.tip { color: var(--el-text-color-regular); margin: 4px 0 16px; }
.freeze-row { display: flex; align-items: center; gap: 10px; margin-top: 12px; }
.detail p { margin: 6px 0; font-size: 14px; }
.detail p span { color: var(--el-text-color-regular); }
.detail .block { margin-top: 12px; }
.box { background: var(--el-fill-color-light); padding: 10px; border-radius: 8px; font-size: 13px; color: var(--el-text-color-regular); line-height: 1.6; white-space: pre-wrap; }
</style>