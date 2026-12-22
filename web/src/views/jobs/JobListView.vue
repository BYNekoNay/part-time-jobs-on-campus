<template>
  <div class="job-list">
    <el-card shadow="never" class="filter-card">
      <div class="filter-bar">
        <el-input
          v-model="query.keyword"
          placeholder="搜索岗位名称 / 工作内容"
          clearable
          class="kw"
          @keyup.enter="search"
          @clear="search"
        >
          <template #prefix><el-icon><Search /></el-icon></template>
        </el-input>
        <el-select v-model="query.categoryId" placeholder="岗位分类" clearable class="sel" @change="search">
          <el-option v-for="c in categories" :key="c.id" :label="c.categoryName" :value="c.id" />
        </el-select>
        <el-select v-model="query.settlementType" placeholder="结算方式" clearable class="sel" @change="search">
          <el-option label="按小时" value="HOURLY" />
          <el-option label="按班次" value="PER_SHIFT" />
        </el-select>
        <el-input v-model="query.workLocation" placeholder="工作地点" clearable class="loc" @keyup.enter="search" @clear="search" />
        <div class="salary-range">
          <el-input-number v-model="query.minSalary" :min="0" :precision="2" :controls="false" placeholder="最低薪资" class="num" />
          <span class="sep">—</span>
          <el-input-number v-model="query.maxSalary" :min="0" :precision="2" :controls="false" placeholder="最高薪资" class="num" />
        </div>
        <el-button type="primary" @click="search"><el-icon><Search /></el-icon>查询</el-button>
        <el-button @click="reset">重置</el-button>
      </div>
    </el-card>

    <el-row :gutter="16">
      <el-col :xs="24" :sm="12" :md="8" :lg="6" v-for="job in list" :key="job.id">
        <el-card shadow="hover" class="job-card" @click="openDetail(job)">
          <div class="card-head">
            <el-tag type="success" size="small" effect="plain">{{ job.categoryName || '未分类' }}</el-tag>
            <el-button
              v-if="isStudent"
              text
              circle
              size="small"
              :class="{ faved: job.favorite }"
              @click.stop="toggleFav(job)"
            >
              <el-icon :size="18"><StarFilled v-if="job.favorite" /><Star v-else /></el-icon>
            </el-button>
          </div>
          <div class="job-name">{{ job.jobName }}</div>
          <div class="unit"><el-icon><OfficeBuilding /></el-icon>{{ job.unitName || '-' }}</div>
          <div class="meta">
            <span><el-icon><Location /></el-icon>{{ job.workLocation }}</span>
            <span><el-icon><Clock /></el-icon>{{ job.workTimeDesc }}</span>
          </div>
          <div class="foot">
            <div class="salary">
              <span class="cur">¥</span>{{ fmt(job.salaryStandard) }}
              <span class="unit2">{{ settle(job.settlementType).label }}</span>
            </div>
            <el-tag size="small" :type="intensity(job.workIntensity).type" effect="plain">
              {{ intensity(job.workIntensity).label }}
            </el-tag>
          </div>
          <div class="quota">
            招募 <b>{{ job.recruitCount }}</b> 人 · 已录用 <b>{{ job.hiredCount || 0 }}</b> 人
          </div>
        </el-card>
      </el-col>
    </el-row>

    <el-empty v-if="!loading && list.length === 0" description="暂无符合条件的岗位" />
    <div class="pager" v-if="total > 0">
      <el-pagination
        background
        layout="total, prev, pager, next"
        :total="total"
        :current-page="pagination.current"
        :page-size="pagination.size"
        @current-change="onPage"
      />
    </div>

    <!-- 详情弹窗 -->
    <el-dialog v-model="detailVisible" :title="detail?.jobName" width="640px" append-to-body>
      <div v-if="detail" class="detail">
        <div class="detail-grid">
          <div class="cell"><label>用人单位</label><span>{{ detail.unitName }}</span></div>
          <div class="cell"><label>分类</label><span>{{ detail.categoryName }}</span></div>
          <div class="cell"><label>工作地点</label><span>{{ detail.workLocation }}</span></div>
          <div class="cell"><label>工作时间</label><span>{{ detail.workTimeDesc }}</span></div>
          <div class="cell"><label>工资标准</label><span class="hl">¥{{ fmt(detail.salaryStandard) }} / {{ settle(detail.settlementType).label }}</span></div>
          <div class="cell"><label>工作强度</label><span>{{ intensity(detail.workIntensity).label }}</span></div>
          <div class="cell"><label>招聘人数</label><span>{{ detail.recruitCount }} 人</span></div>
          <div class="cell"><label>已录用</label><span>{{ detail.hiredCount || 0 }} 人</span></div>
        </div>
        <el-divider>工作内容</el-divider>
        <p class="desc">{{ detail.workContent }}</p>
        <el-divider v-if="detail.requirements">任职要求</el-divider>
        <p class="desc" v-if="detail.requirements">{{ detail.requirements }}</p>
        <el-divider v-if="detail.skillTags">技能标签</el-divider>
        <div class="tags" v-if="detail.skillTags">
          <el-tag v-for="t in tagList(detail.skillTags)" :key="t" size="small" effect="plain">{{ t }}</el-tag>
        </div>
        <div class="apply-status" v-if="detail.applyStatus">
          <el-tag :type="appStatus(detail.applyStatus).type">{{ appStatus(detail.applyStatus).label }}</el-tag>
        </div>
      </div>
      <template #footer>
        <el-button @click="detailVisible = false">关闭</el-button>
        <el-button type="primary" v-if="isStudent && canApply" @click="openApply">
          {{ applyBtnText }}
        </el-button>
      </template>
    </el-dialog>

    <!-- 报名弹窗 -->
    <el-dialog v-model="applyVisible" title="报名申请" width="480px" append-to-body>
      <el-form ref="applyFormRef" :model="applyForm" :rules="applyRules" label-width="90px">
        <el-form-item label="报名岗位">
          <el-input :model-value="detail?.jobName" disabled />
        </el-form-item>
        <el-form-item label="报名理由" prop="applyReason">
          <el-input v-model="applyForm.applyReason" type="textarea" :rows="3" maxlength="300" show-word-limit placeholder="简述报名理由" />
        </el-form-item>
        <el-form-item label="个人优势" prop="personalStrengths">
          <el-input v-model="applyForm.personalStrengths" type="textarea" :rows="3" maxlength="300" show-word-limit placeholder="简述个人优势" />
        </el-form-item>
        <el-form-item label="空闲时段">
          <el-input v-model="applyForm.freeTime" placeholder="例：周一至周五晚上、周末全天" />
        </el-form-item>
      </el-form>
      <template #footer>
        <el-button @click="applyVisible = false">取消</el-button>
        <el-button type="primary" :loading="submitting" @click="submitApply">提交报名</el-button>
      </template>
    </el-dialog>
  </div>
