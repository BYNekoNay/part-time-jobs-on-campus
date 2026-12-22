<template>
  <el-container class="layout">
    <el-aside width="224px" class="aside">
      <div class="logo">
        <div class="logo-bubble">
          <el-icon :size="20"><School /></el-icon>
        </div>
        <div class="logo-text">
          <span class="logo-name">勤工助学</span>
          <span class="logo-sub">管理系统</span>
        </div>
      </div>
      <el-menu :default-active="activeMenu" router class="menu">
        <el-menu-item index="/dashboard">
          <el-icon><Odometer /></el-icon>
          <span>工作台</span>
        </el-menu-item>
        <template v-if="userType === 'STUDENT'">
          <el-menu-item index="/jobs">
            <el-icon><Search /></el-icon>
            <span>岗位浏览</span>
          </el-menu-item>
          <el-menu-item index="/my-applications">
            <el-icon><Document /></el-icon>
            <span>我的报名</span>
          </el-menu-item>
          <el-menu-item index="/attendance-check">
            <el-icon><AlarmClock /></el-icon>
            <span>考勤打卡</span>
          </el-menu-item>
          <el-menu-item index="/leave-apply">
            <el-icon><Tickets /></el-icon>
            <span>请假申请</span>
          </el-menu-item>
          <el-menu-item index="/workhour-query">
            <el-icon><DataAnalysis /></el-icon>
            <span>我的工时</span>
          </el-menu-item>
          <el-menu-item index="/my-salary">
            <el-icon><Wallet /></el-icon>
            <span>我的工资</span>
          </el-menu-item>
          <el-menu-item index="/employments">
            <el-icon><Briefcase /></el-icon>
            <span>雇佣管理</span>
          </el-menu-item>
          <el-menu-item index="/reputation">
            <el-icon><Star /></el-icon>
            <span>信誉与评价</span>
          </el-menu-item>
          <el-menu-item index="/dispute">
            <el-icon><Warning /></el-icon>
            <span>劳动纠纷</span>
          </el-menu-item>
          <el-menu-item index="/notices">
            <el-icon><Bell /></el-icon>
            <span>通知公告</span>
          </el-menu-item>
          <el-menu-item index="/messages">
            <el-icon><Message /></el-icon>
            <span>消息中心</span><el-badge v-if="unread > 0" :value="unread > 99 ? '99+' : unread" :max="99" class="menu-badge" />
          </el-menu-item>
        </template>
        <template v-else-if="userType === 'EMPLOYER'">
          <el-menu-item index="/employer-jobs">
            <el-icon><Postcard /></el-icon>
            <span>岗位管理</span>
          </el-menu-item>
          <el-menu-item index="/employer-applications">
            <el-icon><Checked /></el-icon>
            <span>报名审核</span>
          </el-menu-item>
          <el-menu-item index="/employer-attendance">
            <el-icon><AlarmClock /></el-icon>
            <span>考勤管理</span>
          </el-menu-item>
          <el-menu-item index="/employer-leaves">
            <el-icon><Tickets /></el-icon>
            <span>请假审核</span>
          </el-menu-item>
          <el-menu-item index="/employer-workhours">
            <el-icon><DataAnalysis /></el-icon>
            <span>工时确认</span>
          </el-menu-item>
          <el-menu-item index="/employments">
            <el-icon><Briefcase /></el-icon>
            <span>雇佣管理</span>
          </el-menu-item>
          <el-menu-item index="/employer-profile">
            <el-icon><OfficeBuilding /></el-icon>
            <span>单位档案</span>
          </el-menu-item>
          <el-menu-item index="/employer-salary">
            <el-icon><Wallet /></el-icon>
            <span>工资结算</span>
          </el-menu-item>
          <el-menu-item index="/reputation">
            <el-icon><Star /></el-icon>
            <span>信誉与评价</span>
          </el-menu-item>
          <el-menu-item index="/dispute">
            <el-icon><Warning /></el-icon>
            <span>劳动纠纷</span>
          </el-menu-item>
          <el-menu-item index="/employer-stats">
            <el-icon><DataAnalysis /></el-icon>
            <span>业务统计</span>
          </el-menu-item>
          <el-menu-item index="/notices">
            <el-icon><Bell /></el-icon>
            <span>通知公告</span>
          </el-menu-item>
          <el-menu-item index="/messages">
            <el-icon><Message /></el-icon>
            <span>消息中心</span><el-badge v-if="unread > 0" :value="unread > 99 ? '99+' : unread" :max="99" class="menu-badge" />
          </el-menu-item>
        </template>
        <template v-else-if="userType === 'ADMIN'">
          <el-menu-item index="/admin-jobs">
            <el-icon><Stamp /></el-icon>
            <span>岗位审核</span>
          </el-menu-item>
          <el-menu-item index="/admin-employers">
            <el-icon><OfficeBuilding /></el-icon>
            <span>单位审核</span>
          </el-menu-item>
          <el-menu-item index="/admin-salary">
            <el-icon><Wallet /></el-icon>
            <span>工资审核</span>
          </el-menu-item>
          <el-menu-item index="/admin-application-appeals">
            <el-icon><Document /></el-icon>
            <span>报名申诉审核</span>
          </el-menu-item>
          <el-menu-item index="/admin-workhour-appeals">
            <el-icon><DataAnalysis /></el-icon>
            <span>工时申诉审核</span>
          </el-menu-item>
          <el-menu-item index="/admin-reputation">
            <el-icon><Star /></el-icon>
            <span>信誉仲裁</span>
          </el-menu-item>
          <el-menu-item index="/admin-dispute">
            <el-icon><Warning /></el-icon>
            <span>纠纷处理</span>
          </el-menu-item>
          <el-menu-item index="/admin-stats">
            <el-icon><TrendCharts /></el-icon>
            <span>统计看板</span>
          </el-menu-item>
          <el-menu-item index="/admin-deposit">
            <el-icon><Wallet /></el-icon>
            <span>保证金管理</span>
          </el-menu-item>
          <el-menu-item index="/admin-notices">
            <el-icon><Bell /></el-icon>
            <span>公告管理</span>
          </el-menu-item>
          <el-menu-item index="/admin-students">
            <el-icon><User /></el-icon>
            <span>学生管理</span>
          </el-menu-item>
          <el-menu-item index="/admin-blacklist">
            <el-icon><Warning /></el-icon>
            <span>黑名单管理</span>
          </el-menu-item>
        </template>
      </el-menu>
      <div class="aside-foot">香芋 · 奶甜 v1.5.0</div>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-title">{{ route.meta.title || '工作台' }}</div>
        <el-dropdown @command="handleCommand">
          <span class="user-info">
            <span class="avatar-bubble">{{ avatarText }}</span>
            <span class="nickname">{{ nickname }}</span>
            <span class="role-tag">{{ roleName }}</span>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="profile">个人资料</el-dropdown-item>
              <el-dropdown-item command="password">修改密码</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>

      <el-main class="main">
        <div class="main-inner">
          <router-view />
        </div>
      </el-main>
    </el-container>

    <!-- 个人资料编辑 -->
    <el-dialog v-model="profileVisible" title="个人资料" width="520px" destroy-on-close>
      <el-form v-loading="profileLoading" :model="profileForm" label-width="90px">
        <el-form-item label="昵称"><el-input v-model="profileForm.nickname" maxlength="30" /></el-form-item>
        <el-form-item label="手机号"><el-input v-model="profileForm.phone" maxlength="11" /></el-form-item>
        <el-form-item label="邮箱"><el-input v-model="profileForm.email" maxlength="60" /></el-form-item>
        <template v-if="userType === 'STUDENT'">
          <el-form-item label="姓名"><el-input v-model="profileForm.name" maxlength="30" /></el-form-item>
          <el-form-item label="学院"><el-input v-model="profileForm.college" maxlength="50" /></el-form-item>
          <el-form-item label="专业"><el-input v-model="profileForm.major" maxlength="50" /></el-form-item>
          <el-form-item label="空闲时间"><el-input v-model="profileForm.freeTime" maxlength="100" placeholder="如：周一至周五 18:00-21:00" /></el-form-item>
          <el-form-item label="兴趣爱好"><el-input v-model="profileForm.hobbies" maxlength="100" placeholder="多个用逗号分隔" /></el-form-item>
        </template>
        <template v-else-if="userType === 'EMPLOYER'">
          <el-alert v-if="!employerApproved" type="warning" :closable="false" class="profile-tip"
            title="单位尚未审核通过，联系人信息请通过「单位档案」页修改重提更新" />
          <template v-else>
            <el-form-item label="联系人"><el-input v-model="profileForm.contactName" maxlength="30" /></el-form-item>
            <el-form-item label="联系电话"><el-input v-model="profileForm.contactPhone" maxlength="20" /></el-form-item>
          </template>
        </template>
      </el-form>
      <template #footer>
        <el-button @click="profileVisible = false">取消</el-button>
        <el-button type="primary" :loading="profileSaving" @click="submitProfile">保存</el-button>
      </template>
    </el-dialog>
  </el-container>
