<template>
  <div class="deposit-admin">
    <el-card shadow="never">
      <template #header>
        <div class="head">
          <span>保证金管理</span>
          <div class="ops">
            <el-button type="primary" @click="openAdjust">保证金操作</el-button>
          </div>
        </div>
      </template>

      <el-alert type="info" :closable="false" show-icon class="tip"
        title="保证金账本区分「可用余额」与「冻结余额」：发岗扣减可用；纠纷受理冻结可用→冻结；扣款只能从冻结中扣除；下架/调整岗位时余额回到可用。" />

      <h4>信用等级保证金比例配置（%）</h4>
      <el-table :data="configs" size="small" stripe>
        <el-table-column prop="reputationLevel" label="信用等级" width="120" />
        <el-table-column label="比例（%）" width="180">
          <template #default="{ row }">
            <el-input-number v-model="row.ratio" :min="0" :max="100" :precision="2" size="small" />
          </template>
        </el-table-column>
        <el-table-column prop="status" label="状态" width="120" />
        <el-table-column label="操作">
          <template #default="{ row }">
            <el-button size="small" type="primary" plain @click="saveConfig(row)">保存</el-button>
          </template>
        </el-table-column>
      </el-table>

      <h4 class="mt">保证金流水</h4>
      <div class="filter">
        <el-select v-model="query.recordType" placeholder="全部类型" clearable style="width: 160px" @change="reloadRecords">
          <el-option v-for="t in RECORD_TYPES" :key="t.value" :label="t.label" :value="t.value" />
        </el-select>
      </div>
      <el-table v-loading="loading" :data="records" stripe>
        <el-table-column prop="id" label="流水号" width="90" />
        <el-table-column prop="employerId" label="单位ID" width="90" />
        <el-table-column label="类型" width="100">
          <template #default="{ row }">
            <el-tag size="small">{{ typeLabel(row.recordType) }}</el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="amount" label="金额" width="110" />
        <el-table-column prop="availableBalance" label="可用余额" width="110" />
        <el-table-column prop="frozenBalance" label="冻结余额" width="110" />
        <el-table-column prop="relateBiz" label="关联业务" min-width="150" show-overflow-tooltip />
        <el-table-column prop="remark" label="备注" min-width="180" show-overflow-tooltip />
        <el-table-column label="时间" width="160">
          <template #default="{ row }">{{ fmtTime(row.createTime) }}</template>
        </el-table-column>
      </el-table>
      <div class="pager" v-if="total > 0">
        <el-pagination background layout="total, prev, pager, next" :total="total"
          :current-page="page.current" :page-size="page.size" @current-change="onPage" />
      </div>
    </el-card>

    <el-dialog v-model="adjustVisible" title="保证金操作" width="480px" append-to-body>
      <el-form label-width="96px">
        <el-form-item label="选择单位" required>
          <el-select v-model="form.employerId" filterable placeholder="请选择单位" style="width: 100%">
            <el-option v-for="e in employers" :key="e.id" :label="`${e.unitName}（ID:${e.id}）`" :value="e.id" />
          </el-select>
        </el-form-item>
        <el-form-item label="操作类型" required>
          <el-radio-group v-model="form.action">
            <el-radio-button v-for="a in ACTIONS" :key="a.value" :value="a.value">{{ a.label }}</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="金额" required>
          <el-input-number v-model="form.amount" :min="0.01" :precision="2" :step="100" style="width: 100%" />
        </el-form-item>
        <el-form-item label="关联业务号" v-if="needBiz">
          <el-input v-model="form.relateBiz" placeholder="如 DISPUTE_12_DEDUCT，用于幂等防重复入账" maxlength="50" />
        </el-form-item>
        <el-form-item label="备注">
          <el-input v-model="form.remark" type="textarea" :rows="2" maxlength="200" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="adjustVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitAdjust">确定</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { computed, onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import {
  getDepositRecords, getDepositConfig, updateDepositConfig,
  rechargeDeposit, freezeDeposit, unfreezeDeposit, deductDeposit, refundDeposit
} from '@/api/deposit'
import { getEmployers } from '@/api/employerAdmin'
import { fmtTime } from '@/utils/constants'

const RECORD_TYPES = [
  { value: 'PAID', label: '缴纳' },
  { value: 'RECHARGE', label: '充值' },
  { value: 'FROZEN', label: '冻结' },
  { value: 'UNFROZEN', label: '解冻' },
  { value: 'DEDUCTED', label: '扣款' },
  { value: 'REFUNDED', label: '退还' }
]
const ACTIONS = [
  { value: 'recharge', label: '充值' },
  { value: 'freeze', label: '冻结' },
  { value: 'unfreeze', label: '解冻' },
  { value: 'deduct', label: '扣款' },
  { value: 'refund', label: '退还' }
]
const API_MAP = {
  recharge: rechargeDeposit,
  freeze: freezeDeposit,
  unfreeze: unfreezeDeposit,
  deduct: deductDeposit,
  refund: refundDeposit
}

const configs = ref([])
const records = ref([])
const total = ref(0)
const loading = ref(false)
const page = reactive({ current: 1, size: 10 })
const query = reactive({ recordType: '' })
const employers = ref([])
const adjustVisible = ref(false)
const submitting = ref(false)
const form = reactive({ employerId: null, action: 'recharge', amount: null, relateBiz: '', remark: '' })
const needBiz = computed(() => true)

const typeLabel = (v) => (RECORD_TYPES.find((t) => t.value === v) || { label: v }).label

async function loadConfigs() {
  try {
    const res = await getDepositConfig()
    configs.value = res.data || []
  } catch (e) {
    /* 错误已由拦截器提示 */
  }
}

async function loadRecords() {
  loading.value = true
  try {
    const res = await getDepositRecords({
      recordType: query.recordType || undefined,
      page: page.current,
      size: page.size
    })
    records.value = res.data.records || []
    total.value = Number(res.data.total)
  } catch (e) {
    /* 错误已由拦截器提示 */
  } finally {
    loading.value = false
  }
}

function reloadRecords() { page.current = 1; loadRecords() }
function onPage(p) { page.current = p; loadRecords() }

async function saveConfig(row) {
  await updateDepositConfig({ id: row.id, ratio: row.ratio })
  ElMessage.success('配置已保存')
  loadConfigs()
}

async function openAdjust() {
  form.employerId = null
  form.action = 'recharge'
  form.amount = null
  form.relateBiz = ''
  form.remark = ''
  adjustVisible.value = true
  if (!employers.value.length) {
    try {
      const res = await getEmployers({ page: 1, size: 1000 })
      employers.value = res.data.records || []
    } catch (e) {
      /* 错误已由拦截器提示 */
    }
  }
}

async function submitAdjust() {
  if (!form.employerId || !form.amount) {
    ElMessage.warning('请选择单位并填写金额')
    return
  }
  const action = ACTIONS.find((a) => a.value === form.action)
  if (!String(form.relateBiz || '').trim()) form.relateBiz = form.action.toUpperCase() + '_' + Date.now()
  await ElMessageBox.confirm(`确认为单位「ID:${form.employerId}」执行【${action.label}】¥${form.amount}？`, '确认', { type: 'warning' })
  submitting.value = true
  try {
    await API_MAP[form.action]({
      employerId: form.employerId,
      amount: form.amount,
      relateBiz: form.relateBiz,
      remark: form.remark || action.label
    })
    ElMessage.success('操作成功')
    adjustVisible.value = false
    reloadRecords()
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  loadConfigs()
  loadRecords()
})
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; }
.tip { margin-bottom: 16px; }
.mt { margin-top: 20px; }
.filter { margin-bottom: 12px; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
</style>