</template>

<script setup>
import { ref, reactive, computed, onMounted } from 'vue'
import { ElMessage, ElMessageBox } from 'element-plus'
import { listCategories, searchJobs, getJob, favJob, unfavJobByJobId } from '@/api/job'
import { createApplication } from '@/api/application'
import { useUserStore } from '@/stores/user'
import { settle, intensity, appStatus } from '@/utils/constants'

const userStore = useUserStore()
const isStudent = computed(() => userStore.userType === 'STUDENT')

const categories = ref([])
const list = ref([])
const total = ref(0)
const loading = ref(false)
const pagination = reactive({ current: 1, size: 8 })
const query = reactive({ keyword: '', categoryId: null, settlementType: null, workLocation: '', minSalary: null, maxSalary: null })

const buildParams = (page) => {
  const params = { page, size: pagination.size }
  for (const [k, v] of Object.entries(query)) {
    if (v !== null && v !== undefined && v !== '') params[k] = v
  }
  return params
}

const detailVisible = ref(false)
const detail = ref(null)
const applyVisible = ref(false)
const submitting = ref(false)
const applyFormRef = ref()
const applyForm = reactive({ applyReason: '', personalStrengths: '', freeTime: '' })
const applyRules = {
  applyReason: [{ required: true, message: '请填写报名理由', trigger: 'blur' }]
}

const fmt = (v) => (v == null ? '-' : Number(v).toFixed(2))
const tagList = (s) => (s || '').split(/[,，、]/).map((t) => t.trim()).filter(Boolean)
const REAPPLY_STATUSES = ['UNIT_REJECTED', 'CANCELLED']
const canApply = computed(() => {
  const d = detail.value
  if (!d) return false
  // 被拒绝/已取消的报名不阻塞重新报名；其余进行中状态仍展示状态并禁用
  if (d.applyStatus && !REAPPLY_STATUSES.includes(d.applyStatus)) return false
  if (Number(d.hiredCount || 0) >= Number(d.recruitCount || 0)) return false
  return true
})
const applyBtnText = computed(() => (detail.value && REAPPLY_STATUSES.includes(detail.value.applyStatus) ? '重新报名' : '报名申请'))