</template>

<script setup>
import { computed, onMounted, onBeforeUnmount, reactive, ref } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessage, ElMessageBox } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { logout as logoutApi, getProfile, updateProfile } from '@/api/auth'
import { getUnreadCount } from '@/api/notice'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()
const unread = ref(0)
let unreadTimer = null

async function loadUnread() {
  try {
    const res = await getUnreadCount()
    unread.value = Number(res.data || 0) || 0
  } catch (e) {
    /* 忽略角标请求失败 */
  }
}

onMounted(() => {
  loadUnread()
  unreadTimer = setInterval(loadUnread, 60000)
  window.addEventListener('messages-updated', loadUnread)
})

onBeforeUnmount(() => {
  if (unreadTimer) clearInterval(unreadTimer)
  window.removeEventListener('messages-updated', loadUnread)
})

const userType = computed(() => userStore.userType)
const nickname = computed(() => userStore.nickname || '未命名')
const avatarText = computed(() => (nickname.value || '用').charAt(0))
const activeMenu = computed(() => route.path)
const roleName = computed(() => ({ STUDENT: '学生', EMPLOYER: '雇佣单位', ADMIN: '管理员' }[userType.value] || ''))

const handleCommand = async (command) => {
  if (command === 'logout') {
    await ElMessageBox.confirm('确定退出登录吗？', '提示', { type: 'warning' })
    try {
      await logoutApi()
    } catch (e) {
      /* 退出接口失败不阻塞本地清理 */
    }
    userStore.clearAuth()
    router.push('/login')
  } else if (command === 'password') {
    router.push('/password')
  } else if (command === 'profile') {
    openProfile()
  }
}

