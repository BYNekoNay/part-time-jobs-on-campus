<template>
  <div>
    <el-card shadow="never">
      <template #header>
        <div class="head">
          <span>单位档案</span>
          <el-button @click="load" :loading="loading">刷新</el-button>
        </div>
      </template>
      <el-alert v-if="loadError" type="error" :title="loadError" :closable="false" show-icon>
        <template #default>
          <el-button size="small" @click="load">重试</el-button>
        </template>
      </el-alert>
      <el-descriptions v-else v-loading="loading" :column="2" border>
        <el-descriptions-item label="单位名称">{{ profile.unitName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="单位类型">{{ profile.unitType || '-' }}</el-descriptions-item>
        <el-descriptions-item label="经营分类">{{ profile.category || '-' }}</el-descriptions-item>
        <el-descriptions-item label="联系人">{{ profile.contactName || '-' }}</el-descriptions-item>
        <el-descriptions-item label="联系电话">{{ profile.contactPhone || '-' }}</el-descriptions-item>
        <el-descriptions-item label="审核状态">
          <el-tag :type="statusMeta(profile.status).type" size="small">{{ statusMeta(profile.status).label }}</el-tag>
        </el-descriptions-item>
        <el-descriptions-item label="信用等级">{{ profile.reputationLevel || '-' }}</el-descriptions-item>
        <el-descriptions-item label="信誉分">{{ profile.reputationScore ?? '-' }}</el-descriptions-item>
        <el-descriptions-item v-if="profile.rejectReason" label="驳回原因" :span="2">
          <span class="danger">{{ profile.rejectReason }}</span>
        </el-descriptions-item>
      </el-descriptions>
    </el-card>

    <el-card v-if="profile.status === 'REJECTED'" shadow="never" class="mt">
      <template #header>修改资料并重新提交审核</template>
      <el-form label-width="100px" style="max-width: 520px">
        <el-form-item label="单位类型" required>
          <el-select v-model="form.unitType" placeholder="请选择单位类型" style="width: 100%">
            <el-option label="企业" value="企业" />
            <el-option label="个体工商户" value="个体工商户" />
            <el-option label="事业单位" value="事业单位" />
            <el-option label="社会组织" value="社会组织" />
            <el-option label="校内部门" value="校内部门" />
          </el-select>
        </el-form-item>
        <el-form-item label="经营分类">
          <el-input v-model="form.category" maxlength="50" placeholder="如：餐饮、教育培训、零售" />
        </el-form-item>
        <el-form-item label="联系人" required>
          <el-input v-model="form.contactName" maxlength="50" />
        </el-form-item>
        <el-form-item label="联系电话" required>
          <el-input v-model="form.contactPhone" maxlength="20" />
        </el-form-item>
        <el-form-item>
          <el-button type="primary" :loading="submitting" :disabled="!canSubmit" @click="doResubmit">重新提交审核</el-button>
        </el-form-item>
      </el-form>
    </el-card>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage } from 'element-plus'
import { getProfile, resubmitEmployer } from '@/api/auth'

const loading = ref(false)
const loadError = ref('')
const submitting = ref(false)
const profile = ref({})
const form = reactive({ unitType: '', category: '', contactName: '', contactPhone: '' })

const STATUS_META = {
  PENDING_REVIEW: { label: '待审核', type: 'warning' },
  APPROVED: { label: '已通过', type: 'success' },
  REJECTED: { label: '已驳回', type: 'danger' },
  BLACKLISTED: { label: '黑名单', type: 'info' }
}
const statusMeta = (s) => STATUS_META[s] || { label: s || '-', type: 'info' }
const canSubmit = computed(() => form.unitType && form.contactName.trim() && form.contactPhone.trim())

function syncForm(p) {
  form.unitType = p.unitType || ''
  form.category = p.category || ''
  form.contactName = p.contactName || ''
  form.contactPhone = p.contactPhone || ''
}

async function load() {
  loading.value = true
  loadError.value = ''
  try {
    const res = await getProfile()
    profile.value = res.data?.profile || {}
    syncForm(profile.value)
  } catch (e) {
    loadError.value = '档案加载失败，请稍后重试'
  } finally {
    loading.value = false
  }
}

async function doResubmit() {
  if (!canSubmit.value) return ElMessage.warning('请填写完整的单位类型、联系人和联系电话')
  submitting.value = true
  try {
    await resubmitEmployer({
      unitType: form.unitType,
      category: form.category,
      contactName: form.contactName.trim(),
      contactPhone: form.contactPhone.trim()
    })
    ElMessage.success('已重新提交，等待管理员审核')
    load()
  } finally {
    submitting.value = false
  }
}

onMounted(load)
</script>

<style scoped>
.head { display: flex; justify-content: space-between; align-items: center; }
.mt { margin-top: 16px; }
.danger { color: var(--el-color-danger); }
</style>