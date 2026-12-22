import axios from 'axios'
import { ElMessage } from 'element-plus'
import router from '@/router'
import { useUserStore } from '@/stores/user'

const request = axios.create({
  baseURL: '/api/v1',
  timeout: 15000
})

const raw = axios.create({ baseURL: '/api/v1', timeout: 15000 })

let refreshing = null
let lastToast = { text: '', at: 0 }
function toastError(text) {
  const now = Date.now()
  if (lastToast.text === text && now - lastToast.at < 1500) return
  lastToast = { text, at: now }
  ElMessage.error(text)
}
const waiters = []

function notifyRefresh(done, token) {
  waiters.splice(0).forEach((fn) => fn(done, token))
}

/** 静默刷新：并发 401 只发一次 refresh 请求，其余请求排队等待新 token 后重试 */
async function silentRefresh(userStore) {
  if (refreshing) {
    return refreshing
  }
  refreshing = (async () => {
    try {
      const res = await raw.post('/auth/refresh', { refreshToken: userStore.refreshToken })
      const data = res.data?.data
      if (res.data?.code !== 0 || !data?.accessToken) {
        throw new Error('refresh failed')
      }
      userStore.accessToken = data.accessToken
      if (data.refreshToken) {
        userStore.refreshToken = data.refreshToken
      }
      localStorage.setItem('ws_access_token', userStore.accessToken)
      localStorage.setItem('ws_refresh_token', userStore.refreshToken)
      notifyRefresh(true, userStore.accessToken)
      return userStore.accessToken
    } catch (e) {
      notifyRefresh(false, '')
      throw e
    } finally {
      refreshing = null
    }
  })()
  return refreshing
}

function redirectLogin() {
  const userStore = useUserStore()
  userStore.clearAuth()
  if (router.currentRoute.value.path !== '/login') {
    router.push({ path: '/login', query: { redirect: router.currentRoute.value.fullPath } })
  }
}

request.interceptors.request.use((config) => {
  const userStore = useUserStore()
  if (userStore.accessToken) {
    config.headers.Authorization = `Bearer ${userStore.accessToken}`
  }
  return config
})

request.interceptors.response.use(
  (response) => {
    // blob 二进制流（CSV 导出等）直接放行返回 Blob，不走业务 code 解析
    if (response.config.responseType === 'blob' || response.data instanceof Blob) {
      return response.data
    }
    const res = response.data
    if (res.code === 0) {
      return res
    }
    if (res.code === 10001 || res.code === 10005) {
      redirectLogin()
    }
    toastError(res.message || '请求失败')
    return Promise.reject(new Error(res.message || '请求失败'))
  },
  async (error) => {
    const status = error.response?.status
    const original = error.config || {}
    const userStore = useUserStore()
    const isAuthCall = String(original.url || '').includes('/auth/refresh') || String(original.url || '').includes('/auth/login')

    if (status === 401 && !original._retried && !isAuthCall && userStore.refreshToken) {
      original._retried = true
      try {
        await silentRefresh(userStore)
        original.headers = original.headers || {}
        original.headers.Authorization = `Bearer ${userStore.accessToken}`
        return request(original)
      } catch (e) {
        redirectLogin()
        ElMessage.error('登录已过期，请重新登录')
        return Promise.reject(error)
      }
    }

    if (status === 401 && !isAuthCall) {
      redirectLogin()
      ElMessage.error('登录已过期，请重新登录')
    } else if (!isAuthCall) {
      let msg = error.response?.data?.message
      // blob 请求失败时后端错误体也是 Blob，尝试解析出业务 message
      if (!msg && error.response?.data instanceof Blob) {
        try { msg = JSON.parse(await error.response.data.text()).message } catch (_) { /* 非 JSON 忽略 */ }
      }
      toastError(msg || error.message || '网络异常')
    }
    return Promise.reject(error)
  }
)

export default request