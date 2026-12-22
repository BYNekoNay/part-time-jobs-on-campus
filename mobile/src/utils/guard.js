import { isLogin, getUserInfo } from './auth'

// 页面 → 允许访问的角色（缺省为全部已登录角色，与 PC 端 ROLE_PATHS 语义一致）
export const ROLE_PATHS = {
  // 学生端独有
  '/pages/index/index': ['STUDENT'],
  '/pages/jobs/list': ['STUDENT'],
  '/pages/jobs/detail': ['STUDENT'],
  '/pages/applications/list': ['STUDENT'],
  '/pages/employments/list': ['STUDENT', 'EMPLOYER'],
  '/pages/attendance/check': ['STUDENT'],
  '/pages/leave/list': ['STUDENT'],
  '/pages/workhours/query': ['STUDENT'],
  '/pages/salary/list': ['STUDENT'],
  '/pages/profile/index': ['STUDENT'],
  // 单位端独有
  '/pages/employer/index': ['EMPLOYER'],
  '/pages/employer/applications': ['EMPLOYER'],
  '/pages/employer/workhours': ['EMPLOYER'],
  '/pages/employer/salary': ['EMPLOYER'],
  '/pages/employer/profile': ['EMPLOYER'],
  // 双方共享页面
  '/pages/dispute/list': ['STUDENT', 'EMPLOYER'],
  '/pages/reputation/index': ['STUDENT', 'EMPLOYER'],
  '/pages/message/index': ['STUDENT', 'EMPLOYER'],
  '/pages/notice/list': ['STUDENT', 'EMPLOYER']
}

const homeOf = (userType) => (userType === 'EMPLOYER' ? '/pages/employer/index' : userType === 'STUDENT' ? '/pages/index/index' : '/pages/auth/login')

function safeToast(title) {
  try {
    if (typeof uni !== 'undefined' && typeof uni.showToast === 'function') {
      uni.showToast({ title, icon: 'none' })
    }
  } catch (e) { /* ignore */ }
}

function go(url) {
  try {
    if (typeof uni !== 'undefined' && typeof uni.reLaunch === 'function') {
      uni.reLaunch({ url })
      return
    }
  } catch (e) { /* ignore */ }
  if (typeof location !== 'undefined') {
    location.hash = url
  }
}

export function guardPage(path) {
  const user = getUserInfo()
  if (!isLogin() || !user || !user.userType) {
    go('/pages/auth/login')
    return false
  }
  if (user.userType === 'ADMIN') {
    safeToast('管理端请使用电脑访问')
    go('/pages/auth/login')
    return false
  }
  const roles = ROLE_PATHS[path]
  if (!roles) return true
  if (roles.includes(user.userType)) return true
  safeToast('当前账号无权访问该页面')
  go(homeOf(user.userType))
  return false
}

/** 全局路由拦截使用：未登录或角色不符时阻止本次跳转 */
export function guardRoute(url) {
  const raw = String(url || '').split('?')[0]
  const tail = raw.split('/pages/').pop().replace(/^\/+/, '')
  const path = '/pages/' + tail
  if (path === '/pages/auth/login') return true
  return guardPage(path)
}
