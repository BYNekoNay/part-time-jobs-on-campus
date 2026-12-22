// 键名带 m_ 端前缀：生产 nginx 同域下 Web（/）与移动 H5（/m/）共享 localStorage，
// 两端 token/userInfo 键必须隔离，避免同浏览器切换两端时读到对方登录态串号。
const KEYS = {
  access: 'ws_m_access_token',
  refresh: 'ws_m_refresh_token',
  user: 'ws_m_user_info'
}

// uni-app H5 的 storage 底层即 localStorage（JSON 序列化）。
// 页面守卫等场景下 uni.getStorageSync 偶发不可用，这里做双通道兜底，
// 保证任何上下文都能读到一致的登录态。
function storageGet(key) {
  try {
    if (typeof uni !== 'undefined' && typeof uni.getStorageSync === 'function') {
      const v = uni.getStorageSync(key)
      if (v !== '' && v != null) return v
    }
  } catch (e) { /* ignore */ }
  try {
    const raw = localStorage.getItem(key)
    if (raw === null || raw === '') return ''
    try {
      const parsed = JSON.parse(raw)
      // 兼容 uni-h5 包装格式 {"type":...,"data":...} 与裸 JSON 值
      if (parsed && typeof parsed === 'object' && parsed.type && 'data' in parsed) {
        return parsed.data
      }
      return parsed
    } catch (e) { return raw }
  } catch (e) { return '' }
}

function storageSet(key, value) {
  try {
    if (typeof uni !== 'undefined' && typeof uni.setStorageSync === 'function') {
      uni.setStorageSync(key, value)
      return
    }
  } catch (e) { /* ignore */ }
  try {
    localStorage.setItem(key, JSON.stringify(value))
  } catch (e) { /* ignore */ }
}

function storageRemove(key) {
  try {
    if (typeof uni !== 'undefined' && typeof uni.removeStorageSync === 'function') {
      uni.removeStorageSync(key)
      return
    }
  } catch (e) { /* ignore */ }
  try {
    localStorage.removeItem(key)
  } catch (e) { /* ignore */ }
}

export function getAccessToken() {
  return storageGet(KEYS.access) || ''
}

export function getRefreshToken() {
  return storageGet(KEYS.refresh) || ''
}

export function setTokens(accessToken, refreshToken) {
  if (accessToken) storageSet(KEYS.access, accessToken)
  if (refreshToken) storageSet(KEYS.refresh, refreshToken)
}

export function getUserInfo() {
  return storageGet(KEYS.user) || null
}

export function setUserInfo(info) {
  storageSet(KEYS.user, info)
}

export function clearAuth() {
  storageRemove(KEYS.access)
  storageRemove(KEYS.refresh)
  storageRemove(KEYS.user)
}

export function isLogin() {
  return !!getAccessToken()
}