// ===== 个人资料编辑 =====
const profileVisible = ref(false)
const profileLoading = ref(false)
const profileSaving = ref(false)
const employerApproved = ref(false)
const profileForm = reactive({
  nickname: '', phone: '', email: '',
  name: '', college: '', major: '', freeTime: '', hobbies: '',
  contactName: '', contactPhone: ''
})

async function openProfile() {
  profileVisible.value = true
  profileLoading.value = true
  try {
    const res = await getProfile()
    const u = res.data || {}
    const p = u.profile || {}
    profileForm.nickname = u.nickname || ''
    profileForm.phone = u.phone || ''
    profileForm.email = u.email || ''
    profileForm.name = p.name || ''
    profileForm.college = p.college || ''
    profileForm.major = p.major || ''
    profileForm.freeTime = p.freeTime || ''
    profileForm.hobbies = p.hobbies || ''
    profileForm.contactName = p.contactName || ''
    profileForm.contactPhone = p.contactPhone || ''
    employerApproved.value = p.status === 'APPROVED'
  } finally {
    profileLoading.value = false
  }
}

async function submitProfile() {
  if (profileForm.phone && !/^1\d{10}$/.test(profileForm.phone)) {
    return ElMessage.warning('手机号须为 11 位数字')
  }
  profileSaving.value = true
  try {
    const payload = { nickname: profileForm.nickname, phone: profileForm.phone, email: profileForm.email }
    if (userType.value === 'STUDENT') {
      Object.assign(payload, {
        name: profileForm.name, college: profileForm.college, major: profileForm.major,
        freeTime: profileForm.freeTime, hobbies: profileForm.hobbies
      })
    } else if (userType.value === 'EMPLOYER' && employerApproved.value) {
      Object.assign(payload, { contactName: profileForm.contactName, contactPhone: profileForm.contactPhone })
    }
    await updateProfile(payload)
    if (profileForm.nickname) userStore.updateNickname(profileForm.nickname)
    ElMessage.success('资料已更新')
    profileVisible.value = false
  } finally {
    profileSaving.value = false
  }
}
</script>
<style scoped>
.menu-badge { margin-left: 8px; }
.profile-tip { margin-bottom: 12px; }
</style>

