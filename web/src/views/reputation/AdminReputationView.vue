<template>
  <div>
    <el-card shadow="never" class="mb">
      <template #header>
        <div class="head">
          <span>评价管理</span>
          <div class="filters">
            <el-select v-model="evalStatus" placeholder="状态" clearable class="sel" @change="reloadEvals">
              <el-option v-for="(v, k) in EVALUATION_STATUS" :key="k" :label="v.label" :value="k" />
            </el-select>
          </div>
        </div>
      </template>

      <el-table v-loading="loadingEvals" :data="evaluations" stripe>
        <el-table-column prop="jobName" label="岗位" min-width="130" show-overflow-tooltip />
        <el-table-column prop="evaluatorName" label="评价方" width="100" />
        <el-table-column prop="targetName" label="被评价方" width="110" />
        <el-table-column label="均分" width="70">
          <template #default="{ row }"><span class="avg">{{ row.avgScore }}.0</span></template>
        </el-table-column>
        <el-table-column prop="content" label="评语" min-width="150" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="evaluationStatus(row.status).type" size="small">{{ evaluationStatus(row.status).label }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="110" fixed="right">
          <template #default="{ row }">
            <el-button v-if="row.status === 'VALID'" size="small" link type="danger" @click="invalidate(row)">标记无效</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager" v-if="evalTotal > 0">
        <el-pagination background layout="total, prev, pager, next" :total="evalTotal" :current-page="evalPage" :page-size="evalSize" @current-change="onEvalPage" />
      </div>
    </el-card>

    <el-card shadow="never">
      <template #header>
        <div class="head">
          <span>仲裁审核</span>
          <div class="filters">
            <el-select v-model="arbStatus" placeholder="状态" clearable class="sel" @change="reloadArbs">
              <el-option v-for="(v, k) in ARBITRATION_STATUS" :key="k" :label="v.label" :value="k" />
            </el-select>
          </div>
        </div>
      </template>

      <el-table v-loading="loadingArbs" :data="arbitrations" stripe>
        <el-table-column prop="jobName" label="岗位" min-width="130" show-overflow-tooltip />
        <el-table-column prop="applicantName" label="申请人" width="100" />
        <el-table-column prop="targetName" label="对方" width="100" />
        <el-table-column prop="reason" label="仲裁理由" min-width="180" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="arbitrationStatus(row.status).type" size="small">{{ arbitrationStatus(row.status).label }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="130" fixed="right">
          <template #default="{ row }">
            <template v-if="row.status === 'PENDING_REVIEW'">
              <el-button size="small" link type="success" @click="audit(row, true)">通过</el-button>
              <el-button size="small" link type="danger" @click="audit(row, false)">驳回</el-button>
            </template>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager" v-if="arbTotal > 0">
        <el-pagination background layout="total, prev, pager, next" :total="arbTotal" :current-page="arbPage" :page-size="arbSize" @current-change="onArbPage" />
      </div>
    </el-card>
  </div>
</template>

<script setup>
import { ref, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getEvaluations, invalidateEvaluation, getArbitrations, auditArbitration } from '@/api/reputation'
import { evaluationStatus, arbitrationStatus, EVALUATION_STATUS, ARBITRATION_STATUS } from '@/utils/constants'

const evaluations = ref([])
const evalTotal = ref(0)
const evalPage = ref(1)
const evalSize = ref(10)
const evalStatus = ref('')
const loadingEvals = ref(false)

const arbitrations = ref([])
const arbTotal = ref(0)
const arbPage = ref(1)
const arbSize = ref(10)
const arbStatus = ref('')
const loadingArbs = ref(false)

async function loadEvals() {
  loadingEvals.value = true
  try {
    const params = { page: evalPage.value, size: evalSize.value }
    if (evalStatus.value) params.status = evalStatus.value
    const res = await getEvaluations(params)
    evaluations.value = res.data.records || []
    evalTotal.value = Number(res.data.total)
  } finally {
    loadingEvals.value = false
  }
}
function reloadEvals() { evalPage.value = 1; loadEvals() }
function onEvalPage(p) { evalPage.value = p; loadEvals() }

async function loadArbs() {
  loadingArbs.value = true
  try {
    const params = { page: arbPage.value, size: arbSize.value }
    if (arbStatus.value) params.status = arbStatus.value
    const res = await getArbitrations(params)
    arbitrations.value = res.data.records || []
    arbTotal.value = Number(res.data.total)
  } finally {
    loadingArbs.value = false
  }
}
function reloadArbs() { arbPage.value = 1; loadArbs() }
function onArbPage(p) { arbPage.value = p; loadArbs() }

async function invalidate(row) {
  const { value } = await ElMessageBox.prompt(`标记「${row.targetName}」收到的评价无效？请填写原因`, '标记无效', {
    confirmButtonText: '确定',
    cancelButtonText: '取消',
    inputPattern: /\S+/,
    inputErrorMessage: '原因不能为空'
  })
  await invalidateEvaluation(row.id, { invalidReason: value })
  ElMessage.success('已标记无效（信誉分已回补）')
  loadEvals()
}

async function audit(row, approved) {
  const { value } = await ElMessageBox.prompt(
    approved ? `通过该仲裁申请？将撤销差异评分对信誉的影响` : '驳回该仲裁申请？',
    '处理仲裁',
    { confirmButtonText: '确定', cancelButtonText: '取消', inputPlaceholder: '处理说明（可空）' }
  )
  await auditArbitration(row.id, { approved, adminRemark: value || '' })
  ElMessage.success(approved ? '已通过，信誉分已回补' : '已驳回')
  loadArbs()
  loadEvals()
}

onMounted(() => {
  loadEvals()
  loadArbs()
})
</script>

<style scoped>
.mb { margin-bottom: 16px; }
.head { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 12px; }
.filters { display: flex; gap: 12px; align-items: center; }
.sel { width: 130px; }
.avg { color: var(--primary-deep); font-weight: 600; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
</style>