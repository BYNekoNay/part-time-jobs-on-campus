<template>
  <el-card shadow="never">
    <template #header>
      <div class="head">
        <span>黑名单管理</span>
        <div class="filters">
          <el-select v-model="status" placeholder="状态" clearable style="width: 130px" @change="reload">
            <el-option label="生效中" value="ACTIVE" />
            <el-option label="已解除" value="RELEASED" />
          </el-select>
          <el-button type="primary" @click="openAdd">新增限制</el-button>
        </div>
      </div>
    </template>
    <el-table v-loading="loading" :data="list" stripe>
      <el-table-column prop="id" label="ID" width="80" />
      <el-table-column label="对象类型" width="100">
        <template #default="{ row }">{{ row.targetType === 'STUDENT' ? '学生' : '单位' }}</template>
      </el-table-column>
      <el-table-column prop="targetId" label="对象ID" width="100" />
      <el-table-column prop="limitType" label="限制类型" width="150" />
      <el-table-column prop="reason" label="原因" min-width="200" show-overflow-tooltip />
      <el-table-column label="状态" width="100">
        <template #default="{ row }">
          <el-tag :type="row.status === 'ACTIVE' ? 'danger' : 'info'" size="small">{{ row.status === 'ACTIVE' ? '生效中' : '已解除' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column prop="releaseTime" label="解除时间" width="170" />
      <el-table-column label="操作" width="100" fixed="right">
        <template #default="{ row }">
          <el-button v-if="row.status === 'ACTIVE'" size="small" type="success" plain @click="release(row)">解除</el-button>
        </template>
      </el-table-column>
    </el-table>
    <div class="pager" v-if="total > 0">
      <el-pagination background layout="total, prev, pager, next" :total="total" :current-page="page.current" :page-size="page.size" @current-change="onPage" />
    </div>

    <el-dialog v-model="addVisible" title="新增黑名单/限制" width="460px" append-to-body>
      <el-form label-width="90px">
        <el-form-item label="对象类型">
          <el-radio-group v-model="form.targetType">
            <el-radio-button value="STUDENT">学生</el-radio-button>
            <el-radio-button value="EMPLOYER">单位</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="对象ID"><el-input-number v-model="form.targetId" :min="1" /></el-form-item>
        <el-form-item label="限制类型">
          <el-select v-model="form.limitType" style="width: 100%">
            <el-option label="限制报名" value="APPLICATION" />
            <el-option label="限制发岗" value="POSTING" />
            <el-option label="黑名单" value="FULL_BLACKLIST" />
          </el-select>
        </el-form-item>
        <el-form-item label="原因"><el-input v-model="form.reason" type="textarea" :rows="2" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="addVisible = false">取消</el-button>
        <el-button type="primary" @click="saveAdd">确定</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getBlacklist, addBlacklist, releaseBlacklist } from '@/api/adminUser'

const loading = ref(false)
const list = ref([])
const total = ref(0)
const page = reactive({ current: 1, size: 10 })
const status = ref('')
const addVisible = ref(false)
const form = reactive({ targetType: 'STUDENT', targetId: null, limitType: 'FULL_BLACKLIST', reason: '' })

async function load() {
  loading.value = true
  try {
    const res = await getBlacklist({ status: status.value || undefined, page: page.current, size: page.size })
    list.value = res.data.records || []
    total.value = Number(res.data.total || 0)
  } finally {
    loading.value = false
  }
}
function reload() { page.current = 1; load() }
function onPage(p) { page.current = p; load() }
function openAdd() {
  Object.assign(form, { targetType: 'STUDENT', targetId: null, limitType: 'FULL_BLACKLIST', reason: '' })
  addVisible.value = true
}
async function saveAdd() {
  if (!form.targetId || !form.reason.trim()) return ElMessage.warning('请填写对象ID和原因')
  await addBlacklist({ ...form, reason: form.reason.trim() })
  ElMessage.success('已添加')
  addVisible.value = false
  reload()
}
async function release(row) {
  await ElMessageBox.confirm('确定解除该限制吗？', '解除限制', { type: 'warning' })
  await releaseBlacklist(row.id)
  ElMessage.success('已解除')
  load()
}
onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; }
.filters { display: flex; gap: 10px; align-items: center; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
</style>
