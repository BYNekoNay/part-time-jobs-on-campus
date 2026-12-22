import { createRouter, createWebHistory } from 'vue-router'
import { ElMessage } from 'element-plus'
import { useUserStore } from '@/stores/user'

// 页面 → 允许访问的角色（缺省为全部已登录角色）
const ROLE_PATHS = {
  '/admin-jobs': ['ADMIN'],
  '/admin-employers': ['ADMIN'],
  '/admin-salary': ['ADMIN'],
  '/admin-reputation': ['ADMIN'],
  '/admin-dispute': ['ADMIN'],
  '/admin-stats': ['ADMIN'],
  '/employer-jobs': ['EMPLOYER'],
  '/employer-applications': ['EMPLOYER'],
  '/employer-attendance': ['EMPLOYER'],
  '/employer-leaves': ['EMPLOYER'],
  '/employer-workhours': ['EMPLOYER'],
  '/employer-salary': ['EMPLOYER'],
  '/employer-stats': ['EMPLOYER'],
  '/jobs': ['STUDENT'],
  '/my-applications': ['STUDENT'],
  '/attendance-check': ['STUDENT'],
  '/leave-apply': ['STUDENT'],
  '/workhour-query': ['STUDENT'],
  '/my-salary': ['STUDENT'],
  '/reputation': ['STUDENT', 'EMPLOYER'],
  '/dispute': ['STUDENT', 'EMPLOYER'],
  '/notices': ['STUDENT', 'EMPLOYER'],
  '/messages': ['STUDENT', 'EMPLOYER', 'ADMIN'],
  '/admin-notices': ['ADMIN'],
  '/admin-students': ['ADMIN'],
  '/admin-blacklist': ['ADMIN'],
  '/admin-deposit': ['ADMIN'],
  '/admin-application-appeals': ['ADMIN'],
  '/admin-workhour-appeals': ['ADMIN'],
  '/employer-profile': ['EMPLOYER'],
  '/employments': ['STUDENT', 'EMPLOYER', 'ADMIN']
}

function allowedRoles(path) {
  return ROLE_PATHS[path] || null
}