async function loadCategories() {
  const res = await listCategories()
  categories.value = res.data || []
}

async function search() {
  if (query.minSalary != null && query.maxSalary != null && query.minSalary > query.maxSalary) {
    return ElMessage.warning('最低薪资不能大于最高薪资')
  }
  loading.value = true
  pagination.current = 1
  try {
    const res = await searchJobs(buildParams(pagination.current))
    list.value = res.data.records || []
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

async function onPage(page) {
  pagination.current = page
  loading.value = true
  try {
    const res = await searchJobs(buildParams(page))
    list.value = res.data.records || []
    total.value = Number(res.data.total)
  } finally {
    loading.value = false
  }
}

function reset() {
  query.keyword = ''
  query.categoryId = null
  query.settlementType = null
  query.workLocation = ''
  query.minSalary = null
  query.maxSalary = null
  search()
}

const favPending = new Set()
async function toggleFav(job) {
  if (favPending.has(job.id)) return
  favPending.add(job.id)
  try {
    if (job.favorite) {
      await unfavJobByJobId(job.id)
      ElMessage.success('已取消收藏')
    } else {
      await favJob({ jobId: job.id })
      ElMessage.success('收藏成功')
    }
    job.favorite = !job.favorite
  } catch (e) {
    /* 错误已由拦截器提示 */
  } finally {
    favPending.delete(job.id)
  }
}


async function openDetail(job) {
  const res = await getJob(job.id)
  detail.value = res.data
  detailVisible.value = true
}

function openApply() {
  applyVisible.value = true
}

async function submitApply() {
  await applyFormRef.value.validate()
  submitting.value = true
  try {
    await createApplication({ jobId: detail.value.id, ...applyForm })
    ElMessage.success('报名提交成功')
    applyVisible.value = false
    applyForm.applyReason = ''
    applyForm.personalStrengths = ''
    applyForm.freeTime = ''
    await openDetail({ id: detail.value.id })
    search()
  } catch (e) {
    /* 提示已处理 */
  } finally {
    submitting.value = false
  }
}

onMounted(() => {
  loadCategories()
  search()
})
</script>

<style scoped>
.filter-card { margin-bottom: 16px; }
.filter-bar { display: flex; gap: 12px; flex-wrap: wrap; align-items: center; }
.kw { width: 260px; }
.sel { width: 180px; }
.loc { width: 160px; }
.salary-range { display: flex; align-items: center; gap: 6px; }
.num { width: 110px; }
.sep { color: var(--el-text-color-placeholder); }
.job-card { margin-bottom: 16px; cursor: pointer; }
.card-head { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
.faved { color: var(--el-color-warning); }
.job-name { font-size: 16px; font-weight: 600; color: var(--ink); margin-bottom: 8px; }
.unit { display: flex; align-items: center; gap: 4px; color: var(--el-text-color-regular); font-size: 13px; margin-bottom: 8px; }
.meta { display: flex; flex-direction: column; gap: 4px; color: var(--el-text-color-regular); font-size: 13px; margin-bottom: 12px; }
.meta span { display: flex; align-items: center; gap: 4px; }
.foot { display: flex; justify-content: space-between; align-items: center; margin-bottom: 10px; }
.salary .cur { color: var(--el-color-warning-dark-2); font-size: 14px; }
.salary { color: var(--el-color-warning-dark-2); font-size: 20px; font-weight: 700; }
.salary .unit2 { color: var(--el-text-color-regular); font-size: 12px; font-weight: 400; margin-left: 2px; }
.quota { color: var(--el-text-color-regular); font-size: 12px; }
.pager { display: flex; justify-content: center; margin-top: 8px; }
.detail-grid { display: grid; grid-template-columns: 1fr 1fr; gap: 12px 24px; }
.cell label { color: var(--el-text-color-regular); margin-right: 8px; }
.cell .hl { color: var(--primary-deep); font-weight: 600; }
.desc { line-height: 1.8; color: var(--el-text-color-primary); white-space: pre-wrap; }
.tags { display: flex; flex-wrap: wrap; gap: 8px; }
.apply-status { margin-top: 4px; display: flex; gap: 8px; align-items: center; }
.reapply-hint { color: var(--el-color-warning-dark-2); font-size: 12px; }
</style>