<style scoped>
.layout {
  height: 100%;
}

/* ===== 侧边栏：奶白暖底 ===== */
.aside {
  background: var(--side-bg);
  border-right: 1px solid var(--el-border-color-light);
  display: flex;
  flex-direction: column;
}

/* Logo：气泡图形 + 宽字距品牌字 */
.logo {
  height: 64px;
  display: flex;
  align-items: center;
  gap: 12px;
  padding: 0 18px;
  border-bottom: 1px solid var(--el-border-color-lighter);
}

.logo-bubble {
  width: 40px;
  height: 40px;
  flex-shrink: 0;
  border-radius: 40% 60% 55% 45% / 50% 45% 55% 50%;
  background: linear-gradient(135deg, #C9B4EA 0%, #AE96DC 100%);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  transform: rotate(-6deg);
  box-shadow: var(--shadow-sm);
}

.logo-text {
  display: flex;
  flex-direction: column;
  line-height: 1.2;
}

.logo-name {
  font-size: 16px;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 2px;
}

.logo-sub {
  font-size: 11px;
  color: var(--ink-2);
  letter-spacing: 4px;
}

/* 菜单：胶囊选中 + 奶油黄圆点 */
.menu {
  border-right: none;
  background: transparent;
  flex: 1;
  padding: 10px 8px;
  overflow-y: auto;
}

.menu :deep(.el-menu-item) {
  position: relative;
  color: var(--ink-2);
  border-radius: 12px;
  margin-bottom: 2px;
  padding-left: 20px;
  transition: background 0.18s ease, color 0.18s ease;
}

.menu :deep(.el-menu-item .el-icon) {
  color: inherit;
}

.menu :deep(.el-menu-item:hover) {
  background: var(--primary-soft-2);
  color: var(--primary-deep);
}

.menu :deep(.el-menu-item.is-active) {
  background: var(--primary-soft);
  color: var(--primary-deep);
  font-weight: 600;
}

.menu :deep(.el-menu-item.is-active::before) {
  content: '';
  position: absolute;
  left: 9px;
  top: 50%;
  transform: translateY(-50%);
  width: 7px;
  height: 7px;
  border-radius: 50%;
  background: var(--cream);
  box-shadow: 0 0 0 3px rgba(231, 199, 131, 0.28);
}

.aside-foot {
  padding: 14px 18px;
  font-size: 11px;
  color: var(--el-text-color-placeholder);
  letter-spacing: 3px;
  text-align: center;
  border-top: 1px solid var(--el-border-color-lighter);
}

/* ===== 顶栏：半透明奶白 + 模糊 ===== */
.header {
  background: rgba(255, 255, 255, 0.78);
  backdrop-filter: blur(14px);
  -webkit-backdrop-filter: blur(14px);
  border-bottom: 1px solid var(--el-border-color-light);
  display: flex;
  align-items: center;
  justify-content: space-between;
  height: 60px;
  padding: 0 28px;
}

.header-title {
  font-size: 17px;
  font-weight: 700;
  color: var(--ink);
  letter-spacing: 1px;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 10px;
  cursor: pointer;
  outline: none;
}

.avatar-bubble {
  width: 34px;
  height: 34px;
  border-radius: 40% 60% 55% 45% / 50% 45% 55% 50%;
  background: linear-gradient(135deg, #C9B4EA 0%, #AE96DC 100%);
  color: #fff;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 15px;
  font-weight: 600;
  transform: rotate(-4deg);
}

.nickname {
  font-size: 14px;
  font-weight: 500;
  color: var(--ink);
}

.role-tag {
  background: var(--primary-soft);
  color: var(--primary-deep);
  font-size: 12px;
  font-weight: 500;
  padding: 3px 10px;
  border-radius: 999px;
  letter-spacing: 1px;
}

/* ===== 内容区 ===== */
.main {
  background: var(--el-bg-color-page);
  padding: 26px 28px;
}

.main-inner {
  max-width: 1240px;
  margin: 0 auto;
}

/* 响应式 */
@media (max-width: 1080px) {
  .aside {
    width: 200px !important;
  }
  .main {
    padding: 22px 20px;
  }
}

@media (max-width: 720px) {
  .aside {
    display: none;
  }
  .header {
    padding: 0 16px;
  }
  .main {
    padding: 16px;
  }
}
</style>

