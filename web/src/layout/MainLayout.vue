<template>
  <el-container class="layout">
    <el-aside width="220px" class="aside">
      <div class="logo">
        <el-icon :size="22"><School /></el-icon>
        <span>勤工助学管理系统</span>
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
          <el-menu-item index="/reputation">
            <el-icon><Star /></el-icon>
            <span>信誉与评价</span>
          </el-menu-item>
          <el-menu-item index="/dispute">
            <el-icon><Warning /></el-icon>
            <span>劳动纠纷</span>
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
        </template>
      </el-menu>
    </el-aside>

    <el-container>
      <el-header class="header">
        <div class="header-title">{{ route.meta.title || '工作台' }}</div>
        <el-dropdown @command="handleCommand">
          <span class="user-info">
            <el-icon><User /></el-icon>
            {{ nickname }}
            <el-tag size="small" :type="typeTag" class="role-tag">{{ roleName }}</el-tag>
          </span>
          <template #dropdown>
            <el-dropdown-menu>
              <el-dropdown-item command="password">修改密码</el-dropdown-item>
              <el-dropdown-item command="logout" divided>退出登录</el-dropdown-item>
            </el-dropdown-menu>
          </template>
        </el-dropdown>
      </el-header>

      <el-main class="main">
        <router-view />
      </el-main>
    </el-container>
  </el-container>
</template>

<script setup>
import { computed } from 'vue'
import { useRoute, useRouter } from 'vue-router'
import { ElMessageBox, ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'
import { logout as logoutApi } from '@/api/auth'

const route = useRoute()
const router = useRouter()
const userStore = useUserStore()

const userType = computed(() => userStore.userType)
const nickname = computed(() => userStore.nickname || '未命名')
const activeMenu = computed(() => route.path)
const roleName = computed(() => ({ STUDENT: '学生', EMPLOYER: '雇佣单位', ADMIN: '管理员' }[userType.value] || ''))
const typeTag = computed(() => ({ STUDENT: 'success', EMPLOYER: 'warning', ADMIN: 'danger' }[userType.value] || 'info'))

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
    ElMessage.info('修改密码功能开发中')
  }
}
</script>

<style scoped>
.layout {
  height: 100%;
}

.aside {
  background: #1d2b3a;
  display: flex;
  flex-direction: column;
}

.logo {
  height: 60px;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  color: #fff;
  font-size: 16px;
  font-weight: 600;
  border-bottom: 1px solid rgba(255, 255, 255, 0.08);
}

.menu {
  border-right: none;
  background: transparent;
  flex: 1;
}

.menu :deep(.el-menu-item) {
  color: rgba(255, 255, 255, 0.75);
}

.menu :deep(.el-menu-item.is-active) {
  color: #fff;
  background: rgba(64, 158, 255, 0.2);
}

.menu :deep(.el-menu-item:hover) {
  background: rgba(255, 255, 255, 0.08);
}

.header {
  background: #fff;
  border-bottom: 1px solid #e5e7eb;
  display: flex;
  align-items: center;
  justify-content: space-between;
}

.header-title {
  font-size: 16px;
  font-weight: 600;
  color: #303133;
}

.user-info {
  display: flex;
  align-items: center;
  gap: 6px;
  cursor: pointer;
  color: #303133;
  outline: none;
}

.role-tag {
  margin-left: 4px;
}

.main {
  background: #f5f7fa;
}
</style>
