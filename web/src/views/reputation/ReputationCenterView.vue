<template>
  <div>
    <!-- 信誉分概览 -->
    <el-card shadow="never" class="mb">
      <template #header>我的信誉</template>
      <div class="rep-row">
        <div class="score-card">
          <div class="score-num">{{ fmt(reputation.currentScore) }}</div>
          <div class="score-label">当前信誉分</div>
        </div>
        <div class="score-desc">
          <p>学生与单位完成一次雇佣后，可互相进行双向评价（1-5 分）。</p>
          <p>评分 ≥ 4 分信誉 +2；评分 3 分不变；评分 ≤ 2 分信誉 -3。</p>
          <p class="muted">若对收到的评价有异议，可在右侧「收到的评价」列表中发起仲裁。</p>
        </div>
      </div>
    </el-card>

    <el-row :gutter="16">
      <el-col :span="12">
        <el-card shadow="never" class="mb">
          <template #header>信誉变动明细</template>
          <el-table :data="reputation.records" size="small" stripe max-height="300">
            <el-table-column label="类型" width="100">
              <template #default="{ row }">
                <el-tag :type="reputationChange(row.changeType).type" size="small">{{ reputationChange(row.changeType).label }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="变动" width="90">
              <template #default="{ row }">
                <span :class="fmtSigned(row.changeScore) < 0 ? 'down' : 'up'">{{ fmtSigned(row.changeScore) }}</span>
              </template>
            </el-table-column>
            <el-table-column label="变动后" width="90">
              <template #default="{ row }">{{ fmt(row.score) }}</template>
            </el-table-column>
            <el-table-column prop="reason" label="原因" min-width="150" show-overflow-tooltip />
            <el-table-column label="时间" width="150">
              <template #default="{ row }">{{ fmtTime(row.createTime) }}</template>
            </el-table-column>
          </el-table>
          <el-empty v-if="!reputation.records || !reputation.records.length" description="暂无信誉变动记录" :image-size="70" />
        </el-card>
      </el-col>

      <el-col :span="12">
        <el-card shadow="never" class="mb">
          <template #header>
            <div class="card-head">
              <span>我收到的评价</span>
              <el-button size="small" type="primary" @click="openEvaluate">提交评价</el-button>
            </div>
          </template>
          <el-table :data="evaluations" size="small" stripe max-height="400">
            <el-table-column prop="jobName" label="岗位" min-width="120" show-overflow-tooltip />
            <el-table-column prop="evaluatorName" label="评价方" width="100" />
            <el-table-column label="均分" width="70">
              <template #default="{ row }"><span class="avg">{{ row.avgScore }}.0</span></template>
            </el-table-column>
            <el-table-column prop="content" label="评语" min-width="140" show-overflow-tooltip />
            <el-table-column label="状态" width="90">
              <template #default="{ row }">
                <el-tag :type="evaluationStatus(row.status).type" size="small">{{ evaluationStatus(row.status).label }}</el-tag>
              </template>
            </el-table-column>
            <el-table-column label="操作" width="100" fixed="right">
              <template #default="{ row }">
                <el-button size="small" link type="danger" @click="viewEval(row)">详情</el-button>
              </template>
            </el-table-column>
          </el-table>
          <div class="pager" v-if="evalTotal > 0">
            <el-pagination background small layout="total, prev, pager, next" :total="evalTotal" :current-page="evalPage" :page-size="evalSize" @current-change="onEvalPage" />
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-card shadow="never">
      <template #header>我发起的仲裁</template>
      <el-table :data="arbitrations" size="small" stripe>
        <el-table-column prop="jobName" label="岗位" min-width="120" show-overflow-tooltip />
        <el-table-column prop="targetName" label="对方" width="100" />
        <el-table-column prop="reason" label="仲裁理由" min-width="180" show-overflow-tooltip />
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="arbitrationStatus(row.status).type" size="small">{{ arbitrationStatus(row.status).label }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="adminRemark" label="处理说明" min-width="160" show-overflow-tooltip />
      </el-table>
      <el-empty v-if="!arbitrations || !arbitrations.length" description="暂无仲裁记录" :image-size="70" />
    </el-card>

    <!-- 评价详情 -->
    <el-dialog v-model="evalDialogVisible" title="评价详情" width="480px" append-to-body>
      <template v-if="currentEval">
        <div class="eval-score">{{ currentEval.avgScore }}.0</div>
        <div class="eval-detail">
          <div v-for="d in evalDimList(currentEval)" :key="d.label" class="dim-row">
            <span class="dim-label">{{ d.label }}</span>
            <el-rate disabled :model-value="d.value" />
          </div>
          <p class="eval-content">{{ currentEval.content }}</p>
        </div>
      </template>
      <template #footer>
        <el-button @click="evalDialogVisible = false">关闭</el-button>
        <el-button v-if="currentEval && currentEval.status === 'VALID'" type="danger" @click="doArbitration">对此评价发起仲裁</el-button>
      </template>
    </el-dialog>

    <!-- 提交评价 -->
    <el-dialog v-model="evalFormVisible" title="提交评价" width="520px" append-to-body>
      <el-form label-width="90px">
        <el-form-item label="选择岗位" required>
          <el-select v-model="evalForm.employmentId" placeholder="选择已结束/进行中的雇佣" style="width: 100%" filterable>
            <el-option v-for="e in employments" :key="e.id" :label="`${e.jobName} - ${counterpartName(e)}`" :value="e.id" />
          </el-select>
        </el-form-item>
        <el-form-item v-for="d in dimsForRole" :key="d.key" :label="d.label" required>
          <el-rate v-model="evalForm[d.key]" />
        </el-form-item>
        <el-form-item label="评语">
          <el-input v-model="evalForm.content" type="textarea" :rows="3" maxlength="1000" show-word-limit />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="evalFormVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" :disabled="!canSubmitEval" @click="doEvaluate">提交</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { getMyReputation, getEvaluations, createEvaluation, createArbitration, getArbitrations } from '@/api/reputation'
import { getEmployments } from '@/api/employment'
import { reputationChange, evaluationStatus, arbitrationStatus } from '@/utils/constants'

const user = useUserStore()
const reputation = reactive({ currentScore: 100, records: [] })
const evaluations = ref([])
const evalTotal = ref(0)
const evalPage = ref(1)
const evalSize = ref(10)
const arbitrations = ref([])
const employments = ref([])
const evalDialogVisible = ref(false)
const evalFormVisible = ref(false)
const currentEval = ref(null)
const submitting = ref(false)
const evalForm = reactive({ employmentId: null, content: '' })

const fmt = (v) => (v == null ? '0.00' : Number(v).toFixed(2))
const fmtSigned = (v) => (v == null || Number(v) === 0 ? '0' : (Number(v) > 0 ? `+${Number(v).toFixed(2)}` : Number(v).toFixed(2)))
const fmtTime = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '-')

const isStudent = computed(() => user.userType === 'STUDENT')

const dimsForRole = computed(() => isStudent.value
  ? [
      { key: 'dimWorkArrange', label: '工作安排' },
      { key: 'dimSalaryTimely', label: '工资及时' },
      { key: 'dimEnvironment', label: '工作环境' },
      { key: 'dimCommunication', label: '沟通顺畅' }
    ]
  : [
      { key: 'dimAttitude', label: '工作态度' },
      { key: 'dimAttendance', label: '出勤情况' },
      { key: 'dimQuality', label: '完成质量' }
    ])

const canSubmitEval = computed(() => !!evalForm.employmentId && dimsForRole.value.every(d => evalForm[d.key]))

function evalDimList(row) {
  const items = [
    { label: '工作安排', value: row.dimWorkArrange },
    { label: '工资及时', value: row.dimSalaryTimely },
    { label: '工作环境', value: row.dimEnvironment },
    { label: '沟通顺畅', value: row.dimCommunication },
    { label: '工作态度', value: row.dimAttitude },
    { label: '出勤情况', value: row.dimAttendance },
    { label: '完成质量', value: row.dimQuality }
  ].filter(it => it.value != null)
  return items
}

function counterpartName(e) {
  return isStudent.value ? e.unitName : e.studentName
}

async function loadReputation() {
  const res = await getMyReputation()
  Object.assign(reputation, res.data)
}

async function loadEvaluations() {
  const res = await getEvaluations({ page: evalPage.value, size: evalSize.value })
  evaluations.value = res.data.records || []
  evalTotal.value = Number(res.data.total)
}

function onEvalPage(p) { evalPage.value = p; loadEvaluations() }

async function loadArbitrations() {
  const res = await getArbitrations({ page: 1, size: 50 })
  arbitrations.value = res.data.records || []
}

async function loadEmployments() {
  const res = await getEmployments({ page: 1, size: 100 })
  employments.value = res.data.records || []
}

function viewEval(row) {
  currentEval.value = row
  evalDialogVisible.value = true
}

function openEvaluate() {
  if (!employments.value.length) loadEmployments()
  for (const d of dimsForRole.value) evalForm[d.key] = 0
  evalForm.employmentId = null
  evalForm.content = ''
  evalFormVisible.value = true
}

async function doEvaluate() {
  submitting.value = true
  try {
    const payload = { employmentId: evalForm.employmentId, content: evalForm.content }
    for (const d of dimsForRole.value) payload[d.key] = evalForm[d.key]
    await createEvaluation(payload)
    ElMessage.success('评价成功')
    evalFormVisible.value = false
    loadReputation()
    loadEvaluations()
  } finally {
    submitting.value = false
  }
}

async function doArbitration() {
  const { value } = await ElMessageBox.prompt('请填写仲裁理由', '发起仲裁', {
    confirmButtonText: '提交',
    cancelButtonText: '取消',
    inputPattern: /\S+/,
    inputErrorMessage: '仲裁理由不能为空'
  })
  await createArbitration({ evaluationId: currentEval.value.id, reason: value })
  ElMessage.success('仲裁申请已提交')
  evalDialogVisible.value = false
  loadArbitrations()
  loadEvaluations()
  loadReputation()
}

onMounted(() => {
  loadReputation()
  loadEvaluations()
  loadArbitrations()
})
</script>

<style scoped>
.mb { margin-bottom: 16px; }
.card-head { display: flex; justify-content: space-between; align-items: center; width: 100%; }
.rep-row { display: flex; gap: 24px; align-items: center; }
.score-card { text-align: center; padding: 8px 32px; border-right: 1px solid var(--el-border-color-lighter); }
.score-num { font-size: 42px; font-weight: 700; color: var(--primary-deep); }
.score-label { color: var(--el-text-color-regular); margin-top: 4px; }
.score-desc { color: var(--el-text-color-regular); font-size: 14px; line-height: 1.9; }
.score-desc .muted { color: var(--el-text-color-regular); }
.up { color: var(--el-color-success); font-weight: 600; }
.down { color: var(--el-color-danger); font-weight: 600; }
.avg { color: var(--primary-deep); font-weight: 600; }
.pager { display: flex; justify-content: center; margin-top: 12px; }
.eval-score { font-size: 40px; font-weight: 700; text-align: center; color: var(--primary-deep); margin-bottom: 12px; }
.eval-detail { padding: 0 8px; }
.dim-row { display: flex; justify-content: space-between; align-items: center; padding: 6px 0; }
.dim-label { color: var(--el-text-color-regular); }
.eval-content { color: var(--el-text-color-primary); background: var(--el-fill-color-light); border-radius: 8px; padding: 10px; margin-top: 8px; }
</style>