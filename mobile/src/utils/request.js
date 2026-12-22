import { getAccessToken, getRefreshToken, setTokens, clearAuth } from './auth'

const BASE = import.meta.env.VITE_API_BASE || '/api/v1'

let refreshing = null

function refreshToken() {
  if (refreshing) return refreshing
  refreshing = new Promise((resolve, reject) => {
    uni.request({
      url: `${BASE}/auth/refresh`,
      method: 'POST',
      data: { refreshToken: getRefreshToken() },
      success: (res) => {
        const body = res.data
        if (body && body.code === 0 && body.data) {
          setTokens(body.data.accessToken, body.data.refreshToken)
          resolve(body.data)
        } else {
          reject(new Error(body?.message || '刷新令牌失败'))
        }
      },
      fail: (err) => reject(new Error(err.errMsg || '网络异常'))
    })
  }).finally(() => { refreshing = null })
  return refreshing
}

function toLogin() {
  clearAuth()
  const pages = getCurrentPages()
  if (!pages.length || pages[0].route !== 'pages/auth/login') {
    uni.reLaunch({ url: '/pages/auth/login' })
  }
}

// 将 options.params 序列化为查询串：POST/PUT 等带 body 的请求也能携带 @RequestParam 参数
function buildQuery(params) {
  if (!params || typeof params !== 'object') return ''
  const pairs = Object.entries(params)
    .filter(([, v]) => v !== undefined && v !== null)
    .map(([k, v]) => `${encodeURIComponent(k)}=${encodeURIComponent(v)}`)
  return pairs.length ? `${pairs.join('&')}` : ''
}

function request(options = {}) {
  return new Promise((resolve, reject) => {
    const doRequest = (retried) => {
      const query = buildQuery(options.params)
      const url = `${BASE}${options.url}${query ? (options.url.includes('?') ? '&' : '?') + query : ''}`
      uni.request({
        url,
        method: options.method || 'GET',
        data: options.data,
        timeout: 15000,
        header: {
          'Content-Type': 'application/json',
          ...(getAccessToken() ? { Authorization: `Bearer ${getAccessToken()}` } : {}),
          ...(options.header || {})
        },
        success: (res) => {
          const body = res.data
          if (body && body.code === 0) {
            return resolve(body)
          }
          const tokenExpired = res.statusCode === 401 || (body && (body.code === 10001 || body.code === 10005))
          if (tokenExpired) {
            if (!retried && getRefreshToken()) {
              refreshToken()
                .then(() => doRequest(true))
                .catch(() => { toLogin(); reject(new Error('登录已过期')) })
              return
            }
            toLogin()
            return reject(new Error('登录已过期'))
          }
          const msg = (body && body.message) || '请求失败'
          if (!options.silent) {
            uni.showToast({ title: msg, icon: 'none', duration: 2500 })
          }
          reject(new Error(msg))
        },
        fail: (err) => {
          if (!options.silent) {
            if (err.errMsg && err.errMsg.includes('timeout')) {
              uni.showToast({ title: '请求超时，请稍后重试', icon: 'none' })
            } else {
              uni.showToast({ title: '网络连接失败，请检查网络后重试', icon: 'none' })
            }
          }
          reject(err)
        }
      })
    }
    doRequest(false)
  })
}

export const http = {
  get: (url, params, options) => request({ url, method: 'GET', data: params, ...options }),
  post: (url, data, options) => request({ url, method: 'POST', data, ...options }),
  put: (url, data, options) => request({ url, method: 'PUT', data, ...options }),
  del: (url, data, options) => request({ url, method: 'DELETE', data, ...options })
}

export default request
