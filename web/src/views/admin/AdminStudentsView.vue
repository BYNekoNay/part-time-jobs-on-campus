<template>
  <el-card shadow="never">
    <template #header>
      <div class="head">
        <span>学生账号管理</span>
        <div class="filters">
          <el-input v-model="query.keyword" placeholder="姓名/学号/学院" clearable style="width: 220px" @keyup.enter="reload" />
          <el-select v-model="query.status" placeholder="账号状态" clearable style="width: 130px" @change="reload">
            <el-option label="正常" value="ACTIVE" />
            <el-option label="冻结" value="FROZEN" />
          </el-select>
          <el-button type="primary" @click="reload">查询</el-button>
        </div>
      </div>
    </template>
    <el-table v-loading="loading" :data="list" stripe>
      <el-table-column prop="studentNo" label="学号" width="120" />
      <el-table-column prop="name" label="姓名" width="100" />
      <el-table-column prop="college" label="学院" min-width="140" />
      <el-table-column prop="major" label="专业" min-width="130" />
      <el-table-column prop="phone" label="手机号" width="130" />
      <el-table-column prop="reputationScore" label="信誉分" width="90" />
      <el-table-column label="状态" width="90">
        <template #default="{ row }">
          <el-tag :type="row.status === 'FROZEN' ? 'danger' : 'success'" size="small">{{ row.status === 'FROZEN' ? '已冻结' : '正常' }}</el-tag>
        </template>
      </el-table-column>
      <el-table-column label="操作" width="190" fixed="right">
        <template #default="{ row }">
          <el-button size="small" @click="openEdit(row)">编辑</el-button>
          <el-button size="small" :type="row.status === 'FROZEN' ? 'success' : 'danger'" plain @click="toggleFreeze(row)">
            {{ row.status === 'FROZEN' ? '解冻' : '冻结' }}
          </el-button>
        </template>
      </el-table-column>
    </el-table>
    <div class="pager" v-if="total > 0">
      <el-pagination background layout="total, prev, pager, next" :total="total" :current-page="page.current" :page-size="page.size" @current-change="onPage" />
    </div>

    <el-dialog v-model="editVisible" title="编辑学生资料" width="460px" append-to-body>
      <el-form label-width="80px">
        <el-form-item label="姓名"><el-input v-model="form.name" /></el-form-item>
        <el-form-item label="学院"><el-input v-model="form.college" /></el-form-item>
        <el-form-item label="专业"><el-input v-model="form.major" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="form.phone" /></el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="editVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="saveEdit">保存</el-button>
      </template>
    </el-dialog>
  </el-card>
</template>

<script setup>
import { onMounted, reactive, ref } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { getStudents, updateStudent, freezeStudent } from '@/api/adminUser'

const loading = ref(false)
const submitting = ref(false)
const list = ref([])
const total = ref(0)
const page = reactive({ current: 1, size: 10 })
const query = reactive({ keyword: '', status: '' })
const editVisible = ref(false)
const form = reactive({ id: null, name: '', college: '', major: '', phone: '' })

async function load() {
  loading.value = true
  try {
    const res = await getStudents({ ...query, page: page.current, size: page.size })
    list.value = res.data.records || []
    total.value = Number(res.data.total || 0)
  } finally {
    loading.value = false
  }
}
function reload() { page.current = 1; load() }
function onPage(p) { page.current = p; load() }

function openEdit(row) {
  Object.assign(form, { id: row.id, name: row.name || '', college: row.college || '', major: row.major || '', phone: row.phone || '' })
  editVisible.value = true
}
async function saveEdit() {
  submitting.value = true
  try {
    await updateStudent(form.id, { name: form.name, college: form.college, major: form.major, phone: form.phone })
    ElMessage.success('已保存')
    editVisible.value = false
    load()
  } finally {
    submitting.value = false
  }
}
async function toggleFreeze(row) {
  const freeze = row.status !== 'FROZEN'
  await ElMessageBox.confirm(freeze ? `确定冻结学生「${row.name}」的账号吗？` : `确定解冻学生「${row.name}」的账号吗？`, '账号状态', { type: 'warning' })
  await freezeStudent(row.id, freeze)
  ElMessage.success(freeze ? '已冻结' : '已解冻')
  load()
}
onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; gap: 12px; }
.filters { display: flex; gap: 10px; align-items: center; }
.pager { display: flex; justify-content: center; margin-top: 16px; }
</style>