const routes = [
  {
    path: '/login',
    name: 'Login',
    component: () => import('@/views/login/LoginView.vue'),
    meta: { public: true, title: '登录' }
  },
  {
    path: '/',
    component: () => import('@/layout/MainLayout.vue'),
    redirect: '/dashboard',
    children: [
      {
        path: 'dashboard',
        name: 'Dashboard',
        component: () => import('@/views/dashboard/DashboardView.vue'),
        meta: { title: '工作台' }
      },
      {
        path: 'jobs',
        name: 'Jobs',
        component: () => import('@/views/jobs/JobListView.vue'),
        meta: { title: '岗位浏览' }
      },
      {
        path: 'my-applications',
        name: 'MyApplications',
        component: () => import('@/views/student/MyApplicationsView.vue'),
        meta: { title: '我的报名' }
      },
      {
        path: 'employer-jobs',
        name: 'EmployerJobs',
        component: () => import('@/views/employer/EmployerJobsView.vue'),
        meta: { title: '岗位管理' }
      },
      {
        path: 'employer-applications',
        name: 'EmployerApplications',
        component: () => import('@/views/employer/EmployerApplicationsView.vue'),
        meta: { title: '报名审核' }
      },
      {
        path: 'admin-jobs',
        name: 'AdminJobs',
        component: () => import('@/views/admin/AdminJobsView.vue'),
        meta: { title: '岗位审核' }
      },
      {
        path: 'admin-employers',
        name: 'AdminEmployers',
        component: () => import('@/views/admin/AdminEmployersView.vue'),
        meta: { title: '单位审核' }
      },
      // 学生端考勤/工时
      {
        path: 'attendance-check',
        name: 'AttendanceCheck',
        component: () => import('@/views/attendance/AttendanceCheckView.vue'),
        meta: { title: '考勤打卡' }
      },
      {
        path: 'leave-apply',
        name: 'LeaveApply',
        component: () => import('@/views/attendance/LeaveApplyView.vue'),
        meta: { title: '请假申请' }
      },
      {
        path: 'workhour-query',
        name: 'WorkhourQuery',
        component: () => import('@/views/attendance/WorkhourQueryView.vue'),
        meta: { title: '我的工时' }
      },
      // 用工单位端
      {
        path: 'employer-attendance',
        name: 'EmployerAttendance',
        component: () => import('@/views/attendance/AttendanceManageView.vue'),
        meta: { title: '考勤管理' }
      },
      {
        path: 'employer-leaves',
        name: 'EmployerLeaves',
        component: () => import('@/views/attendance/LeaveManageView.vue'),
        meta: { title: '请假审核' }
      },
      {
        path: 'employer-workhours',
        name: 'EmployerWorkhours',
        component: () => import('@/views/attendance/WorkhourConfirmView.vue'),
        meta: { title: '工时确认' }
      },
      // 学生工资
      {
        path: 'my-salary',
        name: 'StudentSalary',
        component: () => import('@/views/salary/StudentSalaryView.vue'),
        meta: { title: '我的工资' }
      },
      // 用工单位工资
      {
        path: 'employer-salary',
        name: 'EmployerSalary',
        component: () => import('@/views/salary/EmployerSalaryView.vue'),
        meta: { title: '工资结算' }
      },
      // 管理员工资审核
      {
        path: 'admin-salary',
        name: 'AdminSalary',
        component: () => import('@/views/salary/AdminSalaryView.vue'),
        meta: { title: '工资审核' }
      },
      // 信誉与仲裁
      {
        path: 'reputation',
        name: 'Reputation',
        component: () => import('@/views/reputation/ReputationCenterView.vue'),
        meta: { title: '信誉与评价' }
      },
      {
        path: 'admin-reputation',
        name: 'AdminReputation',
        component: () => import('@/views/reputation/AdminReputationView.vue'),
        meta: { title: '信誉仲裁审核' }
      },
      // 劳动纠纷
      {
        path: 'dispute',
        name: 'Dispute',
        component: () => import('@/views/dispute/DisputeCenterView.vue'),
        meta: { title: '劳动纠纷' }
      },
      {
        path: 'password',
        name: 'ChangePassword',
        component: () => import('@/views/auth/ChangePasswordView.vue'),
        meta: { title: '修改密码' }
      },
      {
        path: 'admin-dispute',
        name: 'AdminDispute',
        component: () => import('@/views/dispute/AdminDisputeView.vue'),
        meta: { title: '纠纷处理' }
      },
      // 统计看板
      {
        path: 'admin-stats',
        name: 'AdminStats',
        component: () => import('@/views/stats/AdminStatsView.vue'),
        meta: { title: '统计看板' }
      },
      {
        path: 'employer-stats',
        name: 'EmployerStats',
        component: () => import('@/views/stats/EmployerStatsView.vue'),
        meta: { title: '业务统计' }
      },
      // 通知与消息
      {
        path: 'notices',
        name: 'Notices',
        component: () => import('@/views/notice/NoticeListView.vue'),
        meta: { title: '通知公告' }
      },
      {
        path: 'messages',
        name: 'Messages',
        component: () => import('@/views/notice/MessageCenterView.vue'),
        meta: { title: '消息中心' }
      },      {
        path: 'admin-deposit',
        name: 'AdminDeposit',
        component: () => import('@/views/admin/AdminDepositView.vue'),
        meta: { title: '保证金管理' }
      },

      {
        path: 'admin-application-appeals',
        name: 'AdminApplicationAppeals',
        component: () => import('@/views/application/AdminApplicationAppealView.vue'),
        meta: { title: '报名申诉审核' }
      },
      {
        path: 'admin-workhour-appeals',
        name: 'AdminWorkhourAppeals',
        component: () => import('@/views/attendance/AdminWorkhourAppealView.vue'),
        meta: { title: '工时申诉审核' }
      },
      {
        path: 'employer-profile',
        name: 'EmployerProfile',
        component: () => import('@/views/employer/EmployerProfileView.vue'),
        meta: { title: '单位档案' }
      },
      {
        path: 'employments',
        name: 'Employments',
        component: () => import('@/views/employment/EmploymentListView.vue'),
        meta: { title: '雇佣管理' }
      },
      {
        path: 'admin-notices',
        name: 'AdminNotices',
        component: () => import('@/views/notice/AdminNoticeView.vue'),
        meta: { title: '公告管理' }
      },
      {
        path: 'admin-students',
        name: 'AdminStudents',
        component: () => import('@/views/admin/AdminStudentsView.vue'),
        meta: { title: '学生账号管理' }
      },
      {
        path: 'admin-blacklist',
        name: 'AdminBlacklist',
        component: () => import('@/views/admin/AdminBlacklistView.vue'),
        meta: { title: '黑名单管理' }
      }
    ]
  },
  { path: '/:pathMatch(.*)*', redirect: '/dashboard' }
]

const router = createRouter({
  history: createWebHistory(),
  routes
})

router.beforeEach((to) => {
  const userStore = useUserStore()
  if (to.meta.public) {
    return true
  }
  if (!userStore.isLoggedIn) {
    return { path: '/login', query: { redirect: to.fullPath } }
  }
  const roles = allowedRoles(to.path)
  if (roles && !roles.includes(userStore.userType)) {
    ElMessage.warning('当前账号无权访问该页面')
    return { path: '/dashboard' }
  }
  document.title = to.meta.title ? `${to.meta.title} - 高校勤工助学管理系统` : '高校勤工助学管理系统'
  return true
})

export default router


