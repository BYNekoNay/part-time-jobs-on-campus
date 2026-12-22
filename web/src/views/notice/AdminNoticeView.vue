<template>
  <div>
    <el-card shadow="never">
      <template #header>
        <div class="head">
          <span>公告管理</span>
          <el-button type="primary" @click="openCreate">发布公告</el-button>
        </div>
      </template>

      <el-table v-loading="loading" :data="list" stripe>
        <el-table-column prop="title" label="标题" min-width="200" show-overflow-tooltip />
        <el-table-column label="发布范围" width="110">
          <template #default="{ row }">{{ targetLabel(row.targetType) }}</template>
        </el-table-column>
        <el-table-column label="状态" width="90">
          <template #default="{ row }">
            <el-tag :type="noticeStatus(row.status).type" size="small">
              {{ noticeStatus(row.status).label }}
            </el-tag>
          </template>
        </el-table-column>
        <el-table-column prop="publisherName" label="发布人" width="100" />
        <el-table-column label="发布时间" width="160">
          <template #default="{ row }">{{ fmtTime(row.publishTime || row.createTime) }}</template>
        </el-table-column>
        <el-table-column label="操作" width="170" fixed="right">
          <template #default="{ row }">
            <el-button size="small" link type="primary" @click="openEdit(row)">编辑</el-button>
            <el-button v-if="row.status === 'PUBLISHED'" size="small" link type="warning" @click="toggleStatus(row, 'OFFLINE')">下架</el-button>
            <el-button v-else size="small" link type="success" @click="toggleStatus(row, 'PUBLISHED')">发布</el-button>
          </template>
        </el-table-column>
      </el-table>

      <div class="pager" v-if="total > 0">
        <el-pagination background layout="total, prev, pager, next" :total="total" :current-page="page" :page-size="size" @current-change="onPage" />
      </div>
    </el-card>

    <!-- 发布/编辑 -->
    <el-dialog v-model="formVisible" :title="form.id ? '编辑公告' : '发布公告'" width="560px">
      <el-form :model="form" label-width="80px">
        <el-form-item label="标题" required>
          <el-input v-model="form.title" maxlength="60" show-word-limit placeholder="请输入公告标题" />
        </el-form-item>
        <el-form-item label="内容" required>
          <el-input v-model="form.content" type="textarea" :rows="6" placeholder="请输入公告内容" />
        </el-form-item>
        <el-form-item label="发布范围" required>
          <el-radio-group v-model="form.targetType">
            <el-radio-button value="ALL">全体</el-radio-button>
            <el-radio-button value="STUDENT">学生</el-radio-button>
            <el-radio-button value="EMPLOYER">单位</el-radio-button>
          </el-radio-group>
        </el-form-item>
        <el-form-item label="发布方式">
          <el-radio-group v-model="form.status">
            <el-radio-button value="PUBLISHED">立即发布</el-radio-button>
            <el-radio-button value="DRAFT">存为草稿</el-radio-button>
            <el-radio-button value="OFFLINE">已下架</el-radio-button>
          </el-radio-group>
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="formVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submit">保存</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { onMounted, ref } from 'vue'
import { ElMessage } from 'element-plus'
import { createNotice, getNotices, updateNotice } from '@/api/notice'

const list = ref([])
const total = ref(0)
const page = ref(1)
const size = ref(10)
const loading = ref(false)
const submitting = ref(false)
const formVisible = ref(false)
const form = ref({ id: null, title: '', content: '', targetType: 'ALL', status: 'PUBLISHED' })

const fmtTime = (t) => (t ? String(t).replace('T', ' ').slice(0, 16) : '-')
const targetLabel = (t) => ({ ALL: '全体', STUDENT: '学生', EMPLOYER: '单位' }[t] || t)
const noticeStatus = (s) => ({
  PUBLISHED: { label: '已发布', type: 'success' },
  OFFLINE: { label: '已下架', type: 'warning' },
  DRAFT: { label: '草稿', type: 'info' }
}[s] || { label: s || '-', type: 'info' })

async function load() {
  loading.value = true
  try {
    const res = await getNotices({ page: page.value, size: size.value })
    list.value = res.data.records || []
    total.value = Number(res.data.total || 0)
  } finally {
    loading.value = false
  }
}

function onPage(p) {
  page.value = p
  load()
}

function openCreate() {
  form.value = { id: null, title: '', content: '', targetType: 'ALL', status: 'PUBLISHED' }
  formVisible.value = true
}

function openEdit(row) {
  form.value = { id: row.id, title: row.title, content: row.content, targetType: row.targetType, status: row.status }
  formVisible.value = true
}

async function submit() {
  if (!form.value.title.trim() || !form.value.content.trim()) {
    ElMessage.warning('请填写标题与内容')
    return
  }
  submitting.value = true
  try {
    if (form.value.id) {
      await updateNotice(form.value.id, { ...form.value })
      ElMessage.success('公告已更新')
    } else {
      await createNotice({ ...form.value })
      ElMessage.success('公告已发布')
    }
    formVisible.value = false
    load()
  } finally {
    submitting.value = false
  }
}

async function toggleStatus(row, target) {
  await updateNotice(row.id, { title: row.title, content: row.content, targetType: row.targetType, status: target })
  ElMessage.success(target === 'PUBLISHED' ? '公告已上架' : '公告已下架')
  load()
}

onMounted(load)
</script>

<style scoped>
.head {
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.pager {
  margin-top: 16px;
  display: flex;
  justify-content: flex-end;
}
</style>
