<template>
  <div>
    <el-card shadow="never" class="mb">
      <template #header>
        <div class="head">
          <span>工时统计</span>
          <div class="filters">
            <el-radio-group v-model="period" @change="reload">
              <el-radio-button value="DAY">按日</el-radio-button>
              <el-radio-button value="WEEK">按周</el-radio-button>
              <el-radio-button value="MONTH">按月</el-radio-button>
            </el-radio-group>
            <el-date-picker v-model="refDate" type="date" value-format="YYYY-MM-DD" placeholder="参考日期" class="date" @change="reload" />
          </div>
        </div>
      </template>
      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="jobName" label="岗位" min-width="150" show-overflow-tooltip />
        <el-table-column prop="unitName" label="单位" min-width="130" show-overflow-tooltip />
        <el-table-column prop="periodStart" label="周期开始" width="110" />
        <el-table-column prop="periodEnd" label="周期结束" width="110" />
        <el-table-column label="工时(h)" width="110">
          <template #default="{ row }"><span class="hl">{{ fmt(row.workHours) }}</span></template>
        </el-table-column>
        <el-table-column label="单价" width="110">
          <template #default="{ row }">¥{{ fmt(row.unitPrice) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="110">
          <template #default="{ row }">
            <el-tag :type="whStatus(row.confirmStatus).type" size="small">{{ whStatus(row.confirmStatus).label }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column label="操作" width="120" fixed="right">
          <template #default="{ row }">
            <el-button
              v-if="row.confirmStatus === 'CONFIRMED' && row.id && (period === 'DAY' || row.statPeriod === 'DAY')"
              size="small" text type="danger" @click="openAppeal(row)"
            >申诉</el-button>
            <el-tooltip v-else-if="period !== 'DAY' && row.confirmStatus === 'CONFIRMED'" content="请切换到按日视图选择具体某天发起申诉" placement="top">
              <span class="muted">按日申诉</span>
            </el-tooltip>
          </template>
        </el-table-column>
      </el-table>
      <div class="pager" v-if="total > 0">
        <el-pagination background layout="total, prev, pager, next" :total="total" :current-page="pagination.current" :page-size="pagination.size" @current-change="onPage" />
      </div>
    </el-card>

    <el-card shadow="never">
      <template #header>我的工时申诉</template>
      <el-table v-loading="loadingAppeal" :data="appeals" stripe>
        <el-table-column prop="jobName" label="岗位" min-width="140" show-overflow-tooltip />
        <el-table-column label="周期" width="150">
          <template #default="{ row }">{{ row.periodStart }} ~ {{ row.periodEnd }}</template>
        </el-table-column>
        <el-table-column prop="reason" label="申诉理由" min-width="180" show-overflow-tooltip />
        <el-table-column label="期望工时" width="100">
          <template #default="{ row }">{{ row.expectedHours == null ? '-' : fmt(row.expectedHours) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="100">
          <template #default="{ row }">
            <el-tag :type="appealStatus(row.status).type" size="small">{{ appealStatus(row.status).label }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="adminRemark" label="处理说明" min-width="140" show-overflow-tooltip />
      </el-table>
    </el-card>

    <el-dialog v-model="appealVisible" title="工时申诉" width="440px" append-to-body>
      <el-form label-width="90px">
        <el-form-item label="岗位">{{ appealTarget?.jobName }}</el-form-item>
        <el-form-item label="当前工时">{{ appealTarget ? fmt(appealTarget.workHours) : '-' }} h</el-form-item>
        <el-form-item label="期望工时">
          <el-input-number v-model="appealForm.expectedHours" :min="0" :max="24" :precision="2" style="width: 100%" />
        </el-form-item>
        <el-form-item label="申诉理由" required>
          <el-input v-model="appealForm.reason" type="textarea" :rows="3" maxlength="300" show-word-limit placeholder="说明申诉原因" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="appealVisible = false">取消</el-button>
        <el-button type="danger" :loading="submitting" :disabled="!appealForm.reason.trim()" @click="doAppeal">提交申诉</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { queryWorkhours, appealWorkhour, getWorkhourAppeals } from '@/api/workhour'
import { whStatus, appealStatus } from '@/utils/constants'

const period = ref('DAY')
const refDate = ref('')
const list = ref([])
const total = ref(0)
const loading = ref(false)
const pagination = reactive({ current: 1, size: 10 })
const appeals = ref([])
const loadingAppeal = ref(false)
const appealVisible = ref(false)
const appealTarget = ref(null)
const submitting = ref(false)
const appealForm = reactive({ reason: '', expectedHours: null })

const fmt = (v) => (v == null ? '0.00' : Number(v).toFixed(2))

async function load() {
  loading.value = true
  try {
    const params = { period: period.value, page: pagination.current, size: pagination.size }
    if (refDate.value) params.date = refDate.value
    const res = await queryWorkhours(params)
    list.value = res.data.records || []
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

function reload() { pagination.current = 1; load() }
function onPage(page) { pagination.current = page; load() }

async function loadAppeals() {
  loadingAppeal.value = true
  try {
    const res = await getWorkhourAppeals({ page: 1, size: 50 })
    appeals.value = res.data.records || []
  } finally {
    loadingAppeal.value = false
  }
}

function openAppeal(row) {
  appealTarget.value = row
  appealForm.reason = ''
  appealForm.expectedHours = Number(row.workHours)
  appealVisible.value = true
}

async function doAppeal() {
  submitting.value = true
  try {
    await appealWorkhour(appealTarget.value.id, { ...appealForm })
    ElMessage.success('申诉已提交，等待管理员处理')
    appealVisible.value = false
    load()
    loadAppeals()
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  load()
  loadAppeals()
})
</script>

<style scoped>
.mb { margin-bottom: 16px; }
.head { display: flex; justify-content: space-between; align-items: center; flex-wrap: wrap; gap: 12px; }
.filters { display: flex; gap: 12px; align-items: center; }
.date { width: 160px; }
.hl { color: var(--primary-deep); font-weight: 600; }
.muted { color: var(--el-text-color-regular); font-size: 12px; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
</style>